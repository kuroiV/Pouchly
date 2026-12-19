package com.pouchly.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pouchly.app.ui.theme.PouchlyAccent
import com.pouchly.app.ui.theme.PouchlyBorder
import com.pouchly.app.ui.theme.PouchlyFaint
import com.pouchly.app.ui.theme.PouchlyMonoFont
import com.pouchly.app.ui.theme.PouchlyMuted
import com.pouchly.app.ui.theme.PouchlyOk
import com.pouchly.app.ui.theme.PouchlySurface
import com.pouchly.app.ui.theme.PouchlySurface2
import com.pouchly.app.ui.theme.PouchlyText

private sealed interface MdBlock {
    data class Paragraph(val text: String) : MdBlock
    data class Heading(val level: Int, val text: String) : MdBlock
    data class Code(val language: String, val content: String) : MdBlock
}

private fun parseMarkdownBlocks(markdown: String): List<MdBlock> {
    val blocks = mutableListOf<MdBlock>()
    val lines = markdown.lines()
    var i = 0
    val paraBuffer = mutableListOf<String>()

    fun flushPara() {
        if (paraBuffer.isNotEmpty()) {
            blocks.add(MdBlock.Paragraph(paraBuffer.joinToString("\n").trimEnd()))
            paraBuffer.clear()
        }
    }

    while (i < lines.size) {
        val line = lines[i]
        if (line.trimStart().startsWith("```")) {
            flushPara()
            val lang = line.trimStart().removePrefix("```").trim().ifBlank { "kode" }
            val codeLines = mutableListOf<String>()
            i++
            while (i < lines.size && !lines[i].trimStart().startsWith("```")) {
                codeLines.add(lines[i])
                i++
            }
            blocks.add(MdBlock.Code(lang, codeLines.joinToString("\n")))
            i++
            continue
        }
        if (line.startsWith("### ")) {
            flushPara()
            blocks.add(MdBlock.Heading(3, line.removePrefix("### ").trim()))
        } else if (line.startsWith("## ")) {
            flushPara()
            blocks.add(MdBlock.Heading(2, line.removePrefix("## ").trim()))
        } else if (line.startsWith("# ")) {
            flushPara()
            blocks.add(MdBlock.Heading(1, line.removePrefix("# ").trim()))
        } else if (line.isBlank()) {
            flushPara()
        } else {
            paraBuffer.add(line)
        }
        i++
    }
    flushPara()
    return blocks
}

private fun formatInlineMarkdown(text: String): AnnotatedString = buildAnnotatedString {
    var i = 0
    while (i < text.length) {
        when {
            text.startsWith("**", i) -> {
                val end = text.indexOf("**", i + 2)
                if (end > i + 2) {
                    withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = PouchlyText)) {
                        append(text.substring(i + 2, end))
                    }
                    i = end + 2
                } else {
                    append(text[i]); i++
                }
            }
            text[i] == '`' -> {
                val end = text.indexOf('`', i + 1)
                if (end > i + 1) {
                    withStyle(
                        SpanStyle(
                            fontFamily = PouchlyMonoFont,
                            background = PouchlySurface2,
                            color = PouchlyAccent
                        )
                    ) {
                        append(" ${text.substring(i + 1, end)} ")
                    }
                    i = end + 1
                } else {
                    append(text[i]); i++
                }
            }
            else -> {
                append(text[i])
                i++
            }
        }
    }
}

private val codeKeywords = setOf(
    "fun", "val", "var", "class", "object", "interface", "return", "if", "else", "when",
    "for", "while", "suspend", "import", "package", "data", "sealed", "override",
    "def", "async", "await", "const", "let", "function", "true", "false", "null", "try", "catch"
)

fun highlightCode(code: String): AnnotatedString = buildAnnotatedString {
    val lines = code.lines()
    lines.forEachIndexed { idx, line ->
        val trimmed = line.trimStart()
        if (trimmed.startsWith("//") || trimmed.startsWith("#")) {
            withStyle(SpanStyle(color = PouchlyFaint, fontStyle = FontStyle.Italic)) {
                append(line)
            }
        } else {
            val tokenRegex = Regex("""("[^"]*"|'[^']*'|\b[a-zA-Z_][a-zA-Z0-9_]*\b)""")
            var cursor = 0
            for (m in tokenRegex.findAll(line)) {
                if (m.range.first > cursor) append(line.substring(cursor, m.range.first))
                val tok = m.value
                when {
                    tok.startsWith("\"") || tok.startsWith("'") ->
                        withStyle(SpanStyle(color = PouchlyOk)) { append(tok) }
                    tok in codeKeywords ->
                        withStyle(SpanStyle(color = PouchlyAccent, fontWeight = FontWeight.Medium)) { append(tok) }
                    else -> append(tok)
                }
                cursor = m.range.last + 1
            }
            if (cursor < line.length) append(line.substring(cursor))
        }
        if (idx < lines.lastIndex) append("\n")
    }
}

@Composable
fun MarkdownMessageContent(
    markdown: String,
    modifier: Modifier = Modifier,
    onOpenArtifact: ((name: String, language: String, code: String) -> Unit)? = null,
    onCopyToast: (String) -> Unit = {}
) {
    val blocks = remember(markdown) { parseMarkdownBlocks(markdown) }
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        blocks.forEach { block ->
            when (block) {
                is MdBlock.Heading -> {
                    Text(
                        text = block.text,
                        style = when (block.level) {
                            1 -> MaterialTheme.typography.headlineSmall
                            2 -> MaterialTheme.typography.titleMedium
                            else -> MaterialTheme.typography.titleSmall
                        },
                        color = PouchlyText
                    )
                }
                is MdBlock.Paragraph -> {
                    Text(
                        text = formatInlineMarkdown(block.text),
                        style = MaterialTheme.typography.bodyMedium,
                        color = PouchlyText
                    )
                }
                is MdBlock.Code -> {
                    CodeBlockCard(
                        language = block.language,
                        code = block.content,
                        onOpenArtifact = onOpenArtifact?.let { cb ->
                            { cb("artefak.${block.language}", block.language, block.content) }
                        },
                        onCopy = { onCopyToast("Kode disalin ke clipboard") }
                    )
                }
            }
        }
    }
}

@Composable
fun CodeBlockCard(
    language: String,
    code: String,
    modifier: Modifier = Modifier,
    onOpenArtifact: (() -> Unit)? = null,
    onCopy: () -> Unit = {}
) {
    val clipboard = LocalClipboardManager.current
    var showLineNumbers by remember { mutableStateOf(false) }
    var copied by remember { mutableStateOf(false) }
    val highlighted = remember(code) { highlightCode(code) }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(PouchlySurface)
            .border(1.dp, PouchlyBorder, RoundedCornerShape(14.dp))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(PouchlySurface2)
                .padding(horizontal = 12.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = language,
                style = MaterialTheme.typography.labelSmall,
                color = PouchlyMuted
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = { showLineNumbers = !showLineNumbers }) {
                    Text("#", color = if (showLineNumbers) PouchlyAccent else PouchlyMuted, fontSize = 12.sp)
                }
                if (onOpenArtifact != null) {
                    TextButton(onClick = onOpenArtifact) {
                        Text("Artefak", color = PouchlyMuted, fontSize = 12.sp)
                    }
                }
                TextButton(onClick = {
                    clipboard.setText(AnnotatedString(code))
                    copied = true
                    onCopy()
                }) {
                    Text(if (copied) "Disalin" else "Salin", color = PouchlyAccent, fontSize = 12.sp)
                }
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(14.dp)
        ) {
            if (showLineNumbers) {
                val lines = code.lines()
                Row {
                    Column(horizontalAlignment = Alignment.End) {
                        lines.forEachIndexed { idx, _ ->
                            Text(
                                text = "${idx + 1}",
                                fontFamily = PouchlyMonoFont,
                                fontSize = 12.sp,
                                lineHeight = 19.sp,
                                color = PouchlyFaint
                            )
                        }
                    }
                    Spacer(Modifier.width(12.dp))
                    Text(
                        text = highlighted,
                        fontFamily = PouchlyMonoFont,
                        fontSize = 12.5.sp,
                        lineHeight = 19.sp,
                        color = PouchlyText
                    )
                }
            } else {
                Text(
                    text = highlighted,
                    fontFamily = PouchlyMonoFont,
                    fontSize = 12.5.sp,
                    lineHeight = 19.sp,
                    color = PouchlyText
                )
            }
        }
    }
    Spacer(Modifier.height(2.dp))
}
