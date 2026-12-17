package com.example.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.DuoBlue
import com.example.ui.theme.DuoGreen
import com.example.ui.theme.DuoRed
import com.example.ui.theme.DuoYellow
import com.example.ui.theme.GoogleQuadColors
import com.example.ui.theme.PlusJakartaSansFamily

@Composable
fun DuoBrandMark(
    modifier: Modifier = Modifier,
    size: Dp = 76.dp,
) {
    val logoDescription = stringResource(R.string.app_name)
    Canvas(
        modifier = modifier
            .size(size)
            .semantics { contentDescription = logoDescription },
    ) {
        val w = this.size.width
        val h = this.size.height
        val stroke = w * 0.135f
        val inset = stroke * 0.75f

        // Outer 4-color Google-style orbital ring
        drawArc(
            color = DuoRed,
            startAngle = -140f,
            sweepAngle = 95f,
            useCenter = false,
            topLeft = Offset(inset, inset),
            size = Size(w - inset * 2, h - inset * 2),
            style = Stroke(width = stroke, cap = StrokeCap.Round),
        )
        drawArc(
            color = DuoYellow,
            startAngle = -45f,
            sweepAngle = 90f,
            useCenter = false,
            topLeft = Offset(inset, inset),
            size = Size(w - inset * 2, h - inset * 2),
            style = Stroke(width = stroke, cap = StrokeCap.Round),
        )
        drawArc(
            color = DuoGreen,
            startAngle = 45f,
            sweepAngle = 95f,
            useCenter = false,
            topLeft = Offset(inset, inset),
            size = Size(w - inset * 2, h - inset * 2),
            style = Stroke(width = stroke, cap = StrokeCap.Round),
        )
        drawArc(
            color = DuoBlue,
            startAngle = 140f,
            sweepAngle = 80f,
            useCenter = false,
            topLeft = Offset(inset, inset),
            size = Size(w - inset * 2, h - inset * 2),
            style = Stroke(width = stroke, cap = StrokeCap.Round),
        )

        // Inner Duo interlocking dual-pill "D" core in 4-color sweep gradient
        val innerPad = w * 0.30f
        val innerW = w - innerPad * 2
        val innerH = h - innerPad * 2
        drawRoundRect(
            brush = Brush.linearGradient(
                colors = GoogleQuadColors,
                start = Offset(innerPad, innerPad),
                end = Offset(w - innerPad, h - innerPad),
            ),
            topLeft = Offset(innerPad, innerPad),
            size = Size(innerW, innerH),
            cornerRadius = CornerRadius(innerW * 0.38f, innerH * 0.38f),
            style = Stroke(width = stroke * 0.85f),
        )

        // Accent center node
        drawCircle(
            brush = Brush.sweepGradient(GoogleQuadColors),
            radius = w * 0.095f,
            center = Offset(w / 2f, h / 2f),
        )
    }
}

@Composable
fun DuoBrandLockup(
    modifier: Modifier = Modifier,
    compact: Boolean = false,
) {
    if (compact) {
        Row(
            modifier = modifier,
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            DuoBrandMark(size = 32.dp)
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = stringResource(R.string.app_name),
                style = TextStyle(
                    fontFamily = PlusJakartaSansFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 20.sp,
                    brush = Brush.horizontalGradient(GoogleQuadColors),
                ),
            )
        }
    } else {
        Column(
            modifier = modifier,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            DuoBrandMark(size = 88.dp)
            Spacer(modifier = Modifier.height(16.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
            ) {
                Text(
                    text = stringResource(R.string.brand_duo),
                    style = TextStyle(
                        fontFamily = PlusJakartaSansFamily,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 34.sp,
                        letterSpacing = (-0.8).sp,
                        brush = Brush.horizontalGradient(GoogleQuadColors),
                    ),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.brand_browser),
                    style = MaterialTheme.typography.displaySmall.copy(
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onBackground,
                    ),
                )
            }
        }
    }
}
