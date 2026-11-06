package com.example.moneymanager

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * OKX Wallet Style Action Button.
 * Follows Rule 4 (Scale to 0.97 on press) & Rule 13 (No bounce on everyday UI).
 */
@Composable
fun OkxActionButton(
    icon: String,
    label: String,
    badgeColor: Color,
    onClick: () -> Unit,
    testTag: String = "",
    modifier: Modifier = Modifier
) {
    val isDark = LocalIsDark.current

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
        modifier = modifier
            .pressScale(targetScale = 0.97f) { onClick() }
            .testTag(testTag)
    ) {
        Box(
            modifier = Modifier
                .size(50.dp)
                .shadow(
                    elevation = 4.dp,
                    shape = CircleShape,
                    spotColor = badgeColor.copy(alpha = if (isDark) 0.35f else 0.20f)
                )
                .clip(CircleShape)
                .background(
                    if (isDark) {
                        Brush.radialGradient(
                            listOf(
                                badgeColor.copy(alpha = 0.22f),
                                Color(0xFF091C36)
                            )
                        )
                    } else {
                        Brush.radialGradient(
                            listOf(
                                Color.White,
                                Color(0xFFF1F5F9)
                            )
                        )
                    }
                )
                .border(
                    width = 1.2.dp,
                    color = if (isDark) badgeColor.copy(alpha = 0.5f) else Color(0xFFCBD5E1),
                    shape = CircleShape
                ),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = icon,
                fontSize = 20.sp,
                fontWeight = FontWeight.Black,
                color = if (isDark) badgeColor else (if (badgeColor == Coral) Color(0xFFDC2626) else if (badgeColor == Mint) Color(0xFF059669) else Color(0xFF0284C7))
            )
        }

        Text(
            text = label,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            color = appTextPrimary(),
            maxLines = 1
        )
    }
}

/**
 * OKX Wallet Segmented Asset Tabs.
 * Rule 9: Ease-in-out for moves.
 */
@Composable
fun OkxSegmentedTabs(
    selectedTab: Int,
    onTabSelected: (Int) -> Unit,
    tabs: List<String>,
    modifier: Modifier = Modifier
) {
    val isDark = LocalIsDark.current

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(if (isDark) Color(0xFF071930).copy(alpha = 0.8f) else Color(0xFFE2E8F0))
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        tabs.forEachIndexed { index, title ->
            val isSelected = selectedTab == index
            val bgColor by animateColorAsState(
                targetValue = if (isSelected) (if (isDark) BankSurface else Color.White) else Color.Transparent,
                animationSpec = tween(180, easing = EaseInOutMove),
                label = "tabBg"
            )
            val textColor by animateColorAsState(
                targetValue = if (isSelected) (if (isDark) Sky else Color(0xFF0284C7)) else (if (isDark) Dim else Color(0xFF64748B)),
                animationSpec = tween(180),
                label = "tabText"
            )

            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(12.dp))
                    .background(bgColor)
                    .border(
                        width = if (isSelected) 1.dp else 0.dp,
                        color = if (isSelected) (if (isDark) Sky.copy(alpha = 0.5f) else Color(0xFFCBD5E1)) else Color.Transparent,
                        shape = RoundedCornerShape(12.dp)
                    )
                    .clickable { onTabSelected(index) }
                    .padding(vertical = 8.dp)
                    .testTag("okx_tab_$index"),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = title,
                    color = textColor,
                    fontSize = 11.sp,
                    fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

/**
 * OKX Token Asset Row for Accounts.
 * Follows Rule 3 (Stagger list rows by 30ms), Rule 4 (Scale to 0.97 on press),
 * and Rule 13 (No bounce on everyday UI).
 */
@Composable
fun OkxTokenAssetRow(
    account: AccountEntity,
    balance: Long,
    totalWealth: Long,
    index: Int,
    h: (Long) -> String,
    onClick: () -> Unit
) {
    val accType = AccountType.from(account.type)
    val isDark = LocalIsDark.current
    val proportion = if (totalWealth > 0 && balance > 0) ((balance.toFloat() / totalWealth) * 100).toInt() else 0

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .entrance(index) // Rule 3: Stagger list rows by 30ms
            .pressScale(targetScale = 0.97f) { onClick() } // Rule 4: Scale to 0.97 on press
            .clip(RoundedCornerShape(18.dp))
            .background(if (isDark) BankSurface.copy(alpha = 0.70f) else Color.White)
            .border(
                1.dp,
                if (isDark) Color.White.copy(alpha = 0.12f) else Color(0xFFE2E8F0),
                RoundedCornerShape(18.dp)
            )
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        // Left: Token Avatar + Name/Type
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.weight(1f)
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .shadow(3.dp, CircleShape, spotColor = Sky)
                    .clip(CircleShape)
                    .background(
                        Brush.radialGradient(
                            listOf(
                                Sky.copy(alpha = if (isDark) 0.25f else 0.15f),
                                if (isDark) Color(0xFF091E38) else Color(0xFFF1F5F9)
                            )
                        )
                    )
                    .border(1.2.dp, Sky.copy(alpha = 0.6f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Text(accType.icon, fontSize = 20.sp)
            }

            Column {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = account.name,
                        color = appTextPrimary(),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    // Verified badge tick
                    Box(
                        modifier = Modifier
                            .size(14.dp)
                            .clip(CircleShape)
                            .background(Mint),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("✓", color = Color(0xFF041B36), fontSize = 9.sp, fontWeight = FontWeight.Bold)
                    }
                }
                Text(
                    text = "${accType.title} · Dompet Aktif",
                    color = appTextDim(),
                    fontSize = 11.sp
                )
            }
        }

        // Right: Balance & Share Percentage Pill
        Column(horizontalAlignment = Alignment.End) {
            Text(
                text = h(balance),
                color = if (balance >= 0) (if (isDark) Color.White else Color(0xFF0F172A)) else Coral,
                fontSize = 14.sp,
                fontWeight = FontWeight.ExtraBold
            )

            if (proportion > 0) {
                Spacer(Modifier.height(3.dp))
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(Mint.copy(alpha = if (isDark) 0.18f else 0.12f))
                        .padding(horizontal = 6.dp, vertical = 1.dp)
                ) {
                    Text(
                        text = "$proportion% porsi aset",
                        color = if (isDark) Mint else Color(0xFF059669),
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}
