package com.vikas.cloudnotes.ui.screens

import android.Manifest
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.widget.Toast
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Camera
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.google.accompanist.permissions.ExperimentalPermissionsApi
import com.google.accompanist.permissions.isGranted
import com.google.accompanist.permissions.rememberPermissionState
import com.google.accompanist.permissions.shouldShowRationale
import com.vikas.cloudnotes.data.repository.OcrRepository
import com.vikas.cloudnotes.ui.viewmodel.DocumentScanViewModel
import java.nio.ByteBuffer

@OptIn(ExperimentalPermissionsApi::class, ExperimentalMaterial3Api::class)
@Composable
fun DocumentScanScreen(
    onNavigateBack: () -> Unit,
    onTextExtracted: (String) -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val cameraPermissionState = rememberPermissionState(Manifest.permission.CAMERA)

    // Create ViewModel with factory
    val ocrRepository = remember { OcrRepository() }
    val viewModel: DocumentScanViewModel = viewModel(
        factory = DocumentScanViewModel.provideFactory(ocrRepository)
    )

    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    // State for auto-redirect countdown
    var countdown by remember { mutableStateOf<Int?>(null) }
    var hasRedirected by remember { mutableStateOf(false) }

    // Cleanup OCR repository when screen is disposed
    DisposableEffect(Unit) {
        onDispose {
            ocrRepository.cleanup()
        }
    }

    // Handle successful OCR with countdown
    LaunchedEffect(uiState.extractedText) {
        uiState.extractedText?.let { text ->
            if (!hasRedirected) {
                // Show success toast when OCR is complete
                Toast.makeText(context, "SCAN SUCCESSFUL... Redirecting in 3 seconds", Toast.LENGTH_LONG).show()

                // Start countdown
                countdown = 3
                repeat(3) { i ->
                    kotlinx.coroutines.delay(1000) // 1 second delay
                    countdown = 3 - (i + 1)
                }

                // Auto-redirect after countdown if still on this screen
                if (!hasRedirected) {
                    hasRedirected = true
                    onTextExtracted(text)
                    onNavigateBack()
                }
            }
        }
    }

    Column(
        modifier = Modifier.fillMaxSize()
    ) {
        // Top App Bar
        TopAppBar(
            title = { Text("Scan Document") },
            navigationIcon = {
                IconButton(onClick = onNavigateBack) {
                    Icon(
                        Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back"
                    )
                }
            }
        )

        when {
            cameraPermissionState.status.isGranted -> {
                RealCameraContent(
                    modifier = Modifier.weight(1f),
                    context = context,
                    lifecycleOwner = lifecycleOwner,
                    onImageCaptured = { bitmap ->
                        viewModel.processImage(bitmap)
                    },
                    isProcessing = uiState.isProcessing
                )
            }
            cameraPermissionState.status.shouldShowRationale -> {
                PermissionRationale(
                    onRequestPermission = { cameraPermissionState.launchPermissionRequest() }
                )
            }
            else -> {
                LaunchedEffect(Unit) {
                    cameraPermissionState.launchPermissionRequest()
                }
                PermissionRequest()
            }
        }

        // Error handling
        if (uiState.error != null) {
            LaunchedEffect(uiState.error) {
                // Show error snackbar or dialog
                viewModel.clearError()
            }
        }
    }
}

@Composable
private fun RealCameraContent(
    modifier: Modifier = Modifier,
    context: Context,
    lifecycleOwner: androidx.lifecycle.LifecycleOwner,
    onImageCaptured: (Bitmap) -> Unit,
    isProcessing: Boolean
) {
    val cameraProviderFuture = remember { ProcessCameraProvider.getInstance(context) }
    var imageCapture: ImageCapture? by remember { mutableStateOf(null) }

    Box(modifier = modifier) {
        AndroidView(
            factory = { ctx ->
                val previewView = PreviewView(ctx)
                val executor = ContextCompat.getMainExecutor(ctx)

                cameraProviderFuture.addListener({
                    val cameraProvider = cameraProviderFuture.get()
                    val preview = Preview.Builder().build().also {
                        it.setSurfaceProvider(previewView.surfaceProvider)
                    }

                    imageCapture = ImageCapture.Builder()
                        .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
                        .build()

                    val cameraSelector = CameraSelector.DEFAULT_BACK_CAMERA

                    try {
                        cameraProvider.unbindAll()
                        cameraProvider.bindToLifecycle(
                            lifecycleOwner,
                            cameraSelector,
                            preview,
                            imageCapture
                        )
                    } catch (exc: Exception) {
                        // Handle camera binding failure
                    }
                }, executor)

                previewView
            },
            modifier = Modifier.fillMaxSize()
        )

        // Instructions overlay
        Card(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(16.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.9f)
            )
        ) {
            Text(
                text = "Position the document within the frame and tap capture",
                modifier = Modifier.padding(12.dp),
                style = MaterialTheme.typography.bodyMedium
            )
        }

        // Capture button and processing indicator
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(32.dp)
        ) {
            if (isProcessing) {
                CircularProgressIndicator(
                    modifier = Modifier.size(72.dp),
                    strokeWidth = 6.dp
                )
            } else {
                FloatingActionButton(
                    onClick = {
                        imageCapture?.let { capture ->
                            capture.takePicture(
                                ContextCompat.getMainExecutor(context),
                                object : ImageCapture.OnImageCapturedCallback() {
                                    override fun onCaptureSuccess(image: ImageProxy) {
                                        try {
                                            val bitmap = imageProxyToBitmap(image)
                                            // Add logging to help debug
                                            println("DocumentScan: Image captured successfully, bitmap size: ${bitmap.width}x${bitmap.height}")
                                            onImageCaptured(bitmap)
                                            Toast.makeText(context, "Image captured successfully", Toast.LENGTH_SHORT).show()
                                        } catch (e: Exception) {
                                            println("DocumentScan: Error processing captured image: ${e.message}")
                                        } finally {
                                            image.close()
                                        }
                                    }

                                    override fun onError(exception: ImageCaptureException) {
                                        println("DocumentScan: Camera capture failed: ${exception.message}")
                                        // Handle capture error - no image to close in error case
                                        // The image parameter is not available in onError callback
                                    }
                                }
                            )
                        }
                    },
                    modifier = Modifier
                        .size(72.dp)
                        .clip(CircleShape)
                ) {
                    Icon(
                        Icons.Default.Camera,
                        contentDescription = "Capture",
                        modifier = Modifier.size(32.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun PermissionRationale(
    onRequestPermission: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = "Camera Permission Required",
            style = MaterialTheme.typography.headlineSmall,
            modifier = Modifier.padding(bottom = 8.dp)
        )
        Text(
            text = "This feature requires camera access to scan documents and extract text.",
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.padding(bottom = 16.dp)
        )
        Button(onClick = onRequestPermission) {
            Text("Grant Permission")
        }
    }
}

@Composable
private fun PermissionRequest() {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        CircularProgressIndicator()
    }
}

private fun imageProxyToBitmap(image: ImageProxy): Bitmap {
    val buffer: ByteBuffer = image.planes[0].buffer
    val bytes = ByteArray(buffer.remaining())
    buffer.get(bytes)
    val bitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.size)

    // Rotate bitmap based on image rotation
    val matrix = Matrix()
    matrix.postRotate(image.imageInfo.rotationDegrees.toFloat())

    return Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
}
