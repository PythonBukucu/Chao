package com.chao.mandarin.ui.components

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.FastForward
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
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
import com.chao.mandarin.ui.theme.ChaoBlue
import com.chao.mandarin.ui.theme.ChaoRed

/**
 * CHAO-style bottom microphone action bar (screenshots #1 & #2) with live amplitude ring
 * and RECORD_AUDIO runtime permission handling.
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

    val ringScale by animateFloatAsState(
        targetValue = if (isRecording) 1.0f + (amplitude * 0.42f) else 1.0f,
        animationSpec = tween(durationMillis = 90),
        label = "micAmplitudeRing"
    )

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
                        modifier = Modifier.size(86.dp)
                    ) {
                        if (isRecording) {
                            Box(
                                modifier = Modifier
                                    .size(72.dp)
                                    .scale(ringScale)
                                    .clip(CircleShape)
                                    .background(ChaoRed.copy(alpha = 0.22f))
                            )
                        }

                        val buttonColor = when {
                            isRecording -> ChaoRed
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
                            isRecording -> stringResource(R.string.mic_listening)
                            else -> stringResource(R.string.mic_speak_chinese)
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (isRecording) ChaoRed else MaterialTheme.colorScheme.onSurfaceVariant,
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
