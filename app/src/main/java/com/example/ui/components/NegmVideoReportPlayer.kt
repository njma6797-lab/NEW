package com.example.ui.components

import android.media.MediaPlayer
import android.net.Uri
import android.widget.VideoView
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.FullscreenExit
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.VideoFile
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.ui.theme.NegmCrimson
import com.example.ui.theme.NegmNeonCyan
import com.example.ui.theme.NegmWhite
import kotlinx.coroutines.delay
import java.util.Locale

/**
 * Full custom MP4 Video Report Player featuring:
 * - Zero-permission real MP4 video picker (ActivityResultContracts.PickVisualMedia.VideoOnly)
 * - NEGM NEWS official watermark corner badge
 * - Animated breaking news ticker overlay across the video
 * - Custom Play/Pause, seek bar, volume slider, mute toggle, and fullscreen dialog toggle
 */
@Composable
fun NegmVideoReportPlayer(
    videoUri: Uri?,
    headline: String,
    breakingLabel: String = "عاجل • تقرير فيديو",
    allowFilePick: Boolean = false,
    onVideoPicked: ((Uri) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    var selectedUri by remember(videoUri) { mutableStateOf(videoUri) }
    var isPlaying by remember { mutableStateOf(false) }
    var isMuted by remember { mutableStateOf(false) }
    var volume by remember { mutableFloatStateOf(0.85f) }
    var durationMs by remember { mutableIntStateOf(0) }
    var positionMs by remember { mutableIntStateOf(0) }
    var isFullscreen by remember { mutableStateOf(false) }
    var activePlayer by remember { mutableStateOf<MediaPlayer?>(null) }
    var activeVideoView by remember { mutableStateOf<VideoView?>(null) }
    var pendingSeekMs by remember { mutableIntStateOf(0) }

    val videoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            selectedUri = uri
            positionMs = 0
            pendingSeekMs = 0
            isPlaying = true
            onVideoPicked?.invoke(uri)
        }
    }

    LaunchedEffect(isPlaying, activeVideoView) {
        while (true) {
            val vv = activeVideoView
            if (vv != null && vv.isPlaying) {
                positionMs = runCatching { vv.currentPosition }.getOrDefault(positionMs)
                val d = runCatching { vv.duration }.getOrDefault(0)
                if (d > 0) durationMs = d
            }
            delay(250L)
        }
    }

    LaunchedEffect(volume, isMuted, activePlayer) {
        val applied = if (isMuted) 0f else volume.coerceIn(0f, 1f)
        runCatching { activePlayer?.setVolume(applied, applied) }
    }

    DisposableEffect(Unit) {
        onDispose {
            runCatching { activeVideoView?.stopPlayback() }
            activePlayer = null
            activeVideoView = null
        }
    }

    @Composable
    fun PlayerSurface(fullscreen: Boolean) {
        val tickerTransition = rememberInfiniteTransition(label = "video_ticker")
        val tickerOffset by tickerTransition.animateFloat(
            initialValue = 1.0f,
            targetValue = -1.0f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 12000, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "ticker_shift"
        )

        Column(
            modifier = if (fullscreen) {
                Modifier
                    .fillMaxSize()
                    .background(Color.Black)
            } else {
                modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color(0xFF070B14))
            }
        ) {
            Box(
                modifier = if (fullscreen) {
                    Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .background(Color.Black)
                } else {
                    Modifier
                        .fillMaxWidth()
                        .aspectRatio(16f / 9f)
                        .background(Color.Black)
                }
            ) {
                val uri = selectedUri
                if (uri != null) {
                    AndroidView(
                        factory = { ctx ->
                            VideoView(ctx).apply {
                                setVideoURI(uri)
                                setOnPreparedListener { mp ->
                                    activePlayer = mp
                                    val applied = if (isMuted) 0f else volume.coerceIn(0f, 1f)
                                    runCatching { mp.setVolume(applied, applied) }
                                    mp.isLooping = true
                                    durationMs = mp.duration.coerceAtLeast(0)
                                    if (pendingSeekMs > 0) {
                                        seekTo(pendingSeekMs)
                                        pendingSeekMs = 0
                                    }
                                    if (isPlaying) start()
                                }
                                setOnCompletionListener {
                                    isPlaying = false
                                }
                                activeVideoView = this
                            }
                        },
                        update = { vv ->
                            activeVideoView = vv
                            if (vv.tag != uri.toString()) {
                                vv.tag = uri.toString()
                                vv.setVideoURI(uri)
                                if (isPlaying) vv.start()
                            }
                        },
                        modifier = Modifier
                            .fillMaxSize()
                            .clickable {
                                val vv = activeVideoView ?: return@clickable
                                if (vv.isPlaying) {
                                    vv.pause()
                                    isPlaying = false
                                } else {
                                    vv.start()
                                    isPlaying = true
                                }
                            }
                    )
                } else {
                    // Prompt to pick a real MP4 report clip
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.VideoFile,
                            contentDescription = null,
                            tint = NegmNeonCyan,
                            modifier = Modifier.size(40.dp)
                        )
                        Text(
                            text = "اختر ملف فيديو MP4 حقيقي لتشغيله مع العلامة المائية والشريط العاجل",
                            style = MaterialTheme.typography.labelMedium,
                            color = NegmWhite
                        )
                        if (allowFilePick) {
                            Spacer(Modifier.size(8.dp))
                            Button(
                                onClick = {
                                    videoPicker.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)
                                    )
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = NegmCrimson),
                                modifier = Modifier.testTag("video_report_pick_btn")
                            ) {
                                Text("اختيار فيديو MP4", color = NegmWhite, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }

                // Top-left LIVE / Breaking badge
                Surface(
                    color = NegmCrimson.copy(alpha = 0.92f),
                    shape = RoundedCornerShape(999.dp),
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(10.dp)
                ) {
                    Text(
                        text = "● $breakingLabel",
                        color = NegmWhite,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.ExtraBold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }

                // Top-right official NEGM NEWS Watermark badge
                Surface(
                    color = Color(0xCC060A14),
                    border = BorderStroke(1.dp, NegmNeonCyan.copy(alpha = 0.7f)),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(10.dp)
                        .testTag("video_watermark_badge")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Image(
                            painter = painterResource(R.drawable.img_negm_official_logo),
                            contentDescription = "NEGM NEWS watermark",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(22.dp)
                                .clip(RoundedCornerShape(5.dp))
                        )
                        Text(
                            text = "NEGM NEWS",
                            color = NegmWhite,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }

                // Center Play overlay when paused
                if (uri != null && !isPlaying) {
                    Surface(
                        color = NegmCrimson.copy(alpha = 0.9f),
                        shape = CircleShape,
                        modifier = Modifier
                            .align(Alignment.Center)
                            .size(56.dp)
                            .clickable {
                                activeVideoView?.start()
                                isPlaying = true
                            }
                    ) {
                        Icon(
                            imageVector = Icons.Default.PlayArrow,
                            contentDescription = "تشغيل الفيديو",
                            tint = NegmWhite,
                            modifier = Modifier.padding(10.dp).fillMaxSize()
                        )
                    }
                }

                // Breaking News Ticker overlay pinned at bottom of video frame
                if (headline.isNotBlank()) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .background(
                                Brush.verticalGradient(
                                    listOf(Color.Transparent, Color(0xEE080D18))
                                )
                            )
                            .padding(horizontal = 8.dp, vertical = 6.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Surface(color = NegmCrimson, shape = RoundedCornerShape(4.dp)) {
                                Text(
                                    text = "عاجل",
                                    color = NegmWhite,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.ExtraBold,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                            Text(
                                text = headline,
                                color = NegmWhite,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier
                                    .weight(1f)
                                    .graphicsLayer {
                                        translationX = tickerOffset * 60f
                                    }
                            )
                        }
                    }
                }
            }

            // Custom playback controls bar: Play/Pause, Seek bar, Volume slider, Mute, Fullscreen
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFF0A1020))
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = formatVideoTime(positionMs),
                        color = NegmNeonCyan,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Slider(
                        value = if (durationMs > 0) (positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f) else 0f,
                        onValueChange = { frac ->
                            if (durationMs > 0) {
                                val target = (frac * durationMs).toInt()
                                positionMs = target
                                activeVideoView?.seekTo(target)
                            }
                        },
                        colors = SliderDefaults.colors(
                            thumbColor = NegmCrimson,
                            activeTrackColor = NegmCrimson,
                            inactiveTrackColor = Color(0xFF28344B)
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("video_report_seek_slider")
                    )
                    Text(
                        text = formatVideoTime(durationMs),
                        color = NegmWhite.copy(alpha = 0.78f),
                        style = MaterialTheme.typography.labelSmall
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = {
                            val vv = activeVideoView ?: return@IconButton
                            if (vv.isPlaying) {
                                vv.pause()
                                isPlaying = false
                            } else {
                                vv.start()
                                isPlaying = true
                            }
                        },
                        modifier = Modifier.testTag("video_report_play_pause_btn")
                    ) {
                        Icon(
                            imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                            contentDescription = if (isPlaying) "إيقاف مؤقت" else "تشغيل",
                            tint = NegmWhite
                        )
                    }

                    IconButton(
                        onClick = { isMuted = !isMuted },
                        modifier = Modifier.testTag("video_report_mute_btn")
                    ) {
                        Icon(
                            imageVector = if (isMuted || volume <= 0.01f) Icons.AutoMirrored.Filled.VolumeOff else Icons.AutoMirrored.Filled.VolumeUp,
                            contentDescription = if (isMuted) "إلغاء كتم الصوت" else "كتم الصوت",
                            tint = if (isMuted) NegmCrimson else NegmNeonCyan
                        )
                    }

                    Slider(
                        value = if (isMuted) 0f else volume,
                        onValueChange = { v ->
                            volume = v
                            if (v > 0.02f) isMuted = false
                        },
                        colors = SliderDefaults.colors(
                            thumbColor = NegmNeonCyan,
                            activeTrackColor = NegmNeonCyan,
                            inactiveTrackColor = Color(0xFF28344B)
                        ),
                        modifier = Modifier
                            .width(96.dp)
                            .testTag("video_report_volume_slider")
                    )

                    Spacer(Modifier.weight(1f))

                    if (allowFilePick && selectedUri != null) {
                        IconButton(
                            onClick = {
                                videoPicker.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)
                                )
                            },
                            modifier = Modifier.testTag("video_report_replace_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Default.VideoFile,
                                contentDescription = "تغيير ملف الفيديو",
                                tint = NegmNeonCyan
                            )
                        }
                    }

                    IconButton(
                        onClick = {
                            pendingSeekMs = runCatching { activeVideoView?.currentPosition ?: positionMs }.getOrDefault(positionMs)
                            isFullscreen = !isFullscreen
                        },
                        modifier = Modifier.testTag("video_report_fullscreen_btn")
                    ) {
                        Icon(
                            imageVector = if (isFullscreen) Icons.Default.FullscreenExit else Icons.Default.Fullscreen,
                            contentDescription = if (isFullscreen) "إنهاء ملء الشاشة" else "ملء الشاشة",
                            tint = NegmWhite
                        )
                    }
                }
            }
        }
    }

    if (isFullscreen) {
        Dialog(
            onDismissRequest = {
                pendingSeekMs = runCatching { activeVideoView?.currentPosition ?: positionMs }.getOrDefault(positionMs)
                isFullscreen = false
            },
            properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
        ) {
            PlayerSurface(fullscreen = true)
        }
    } else {
        PlayerSurface(fullscreen = false)
    }
}

private fun formatVideoTime(ms: Int): String {
    val totalSec = (ms / 1000).coerceAtLeast(0)
    val min = totalSec / 60
    val sec = totalSec % 60
    return String.format(Locale.US, "%02d:%02d", min, sec)
}
