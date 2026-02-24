package com.genius.shot.data.repository

import android.content.ContentValues
import android.content.Context
import android.media.MediaScannerConnection
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.camera.core.Camera
import androidx.camera.core.CameraEffect
import androidx.camera.core.CameraSelector
import androidx.camera.core.FocusMeteringAction
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.Preview
import androidx.camera.core.UseCaseGroup
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.concurrent.futures.await
import androidx.core.content.ContextCompat
import androidx.lifecycle.LifecycleOwner
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.suspendCancellableCoroutine
import java.text.SimpleDateFormat
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

@Singleton
class CameraManager @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private var camera: Camera? = null

    private var imageCapture: ImageCapture? = null

    // ✨ 현재 적용된 필터(Effect)를 저장할 변수
    private var currentEffects: Set<CameraEffect> = emptySet()

    private val mainExecutor = ContextCompat.getMainExecutor(context)

    // UI에서 관찰할 현재 줌 비율
    private val _zoomRatio = MutableStateFlow(1f)
    val zoomRatio = _zoomRatio.asStateFlow()

    suspend fun getCameraProvider(): ProcessCameraProvider {
        return ProcessCameraProvider.Companion.getInstance(context).await()
    }

    suspend fun takePhoto(): Uri = suspendCancellableCoroutine { continuation ->
        val imageCapture = this.imageCapture ?: run {
            continuation.resumeWithException(IllegalStateException("Camera is not bound"))
            return@suspendCancellableCoroutine
        }

        val timestamp = System.currentTimeMillis()
        // 1. 날짜 폴더명 (예: 2026-02-03)
        val dateFolder = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(timestamp)
        // 2. 파일명 (예: 20260203_143001.jpg)
        val fileName = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(timestamp)

        val seconds = timestamp / 1000 // DATE_ADDED 등은 초 단위 사용

        val contentValues = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, fileName)
            put(MediaStore.MediaColumns.MIME_TYPE, "image/jpeg")
            // ✨ [핵심 수정] 명시적인 날짜 정보 추가 (정렬 문제 해결)
            put(MediaStore.Images.Media.DATE_TAKEN, timestamp)     // 촬영 시간 (밀리초)
            put(MediaStore.Images.Media.DATE_ADDED, seconds)       // 추가 시간 (초)
            put(MediaStore.Images.Media.DATE_MODIFIED, seconds)    // 수정 시간 (초)
            // ✨ 핵심 변경 사항: DCIM 폴더 아래 날짜 폴더 생성
            // 결과: DCIM/2026-02-03/파일.jpg
            put(
                MediaStore.Images.Media.RELATIVE_PATH,
                "${Environment.DIRECTORY_DCIM}/$dateFolder"
            )
            put(MediaStore.Images.Media.IS_PENDING, 1)
        }

        val outputOptions = ImageCapture.OutputFileOptions
            .Builder(
                context.contentResolver,
                MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
                contentValues
            )
            .build()

        imageCapture.takePicture(
            outputOptions,
            mainExecutor,
            object : ImageCapture.OnImageSavedCallback {
                override fun onImageSaved(output: ImageCapture.OutputFileResults) {
                    val savedUri = output.savedUri ?: Uri.EMPTY

                    val currentTimestamp = System.currentTimeMillis()
                    val currentSeconds = currentTimestamp / 1000

                    contentValues.clear()
                    contentValues.put(MediaStore.Images.Media.IS_PENDING, 0)
                    // ✨ [매우 중요] 업데이트 시점에 날짜를 한 번 더 주입합니다.
                    // 필터 연산 때문에 꼬인 시스템의 날짜 정보를 덮어씌웁니다.
                    contentValues.put(MediaStore.Images.Media.DATE_TAKEN, currentTimestamp)
                    contentValues.put(MediaStore.Images.Media.DATE_ADDED, currentSeconds)
                    contentValues.put(MediaStore.Images.Media.DATE_MODIFIED, currentSeconds)
                    context.contentResolver.update(savedUri, contentValues, null, null)
                    val path = getRealPathFromURI(savedUri)

                    path?.let { filePath ->
                        try {
                            val file = java.io.File(filePath)
                            if (file.exists()) {
                                // 파일의 물리적 수정 시간을 현재로 강제 고정
                                file.setLastModified(currentTimestamp)
                            }
                        } catch (e: Exception) {
                            android.util.Log.e("CameraManager", "Failed to set lastModified", e)
                        }
                    }

                    // 미디어 스캔으로 갤러리에 즉시 반영
                    MediaScannerConnection.scanFile(context, arrayOf(path ?: savedUri.path), null, null)

                    continuation.resume(savedUri)
                }

                override fun onError(exc: ImageCaptureException) {
                    continuation.resumeWithException(exc)
                }
            }
        )
    }

    // ✨ 물리 경로 추출을 위한 헬퍼 메소드 추가
    private fun getRealPathFromURI(contentUri: Uri): String? {
        var path: String? = null
        val projection = arrayOf(MediaStore.Images.Media.DATA)
        context.contentResolver.query(contentUri, projection, null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) {
                val columnIndex = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.DATA)
                path = cursor.getString(columnIndex)
            }
        }
        return path
    }

    fun bindUseCases(
        lifecycleOwner: LifecycleOwner,
        cameraProvider: ProcessCameraProvider,
        preview: Preview,
        imageCapture: ImageCapture,
        cameraSelector: CameraSelector
    ) {

        this.imageCapture = imageCapture

        try {
            cameraProvider.unbindAll()
            // ✨ 필터(Effects)가 있을 경우 UseCaseGroup을 통해 묶어서 바인딩
//            if (currentEffects.isNotEmpty()) {
                val useCaseGroup = UseCaseGroup.Builder()
                    .addUseCase(preview)
                    .addUseCase(imageCapture)
                    .apply {
                        currentEffects.forEach { addEffect(it) }
                    }
                    .build()

                camera = cameraProvider.bindToLifecycle(
                    lifecycleOwner,
                    cameraSelector,
                    useCaseGroup
                )
//            } else {
//                // 필터가 없는 기본 바인딩
//                camera = cameraProvider.bindToLifecycle(
//                    lifecycleOwner,
//                    cameraSelector,
//                    preview,
//                    imageCapture
//                )
//            }

            // 줌 상태 실시간 동기화
            camera?.cameraInfo?.zoomState?.observe(lifecycleOwner) { state ->
                _zoomRatio.value = state.zoomRatio
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    suspend fun setZoom(ratio: Float) {
        try {
            camera?.cameraControl?.setZoomRatio(ratio)?.await()
        }catch (e: Exception) {

        }
    }

    suspend fun startFocus(action: FocusMeteringAction) {
        try {
            camera?.cameraControl?.startFocusAndMetering(action)?.await()
        }catch (e : Exception) {

        }
    }

    // ✨ [추가] 필터 설정 메소드
    fun setEffects(effects: Set<CameraEffect>) {
        this.currentEffects = effects
        // 필터가 변경되면 UseCase를 다시 바인딩해야 적용됩니다.
        // 이 로직은 UI 레이어에서 ViewModel을 통해 다시 바인딩을 유도해야 합니다.
    }

    // ✨ [추가] 필터 초기화
    fun clearEffects() {
        this.currentEffects = emptySet()
    }

}