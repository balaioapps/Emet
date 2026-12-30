package com.example.domain

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.ParcelFileDescriptor
import android.provider.OpenableColumns
import android.util.Xml
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import org.xmlpull.v1.XmlPullParser
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.InputStream
import java.nio.charset.Charset
import java.nio.charset.StandardCharsets
import java.util.Locale
import java.util.zip.InflaterInputStream
import java.util.zip.ZipInputStream
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

enum class ExtractedSourceKind(val label: String) {
    TXT("Arquivo de texto"),
    DOCX("Documento Word (.docx)"),
    PDF_TEXT("PDF (texto digital)"),
    PDF_OCR("PDF (leitura OCR offline)"),
    IMAGE_OCR("Imagem (OCR offline)"),
    PASTED("Texto colado")
}

data class DocumentExtractionResult(
    val text: String,
    val sourceName: String,
    val sourceKind: ExtractedSourceKind,
    val pagesRead: Int = 1,
    val truncatedPages: Boolean = false
)

/**
 * Extrator de texto 100% offline para:
 * - .txt / .md / .csv / .log (UTF-8 com fallback ISO-8859-1)
 * - .docx (ZipInputStream + XmlPullParser em word/document.xml)
 * - .pdf (extrator rápido de streams FlateDecode + fallback automático para PdfRenderer + ML Kit OCR offline)
 * - imagens (.jpg, .png, .webp) via ML Kit Text Recognition (modelo latino no aparelho)
 */
object OfflineDocumentTextExtractor {

    private const val MAX_OCR_PDF_PAGES = 15
    private const val MAX_TEXT_BYTES = 4 * 1024 * 1024
    private const val MAX_PDF_BYTES = 32 * 1024 * 1024
    private const val MAX_PDF_DIGITAL_SCAN_BYTES = 12 * 1024 * 1024

    suspend fun extractFromUri(
        context: Context,
        uri: Uri,
        onStatus: (String) -> Unit = {}
    ): Result<DocumentExtractionResult> = withContext(Dispatchers.IO) {
        try {
            val resolver = context.contentResolver
            val displayName = resolveDisplayName(context, uri)
            val lowerName = displayName.lowercase(Locale.ROOT)
            val mime = resolver.getType(uri).orEmpty().lowercase(Locale.ROOT)

            val result = when {
                mime.startsWith("image/") || lowerName.endsWith(".jpg") || lowerName.endsWith(".jpeg") ||
                    lowerName.endsWith(".png") || lowerName.endsWith(".webp") -> {
                    onStatus("Reconhecendo texto da imagem (OCR offline)...")
                    val image = InputImage.fromFilePath(context, uri)
                    val ocrText = runMlKitOcr(image).trim()
                    if (ocrText.isBlank()) {
                        error("Não foi possível identificar texto legível nesta imagem.")
                    }
                    DocumentExtractionResult(
                        text = ocrText,
                        sourceName = displayName,
                        sourceKind = ExtractedSourceKind.IMAGE_OCR,
                        pagesRead = 1
                    )
                }

                lowerName.endsWith(".docx") || mime.contains("wordprocessingml") -> {
                    onStatus("Lendo documento Word (.docx)...")
                    val text = resolver.openInputStream(uri)?.use { extractDocxText(it) }.orEmpty().trim()
                    if (text.isBlank()) {
                        error("O arquivo .docx não contém texto legível.")
                    }
                    DocumentExtractionResult(
                        text = text,
                        sourceName = displayName,
                        sourceKind = ExtractedSourceKind.DOCX,
                        pagesRead = 1
                    )
                }

                lowerName.endsWith(".pdf") || mime == "application/pdf" -> {
                    onStatus("Analisando arquivo PDF...")
                    val tempFile = File.createTempFile("emet_import_", ".pdf", context.cacheDir)
                    try {
                        val copiedBytes = resolver.openInputStream(uri)?.use { input ->
                            tempFile.outputStream().use { output ->
                                val buf = ByteArray(8192)
                                var total = 0L
                                while (true) {
                                    val r = input.read(buf)
                                    if (r <= 0) break
                                    total += r
                                    if (total > MAX_PDF_BYTES) {
                                        error("PDF excede o limite de 32 MB para leitura offline no aparelho.")
                                    }
                                    output.write(buf, 0, r)
                                }
                                total
                            }
                        } ?: error("Não foi possível abrir o arquivo PDF.")

                        // 1) Fast digital PDF text extraction when size is modest
                        val fastText = if (copiedBytes <= MAX_PDF_DIGITAL_SCAN_BYTES) {
                            extractPdfDigitalText(tempFile.readBytes()).trim()
                        } else {
                            ""
                        }
                        if (isMeaningfulExtractedText(fastText)) {
                            DocumentExtractionResult(
                                text = fastText,
                                sourceName = displayName,
                                sourceKind = ExtractedSourceKind.PDF_TEXT,
                                pagesRead = 1
                            )
                        } else {
                            // 2) Fallback: render pages with PdfRenderer + ML Kit OCR offline
                            extractPdfViaOcr(tempFile, displayName, onStatus)
                        }
                    } finally {
                        tempFile.delete()
                    }
                }

                else -> {
                    onStatus("Lendo arquivo de texto...")
                    val bytes = resolver.openInputStream(uri)?.use { readBoundedBytes(it, MAX_TEXT_BYTES) }
                        ?: error("Não foi possível abrir o arquivo selecionado.")
                    val text = decodeTextBytes(bytes).trim()
                    if (text.isBlank()) {
                        error("O arquivo selecionado está vazio ou não contém texto.")
                    }
                    DocumentExtractionResult(
                        text = text,
                        sourceName = displayName,
                        sourceKind = ExtractedSourceKind.TXT,
                        pagesRead = 1
                    )
                }
            }
            Result.success(result)
        } catch (ce: CancellationException) {
            throw ce
        } catch (t: Throwable) {
            Result.failure(t)
        }
    }

    private suspend fun extractPdfViaOcr(
        tempFile: File,
        displayName: String,
        onStatus: (String) -> Unit
    ): DocumentExtractionResult {
        val pfd = ParcelFileDescriptor.open(tempFile, ParcelFileDescriptor.MODE_READ_ONLY)
        pfd.use { descriptor ->
            PdfRenderer(descriptor).use { renderer ->
                val totalPages = renderer.pageCount
                if (totalPages <= 0) error("O PDF não possui páginas legíveis.")
                val pagesToRead = totalPages.coerceAtMost(MAX_OCR_PDF_PAGES)
                val sb = StringBuilder()

                for (index in 0 until pagesToRead) {
                    onStatus("Lendo página ${index + 1} de $pagesToRead (OCR offline)...")
                    val pageText = renderer.openPage(index).use { page ->
                        val scale = 2.0f
                        val width = (page.width * scale).toInt().coerceIn(720, 2200)
                        val height = (page.height * scale).toInt().coerceIn(720, 3000)
                        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
                        try {
                            val canvas = Canvas(bitmap)
                            canvas.drawColor(Color.WHITE)
                            page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                            runMlKitOcr(InputImage.fromBitmap(bitmap, 0)).trim()
                        } finally {
                            bitmap.recycle()
                        }
                    }
                    if (pageText.isNotBlank()) {
                        if (sb.isNotEmpty()) sb.append("\n\n")
                        sb.append(pageText)
                    }
                }

                val fullText = sb.toString().trim()
                if (fullText.isBlank()) {
                    error("Não foi possível reconhecer texto neste PDF.")
                }
                return DocumentExtractionResult(
                    text = fullText,
                    sourceName = displayName,
                    sourceKind = ExtractedSourceKind.PDF_OCR,
                    pagesRead = pagesToRead,
                    truncatedPages = totalPages > MAX_OCR_PDF_PAGES
                )
            }
        }
    }

    private suspend fun runMlKitOcr(image: InputImage): String {
        val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
        return try {
            suspendCancellableCoroutine { cont ->
                recognizer.process(image)
                    .addOnSuccessListener { result ->
                        if (cont.isActive) cont.resume(result.text)
                    }
                    .addOnFailureListener { exc ->
                        if (cont.isActive) cont.resumeWithException(exc)
                    }
            }
        } finally {
            recognizer.close()
        }
    }

    internal fun extractDocxText(input: InputStream): String {
        val sb = StringBuilder()
        ZipInputStream(input).use { zip ->
            var entry = zip.nextEntry
            while (entry != null) {
                if (entry.name == "word/document.xml") {
                    val xmlBytes = readBoundedBytes(zip, MAX_TEXT_BYTES)
                    val parser = Xml.newPullParser()
                    parser.setFeature(XmlPullParser.FEATURE_PROCESS_NAMESPACES, true)
                    parser.setInput(ByteArrayInputStream(xmlBytes), "UTF-8")
                    var inTextNode = false
                    var event = parser.eventType
                    while (event != XmlPullParser.END_DOCUMENT) {
                        val localName = parser.name?.substringAfter(':').orEmpty()
                        when (event) {
                            XmlPullParser.START_TAG -> {
                                when (localName) {
                                    "t" -> inTextNode = true
                                    "br", "cr" -> sb.append('\n')
                                    "tab" -> sb.append(' ')
                                }
                            }
                            XmlPullParser.TEXT -> {
                                if (inTextNode) sb.append(parser.text)
                            }
                            XmlPullParser.END_TAG -> {
                                when (localName) {
                                    "t" -> inTextNode = false
                                    "p" -> sb.append('\n')
                                }
                            }
                        }
                        event = parser.next()
                    }
                    break
                }
                zip.closeEntry()
                entry = zip.nextEntry
            }
        }
        return sb.toString().replace(Regex("\n{3,}"), "\n\n")
    }

    /**
     * Lightweight pure-Kotlin extractor for uncompressed and FlateDecode text streams in digital PDFs.
     * Any complex/CID/scanned PDF gracefully falls back to PdfRenderer + ML Kit OCR offline.
     */
    private fun extractPdfDigitalText(pdfBytes: ByteArray): String {
        val latin = String(pdfBytes, StandardCharsets.ISO_8859_1)
        val out = StringBuilder()
        var pos = 0

        while (true) {
            val streamStart = latin.indexOf("stream", pos)
            if (streamStart < 0) break
            // Ensure "stream" is a standalone keyword, not "endstream" or "/ObjStm"
            val prevChar = if (streamStart > 0) latin[streamStart - 1] else ' '
            val afterIdx = streamStart + 6
            val afterChar = if (afterIdx < latin.length) latin[afterIdx] else ' '
            if ((!prevChar.isWhitespace() && prevChar != '>') || (afterChar != '\r' && afterChar != '\n')) {
                pos = streamStart + 6
                continue
            }
            var dataStart = streamStart + 6
            if (dataStart < pdfBytes.size && pdfBytes[dataStart] == '\r'.code.toByte()) dataStart++
            if (dataStart < pdfBytes.size && pdfBytes[dataStart] == '\n'.code.toByte()) dataStart++
            val streamEnd = latin.indexOf("endstream", dataStart)
            if (streamEnd < 0) break

            val headerStart = (streamStart - 512).coerceAtLeast(0)
            val header = latin.substring(headerStart, streamStart)
            val isImage = header.contains("/Subtype /Image") || header.contains("/Subtype/Image")
            if (!isImage && streamEnd > dataStart) {
                val slice = pdfBytes.copyOfRange(dataStart, streamEnd)
                val decoded = if (header.contains("/FlateDecode")) {
                    runCatching {
                        InflaterInputStream(ByteArrayInputStream(slice)).use { readBoundedBytes(it, 512 * 1024) }
                    }.getOrNull()
                } else {
                    slice
                }
                if (decoded != null) {
                    val content = String(decoded, StandardCharsets.ISO_8859_1)
                    if (content.contains("BT") && (content.contains("Tj") || content.contains("TJ"))) {
                        val extracted = parsePdfTextOperators(content)
                        if (extracted.isNotBlank()) {
                            if (out.isNotEmpty()) out.append('\n')
                            out.append(extracted)
                        }
                    }
                }
            }
            pos = streamEnd + 9
        }
        return out.toString().replace(Regex("\n{3,}"), "\n\n")
    }

    private fun parsePdfTextOperators(stream: String): String {
        val sb = StringBuilder()
        var i = 0
        val len = stream.length
        while (i < len) {
            when (stream[i]) {
                '(' -> {
                    val parsed = readPdfLiteralString(stream, i)
                    sb.append(parsed.first)
                    i = parsed.second
                }
                'T' -> {
                    if (i + 1 < len && (stream[i + 1] == 'd' || stream[i + 1] == 'D' || stream[i + 1] == '*')) {
                        if (sb.isNotEmpty() && sb[sb.length - 1] != '\n') sb.append('\n')
                        i += 2
                    } else if (i + 1 < len && stream[i + 1] == 'j') {
                        if (sb.isNotEmpty() && sb[sb.length - 1] != '\n' && sb[sb.length - 1] != ' ') sb.append(' ')
                        i += 2
                    } else {
                        i++
                    }
                }
                else -> i++
            }
        }
        return sb.toString()
            .replace(Regex("[ \t]+"), " ")
            .lines()
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .joinToString("\n")
    }

    private fun readPdfLiteralString(s: String, startIndex: Int): Pair<String, Int> {
        val sb = StringBuilder()
        var i = startIndex + 1
        var depth = 1
        while (i < s.length && depth > 0) {
            val c = s[i]
            if (c == '\\' && i + 1 < s.length) {
                when (val next = s[i + 1]) {
                    'n' -> sb.append('\n')
                    'r' -> sb.append('\r')
                    't' -> sb.append('\t')
                    'b', 'f' -> {}
                    '(', ')', '\\' -> sb.append(next)
                    in '0'..'7' -> {
                        var oct = next.toString()
                        var j = i + 2
                        while (j < s.length && oct.length < 3 && s[j] in '0'..'7') {
                            oct += s[j++]
                        }
                        sb.append(oct.toInt(8).toChar())
                        i = j
                        continue
                    }
                    else -> sb.append(next)
                }
                i += 2
            } else if (c == '(') {
                depth++
                sb.append(c)
                i++
            } else if (c == ')') {
                depth--
                if (depth > 0) sb.append(c)
                i++
            } else {
                sb.append(c)
                i++
            }
        }
        return sb.toString() to i
    }

    private fun isMeaningfulExtractedText(text: String): Boolean {
        if (text.length < 60) return false
        val letters = text.count { it.isLetter() }
        val ratio = letters.toDouble() / text.length.toDouble()
        val hasSpaces = text.count { it == ' ' } >= 6
        return ratio >= 0.45 && hasSpaces
    }

    private fun decodeTextBytes(bytes: ByteArray): String {
        val utf8 = String(bytes, StandardCharsets.UTF_8)
        return if (!utf8.contains('\uFFFD')) {
            utf8.removePrefix("\uFEFF")
        } else {
            String(bytes, Charset.forName("windows-1252")).removePrefix("\uFEFF")
        }
    }

    private fun readBoundedBytes(input: InputStream, maxBytes: Int): ByteArray {
        val out = ByteArrayOutputStream()
        val buf = ByteArray(8192)
        var total = 0
        while (true) {
            val read = input.read(buf)
            if (read <= 0) break
            total += read
            if (total > maxBytes) break
            out.write(buf, 0, read)
        }
        return out.toByteArray()
    }

    private fun resolveDisplayName(context: Context, uri: Uri): String {
        runCatching {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
                ?.use { cursor ->
                    if (cursor.moveToFirst()) {
                        val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                        if (idx >= 0) {
                            val value = cursor.getString(idx)
                            if (!value.isNullOrBlank()) return value
                        }
                    }
                }
        }
        return uri.lastPathSegment?.substringAfterLast('/')?.ifBlank { "documento" } ?: "documento"
    }
}
