
package com.kelompok.katalogbukupublik

import android.Manifest
import android.content.pm.PackageManager
import android.util.Size
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.google.mlkit.vision.barcode.BarcodeScannerOptions
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.common.InputImage
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean

@Composable
fun IsbnScannerScreen(
    onIsbnDetected: (String) -> Unit,
    onClose: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var cameraPermissionGranted by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.CAMERA
            ) == PackageManager.PERMISSION_GRANTED
        )
    }

    var scanMessage by remember {
        mutableStateOf("Arahkan kamera ke barcode ISBN buku")
    }

    val permissionLauncher =
        rememberLauncherForActivityResult(
            contract = ActivityResultContracts.RequestPermission()
        ) { granted ->
            cameraPermissionGranted = granted
            if (!granted) {
                scanMessage = "Izin kamera diperlukan untuk scan ISBN"
            }
        }

    val previewView = remember {
        PreviewView(context).apply {
            scaleType = PreviewView.ScaleType.FILL_CENTER
            implementationMode = PreviewView.ImplementationMode.COMPATIBLE
        }
    }

    val hasDetectedBarcode = remember {
        AtomicBoolean(false)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Scan ISBN",
                style = MaterialTheme.typography.titleLarge
            )

            TextButton(onClick = onClose) {
                Text("Tutup")
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        Text(
            text = scanMessage,
            style = MaterialTheme.typography.bodyMedium
        )

        Spacer(modifier = Modifier.height(16.dp))

        if (cameraPermissionGranted) {
            AndroidView(
                factory = { previewView },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(420.dp)
            )

            LaunchedEffect(previewView, cameraPermissionGranted) {
                val cameraProviderFuture =
                    ProcessCameraProvider.getInstance(context)

                cameraProviderFuture.addListener(
                    {
                        try {
                            val cameraProvider =
                                cameraProviderFuture.get()

                            val preview = Preview.Builder()
                                .build()
                                .also {
                                    it.surfaceProvider =
                                        previewView.surfaceProvider
                                }

                            val imageAnalysis =
                                ImageAnalysis.Builder()
                                    .setTargetResolution(
                                        Size(1280, 720)
                                    )
                                    .setBackpressureStrategy(
                                        ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST
                                    )
                                    .build()

                            val options =
                                BarcodeScannerOptions.Builder()
                                    .setBarcodeFormats(
                                        Barcode.FORMAT_EAN_13,
                                        Barcode.FORMAT_EAN_8,
                                        Barcode.FORMAT_UPC_A,
                                        Barcode.FORMAT_UPC_E
                                    )
                                    .build()

                            val barcodeScanner =
                                BarcodeScanning.getClient(options)

                            val cameraExecutor =
                                Executors.newSingleThreadExecutor()

                            imageAnalysis.setAnalyzer(
                                cameraExecutor
                            ) { imageProxy ->

                                val mediaImage =
                                    imageProxy.image

                                if (mediaImage == null) {
                                    imageProxy.close()
                                    return@setAnalyzer
                                }

                                val image =
                                    InputImage.fromMediaImage(
                                        mediaImage,
                                        imageProxy.imageInfo.rotationDegrees
                                    )

                                barcodeScanner.process(image)
                                    .addOnSuccessListener { barcodes ->

                                        if (hasDetectedBarcode.get()) {
                                            return@addOnSuccessListener
                                        }

                                        for (barcode in barcodes) {
                                            val rawValue =
                                                barcode.rawValue ?: continue

                                            val isbn =
                                                rawValue.filter {
                                                    it.isDigit() ||
                                                            it == 'X' ||
                                                            it == 'x'
                                                }.uppercase()

                                            val validIsbn =
                                                (isbn.length == 13 &&
                                                        (isbn.startsWith("978") ||
                                                                isbn.startsWith("979"))) ||
                                                        isbn.length == 10

                                            if (validIsbn &&
                                                hasDetectedBarcode.compareAndSet(
                                                    false,
                                                    true
                                                )
                                            ) {
                                                scanMessage =
                                                    "ISBN berhasil terbaca: $isbn"

                                                onIsbnDetected(isbn)
                                                break
                                            }
                                        }
                                    }
                                    .addOnFailureListener {
                                        scanMessage =
                                            "Barcode belum terbaca, coba lagi"
                                    }
                                    .addOnCompleteListener {
                                        imageProxy.close()
                                    }
                            }

                            cameraProvider.unbindAll()

                            cameraProvider.bindToLifecycle(
                                lifecycleOwner,
                                CameraSelector.DEFAULT_BACK_CAMERA,
                                preview,
                                imageAnalysis
                            )

                        } catch (e: Exception) {
                            scanMessage =
                                "Kamera gagal dibuka: ${e.localizedMessage}"
                        }
                    },
                    ContextCompat.getMainExecutor(context)
                )
            }

        } else {
            Spacer(modifier = Modifier.height(40.dp))

            Text("Aplikasi membutuhkan izin kamera")

            Spacer(modifier = Modifier.height(12.dp))

            Button(
                onClick = {
                    permissionLauncher.launch(
                        Manifest.permission.CAMERA
                    )
                }
            ) {
                Text("Izinkan Kamera")
            }
        }
    }
}
