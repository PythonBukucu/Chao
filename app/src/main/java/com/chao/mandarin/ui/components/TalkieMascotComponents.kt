package com.chao.mandarin.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.chao.mandarin.R
import com.chao.mandarin.ui.theme.TalkieJade
import com.chao.mandarin.ui.theme.isTalkieDarkTheme

enum class TalkiePose(@param:DrawableRes val drawableRes: Int) {
    HERO(R.drawable.mascot_fox_hero),
    LISTENING(R.drawable.mascot_fox_listening),
    CELEBRATE(R.drawable.mascot_fox_celebrate),
    AVATAR(R.drawable.mascot_fox_avatar)
}

@Composable
fun TalkieMascotImage(
    pose: TalkiePose,
    modifier: Modifier = Modifier,
    contentDescription: String? = null
) {
    Image(
        painter = painterResource(pose.drawableRes),
        contentDescription = contentDescription,
        contentScale = ContentScale.Fit,
        modifier = modifier
    )
}

@Composable
fun TalkieAvatarBadge(
    modifier: Modifier = Modifier,
    size: Dp = 36.dp,
    pose: TalkiePose = TalkiePose.AVATAR,
    accentColor: Color = TalkieJade
) {
    val isDark = isTalkieDarkTheme()
    val bgColor = if (isDark) Color(0xFF1E293B) else Color(0xFFFFF3E6)

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(bgColor)
            .border(width = 1.2.dp, color = accentColor.copy(alpha = 0.42f), shape = CircleShape)
            .padding(3.dp)
    ) {
        TalkieMascotImage(
            pose = pose,
            modifier = Modifier.fillMaxSize()
        )
    }
}

@Composable
fun TalkieEmptyStateCard(
    pose: TalkiePose,
    title: String,
    body: String,
    modifier: Modifier = Modifier,
    badgeText: String? = null,
    badgeColor: Color = TalkieJade,
    action: (@Composable () -> Unit)? = null
) {
    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 22.dp, vertical = 24.dp)
        ) {
            TalkieMascotImage(
                pose = pose,
                modifier = Modifier.size(96.dp)
            )
            if (!badgeText.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = badgeColor.copy(alpha = 0.14f)
                ) {
                    Text(
                        text = badgeText,
                        style = MaterialTheme.typography.labelSmall,
                        color = badgeColor,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                    )
                }
            }
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center
            )
            Text(
                text = body,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            if (action != null) {
                action()
            }
        }
    }
}
