package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.LenoOfficialGoldBadge
import com.example.ui.theme.LenoTeacherGreenBadge
import com.example.ui.theme.LocalLenoDarkTheme

@Composable
fun OfficialVerifiedBadge(
    modifier: Modifier = Modifier,
    size: Dp = 16.dp,
    isGold: Boolean = false,
    tint: Color = if (isGold) LenoOfficialGoldBadge else LenoTeacherGreenBadge
) {
    Icon(
        imageVector = Icons.Default.Verified,
        contentDescription = if (isGold) "Official Verified Account" else "Verified Teacher",
        tint = tint,
        modifier = modifier
            .size(size)
            .testTag(if (isGold) "official_gold_verified_badge" else "official_verified_badge")
    )
}

@Composable
fun OfficialUserNameRow(
    name: String,
    isOfficial: Boolean,
    modifier: Modifier = Modifier,
    isGold: Boolean = isOfficial,
    fontSize: TextUnit = 16.sp,
    fontWeight: FontWeight = FontWeight.Bold,
    textColor: Color = MaterialTheme.colorScheme.onSurface,
    badgeSize: Dp = 18.dp
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = name,
            fontSize = fontSize,
            fontWeight = fontWeight,
            color = textColor
        )
        if (isOfficial) {
            Spacer(modifier = Modifier.width(4.dp))
            OfficialVerifiedBadge(size = badgeSize, isGold = isGold)
        }
    }
}

@Composable
fun OfficialTagChip(
    modifier: Modifier = Modifier
) {
    val isDark = LocalLenoDarkTheme.current
    Surface(
        color = if (isDark) LenoOfficialGoldBadge.copy(alpha = 0.2f) else Color(0xFFFFF8E1),
        shape = RoundedCornerShape(8.dp),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OfficialVerifiedBadge(size = 12.dp, isGold = true)
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = "Official System Account",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.Bold
            )
        }
    }
}
