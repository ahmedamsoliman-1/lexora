package com.lexora.app.feature.writing

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextDecoration
import com.lexora.app.core.model.WritingIssue

/** Underlines writing issues inline without changing the text or its offsets. */
class WritingHighlight(
    private val issues: List<WritingIssue>,
    private val color: Color,
) : VisualTransformation {
    override fun filter(text: AnnotatedString): TransformedText {
        if (issues.isEmpty()) return TransformedText(text, OffsetMapping.Identity)
        val annotated = buildAnnotatedString {
            append(text)
            for (issue in issues) {
                val start = issue.offset.coerceIn(0, text.length)
                val end = (issue.offset + issue.length).coerceIn(start, text.length)
                if (end <= start) continue
                addStyle(
                    SpanStyle(
                        background = color.copy(alpha = 0.16f),
                        textDecoration = TextDecoration.Underline,
                        fontWeight = FontWeight.Medium,
                    ),
                    start,
                    end,
                )
            }
        }
        return TransformedText(annotated, OffsetMapping.Identity)
    }
}
