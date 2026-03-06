package com.example.proiectpooevidentacheltuielilor.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.util.Log
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Camera
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.zIndex
import androidx.core.content.ContextCompat
import com.example.proiectpooevidentacheltuielilor.utils.ImageProcessor
import com.example.proiectpooevidentacheltuielilor.utils.ReceiptScanner
import kotlinx.coroutines.launch
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReceiptScanScreen(
    onScanComplete: (Bitmap) -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()
    val receiptScanner = remember { ReceiptScanner(context) }

    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.CAMERA
            ) == PackageManager.PERMISSION_GRANTED
        )
    }

    val launcher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
        onResult = { granted ->
            Log.d("Permission", "Camera permission granted: $granted")
            hasCameraPermission = granted
        }
    )

    LaunchedEffect(Unit) {
        Log.d("ReceiptScanScreen", "Checking camera permission")
        if (!hasCameraPermission) {
            Log.d("Permission", "Requesting camera permission")
            launcher.launch(Manifest.permission.CAMERA)
        }
    }

    if (hasCameraPermission) {
        Log.d("ReceiptScanScreen", "Camera permission granted, showing camera UI")
        Box(modifier = Modifier.fillMaxSize()) {
            val previewView = remember { PreviewView(context) }
            val imageCapture = remember { ImageCapture.Builder().build() }

            AndroidView(
                factory = { previewView },
                modifier = Modifier.fillMaxSize()
            )

            LaunchedEffect(previewView) {
                Log.d("Camera", "Setting up camera provider and binding lifecycle")
                val cameraProvider = ProcessCameraProvider.getInstance(context).get()
                val preview = Preview.Builder().build().also {
                    it.setSurfaceProvider(previewView.surfaceProvider)
                }

                try {
                    cameraProvider.unbindAll()
                    cameraProvider.bindToLifecycle(
                        lifecycleOwner,
                        CameraSelector.DEFAULT_BACK_CAMERA,
                        preview,
                        imageCapture
                    )
                    Log.d("Camera", "Camera successfully bound to lifecycle")
                } catch (e: Exception) {
                    Log.e("Camera", "Camera binding failed", e)
                }
            }

            FloatingActionButton(
                onClick = {
                    Log.d("Receipt Scan", "FAB clicked, starting photo capture")
                    imageCapture.takePicture(
                        ContextCompat.getMainExecutor(context),
                        object : ImageCapture.OnImageCapturedCallback() {

                            override fun onCaptureSuccess(image: ImageProxy) {
                                Log.d("Camera", "Photo captured successfully")
                                scope.launch {
                                    try {
                                        Log.d("Scanner", "Converting ImageProxy to Bitmap")

                                        val bitmap = image.toBitmap()
                                        val enchancedBitmap = ImageProcessor(context).enhanceImageForOCR(bitmap)
                                        Log.d("Scanner", "Starting OCR scanReceipt()")
                                        // now commented code will be for OCR variant, noncomented for image to gpt variant
                                        //val scannedText = receiptScanner.scanReceipt(enchancedBitmap)

                                        Log.d("Scanner", "OCR result obtained, calling onScanComplete")
                                        //onScanComplete(scannedText) also we are returning not text but bitmap.
                                        onScanComplete(enchancedBitmap)
                                    } catch (e: Exception) {
                                        Log.e("Scanner", "Scanning failed", e)
                                    } finally {
                                        Log.d("Camera", "Closing ImageProxy")
                                        image.close()
                                    }
                                }
                            }

                            override fun onError(exception: ImageCaptureException) {
                                Log.e("Camera", "Photo capture failed", exception)
                            }
                        }
                    )
                },
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 32.dp)
                    .zIndex(1f) // ensure FAB is on top
            ) {
                Icon(
                    imageVector = Icons.Default.Camera,
                    contentDescription = "Capture"
                )
            }
        }
    } else {
        Log.d("ReceiptScanScreen", "Camera permission denied, showing message")
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            Text("Permisiune cameră necesară")
        }
    }
}