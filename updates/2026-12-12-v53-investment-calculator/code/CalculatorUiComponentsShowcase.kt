/**
 * 주식매매노트 v53.0 공개용 UI 코드 발췌 — 4-in-1 투자 계산기 공통 컴포넌트 (버전 1: 딥 네이비 프로)
 *
 * 핵심 패턴:
 * 1. GuideHeaderBrush(#182D48 -> #284E70) + 글래스 4분할 탭바(선택 탭 #DCEBFA)로 투자 가이드와 브랜드 통일
 * 2. CalcCard(top accentBar + 1.4~1.8dp 컬러 보더) & CalcActionChip(1.5dp 컬러 보더 + 활성 시 반전 채움)으로
 *    "연약하고 흐린 버튼" 문제를 전면 해소하고 다크/라이트 모드 모두 높은 시인성 확보
 * 3. Compose Canvas 기반 20년 복리·배당 스노우볼 누적 막대 차트(5·10·20년 에메랄드 강조)
 */
package com.thirteenthapp_stockmemo.showcase

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

val CalcGuideNavy = Color(0xFF182D48)
val CalcGuideHeaderBrush = Brush.linearGradient(listOf(CalcGuideNavy, Color(0xFF284E70)))

@Composable
fun CalcCardShowcase(
    borderColor: Color,
    borderWidth: Dp = 1.4.dp,
    accentBarColor: Color? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(borderWidth, borderColor),
        shadowElevation = if (accentBarColor != null) 2.5.dp else 1.5.dp
    ) {
        Column {
            if (accentBarColor != null) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(4.5.dp)
                        .background(accentBarColor)
                )
            }
            Column(modifier = Modifier.padding(16.dp), content = content)
        }
    }
}

@Composable
fun CalcActionChipShowcase(
    text: String,
    accent: Color,
    selected: Boolean = false,
    onClick: () -> Unit
) {
    val isDark = MaterialTheme.colorScheme.surface.luminance() < 0.3f
    val containerColor = when {
        selected -> accent
        isDark -> accent.copy(alpha = 0.16f)
        else -> accent.copy(alpha = 0.10f)
    }
    val borderColor = if (selected) accent else accent.copy(alpha = if (isDark) 0.78f else 0.72f)
    val contentColor = when {
        selected -> Color.White
        isDark -> Color.White.copy(alpha = 0.92f)
        else -> accent
    }
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(10.dp),
        color = containerColor,
        border = BorderStroke(1.5.dp, borderColor),
        shadowElevation = if (selected) 2.dp else 0.dp
    ) {
        Text(
            text = text,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.Bold,
            color = contentColor,
            modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp)
        )
    }
}

data class SnowballBarPoint(
    val year: Int,
    val totalPrincipal: Double,
    val totalAsset: Double
)

@Composable
fun SnowballCanvasChartShowcase(
    points: List<SnowballBarPoint>,
    primaryColor: Color,
    principalColor: Color,
    milestoneColor: Color
) {
    val maxAsset = points.maxOfOrNull { it.totalAsset }?.coerceAtLeast(1.0) ?: 1.0
    Canvas(modifier = Modifier.fillMaxWidth().height(150.dp)) {
        val count = points.size
        if (count == 0) return@Canvas
        val barSpacing = 4.dp.toPx()
        val barWidth = ((size.width - barSpacing * (count - 1)) / count).coerceAtLeast(4f)
        val corner = CornerRadius(3.dp.toPx(), 3.dp.toPx())

        points.forEachIndexed { idx, pt ->
            val x = idx * (barWidth + barSpacing)
            val totalH = ((pt.totalAsset / maxAsset) * size.height).toFloat().coerceAtLeast(2f)
            val principalH = ((pt.totalPrincipal / maxAsset) * size.height).toFloat().coerceIn(1f, totalH)

            // 전체 자산(상단 복리·배당 수익 영역, 5·10·20년 마일스톤 강조)
            drawRoundRect(
                color = if (idx == 4 || idx == 9 || idx == 19) milestoneColor else primaryColor,
                topLeft = Offset(x, size.height - totalH),
                size = Size(barWidth, totalH),
                cornerRadius = corner
            )
            // 하단 누적 원금 오버레이
            drawRoundRect(
                color = principalColor,
                topLeft = Offset(x, size.height - principalH),
                size = Size(barWidth, principalH),
                cornerRadius = corner
            )
        }
    }
}
