/*
 * Copyright (c) 2025 Vitor Pamplona
 *
 * Permission is hereby granted, free of charge, to any person obtaining a copy of
 * this software and associated documentation files (the "Software"), to deal in
 * the Software without restriction, including without limitation the rights to use,
 * copy, modify, merge, publish, distribute, sublicense, and/or sell copies of the
 * Software, and to permit persons to whom the Software is furnished to do so,
 * subject to the following conditions:
 *
 * The above copyright notice and this permission notice shall be included in all
 * copies or substantial portions of the Software.
 *
 * THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
 * IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY, FITNESS
 * FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE AUTHORS OR
 * COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER LIABILITY, WHETHER IN
 * AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM, OUT OF OR IN CONNECTION
 * WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE SOFTWARE.
 */
package com.vitorpamplona.amethyst.commons.ui.note

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import com.vitorpamplona.amethyst.commons.resources.Res
import com.vitorpamplona.amethyst.commons.resources.cancel
import com.vitorpamplona.amethyst.commons.resources.clear
import com.vitorpamplona.amethyst.commons.resources.quote
import com.vitorpamplona.amethyst.commons.resources.quote_select_text_hint
import com.vitorpamplona.amethyst.commons.ui.layouts.FloatingTabPillShape
import com.vitorpamplona.amethyst.commons.ui.layouts.InWindowGlassDialog
import com.vitorpamplona.amethyst.commons.ui.screen.LocalDisplaySettings
import com.vitorpamplona.amethyst.commons.ui.stringRes
import com.vitorpamplona.quartz.nip01Core.core.HexKey

/** Handles clicking a `>` blockquote in a reply: scrolls to [parentNoteId] and highlights [quotedText]. */
val LocalQuoteJump = compositionLocalOf<((parentNoteId: HexKey, quotedText: String) -> Unit)?> { null }

/** Immediate parent note id of the note currently being rendered (set in thread view). */
val LocalCurrentNoteParentId = compositionLocalOf<HexKey?> { null }

internal data class QuoteBlockSegment(
    val text: String,
    val isQuote: Boolean,
)

private val QuoteLinePrefix = Regex("^ {0,3}> ?")

/** Formats [selectedText] as a standard Markdown blockquote followed by a blank line. */
internal fun formatMarkdownQuote(selectedText: String): String {
    val normalized = selectedText.replace("\r\n", "\n").replace('\r', '\n').trim('\n')
    if (normalized.isBlank()) return ""
    val quoted =
        normalized.lines().joinToString("\n") { line ->
            val trimmed = line.trimEnd()
            if (trimmed.isEmpty()) ">" else "> $trimmed"
        }
    return "$quoted\n\n"
}

/** Splits [content] into contiguous Markdown `>` blockquote blocks and normal text segments in order. */
internal fun splitMarkdownQuotes(content: String): List<QuoteBlockSegment> {
    if (!content.contains('>')) return listOf(QuoteBlockSegment(content, isQuote = false))
    val lines = content.replace("\r\n", "\n").replace('\r', '\n').lines()
    val result = mutableListOf<QuoteBlockSegment>()
    val buf = mutableListOf<String>()
    var inQuote: Boolean? = null

    fun flush() {
        if (buf.isEmpty()) return
        val isQ = inQuote == true
        val joined = buf.joinToString("\n")
        if (!isQ || joined.isNotBlank()) {
            result.add(QuoteBlockSegment(text = joined, isQuote = isQ))
        }
        buf.clear()
    }

    for (line in lines) {
        val isQuoteLine = QuoteLinePrefix.containsMatchIn(line)
        if (inQuote != null && inQuote != isQuoteLine) {
            flush()
        }
        inQuote = isQuoteLine
        buf.add(if (isQuoteLine) line.replaceFirst(QuoteLinePrefix, "") else line)
    }
    flush()
    return result
}

/**
 * Removes Markdown `>` quote blocks inside a nested reply preview so quotes stay single-level
 * and readable; if the entire message is quoted, unwraps the `>` markers instead of blanking it.
 */
internal fun stripQuotesForInnerPreview(content: String): String {
    if (!content.contains('>')) return content
    val segments = splitMarkdownQuotes(content)
    if (segments.none { it.isQuote }) return content
    val nonQuoted =
        segments
            .filter { !it.isQuote }
            .joinToString("\n") { it.text.trim('\n') }
            .trim()
    return nonQuoted.ifEmpty { segments.joinToString("\n") { it.text }.trim() }
}

/**
 * Finds case-insensitive matches for [query] in [text] while treating runs of whitespace
 * (including line breaks) as equivalent so multi-line `>` quotes match wrapped source text.
 */
internal fun findWhitespaceNormalizedPhraseRanges(
    text: String,
    query: String,
): List<IntRange> {
    val normQuery = query.trim().replace(Regex("\\s+"), " ")
    if (text.isEmpty() || normQuery.isEmpty()) return emptyList()

    val normChars = StringBuilder(text.length)
    val origStart = ArrayList<Int>(text.length)
    var prevWasSpace = false
    for (i in text.indices) {
        val ch = text[i]
        if (ch.isWhitespace()) {
            if (normChars.isNotEmpty() && !prevWasSpace) {
                normChars.append(' ')
                origStart.add(i)
            }
            prevWasSpace = true
        } else {
            normChars.append(ch)
            origStart.add(i)
            prevWasSpace = false
        }
    }
    if (normChars.isNotEmpty() && normChars.last() == ' ') {
        normChars.deleteAt(normChars.lastIndex)
        origStart.removeAt(origStart.lastIndex)
    }

    val normalized = normChars.toString()
    val ranges = mutableListOf<IntRange>()
    var pos = 0
    while (pos < normalized.length) {
        val idx = normalized.indexOf(normQuery, startIndex = pos, ignoreCase = true)
        if (idx < 0) break
        val endIdx = idx + normQuery.length - 1
        val startOrig = origStart[idx]
        val endOrig = origStart[endIdx]
        ranges.add(startOrig..endOrig)
        pos = idx + normQuery.length
    }
    return ranges
}

@Composable
internal fun ClickableQuoteBlock(
    text: String,
    onClick: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .padding(vertical = 4.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(scheme.primary.copy(alpha = 0.08f))
                .clickable(onClick = onClick)
                .height(IntrinsicSize.Min),
    ) {
        Box(
            modifier =
                Modifier
                    .width(3.dp)
                    .fillMaxHeight()
                    .background(scheme.primary.copy(alpha = 0.75f)),
        )
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium.copy(fontStyle = FontStyle.Italic),
            color = scheme.onSurface.copy(alpha = 0.85f),
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
        )
    }
}

/**
 * Resolves the text to quote, preferring [currentSelection] and falling back to [lastSelection]
 * so focus moving onto the Quote button does not collapse a selection into quoting the whole post.
 */
internal fun resolveQuotedSelection(
    sourceText: String,
    currentSelection: TextRange,
    lastSelection: TextRange,
): String {
    val active = if (!currentSelection.collapsed) currentSelection else lastSelection
    val selected =
        if (active.collapsed) {
            ""
        } else {
            sourceText.substring(active.min.coerceIn(0, sourceText.length), active.max.coerceIn(0, sourceText.length))
        }
    return selected.ifBlank { sourceText }
}

/**
 * Lets the user highlight any phrase from [sourceText] and insert it as a Markdown `>` quote.
 * Uses a read-only [TextField] so selection offsets work consistently on Android, Desktop, and iOS.
 */
@Composable
fun QuoteTextSelectionDialog(
    sourceText: String,
    onQuote: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    var fieldValue by remember(sourceText) { mutableStateOf(TextFieldValue(sourceText)) }
    // Preserved across focus loss when pressing the Quote button.
    var lastSelection by remember(sourceText) { mutableStateOf(TextRange.Zero) }
    val hasSelection = !fieldValue.selection.collapsed || !lastSelection.collapsed
    val quoteText = resolveQuotedSelection(sourceText, fieldValue.selection, lastSelection)

    val scheme = MaterialTheme.colorScheme
    val translucent = LocalDisplaySettings.current.modernTranslucentBlur

    InWindowGlassDialog(
        onDismiss = onDismiss,
        modifier = Modifier.fillMaxWidth(),
        shape = FloatingTabPillShape,
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = stringRes(Res.string.quote_select_text_hint),
                style = MaterialTheme.typography.titleSmall,
                color = scheme.onSurface,
            )
            TextField(
                value = fieldValue,
                onValueChange = { updated ->
                    fieldValue = fieldValue.copy(selection = updated.selection)
                    if (!updated.selection.collapsed) {
                        lastSelection = updated.selection
                    }
                },
                readOnly = true,
                modifier = Modifier.fillMaxWidth().heightIn(min = 100.dp, max = 300.dp),
                shape = RoundedCornerShape(12.dp),
                colors =
                    TextFieldDefaults.colors(
                        focusedIndicatorColor = Color.Transparent,
                        unfocusedIndicatorColor = Color.Transparent,
                        focusedContainerColor = if (translucent) scheme.onSurface.copy(alpha = 0.06f) else scheme.surfaceContainer,
                        unfocusedContainerColor = if (translucent) scheme.onSurface.copy(alpha = 0.06f) else scheme.surfaceContainer,
                    ),
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (hasSelection) {
                    TextButton(
                        onClick = {
                            lastSelection = TextRange.Zero
                            fieldValue = fieldValue.copy(selection = TextRange.Zero)
                        },
                    ) {
                        Text(stringRes(Res.string.clear))
                    }
                }
                TextButton(onClick = onDismiss) {
                    Text(stringRes(Res.string.cancel))
                }
                Button(
                    enabled = quoteText.isNotBlank(),
                    onClick = {
                        onQuote(formatMarkdownQuote(quoteText))
                        onDismiss()
                    },
                ) {
                    Text(stringRes(Res.string.quote))
                }
            }
        }
    }
}
