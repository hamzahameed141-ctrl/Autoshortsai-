package com.autoshorts.ai

import android.net.Uri
import android.media.MediaMetadataRetriever
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.media3.common.MediaItem
import androidx.media3.transformer.EditedMediaItem
import androidx.media3.transformer.Transformer
import java.io.File
import java.util.Locale

private val Bg = Color(0xFF101018)
private val Panel = Color(0xFF1B1B28)
private val Accent = Color(0xFF9B7BFF)
private val Muted = Color(0xFFAAA8B8)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { AutoShortsScreen() }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AutoShortsScreen() {
    val context = LocalContext.current
    var videoUri by remember { mutableStateOf<Uri?>(null) }
    var youtubeUrl by remember { mutableStateOf("") }
    var clipLength by remember { mutableIntStateOf(30) }
    var clipCount by remember { mutableIntStateOf(5) }
    var status by remember { mutableStateOf("Choose a video to get started") }
    var busy by remember { mutableStateOf(false) }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) { videoUri = uri; status = "Video selected. Ready to create clips." }
    }

    MaterialTheme(colorScheme = darkColorScheme(primary = Accent, background = Bg, surface = Panel)) {
        Scaffold(containerColor = Bg) { padding ->
            Column(
                modifier = Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(color = Accent, shape = RoundedCornerShape(14.dp), modifier = Modifier.size(46.dp)) {
                        Box(contentAlignment = Alignment.Center) { Icon(Icons.Default.ContentCut, null, tint = Color.White) }
                    }
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text("AutoShorts AI", color = Color.White, fontSize = 23.sp, fontWeight = FontWeight.Bold)
                        Text("Turn long videos into short-form clips", color = Muted, fontSize = 12.sp)
                    }
                }

                Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(20.dp)) {
                    Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text("Start with a video", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
                        OutlinedTextField(
                            value = youtubeUrl,
                            onValueChange = { youtubeUrl = it },
                            modifier = Modifier.fillMaxWidth(),
                            label = { Text("Paste YouTube link (optional)") },
                            placeholder = { Text("https://youtube.com/watch?v=...") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
                            colors = OutlinedTextFieldDefaults.colors(focusedTextColor = Color.White, unfocusedTextColor = Color.White, focusedBorderColor = Accent, unfocusedBorderColor = Color(0xFF484858), focusedLabelColor = Accent, unfocusedLabelColor = Muted)
                        )
                        OutlinedButton(onClick = { picker.launch("video/*") }, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp)) {
                            Icon(Icons.Default.VideoLibrary, null); Spacer(Modifier.width(8.dp)); Text(if (videoUri == null) "Choose video from phone" else "Choose another video")
                        }
                        Text(videoUri?.lastPathSegment ?: "No local video selected", color = Muted, fontSize = 12.sp)
                        if (youtubeUrl.isNotBlank()) {
                            Text("YouTube links are accepted for reference. To edit, import a video file you own or have permission to use; this app does not download restricted YouTube streams.", color = Muted, fontSize = 11.sp)
                        }
                    }
                }

                Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(20.dp)) {
                    Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        Text("Clip settings", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
                        Text("Clip length", color = Muted, fontSize = 13.sp)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(30, 45, 60).forEach { n ->
                                FilterChip(selected = clipLength == n, onClick = { clipLength = n }, label = { Text("${n}s") })
                            }
                        }
                        Text("Number of clips", color = Muted, fontSize = 13.sp)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(5, 8, 10).forEach { n ->
                                FilterChip(selected = clipCount == n, onClick = { clipCount = n }, label = { Text("$n") })
                            }
                        }
                        Text("Output format: Vertical 9:16 • MP4", color = Muted, fontSize = 12.sp)
                    }
                }

                Button(
                    onClick = {
                        val uri = videoUri
                        if (uri == null) { status = "Please choose a video file from your phone first."; return@Button }
                        busy = true
                        status = "Preparing clips…"
                        try {
                            val retriever = MediaMetadataRetriever()
                            retriever.setDataSource(context, uri)
                            val durationMs = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L
                            retriever.release()
                            if (durationMs < clipLength * 1000L) {
                                status = "This video is shorter than ${clipLength} seconds. Choose a shorter clip length."
                                busy = false
                            } else {
                                val outDir = File(context.getExternalFilesDir(null), "AutoShortsAI").apply { mkdirs() }
                                val actualCount = minOf(clipCount, (durationMs / (clipLength * 1000L)).toInt())
                                val starts = (0 until actualCount).map { i -> (i.toLong() * durationMs / actualCount) }
                                exportNext(context, uri, starts, clipLength * 1000L, 0, outDir) { message -> status = message; busy = false }
                            }
                        } catch (e: Exception) {
                            status = "Could not read this video: ${e.localizedMessage ?: "unknown error"}"
                            busy = false
                        }
                    },
                    enabled = !busy,
                    modifier = Modifier.fillMaxWidth().height(54.dp),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Accent)
                ) {
                    if (busy) CircularProgressIndicator(modifier = Modifier.size(20.dp), color = Color.White, strokeWidth = 2.dp)
                    else { Icon(Icons.Default.AutoAwesome, null); Spacer(Modifier.width(8.dp)); Text("Create my clips", fontWeight = FontWeight.Bold) }
                }
                Text(status, color = Muted, fontSize = 13.sp)
                Text("Prototype note: this first build creates evenly spaced clips from your selected video. AI highlight detection, automatic captions, and smart 9:16 reframing are planned for the next development stage.", color = Muted, fontSize = 11.sp)
                Spacer(Modifier.height(12.dp))
            }
        }
    }
}

private fun exportNext(
    context: android.content.Context,
    uri: Uri,
    starts: List<Long>,
    clipMs: Int,
    index: Int,
    outDir: File,
    done: (String) -> Unit
) {
    if (index >= starts.size) { done("Finished! ${starts.size} clips saved in Android/data/com.autoshorts.ai/files/AutoShortsAI"); return }
    val start = starts[index]
    val output = File(outDir, String.format(Locale.US, "AutoShorts_%02d.mp4", index + 1))
    val mediaItem = MediaItem.Builder().setUri(uri).setClippingConfiguration(
        MediaItem.ClippingConfiguration.Builder().setStartPositionMs(start).setEndPositionMs(start + clipMs).build()
    ).build()
    val edited = EditedMediaItem.Builder(mediaItem).build()
    val transformer = Transformer.Builder(context).addListener(object : Transformer.Listener {
        override fun onCompleted(composition: androidx.media3.transformer.Composition, exportResult: androidx.media3.transformer.ExportResult) {
            exportNext(context, uri, starts, clipMs, index + 1, outDir, done)
        }
        override fun onError(composition: androidx.media3.transformer.Composition, exportResult: androidx.media3.transformer.ExportResult, exportException: androidx.media3.transformer.ExportException) {
            done("Export failed on clip ${index + 1}: ${exportException.localizedMessage ?: "unknown error"}")
        }
    }).build()
    transformer.start(edited, output.absolutePath)
}
