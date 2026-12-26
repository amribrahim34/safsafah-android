package com.example.feature.product.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.fromHtml
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.Ink
import com.example.ui.theme.Primary

internal enum class BlockKind { Heading, Paragraph, Bullet }

/** One heading, paragraph or list item; [html] may still hold inline tags such as bold. */
internal data class DescriptionBlock(val kind: BlockKind, val html: String)

private val BLOCK_TAG = Regex("<(/?)(h[1-6]|p|li|ul|ol|div)\\b[^>]*>", RegexOption.IGNORE_CASE)
private val EMPTY_CONTENT = Regex("<[^>]*>|&nbsp;|\\s")

/** Cuts the editor's HTML into blocks, dropping the empty lines it uses as spacing. */
internal fun parseDescription(html: String): List<DescriptionBlock> {
    val blocks = mutableListOf<DescriptionBlock>()
    var items = 0
    var heading = false
    var from = 0
    fun take(to: Int) {
        val text = html.substring(from, to).trim()
        if (text.replace(EMPTY_CONTENT, "").isEmpty()) return
        val kind = when {
            heading -> BlockKind.Heading
            items > 0 -> BlockKind.Bullet
            else -> BlockKind.Paragraph
        }
        blocks += DescriptionBlock(kind, text)
    }
    BLOCK_TAG.findAll(html).forEach { match ->
        take(match.range.first)
        from = match.range.last + 1
        val (slash, name) = match.destructured
        val opening = slash.isEmpty()
        if (name.equals("li", ignoreCase = true)) items += if (opening) 1 else -1
        if (name.startsWith("h", ignoreCase = true)) heading = opening
    }
    take(html.length)
    return blocks
}

/** The product description with its headings and lists, each line reading in its own direction. */
@Composable
internal fun ProductDescription(html: String) {
    val blocks = remember(html) { parseDescription(html).map { it.kind to AnnotatedString.fromHtml(it.html) } }
    val body = MaterialTheme.typography.bodyMedium.copy(
        lineHeight = 22.sp,
        textDirection = TextDirection.Content,
        color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.8f)
    )
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        blocks.forEachIndexed { index, (kind, text) ->
            when (kind) {
                BlockKind.Heading -> Text(
                    text,
                    Modifier.fillMaxWidth().padding(top = if (index == 0) 0.dp else 12.dp),
                    style = MaterialTheme.typography.titleSmall.copy(textDirection = TextDirection.Content),
                    fontWeight = FontWeight.Bold,
                    color = Ink
                )
                BlockKind.Paragraph -> Text(text, Modifier.fillMaxWidth(), style = body)
                BlockKind.Bullet -> Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Box(Modifier.padding(top = 8.dp).size(6.dp).clip(CircleShape).background(Primary))
                    Text(text, Modifier.weight(1f), style = body)
                }
            }
        }
    }
}
