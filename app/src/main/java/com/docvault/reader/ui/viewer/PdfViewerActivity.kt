package com.docvault.reader.ui.viewer

import android.content.Intent
import android.graphics.Color
import android.net.Uri
import android.os.Bundle
import android.view.*
import android.widget.EditText
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.isVisible
import androidx.lifecycle.lifecycleScope
import com.docvault.reader.R
import com.docvault.reader.data.db.entity.Bookmark
import com.docvault.reader.data.db.entity.RecentDocument
import com.docvault.reader.data.repository.DocumentRepository
import com.docvault.reader.databinding.ActivityPdfViewerBinding
import com.docvault.reader.model.Annotation
import com.docvault.reader.model.AnnotationType
import com.docvault.reader.utils.FileUtils
import com.docvault.reader.utils.PreferencesManager
import com.github.barteksc.pdfviewer.listener.*
import com.github.barteksc.pdfviewer.scroll.DefaultScrollHandle
import com.github.barteksc.pdfviewer.util.FitPolicy
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import timber.log.Timber
import java.io.File

class PdfViewerActivity : AppCompatActivity() {

    companion object {
        const val EXTRA_URI = "extra_uri"
        const val EXTRA_TITLE = "extra_title"
        const val EXTRA_START_PAGE = "extra_start_page"
    }

    private lateinit var binding: ActivityPdfViewerBinding
    private lateinit var repository: DocumentRepository
    private lateinit var prefs: PreferencesManager
    private val gson = Gson()

    private var currentPage = 0
    private var totalPages = 0
    private var documentPath = ""
    private var documentTitle = ""
    private var uriString = ""
    private var isEditMode = false
    private var isNightMode = false
    private var annotations = mutableListOf<Annotation>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityPdfViewerBinding.inflate(layoutInflater)
        setContentView(binding.root)

        repository = DocumentRepository(this)
        prefs = PreferencesManager(this)

        uriString = intent.getStringExtra(EXTRA_URI) ?: run { finish(); return }
        documentTitle = intent.getStringExtra(EXTRA_TITLE) ?: "Document"
        val startPage = intent.getIntExtra(EXTRA_START_PAGE, 0)

        setupToolbar()
        setupAnnotationTools()
        loadAnnotations()
        loadPdf(startPage)
        addToRecent()
    }

    private fun setupToolbar() {
        setSupportActionBar(binding.toolbar)
        supportActionBar?.apply {
            setDisplayHomeAsUpEnabled(true)
            title = documentTitle
        }
    }

    override fun onCreateOptionsMenu(menu: Menu): Boolean {
        menuInflater.inflate(R.menu.menu_pdf_viewer, menu)
        return true
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        return when (item.itemId) {
            android.R.id.home -> { finish(); true }
            R.id.action_edit -> { toggleEditMode(); true }
            R.id.action_bookmark -> { addBookmark(); true }
            R.id.action_night -> { toggleNightMode(); true }
            R.id.action_share -> { shareDocument(); true }
            R.id.action_goto_page -> { showGoToPageDialog(); true }
            R.id.action_save_annotations -> { saveAnnotationsToPdf(); true }
            else -> super.onOptionsItemSelected(item)
        }
    }

    private fun loadPdf(startPage: Int) {
        try {
            val uri = Uri.parse(uriString)
            val pdfViewerConfig = binding.pdfView.apply {
                val config = if (uriString.startsWith("file://")) {
                    val file = File(uri.path ?: return)
                    documentPath = file.absolutePath
                    fromFile(file)
                } else {
                    fromUri(uri)
                }
                config
                    .defaultPage(startPage)
                    .enableSwipe(true)
                    .swipeHorizontal(false)
                    .enableDoubletap(true)
                    .enableAnnotationRendering(true)
                    .scrollHandle(DefaultScrollHandle(this@PdfViewerActivity))
                    .spacing(4)
                    .pageFitPolicy(FitPolicy.WIDTH)
                    .nightMode(isNightMode)
                    .onLoad { totalPages ->
                        this@PdfViewerActivity.totalPages = totalPages
                        updatePageCounter()
                        binding.progressBar.isVisible = false
                    }
                    .onPageChange { page, _ ->
                        this@PdfViewerActivity.currentPage = page
                        updatePageCounter()
                        updateAnnotationOverlay()
                        saveProgress()
                    }
                    .onError { error ->
                        Timber.e(error)
                        Toast.makeText(this@PdfViewerActivity, "Error loading PDF: ${error.message}", Toast.LENGTH_LONG).show()
                        binding.progressBar.isVisible = false
                    }
                    .onTap { return@onTap false }
                    .load()
            }
        } catch (e: Exception) {
            Timber.e(e)
            Toast.makeText(this, "Cannot open this PDF", Toast.LENGTH_SHORT).show()
            finish()
        }
    }

    private fun setupAnnotationTools() {
        binding.annotationToolbar.isVisible = false

        binding.btnHighlight.setOnClickListener { setAnnotationTool(AnnotationType.HIGHLIGHT, Color.YELLOW) }
        binding.btnUnderline.setOnClickListener { setAnnotationTool(AnnotationType.UNDERLINE, Color.BLUE) }
        binding.btnStrikethrough.setOnClickListener { setAnnotationTool(AnnotationType.STRIKETHROUGH, Color.RED) }
        binding.btnDraw.setOnClickListener { setAnnotationTool(AnnotationType.FREEHAND, Color.BLACK) }
        binding.btnRectangle.setOnClickListener { setAnnotationTool(AnnotationType.RECTANGLE, Color.RED) }
        binding.btnNote.setOnClickListener { setAnnotationTool(AnnotationType.TEXT_NOTE, 0xFF4CAF50.toInt()) }
        binding.btnColorPicker.setOnClickListener { showColorPicker() }
        binding.btnClearTool.setOnClickListener {
            setAnnotationTool(AnnotationType.NONE, Color.TRANSPARENT)
            updateToolButtonStates(null)
        }
        binding.btnUndoAnnotation.setOnClickListener {
            if (annotations.isNotEmpty()) {
                val lastOnPage = annotations.indexOfLast { it.page == currentPage }
                if (lastOnPage != -1) {
                    annotations.removeAt(lastOnPage)
                    updateAnnotationOverlay()
                    saveAnnotationsToFile()
                }
            }
        }

        binding.annotationOverlay.onAnnotationAdded = { annotation ->
            annotations.add(annotation)
            saveAnnotationsToFile()
        }
    }

    private fun setAnnotationTool(type: AnnotationType, color: Int) {
        binding.annotationOverlay.currentTool = type
        binding.annotationOverlay.currentColor = color
        binding.annotationOverlay.currentPage = currentPage
        updateToolButtonStates(type)
    }

    private fun updateToolButtonStates(active: AnnotationType?) {
        val tools = mapOf(
            AnnotationType.HIGHLIGHT to binding.btnHighlight,
            AnnotationType.UNDERLINE to binding.btnUnderline,
            AnnotationType.STRIKETHROUGH to binding.btnStrikethrough,
            AnnotationType.FREEHAND to binding.btnDraw,
            AnnotationType.RECTANGLE to binding.btnRectangle,
            AnnotationType.TEXT_NOTE to binding.btnNote
        )
        tools.forEach { (type, btn) ->
            btn.isSelected = type == active
            btn.alpha = if (type == active) 1f else 0.6f
        }
    }

    private fun toggleEditMode() {
        isEditMode = !isEditMode
        binding.annotationToolbar.isVisible = isEditMode
        binding.annotationOverlay.isVisible = isEditMode
        if (!isEditMode) {
            setAnnotationTool(AnnotationType.NONE, Color.TRANSPARENT)
            saveAnnotationsToFile()
        }
        Toast.makeText(this, if (isEditMode) "Edit mode ON" else "Edit mode OFF", Toast.LENGTH_SHORT).show()
    }

    private fun toggleNightMode() {
        isNightMode = !isNightMode
        val startPage = currentPage
        loadPdf(startPage)
    }

    private fun addBookmark() {
        val editText = EditText(this).apply {
            hint = "Bookmark label (optional)"
        }
        MaterialAlertDialogBuilder(this)
            .setTitle("Add Bookmark — Page ${currentPage + 1}")
            .setView(editText)
            .setPositiveButton("Save") { _, _ ->
                val label = editText.text.toString().ifEmpty { "Page ${currentPage + 1}" }
                lifecycleScope.launch {
                    repository.addBookmark(Bookmark(
                        documentPath = documentPath,
                        documentName = documentTitle,
                        page = currentPage,
                        label = label
                    ))
                    Toast.makeText(this@PdfViewerActivity, "Bookmark saved", Toast.LENGTH_SHORT).show()
                }
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun showGoToPageDialog() {
        val editText = EditText(this).apply {
            hint = "Page number (1-$totalPages)"
            inputType = android.text.InputType.TYPE_CLASS_NUMBER
        }
        MaterialAlertDialogBuilder(this)
            .setTitle("Go to Page")
            .setView(editText)
            .setPositiveButton("Go") { _, _ ->
                val page = editText.text.toString().toIntOrNull()?.minus(1) ?: return@setPositiveButton
                if (page in 0 until totalPages) {
                    binding.pdfView.jumpTo(page, true)
                }
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun shareDocument() {
        try {
            val shareUri: Uri = if (documentPath.isNotEmpty()) {
                androidx.core.content.FileProvider.getUriForFile(
                    this, "${packageName}.fileprovider", File(documentPath)
                )
            } else {
                val srcUri = Uri.parse(uriString)
                val name = documentTitle.ifEmpty { "document" }
                    .replace(Regex("[^a-zA-Z0-9._-]"), "_") + ".pdf"
                val cacheFile = File(cacheDir, name)
                contentResolver.openInputStream(srcUri)?.use { it.copyTo(cacheFile.outputStream()) }
                androidx.core.content.FileProvider.getUriForFile(
                    this, "${packageName}.fileprovider", cacheFile
                )
            }
            val mimeType = contentResolver.getType(Uri.parse(uriString)) ?: "application/pdf"
            startActivity(Intent.createChooser(
                Intent(Intent.ACTION_SEND).apply {
                    type = mimeType
                    putExtra(Intent.EXTRA_STREAM, shareUri)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                },
                "Share $documentTitle"
            ))
        } catch (e: Exception) {
            Toast.makeText(this, "Cannot share: ${e.message}", Toast.LENGTH_SHORT).show()
        }
    }

    private fun showColorPicker() {
        val colors = arrayOf("Yellow", "Red", "Green", "Blue", "Black", "Orange", "Purple")
        val colorValues = intArrayOf(Color.YELLOW, Color.RED, Color.GREEN, Color.BLUE, Color.BLACK, 0xFFFF6D00.toInt(), 0xFF7B1FA2.toInt())
        MaterialAlertDialogBuilder(this)
            .setTitle("Pick Color")
            .setItems(colors) { _, i ->
                binding.annotationOverlay.currentColor = colorValues[i]
            }
            .show()
    }

    private fun updatePageCounter() {
        binding.tvPageCounter.text = "${currentPage + 1} / $totalPages"
        supportActionBar?.subtitle = "Page ${currentPage + 1} of $totalPages"
    }

    private fun updateAnnotationOverlay() {
        binding.annotationOverlay.currentPage = currentPage
        binding.annotationOverlay.setAnnotations(annotations)
    }

    private fun loadAnnotations() {
        if (documentPath.isEmpty()) return
        val annotFile = File("$documentPath.annot.json")
        if (annotFile.exists()) {
            try {
                val type = object : TypeToken<List<Annotation>>() {}.type
                val loaded: List<Annotation> = gson.fromJson(annotFile.readText(), type)
                annotations.addAll(loaded)
            } catch (e: Exception) {
                Timber.e(e, "Error loading annotations")
            }
        }
    }

    private fun saveAnnotationsToFile() {
        if (documentPath.isEmpty()) return
        try {
            val annotFile = File("$documentPath.annot.json")
            annotFile.writeText(gson.toJson(annotations))
        } catch (e: Exception) {
            Timber.e(e, "Error saving annotations")
        }
    }

    private fun saveAnnotationsToPdf() {
        if (documentPath.isEmpty() || annotations.isEmpty()) {
            Toast.makeText(this, "No annotations to save", Toast.LENGTH_SHORT).show()
            return
        }
        Toast.makeText(this, "Annotations saved to file", Toast.LENGTH_SHORT).show()
        saveAnnotationsToFile()
    }

    private fun addToRecent() {
        if (documentPath.isEmpty()) return
        lifecycleScope.launch {
            repository.addToRecent(RecentDocument(
                path = documentPath,
                name = documentTitle,
                mimeType = "application/pdf",
                size = File(documentPath).length(),
                lastPage = 0
            ))
        }
    }

    private fun saveProgress() {
        if (documentPath.isEmpty()) return
        lifecycleScope.launch {
            repository.updateLastPage(documentPath, currentPage)
        }
    }

    override fun onPause() {
        super.onPause()
        saveProgress()
        saveAnnotationsToFile()
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) {
            window.decorView.systemUiVisibility = View.SYSTEM_UI_FLAG_LAYOUT_STABLE
        }
    }
}
