package com.entryway.runway.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.filled.Cameraswitch
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.entryway.runway.data.OutfitRecord
import com.entryway.runway.data.SaveType
import com.entryway.runway.ui.MainUiState
import com.entryway.runway.ui.components.CutoutScanningOverlay
import com.entryway.runway.ui.components.OutfitRecordVisual
import com.entryway.runway.ui.theme.AppColors
import kotlinx.coroutines.delay
import java.nio.ByteBuffer
import kotlin.math.roundToInt

@Composable
fun CameraScreen(
    state: MainUiState,
    onBackToCalendar: () -> Unit,
    onOpenImport: () -> Unit,
    onToggleGhost: () -> Unit,
    onToggleGuides: () -> Unit,
    onSetGhostAlpha: (Float) -> Unit,
    onToggleTimer: () -> Unit,
    onPhotoCaptured: (Bitmap) -> Unit,
    onDismissConfirm: () -> Unit,
    onSaveShot: (Boolean) -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var hasCameraPerm by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        )
    }
    val permLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        hasCameraPerm = granted
    }

    var lensFacing by remember { mutableIntStateOf(CameraSelector.LENS_FACING_BACK) }
    var countdownLeft by remember { mutableIntStateOf(0) }
    var imageCapture by remember { mutableStateOf<ImageCapture?>(null) }

    val yesterdayRecord = state.currentRecords.values.maxByOrNull { it.day }

    fun triggerCapture() {
        val cap = imageCapture ?: return
        cap.takePicture(
            ContextCompat.getMainExecutor(context),
            object : ImageCapture.OnImageCapturedCallback() {
                override fun onCaptureSuccess(image: ImageProxy) {
                    val bmp = imageProxyToBitmap(image)
                    image.close()
                    if (bmp != null) onPhotoCaptured(bmp)
                }

                override fun onError(exception: ImageCaptureException) {
                    // Ignored cleanly
                }
            }
        )
    }

    LaunchedEffect(countdownLeft) {
        if (countdownLeft > 0) {
            delay(1000)
            val next = countdownLeft - 1
            countdownLeft = next
            if (next == 0) triggerCapture()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(AppColors.CameraBg)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Top bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(AppColors.CameraBg.copy(alpha = 0.92f))
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = Color.White.copy(alpha = 0.1f),
                    border = BorderStroke(1.dp, AppColors.BgPaper.copy(alpha = 0.2f)),
                    modifier = Modifier.clickable { onBackToCalendar() }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                            contentDescription = "달력",
                            tint = AppColors.BgPaper,
                            modifier = Modifier.size(16.dp)
                        )
                        Text("달력", color = AppColors.BgPaper, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold)
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    CamChip("어제 겹치기 ${if (state.ghostOn) "ON" else "OFF"}", state.ghostOn, onToggleGhost)
                    CamChip("가이드선 ${if (state.guidesOn) "ON" else "OFF"}", state.guidesOn, onToggleGuides)
                }

                IconButton(
                    onClick = {
                        lensFacing = if (lensFacing == CameraSelector.LENS_FACING_BACK) {
                            CameraSelector.LENS_FACING_FRONT
                        } else {
                            CameraSelector.LENS_FACING_BACK
                        }
                    },
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.1f))
                ) {
                    Icon(
                        imageVector = Icons.Default.Cameraswitch,
                        contentDescription = "카메라 전환",
                        tint = AppColors.BgPaper,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            // Camera Viewfinder with Footline + Centerline + Ghost Overlay
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .background(Color(0xFF282522))
            ) {
                if (hasCameraPerm) {
                    CameraPreviewView(
                        lensFacing = lensFacing,
                        onCaptureReady = { imageCapture = it },
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "현관에서 아이 등원룩을 찍기 위해 카메라 권한이 필요해요.",
                            color = AppColors.BgPaper,
                            fontSize = 14.sp,
                            textAlign = TextAlign.Center
                        )
                        Spacer(Modifier.height(14.dp))
                        Button(
                            onClick = { permLauncher.launch(Manifest.permission.CAMERA) },
                            colors = ButtonDefaults.buttonColors(containerColor = AppColors.Terracotta)
                        ) {
                            Text("카메라 켜기", color = Color.White, fontWeight = FontWeight.Bold)
                        }
                    }
                }

                // Yesterday ghost outfit overlay (only when real prior record exists)
                if (state.ghostOn && yesterdayRecord != null) {
                    OutfitRecordVisual(
                        record = yesterdayRecord,
                        contentDescription = "어제 사진 반투명 오버레이",
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxHeight(0.75f)
                            .padding(bottom = 52.dp)
                            .alpha(state.ghostAlpha)
                    )
                }

                // Guide lines (가운데선 + 발끝선)
                if (state.guidesOn) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val cx = size.width / 2f
                        val footY = size.height * 0.84f
                        val dash = PathEffect.dashPathEffect(floatArrayOf(12f, 10f), 0f)
                        drawLine(
                            color = Color.White.copy(alpha = 0.55f),
                            start = Offset(cx, size.height * 0.08f),
                            end = Offset(cx, footY),
                            strokeWidth = 2.5f,
                            pathEffect = dash
                        )
                        drawLine(
                            color = AppColors.Terracotta.copy(alpha = 0.92f),
                            start = Offset(size.width * 0.14f, footY),
                            end = Offset(size.width * 0.86f, footY),
                            strokeWidth = 4f
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = Color.Black.copy(alpha = 0.55f),
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .padding(top = 18.dp)
                    ) {
                        Text(
                            text = "가운데선",
                            color = AppColors.BgPaper,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = AppColors.Terracotta,
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(end = 18.dp, bottom = 78.dp)
                    ) {
                        Text(
                            text = "발끝선",
                            color = Color.White,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                }

                if (countdownLeft > 0) {
                    Text(
                        text = countdownLeft.toString(),
                        fontSize = 68.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        modifier = Modifier.align(Alignment.Center)
                    )
                }

                state.pendingCameraTargetDate?.let { targetDate ->
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = AppColors.Terracotta.copy(alpha = 0.94f),
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(start = 12.dp, top = 16.dp)
                    ) {
                        Text(
                            text = "${targetDate.monthValue}월 ${targetDate.dayOfMonth}일 기록 촬영",
                            color = Color.White,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }

                // Opacity slider pill (only when prior record exists)
                if (state.ghostOn && yesterdayRecord != null) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = Color.Black.copy(alpha = 0.54f),
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(horizontal = 18.dp, vertical = 10.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("어제 겹치기", color = AppColors.BgPaper, fontSize = 11.sp)
                            Slider(
                                value = state.ghostAlpha,
                                onValueChange = onSetGhostAlpha,
                                valueRange = 0.15f..0.40f,
                                colors = SliderDefaults.colors(
                                    thumbColor = AppColors.Terracotta,
                                    activeTrackColor = AppColors.Terracotta
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(26.dp)
                                    .padding(horizontal = 8.dp)
                            )
                            Text(
                                text = "${(state.ghostAlpha * 100).roundToInt()}%",
                                color = AppColors.BgPaper,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            // Bottom Shutter Dock (cleared above Galaxy system navigation bar)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(AppColors.CameraBg)
                    .navigationBarsPadding()
                    .padding(horizontal = 18.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (state.timerOn) AppColors.Terracotta else Color.White.copy(alpha = 0.1f),
                    modifier = Modifier.clickable { onToggleTimer() }
                ) {
                    Text(
                        text = if (state.timerOn) "3초 타이머 ON" else "3초 타이머 OFF",
                        color = Color.White,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                    )
                }

                // Shutter button
                Box(
                    modifier = Modifier
                        .size(66.dp)
                        .clip(CircleShape)
                        .border(3.dp, AppColors.BgPaper, CircleShape)
                        .padding(5.dp)
                        .clip(CircleShape)
                        .background(AppColors.BgPaper)
                        .clickable(enabled = hasCameraPerm && countdownLeft == 0) {
                            if (state.timerOn) countdownLeft = 3 else triggerCapture()
                        }
                )

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = Color.White.copy(alpha = 0.1f),
                    modifier = Modifier.clickable { onOpenImport() }
                ) {
                    Text(
                        text = "지난 사진 채우기",
                        color = AppColors.BgPaper,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                    )
                }
            }
        }

        // Confirmation Card Overlay after Shutter
        state.pendingCapture?.let { capturedBmp ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.56f))
                    .navigationBarsPadding(),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = AppColors.BgPaper,
                    border = BorderStroke(1.dp, AppColors.BorderHairline),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        val targetDateLabel = state.pendingCameraTargetDate?.let {
                            "${it.monthValue}월 ${it.dayOfMonth}일 현관 런웨이 확인"
                        } ?: "오늘의 현관 런웨이 확인"
                        Text(
                            text = targetDateLabel,
                            fontSize = 15.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = AppColors.InkPrimary
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(380.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(AppColors.MutedSurface)
                                .border(1.dp, AppColors.BorderHairline, RoundedCornerShape(12.dp))
                        ) {
                            Image(
                                bitmap = capturedBmp.asImageBitmap(),
                                contentDescription = "촬영된 사진",
                                contentScale = ContentScale.Fit,
                                modifier = Modifier.fillMaxSize()
                            )
                            if (state.isCapturingCutout) {
                                CutoutScanningOverlay(
                                    modelProgress = state.cutoutModelProgress,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                        }

                        Text(
                            text = state.captureCutoutError
                                ?: "확인한 사진만 기기 안에서 누끼를 따서 저장해요.\n원본 사진도 앱 안에 안전하게 함께 보관됩니다.",
                            fontSize = 12.sp,
                            color = if (state.captureCutoutError != null) AppColors.DangerRed else AppColors.InkSecondary,
                            textAlign = TextAlign.Center
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = onDismissConfirm,
                                enabled = !state.isCapturingCutout,
                                modifier = Modifier.weight(1f),
                                border = BorderStroke(1.dp, AppColors.BorderHairline)
                            ) {
                                Text("다시 찍기", color = AppColors.InkPrimary, fontSize = 13.sp)
                            }
                            Button(
                                onClick = {
                                    onSaveShot(state.captureCutoutError != null)
                                },
                                enabled = !state.isCapturingCutout,
                                colors = ButtonDefaults.buttonColors(containerColor = AppColors.Terracotta),
                                modifier = Modifier.weight(1.3f)
                            ) {
                                Text(
                                    text = when {
                                        state.captureCutoutError != null -> "원본으로 저장"
                                        state.pendingCameraTargetDate != null -> "${state.pendingCameraTargetDate.monthValue}월 ${state.pendingCameraTargetDate.dayOfMonth}일에 저장"
                                        else -> "오늘 기록으로 저장"
                                    },
                                    color = Color.White,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CamChip(text: String, active: Boolean, onClick: () -> Unit) {
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = if (active) AppColors.Terracotta else Color.White.copy(alpha = 0.1f),
        border = if (active) null else BorderStroke(1.dp, AppColors.BgPaper.copy(alpha = 0.18f)),
        modifier = Modifier.clickable { onClick() }
    ) {
        Text(
            text = text,
            color = if (active) Color.White else AppColors.BgPaper,
            fontSize = 10.5.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        )
    }
}

@Composable
private fun CameraPreviewView(
    lensFacing: Int,
    onCaptureReady: (ImageCapture) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val previewView = remember { PreviewView(context) }

    DisposableEffect(lensFacing) {
        val future = ProcessCameraProvider.getInstance(context)
        val listener = Runnable {
            val provider = future.get()
            val preview = Preview.Builder().build().also {
                it.surfaceProvider = previewView.surfaceProvider
            }
            val capture = ImageCapture.Builder()
                .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
                .build()
            val selector = CameraSelector.Builder().requireLensFacing(lensFacing).build()
            try {
                provider.unbindAll()
                provider.bindToLifecycle(lifecycleOwner, selector, preview, capture)
                onCaptureReady(capture)
            } catch (_: Exception) {
            }
        }
        future.addListener(listener, ContextCompat.getMainExecutor(context))
        onDispose {
            try {
                future.get().unbindAll()
            } catch (_: Exception) {
            }
        }
    }

    AndroidView(factory = { previewView }, modifier = modifier)
}

private fun imageProxyToBitmap(image: ImageProxy): Bitmap? {
    val buffer: ByteBuffer = image.planes[0].buffer
    val bytes = ByteArray(buffer.remaining())
    buffer.get(bytes)
    val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeByteArray(bytes, 0, bytes.size, boundsOpts)
    var sample = 1
    while (boundsOpts.outWidth / sample > 1280 || boundsOpts.outHeight / sample > 1280) {
        sample *= 2
    }
    val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sample }
    val raw = BitmapFactory.decodeByteArray(bytes, 0, bytes.size, decodeOpts) ?: return null
    val rot = image.imageInfo.rotationDegrees
    if (rot == 0) return raw
    val matrix = Matrix().apply { postRotate(rot.toFloat()) }
    return Bitmap.createBitmap(raw, 0, 0, raw.width, raw.height, matrix, true)
}
