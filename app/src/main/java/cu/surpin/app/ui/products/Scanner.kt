package cu.surpin.app.ui.products

import android.Manifest
import android.content.pm.PackageManager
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.common.InputImage
import cu.surpin.app.R
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean

@androidx.camera.core.ExperimentalGetImage
@Composable fun BarcodeScanner(onResult: (String) -> Unit, onBack: () -> Unit) {
    val context = LocalContext.current
    val owner = LocalLifecycleOwner.current
    var permission by remember { mutableStateOf(ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) }
    var error by remember { mutableStateOf(false) }
    var torch by remember { mutableStateOf(false) }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { permission = it }
    val executor = remember { Executors.newSingleThreadExecutor() }
    val scanner = remember { BarcodeScanning.getClient() }
    val delivered = remember { AtomicBoolean(false) }
    val active = remember { AtomicBoolean(true) }
    val providerFuture = remember { ProcessCameraProvider.getInstance(context) }
    var camera by remember { mutableStateOf<androidx.camera.core.Camera?>(null) }
    val currentOnResult by rememberUpdatedState(onResult)
    DisposableEffect(Unit) { onDispose { active.set(false); if (providerFuture.isDone) runCatching { providerFuture.get().unbindAll() }; scanner.close(); executor.shutdown() } }
    Column(Modifier.fillMaxSize().padding(16.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TextButton(onClick = onBack) { Text(stringResource(R.string.return_to_form)) }
            if (permission) TextButton(onClick = { torch = !torch; camera?.cameraControl?.enableTorch(torch) }) { Text(stringResource(R.string.flashlight)) }
        }
        if (!permission) {
            Text(stringResource(R.string.camera_permission)); Button(onClick = { launcher.launch(Manifest.permission.CAMERA) }) { Text(stringResource(R.string.request_permission)) }
        } else if (error) Text(stringResource(R.string.camera_unavailable)) else {
            AndroidView(modifier = Modifier.fillMaxSize(), factory = { ctx ->
                val view = PreviewView(ctx)
                providerFuture.addListener({
                    if (!active.get()) return@addListener
                    try {
                        val provider = providerFuture.get()
                        val preview = Preview.Builder().build().also { it.setSurfaceProvider(view.surfaceProvider) }
                        val analysis = ImageAnalysis.Builder().setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST).build()
                        analysis.setAnalyzer(executor) { frame ->
                            val media = frame.image
                            if (media == null || delivered.get()) frame.close() else {
                                val image = InputImage.fromMediaImage(media, frame.imageInfo.rotationDegrees)
                                scanner.process(image).addOnSuccessListener { codes -> codes.firstOrNull { !it.rawValue.isNullOrBlank() }?.rawValue?.let { value -> if (delivered.compareAndSet(false, true)) currentOnResult(value) } }.addOnCompleteListener { frame.close() }
                            }
                        }
                        provider.unbindAll(); camera = provider.bindToLifecycle(owner, CameraSelector.DEFAULT_BACK_CAMERA, preview, analysis)
                    } catch (_: Exception) { error = true }
                }, ContextCompat.getMainExecutor(ctx))
                view
            })
        }
    }
}
