package com.mohsen.snapsocial

import android.Manifest
import android.content.ContentValues
import android.content.pm.PackageManager
import android.os.Build
import android.provider.MediaStore
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.camera.video.MediaStoreOutputOptions
import androidx.camera.video.Quality
import androidx.camera.video.QualitySelector
import androidx.camera.video.Recorder
import androidx.camera.video.Recording
import androidx.camera.video.VideoCapture
import androidx.camera.video.VideoRecordEvent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FlashOff
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.FlipCameraAndroid
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.LifecycleOwner
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private val CameraYellow = Color(0xFFFFFC00)
private val CameraInk = Color(0xFF101014)

private enum class CaptureMode { PHOTO, VIDEO }

@Composable
fun CameraScreen(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val lifecycleOwner = context as LifecycleOwner
    val scope = rememberCoroutineScope()
    var hasPermission by remember {
        mutableStateOf(ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED)
    }
    var hasAudioPermission by remember {
        mutableStateOf(ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED)
    }
    var lensFacing by remember { mutableIntStateOf(CameraSelector.LENS_FACING_BACK) }
    var flashEnabled by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf("وجّه الكاميرا لالتقاط لحظتك") }
    var imageCapture by remember { mutableStateOf<ImageCapture?>(null) }
    var videoCapture by remember { mutableStateOf<VideoCapture<Recorder>?>(null) }
    var activeRecording by remember { mutableStateOf<Recording?>(null) }
    var captureMode by remember { mutableStateOf(CaptureMode.PHOTO) }
    var timerSeconds by remember { mutableIntStateOf(0) }
    var isCountingDown by remember { mutableStateOf(false) }
    var cameraProvider by remember { mutableStateOf<ProcessCameraProvider?>(null) }
    val previewView = remember { PreviewView(context).apply { scaleType = PreviewView.ScaleType.FILL_CENTER } }
    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        hasPermission = granted
        if (!granted) message = "يلزم السماح باستخدام الكاميرا لتشغيلها."
    }
    val audioPermissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        hasAudioPermission = granted
        message = if (granted) "تم تفعيل صوت الفيديو" else "سيتم تسجيل الفيديو بدون صوت حتى تسمح بالميكروفون"
    }

    LaunchedEffect(Unit) {
        if (!hasPermission) permissionLauncher.launch(Manifest.permission.CAMERA)
    }

    LaunchedEffect(hasPermission, lensFacing, flashEnabled) {
        if (!hasPermission) return@LaunchedEffect
        val future = ProcessCameraProvider.getInstance(context)
        future.addListener({
            try {
                val provider = future.get()
                cameraProvider = provider
                val preview = Preview.Builder().build().also { it.surfaceProvider = previewView.surfaceProvider }
                val capture = ImageCapture.Builder()
                    .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
                    .setFlashMode(if (flashEnabled && lensFacing == CameraSelector.LENS_FACING_BACK) ImageCapture.FLASH_MODE_ON else ImageCapture.FLASH_MODE_OFF)
                    .build()
                val recorder = Recorder.Builder()
                    .setQualitySelector(QualitySelector.from(Quality.HD))
                    .build()
                val video = VideoCapture.withOutput(recorder)
                provider.unbindAll()
                val selector = CameraSelector.Builder().requireLensFacing(lensFacing).build()
                val camera = provider.bindToLifecycle(lifecycleOwner, selector, preview, capture, video)
                imageCapture = capture
                videoCapture = video
                camera.cameraControl.enableTorch(flashEnabled && lensFacing == CameraSelector.LENS_FACING_BACK)
                message = if (lensFacing == CameraSelector.LENS_FACING_FRONT) "الكاميرا الأمامية" else "الكاميرا الخلفية"
            } catch (_: Exception) {
                message = "تعذر تشغيل الكاميرا على هذا الجهاز."
            }
        }, ContextCompat.getMainExecutor(context))
    }

    DisposableEffect(Unit) {
        onDispose {
            activeRecording?.stop()
            cameraProvider?.unbindAll()
        }
    }

    fun takePhoto() {
        val capture = imageCapture
        if (capture == null) {
            message = "الكاميرا غير جاهزة بعد."
            return
        }
        val name = "SnapSocial_${System.currentTimeMillis()}.jpg"
        val values = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, name)
            put(MediaStore.MediaColumns.MIME_TYPE, "image/jpeg")
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) put(MediaStore.Images.Media.RELATIVE_PATH, "Pictures/Snap Social")
        }
        val options = ImageCapture.OutputFileOptions.Builder(
            context.contentResolver, MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values
        ).build()
        capture.takePicture(options, ContextCompat.getMainExecutor(context), object : ImageCapture.OnImageSavedCallback {
            override fun onImageSaved(result: ImageCapture.OutputFileResults) {
                message = "تم حفظ الصورة في المعرض"
            }
            override fun onError(exception: ImageCaptureException) {
                message = "تعذر حفظ الصورة: ${exception.message ?: "خطأ غير معروف"}"
            }
        })
    }

    fun startVideo() {
        val video = videoCapture
        if (video == null) {
            message = "الفيديو غير جاهز بعد."
            return
        }
        val values = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, "SnapSocial_${System.currentTimeMillis()}.mp4")
            put(MediaStore.MediaColumns.MIME_TYPE, "video/mp4")
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) put(MediaStore.Video.Media.RELATIVE_PATH, "Movies/Snap Social")
        }
        val output = MediaStoreOutputOptions.Builder(
            context.contentResolver, MediaStore.Video.Media.EXTERNAL_CONTENT_URI
        ).setContentValues(values).build()
        var pending = video.output.prepareRecording(context, output)
        if (hasAudioPermission) pending = pending.withAudioEnabled()
        activeRecording = pending.start(ContextCompat.getMainExecutor(context)) { event ->
            when (event) {
                is VideoRecordEvent.Start -> message = "جارٍ تسجيل الفيديو..."
                is VideoRecordEvent.Finalize -> {
                    activeRecording = null
                    message = if (!event.hasError()) "تم حفظ الفيديو في المعرض"
                    else "تعذر حفظ الفيديو (رمز الخطأ ${event.error})"
                }
            }
        }
    }

    Box(modifier.fillMaxSize().background(CameraInk)) {
        if (hasPermission) {
            AndroidView(factory = { previewView }, modifier = Modifier.fillMaxSize())
        } else {
            Column(Modifier.align(Alignment.Center).padding(28.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Text("اسمح بالوصول إلى الكاميرا", color = Color.White)
                Spacer(Modifier.height(12.dp))
                Button(onClick = { permissionLauncher.launch(Manifest.permission.CAMERA) }) { Text("منح الإذن") }
            }
        }
        Row(
            Modifier.align(Alignment.TopCenter).fillMaxWidth().padding(18.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = {
                flashEnabled = !flashEnabled
                if (lensFacing == CameraSelector.LENS_FACING_FRONT) message = "الفلاش متاح للكاميرا الخلفية فقط؛ يمكن إضافة إضاءة الشاشة لاحقاً"
            }) {
                Icon(if (flashEnabled) Icons.Default.FlashOn else Icons.Default.FlashOff, "الفلاش", tint = Color.White)
            }
            Text("SNAP SOCIAL", color = CameraYellow, style = MaterialTheme.typography.titleMedium)
            IconButton(onClick = {
                if (activeRecording != null) {
                    message = "أوقف التسجيل قبل تبديل الكاميرا"
                } else {
                    lensFacing = if (lensFacing == CameraSelector.LENS_FACING_BACK) CameraSelector.LENS_FACING_FRONT else CameraSelector.LENS_FACING_BACK
                    flashEnabled = false
                }
            }) {
                Icon(Icons.Default.FlipCameraAndroid, "تبديل الكاميرا", tint = Color.White)
            }
        }
        Column(
            Modifier.align(Alignment.BottomCenter).fillMaxWidth()
                .background(Color(0xCC101014))
                .padding(horizontal = 22.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(message, color = Color.White, style = MaterialTheme.typography.bodySmall)
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                FilterChip(
                    selected = captureMode == CaptureMode.PHOTO,
                    onClick = { if (activeRecording == null) captureMode = CaptureMode.PHOTO },
                    label = { Text("صورة") }
                )
                FilterChip(
                    selected = captureMode == CaptureMode.VIDEO,
                    onClick = {
                        if (activeRecording == null) {
                            captureMode = CaptureMode.VIDEO
                            if (!hasAudioPermission) audioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                        }
                    },
                    label = { Text("فيديو") }
                )
                if (captureMode == CaptureMode.PHOTO) {
                    TextButton(onClick = { timerSeconds = when (timerSeconds) { 0 -> 3; 3 -> 10; else -> 0 } }) {
                        Text(if (timerSeconds == 0) "مؤقت: إيقاف" else "مؤقت: ${timerSeconds}ث", color = CameraYellow)
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
            if (activeRecording != null) {
                IconButton(
                    onClick = { activeRecording?.stop(); message = "جارٍ إنهاء الفيديو..." },
                    modifier = Modifier.size(70.dp).background(Color(0xFFE53935), CircleShape)
                ) {
                    Icon(Icons.Default.Stop, "إيقاف التسجيل", tint = Color.White, modifier = Modifier.size(34.dp))
                }
                Text("إيقاف التسجيل", color = Color.White, style = MaterialTheme.typography.labelMedium)
            } else {
                IconButton(
                    enabled = hasPermission && !isCountingDown,
                    onClick = {
                        if (captureMode == CaptureMode.VIDEO) {
                            if (!hasAudioPermission && ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) {
                                hasAudioPermission = true
                            }
                            startVideo()
                        } else if (timerSeconds == 0) {
                            takePhoto()
                        } else {
                            scope.launch {
                                isCountingDown = true
                                for (remaining in timerSeconds downTo 1) {
                                    message = "التقاط الصورة بعد $remaining..."
                                    delay(1000)
                                }
                                takePhoto()
                                isCountingDown = false
                            }
                        }
                    },
                    modifier = Modifier.size(76.dp).background(CameraYellow, CircleShape)
                ) {
                    Icon(
                        if (captureMode == CaptureMode.VIDEO) Icons.Default.Videocam else Icons.Default.PhotoCamera,
                        "التقاط",
                        tint = CameraInk,
                        modifier = Modifier.size(34.dp)
                    )
                }
                Text(if (captureMode == CaptureMode.VIDEO) "بدء تسجيل الفيديو" else "التقط صورة", color = Color.White, style = MaterialTheme.typography.labelMedium)
            }
        }
    }
}
