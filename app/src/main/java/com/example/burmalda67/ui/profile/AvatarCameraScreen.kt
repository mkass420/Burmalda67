package com.example.burmalda67.ui.profile

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.compose.CameraXViewfinder
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.Preview
import androidx.camera.core.SurfaceRequest
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.lifecycle.awaitInstance
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.burmalda67.R
import java.io.File
import java.io.IOException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.awaitCancellation

@Composable
fun AvatarCameraScreen(saving: Boolean, saveFailed: Boolean, onPhoto: (File) -> Unit, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val owner = LocalLifecycleOwner.current
    val view = LocalView.current
    val deliverPhoto by rememberUpdatedState(onPhoto)
    var granted by remember {
        mutableStateOf(ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED)
    }
    var requested by rememberSaveable { mutableStateOf(false) }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted = it }
    LaunchedEffect(Unit) {
        if (!granted && !requested) {
            requested = true
            permission.launch(Manifest.permission.CAMERA)
        }
    }
    var surface by remember { mutableStateOf<SurfaceRequest?>(null) }
    var unavailable by remember { mutableStateOf(false) }
    var taking by remember { mutableStateOf(false) }
    var captureFailed by remember { mutableStateOf(false) }
    var active by remember { mutableStateOf(false) }
    val capture = remember { ImageCapture.Builder().build() }
    LaunchedEffect(granted, owner) {
        if (!granted) return@LaunchedEffect
        val preview = Preview.Builder().build()
        try {
            val provider = ProcessCameraProvider.awaitInstance(context)
            val selector = if (provider.hasCamera(CameraSelector.DEFAULT_FRONT_CAMERA)) {
                CameraSelector.DEFAULT_FRONT_CAMERA
            } else {
                CameraSelector.DEFAULT_BACK_CAMERA
            }
            preview.setSurfaceProvider { surface = it }
            provider.bindToLifecycle(owner, selector, preview, capture)
            active = true
            try {
                awaitCancellation()
            } finally {
                active = false
                provider.unbind(preview, capture)
            }
        } catch (failure: CancellationException) {
            throw failure
        } catch (_: Exception) {
            unavailable = true
        }
    }

    Column(modifier.fillMaxSize().padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
            val request = surface
            when {
                !granted -> Text(stringResource(R.string.camera_permission))
                unavailable -> Text(stringResource(R.string.camera_unavailable))
                request != null -> CameraXViewfinder(surfaceRequest = request, modifier = Modifier.fillMaxSize())
                else -> Text(stringResource(R.string.loading))
            }
        }
        if (captureFailed || saveFailed) Text(stringResource(R.string.avatar_error))
        if (saving) Text(stringResource(R.string.saving_avatar))
        if (granted && !unavailable) {
            Button(enabled = surface != null && !taking && !saving, onClick = {
                captureFailed = false
                val file = try {
                    File.createTempFile("capture-", ".jpg", context.cacheDir)
                } catch (_: IOException) {
                    captureFailed = true
                    return@Button
                }
                taking = true
                view.display?.let { capture.targetRotation = it.rotation }
                capture.takePicture(
                    ImageCapture.OutputFileOptions.Builder(file).build(),
                    ContextCompat.getMainExecutor(context),
                    object : ImageCapture.OnImageSavedCallback {
                        override fun onImageSaved(output: ImageCapture.OutputFileResults) {
                            taking = false
                            if (active) deliverPhoto(file) else file.delete()
                        }
                        override fun onError(exception: ImageCaptureException) {
                            file.delete()
                            taking = false
                            captureFailed = true
                        }
                    },
                )
            }) { Text(stringResource(R.string.take_photo)) }
        }
    }
}
