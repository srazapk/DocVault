package com.docvault.reader.ui.viewer

import android.net.Uri
import android.os.Bundle
import android.view.MenuItem
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.docvault.reader.data.db.entity.RecentDocument
import com.docvault.reader.data.repository.DocumentRepository
import com.docvault.reader.databinding.ActivityTextViewerBinding
import com.docvault.reader.utils.FileUtils
import com.docvault.reader.utils.PreferencesManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import timber.log.Timber
import java.io.File
import java.util.zip.ZipInputStream

class TextViewerActivity : AppCompatActivity() {

    companion object {
        const val EXTRA_URI = "extra_uri"
        const val EXTRA_TITLE = "extra_title"
        const val EXTRA_MIME = "extra_mime"
    }

    private lateinit var binding: ActivityTextViewerBinding
    private lateinit var repository: DocumentRepository
    private lateinit var prefs: PreferencesManager

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityTextViewerBinding.inflate(layoutInflater)
        setContentView(binding.root)

        repository = DocumentRepository(this)
        prefs = PreferencesManager(this)

        val uriString = intent.getStringExtra(EXTRA_URI) ?: run { finish(); return }
        val title = intent.getStringExtra(EXTRA_TITLE) ?: "Document"
        val mimeType = intent.getStringExtra(EXTRA_MIME) ?: "text/plain"

        setSupportActionBar(binding.toolbar)
        supportActionBar?.apply {
            setDisplayHomeAsUpEnabled(true)
            this.title = title
        }

        lifecycleScope.launch {
            val fontSize = prefs.textFontSize.first()
            binding.tvContent.textSize = fontSize.toFloat()
            loadContent(uriString, mimeType, title)
        }
    }

    private suspend fun loadContent(uriString: String, mimeType: String, name: String) {
        binding.progressBar.visibility = View.VISIBLE
        try {
            val content = withContext(Dispatchers.IO) {
                val uri = Uri.parse(uriString)
                when {
                    FileUtils.isText(mimeType) -> readTextFile(uri)
                    FileUtils.isWord(mimeType) -> readDocxFile(uri)
                    FileUtils.isExcel(mimeType) -> readXlsxFile(uri)
                    FileUtils.isPpt(mimeType) -> readPptxFile(uri)
                    else -> readTextFile(uri)
                }
            }
            binding.tvContent.text = content
            addToRecent(uriString, name, mimeType)
        } catch (e: Exception) {
            Timber.e(e)
            Toast.makeText(this, "Error reading file: ${e.message}", Toast.LENGTH_LONG).show()
        }
        binding.progressBar.visibility = View.GONE
    }

    private fun readTextFile(uri: Uri): String {
        val path = uri.path?.removePrefix("file://") ?: ""
        return if (path.isNotEmpty() && File(path).exists()) {
            File(path).readText()
        } else {
            contentResolver.openInputStream(uri)?.bufferedReader()?.readText() ?: "Could not read file"
        }
    }

    private fun readDocxFile(uri: Uri): String {
        val sb = StringBuilder()
        sb.appendLine("=== DOCUMENT CONTENT ===\n")
        try {
            val inputStream = openInputStream(uri) ?: return "Cannot open file"
            val zip = ZipInputStream(inputStream)
            var entry = zip.nextEntry
            while (entry != null) {
                if (entry.name == "word/document.xml") {
                    val xmlContent = zip.readBytes().toString(Charsets.UTF_8)
                    sb.append(parseDocxXml(xmlContent))
                    break
                }
                entry = zip.nextEntry
            }
            zip.close()
        } catch (e: Exception) {
            sb.appendLine("Error reading DOCX: ${e.message}")
        }
        return sb.toString()
    }

    private fun parseDocxXml(xml: String): String {
        val sb = StringBuilder()
        var i = 0
        while (i < xml.length) {
            if (xml.startsWith("<w:p", i) && !xml.startsWith("<w:pPr", i)) {
                sb.append("\n")
            } else if (xml.startsWith("<w:t", i)) {
                val start = xml.indexOf('>', i) + 1
                val end = xml.indexOf("</w:t>", start)
                if (start > 0 && end > start) {
                    sb.append(xml.substring(start, end)
                        .replace("&amp;", "&")
                        .replace("&lt;", "<")
                        .replace("&gt;", ">")
                        .replace("&apos;", "'")
                        .replace("&quot;", "\""))
                    i = end
                }
            }
            i++
        }
        return sb.toString().trim()
    }

    private fun readXlsxFile(uri: Uri): String {
        val sb = StringBuilder()
        sb.appendLine("=== SPREADSHEET CONTENT ===\n")
        try {
            val inputStream = openInputStream(uri) ?: return "Cannot open file"
            val sharedStrings = mutableListOf<String>()
            val bytesMap = mutableMapOf<String, ByteArray>()
            val zip = ZipInputStream(inputStream)
            var entry = zip.nextEntry
            while (entry != null) {
                if (entry.name.contains("sharedStrings") || entry.name.contains("sheet")) {
                    bytesMap[entry.name] = zip.readBytes()
                }
                entry = zip.nextEntry
            }
            zip.close()

            bytesMap["xl/sharedStrings.xml"]?.let { bytes ->
                "<t[^>]*>([^<]*)</t>".toRegex()
                    .findAll(bytes.toString(Charsets.UTF_8))
                    .forEach { sharedStrings.add(it.groupValues[1]) }
            }

            bytesMap["xl/worksheets/sheet1.xml"]?.let { bytes ->
                val xml = bytes.toString(Charsets.UTF_8)
                val rowRegex = "<row[^>]*>(.*?)</row>".toRegex(RegexOption.DOT_MATCHES_ALL)
                val cellRegex = "<c[^>]*(?:t=\"([^\"]*)\")[^>]*>.*?<v>([^<]*)</v>".toRegex(RegexOption.DOT_MATCHES_ALL)
                val cellRegex2 = "<c[^>]*>.*?<v>([^<]*)</v>".toRegex(RegexOption.DOT_MATCHES_ALL)

                rowRegex.findAll(xml).forEach { rowMatch ->
                    val rowContent = rowMatch.groupValues[1]
                    val cells = mutableListOf<String>()
                    cellRegex.findAll(rowContent).forEach { m ->
                        val type = m.groupValues[1]
                        val value = m.groupValues[2]
                        cells.add(if (type == "s") sharedStrings.getOrElse(value.toIntOrNull() ?: -1) { value } else value)
                    }
                    if (cells.isEmpty()) {
                        cellRegex2.findAll(rowContent).forEach { cells.add(it.groupValues[1]) }
                    }
                    if (cells.isNotEmpty()) sb.appendLine(cells.joinToString("\t|\t"))
                }
            }
        } catch (e: Exception) {
            sb.appendLine("Error reading XLSX: ${e.message}")
        }
        return sb.toString()
    }

    private fun readPptxFile(uri: Uri): String {
        val sb = StringBuilder()
        sb.appendLine("=== PRESENTATION CONTENT ===\n")
        try {
            val inputStream = openInputStream(uri) ?: return "Cannot open file"
            val zip = ZipInputStream(inputStream)
            var slideNum = 1
            var entry = zip.nextEntry
            while (entry != null) {
                if (entry.name.startsWith("ppt/slides/slide") && entry.name.endsWith(".xml")) {
                    val xml = zip.readBytes().toString(Charsets.UTF_8)
                    sb.appendLine("--- Slide $slideNum ---")
                    "<a:t>([^<]*)</a:t>".toRegex().findAll(xml).forEach { match ->
                        val text = match.groupValues[1].trim()
                        if (text.isNotEmpty()) sb.appendLine(text)
                    }
                    sb.appendLine()
                    slideNum++
                }
                entry = zip.nextEntry
            }
            zip.close()
        } catch (e: Exception) {
            sb.appendLine("Error reading PPTX: ${e.message}")
        }
        return sb.toString()
    }

    private fun openInputStream(uri: Uri) =
        uri.path?.removePrefix("file://")?.let { path ->
            if (path.isNotEmpty() && File(path).exists()) File(path).inputStream()
            else contentResolver.openInputStream(uri)
        } ?: contentResolver.openInputStream(uri)

    private fun addToRecent(uriString: String, name: String, mimeType: String) {
        val path = Uri.parse(uriString).path?.removePrefix("file://") ?: uriString
        lifecycleScope.launch {
            repository.addToRecent(RecentDocument(
                path = path,
                name = name,
                mimeType = mimeType,
                size = try { File(path).length() } catch (e: Exception) { 0L }
            ))
        }
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        if (item.itemId == android.R.id.home) { finish(); return true }
        return super.onOptionsItemSelected(item)
    }
}
