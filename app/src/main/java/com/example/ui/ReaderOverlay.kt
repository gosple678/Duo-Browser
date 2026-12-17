package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.TextDecrease
import androidx.compose.material.icons.rounded.TextIncrease
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.browser.ReaderArticle
import com.example.data.ReaderPaperMode
import com.example.ui.theme.ProfileGradient

@Composable
fun ReaderOverlay(
    article: ReaderArticle,
    paperMode: ReaderPaperMode,
    fontSizeSp: Int,
    profileGradient: ProfileGradient,
    onSetPaperMode: (ReaderPaperMode) -> Unit,
    onSetFontSizeSp: (Int) -> Unit,
    onClose: () -> Unit,
) {
    BackHandler(onBack = onClose)

    val backgroundColor = when (paperMode) {
        ReaderPaperMode.LIGHT -> Color(0xFFFAF9F6)
        ReaderPaperMode.SEPIA -> Color(0xFFF4ECD8)
        ReaderPaperMode.DARK -> Color(0xFF141518)
    }
    val textColor = when (paperMode) {
        ReaderPaperMode.LIGHT -> Color(0xFF1B1C1E)
        ReaderPaperMode.SEPIA -> Color(0xFF3E3021)
        ReaderPaperMode.DARK -> Color(0xFFE6E6EA)
    }
    val secondaryColor = textColor.copy(alpha = 0.68f)

    Surface(
        modifier = Modifier
            .fillMaxSize()
            .testTag("reader_overlay"),
        color = backgroundColor,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding(),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(2.5.dp)
                    .background(profileGradient.horizontalBrush()),
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    IconButton(
                        onClick = onClose,
                        modifier = Modifier.testTag("reader_close_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = stringResource(R.string.label_close),
                            tint = textColor,
                        )
                    }
                    Icon(
                        imageVector = Icons.Rounded.AutoStories,
                        contentDescription = null,
                        tint = profileGradient.accent,
                        modifier = Modifier.size(18.dp),
                    )
                    Text(
                        text = stringResource(R.string.label_reader),
                        style = MaterialTheme.typography.titleMedium,
                        color = textColor,
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    IconButton(
                        onClick = { onSetFontSizeSp(fontSizeSp - 2) },
                        enabled = fontSizeSp > 14,
                        modifier = Modifier.testTag("reader_font_dec"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.TextDecrease,
                            contentDescription = stringResource(R.string.label_zoom),
                            tint = if (fontSizeSp > 14) textColor else secondaryColor.copy(alpha = 0.35f),
                        )
                    }
                    Text(
                        text = "${fontSizeSp}",
                        style = MaterialTheme.typography.labelLarge,
                        color = profileGradient.accent,
                    )
                    IconButton(
                        onClick = { onSetFontSizeSp(fontSizeSp + 2) },
                        enabled = fontSizeSp < 28,
                        modifier = Modifier.testTag("reader_font_inc"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.TextIncrease,
                            contentDescription = stringResource(R.string.label_zoom),
                            tint = if (fontSizeSp < 28) textColor else secondaryColor.copy(alpha = 0.35f),
                        )
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                ReaderPaperMode.entries.forEach { mode ->
                    val selected = mode == paperMode
                    val swatchColor = when (mode) {
                        ReaderPaperMode.LIGHT -> Color(0xFFFAF9F6)
                        ReaderPaperMode.SEPIA -> Color(0xFFF4ECD8)
                        ReaderPaperMode.DARK -> Color(0xFF1E2025)
                    }
                    val swatchText = if (mode == ReaderPaperMode.DARK) Color(0xFFE6E6EA) else Color(0xFF1B1C1E)
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .height(38.dp)
                            .clip(RoundedCornerShape(19.dp))
                            .background(swatchColor)
                            .border(
                                width = if (selected) 2.2.dp else 1.dp,
                                color = if (selected) profileGradient.accent else secondaryColor.copy(alpha = 0.3f),
                                shape = RoundedCornerShape(19.dp),
                            )
                            .clickable { onSetPaperMode(mode) }
                            .testTag("reader_paper_${mode.name}"),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = mode.label,
                            style = MaterialTheme.typography.labelLarge,
                            color = swatchText,
                        )
                    }
                }
            }

            HorizontalDivider(
                color = secondaryColor.copy(alpha = 0.14f),
                modifier = Modifier.padding(top = 8.dp),
            )

            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.TopCenter,
            ) {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 680.dp),
                    contentPadding = PaddingValues(horizontal = 22.dp, vertical = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = article.title,
                                style = MaterialTheme.typography.headlineMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                    lineHeight = 34.sp,
                                ),
                                color = textColor,
                            )
                            Text(
                                text = article.byline,
                                style = MaterialTheme.typography.labelLarge,
                                color = profileGradient.accent,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                        }
                    }

                    items(article.paragraphs) { paragraph ->
                        Text(
                            text = paragraph,
                            style = MaterialTheme.typography.bodyLarge.copy(
                                fontSize = fontSizeSp.sp,
                                lineHeight = (fontSizeSp * 1.55f).sp,
                            ),
                            color = textColor,
                        )
                    }
                }
            }
        }
    }
}
