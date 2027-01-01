package com.chao.mandarin.ui.components

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.FastForward
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.chao.mandarin.R
import com.chao.mandarin.core.audio.MicLiveState
import com.chao.mandarin.core.audio.MicVadPhase
import com.chao.mandarin.ui.theme.ChaoAmber
import com.chao.mandarin.ui.theme.ChaoBlue
import com.chao.mandarin.ui.theme.ChaoGreen
import com.chao.mandarin.ui.theme.ChaoRed

/**
 * Shared live voice activity banner showing 7-bar reactive waveform, speech detection status,
 * and trailing-silence countdown bar while recording.
 */
@Composable
fun VoiceActivityStatusBanner(
    micLiveState: MicLiveState,
    modifier: Modifier = Modifier
) {
    val accentColor by animateColorAsState(
        targetValue = when (micLiveState.phase) {
            MicVadPhase.SPEAKING -> ChaoGreen
            MicVadPhase.TRAILING_SILENCE -> ChaoAmber
            MicVadPhase.WAITING_FOR_VOICE, MicVadPhase.IDLE -> ChaoBlue
        },
        animationSpec = tween(durationMillis = 140),
        label = "vadAccent"
    )
    val labelRes = when (micLiveState.phase) {
        MicVadPhase.SPEAKING -> R.string.mic_voice_detected
        MicVadPhase.TRAILING_SILENCE -> R.string.mic_auto_sending
        MicVadPhase.WAITING_FOR_VOICE, MicVadPhase.IDLE -> R.string.mic_waiting_for_voice
    }
    val bars = if (micLiveState.waveformBars.size == MicLiveState.BAR_COUNT) {
        micLiveState.waveformBars
    } else {
        MicLiveState.DEFAULT_IDLE_BARS
    }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = accentColor.copy(alpha = 0.12f),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                TalkieMascotImage(
                    pose = TalkiePose.LISTENING,
                    modifier = Modifier.size(38.dp)
                )

                // Status dot
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .clip(CircleShape)
                        .background(accentColor)
                )

                // 7 animated waveform bars
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                    modifier = Modifier.height(24.dp)
                ) {
                    bars.forEachIndexed { idx, level ->
                        val targetDp = (6f + level.coerceIn(0f, 1f) * 18f).dp
                        val barHeight by animateDpAsState(
                            targetValue = targetDp,
                            animationSpec = tween(durationMillis = 65),
                            label = "vadBar$idx"
                        )
                        Box(
                            modifier = Modifier
                                .width(4.dp)
                                .height(barHeight)
                                .clip(RoundedCornerShape(3.dp))
                                .background(accentColor)
                        )
                    }
                }

                Text(
                    text = stringResource(labelRes),
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    modifier = Modifier.weight(1f)
                )
            }

            if (micLiveState.phase == MicVadPhase.TRAILING_SILENCE && micLiveState.silenceProgress > 0f) {
                LinearProgressIndicator(
                    progress = { micLiveState.silenceProgress.coerceIn(0f, 1f) },
                    color = ChaoAmber,
                    trackColor = ChaoAmber.copy(alpha = 0.22f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(3.dp)
                        .clip(RoundedCornerShape(2.dp))
                )
            }
        }
    }
}

/**
 * CHAO-style bottom microphone action bar (screenshots #1 & #2) with live VAD waveform banner,
 * dual pulsing amplitude rings, and RECORD_AUDIO runtime permission handling.
 */
@Composable
fun MicActionBar(
    isRecording: Boolean,
    isProcessing: Boolean,
    amplitude: Float,
    onStartRecording: () -> Unit,
    onStopRecording: () -> Unit,
    onPermissionDenied: () -> Unit = {},
    modifier: Modifier = Modifier,
    micLiveState: MicLiveState = MicLiveState(),
    onSkipOrNext: (() -> Unit)? = null,
    skipLabelRes: Int = R.string.action_skip,
    micEnabled: Boolean = true
) {
    val context = LocalContext.current
    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) onStartRecording() else onPermissionDenied()
    }

    val effectiveLevel = if (micLiveState.isRecording) micLiveState.visualLevel else amplitude
    val isSpeaking = isRecording && micLiveState.phase == MicVadPhase.SPEAKING
    val ringColor by animateColorAsState(
        targetValue = if (isSpeaking) ChaoGreen else ChaoRed,
        animationSpec = tween(durationMillis = 120),
        label = "micRingColor"
    )
    val outerRingScale by animateFloatAsState(
        targetValue = if (isRecording) 1.0f + (effectiveLevel * 0.48f) else 1.0f,
        animationSpec = tween(durationMillis = 80),
        label = "micOuterRing"
    )
    val innerRingScale by animateFloatAsState(
        targetValue = if (isRecording) 1.0f + (effectiveLevel * 0.28f) else 1.0f,
        animationSpec = tween(durationMillis = 80),
        label = "micInnerRing"
    )

    val effectiveLiveState = if (isRecording && !micLiveState.isRecording) {
        MicLiveState(isRecording = true, phase = MicVadPhase.WAITING_FOR_VOICE, visualLevel = amplitude)
    } else {
        micLiveState
    }

    Surface(
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 2.dp,
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 10.dp, bottom = 14.dp, start = 20.dp, end = 20.dp)
        ) {
            AnimatedVisibility(
                visible = isRecording,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically()
            ) {
                VoiceActivityStatusBanner(
                    micLiveState = effectiveLiveState,
                    modifier = Modifier.padding(bottom = 8.dp)
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                // Left spacer for balanced centered mic button
                Box(modifier = Modifier.size(64.dp))

                // Centered big blue CHAO mic button
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.size(92.dp)
                    ) {
                        if (isRecording) {
                            Box(
                                modifier = Modifier
                                    .size(72.dp)
                                    .scale(outerRingScale)
                                    .clip(CircleShape)
                                    .background(ringColor.copy(alpha = 0.16f))
                            )
                            Box(
                                modifier = Modifier
                                    .size(70.dp)
                                    .scale(innerRingScale)
                                    .clip(CircleShape)
                                    .background(ringColor.copy(alpha = 0.28f))
                            )
                        } else if (micEnabled && !isProcessing) {
                            Box(
                                modifier = Modifier
                                    .size(80.dp)
                                    .clip(CircleShape)
                                    .background(ChaoBlue.copy(alpha = 0.15f))
                            )
                        }

                        val buttonColor = when {
                            isRecording -> ringColor
                            !micEnabled || isProcessing -> ChaoBlue.copy(alpha = 0.45f)
                            else -> ChaoBlue
                        }

                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(68.dp)
                                .clip(CircleShape)
                                .background(buttonColor)
                                .clickable(enabled = micEnabled && !isProcessing) {
                                    if (isRecording) {
                                        onStopRecording()
                                    } else {
                                        val granted = ContextCompat.checkSelfPermission(
                                            context,
                                            Manifest.permission.RECORD_AUDIO
                                        ) == PackageManager.PERMISSION_GRANTED
                                        if (granted) onStartRecording()
                                        else permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                    }
                                }
                        ) {
                            when {
                                isProcessing -> CircularProgressIndicator(
                                    color = Color.White,
                                    strokeWidth = 3.dp,
                                    modifier = Modifier.size(28.dp)
                                )
                                isRecording && effectiveLiveState.hasDetectedSpeech -> Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.Send,
                                    contentDescription = stringResource(R.string.mic_stop),
                                    tint = Color.White,
                                    modifier = Modifier.size(30.dp)
                                )
                                isRecording -> Icon(
                                    imageVector = Icons.Rounded.Stop,
                                    contentDescription = stringResource(R.string.mic_stop),
                                    tint = Color.White,
                                    modifier = Modifier.size(34.dp)
                                )
                                else -> Icon(
                                    imageVector = Icons.Rounded.Mic,
                                    contentDescription = stringResource(R.string.mic_speak_chinese),
                                    tint = Color.White,
                                    modifier = Modifier.size(34.dp)
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = when {
                            isProcessing -> stringResource(R.string.mic_evaluating)
                            isRecording && effectiveLiveState.hasDetectedSpeech -> stringResource(R.string.mic_listening)
                            isRecording -> stringResource(R.string.mic_waiting_for_voice)
                            else -> stringResource(R.string.mic_speak_chinese)
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (isRecording) ringColor else MaterialTheme.colorScheme.onSurfaceVariant,
                        fontWeight = if (isRecording) FontWeight.SemiBold else FontWeight.Normal
                    )
                }

                // Right circular Skip / Next button
                if (onSkipOrNext != null) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.size(64.dp)
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.surfaceVariant)
                                .clickable(enabled = !isRecording && !isProcessing, onClick = onSkipOrNext)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.FastForward,
                                contentDescription = stringResource(skipLabelRes),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = stringResource(skipLabelRes),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1
                        )
                    }
                } else {
                    Box(modifier = Modifier.size(64.dp))
                }
            }
        }
    }
}
