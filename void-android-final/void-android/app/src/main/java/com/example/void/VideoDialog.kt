package com.example.voidapp

import android.Manifest
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.video.*
import androidx.camera.view.PreviewView
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.core.content.ContextCompat
import java.io.File
import java.util.UUID

@Composable
fun VideoCircleRecorderDialog(onVideoRecorded: (Uri) -> Unit, onDismiss: () -> Unit) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var recording by remember { mutableStateOf<Recording?>(null) }
    var videoCapture by remember { mutableStateOf<VideoCapture<Recorder>?>(null) }
    var hasPermission by remember { mutableStateOf(false) }

    val permLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
        hasPermission = it[Manifest.permission.CAMERA] == true
    }
    LaunchedEffect(Unit) {
        permLauncher.launch(arrayOf(Manifest.permission.CAMERA, Manifest.permission.RECORD_AUDIO))
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(shape = RoundedCornerShape(20.dp), color = VoidTheme.Card) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(16.dp)) {
                Text("Видеосообщение", color = Color.White, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(12.dp))
                if (hasPermission) {
                    AndroidView(
                        factory = { ctx ->
                            PreviewView(ctx).also { pv ->
                                ProcessCameraProvider.getInstance(ctx).addListener({
                                    val provider = ProcessCameraProvider.getInstance(ctx).get()
                                    val preview = Preview.Builder().build().also { it.setSurfaceProvider(pv.surfaceProvider) }
                                    val vc = VideoCapture.withOutput(Recorder.Builder().setQualitySelector(QualitySelector.from(Quality.SD)).build())
                                    videoCapture = vc
                                    provider.unbindAll()
                                    provider.bindToLifecycle(lifecycleOwner, CameraSelector.DEFAULT_FRONT_CAMERA, preview, vc)
                                }, ContextCompat.getMainExecutor(ctx))
                            }
                        },
                        modifier = Modifier.size(220.dp).clip(CircleShape)
                    )
                    Spacer(Modifier.height(14.dp))
                    Button(
                        colors = ButtonDefaults.buttonColors(containerColor = if (recording == null) VoidTheme.Accent else Color.Red),
                        onClick = {
                            val vc = videoCapture ?: return@Button
                            if (recording != null) { recording?.stop(); recording = null } else {
                                val file = File(context.cacheDir, "${UUID.randomUUID()}.mp4")
                                recording = vc.output.prepareRecording(context, FileOutputOptions.Builder(file).build())
                                    .start(ContextCompat.getMainExecutor(context)) {
                                        if (it is VideoRecordEvent.Finalize && !it.hasError()) onVideoRecorded(Uri.fromFile(file))
                                    }
                            }
                        }
                    ) { Text(if (recording == null) "Начать запись" else "Отправить", color = Color.Black) }
                } else {
                    Text("Нужен доступ к камере", color = VoidTheme.SecondaryText)
                }
            }
        }
    }
}
