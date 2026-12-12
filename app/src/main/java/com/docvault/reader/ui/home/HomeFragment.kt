package com.docvault.reader.ui.home

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.view.*
import androidx.appcompat.widget.SearchView
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.LinearLayoutManager
import com.docvault.reader.R
import com.docvault.reader.adapter.DocumentAdapter
import com.docvault.reader.data.db.entity.RecentDocument
import com.docvault.reader.data.repository.DocumentRepository
import com.docvault.reader.databinding.FragmentHomeBinding
import com.docvault.reader.ui.viewer.ImageViewerActivity
import com.docvault.reader.ui.viewer.PdfViewerActivity
import com.docvault.reader.ui.viewer.TextViewerActivity
import com.docvault.reader.utils.FileUtils
import com.docvault.reader.utils.PermissionUtils
import com.google.android.material.chip.Chip
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class HomeFragment : Fragment() {

    private var _binding: FragmentHomeBinding? = null
    private val binding get() = _binding!!
    private val viewModel: HomeViewModel by viewModels()
    private lateinit var documentAdapter: DocumentAdapter
    private lateinit var repository: DocumentRepository

    private val PICK_DOCUMENT = 100

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentHomeBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        repository = DocumentRepository(requireContext())
        setupToolbar()
        setupRecyclerView()
        setupChipFilters()
        setupFab()
        observeViewModel()
        checkPermissionAndLoad()
    }

    private fun setupToolbar() {
        binding.toolbar.inflateMenu(R.menu.menu_home)
        val searchItem = binding.toolbar.menu.findItem(R.id.action_search)
        val searchView = searchItem?.actionView as? SearchView
        searchView?.setOnQueryTextListener(object : SearchView.OnQueryTextListener {
            override fun onQueryTextSubmit(query: String?) = false
            override fun onQueryTextChange(query: String?): Boolean {
                viewModel.search(query ?: "")
                return true
            }
        })

        binding.toolbar.setOnMenuItemClickListener { item ->
            when (item.itemId) {
                R.id.action_sort_name -> { viewModel.setSortBy("name"); true }
                R.id.action_sort_date -> { viewModel.setSortBy("date"); true }
                R.id.action_sort_size -> { viewModel.setSortBy("size"); true }
                R.id.action_view_list -> { setListMode(false); true }
                R.id.action_view_grid -> { setListMode(true); true }
                R.id.action_refresh -> { viewModel.loadDocuments(); true }
                else -> false
            }
        }
    }

    private fun setListMode(grid: Boolean) {
        documentAdapter.setGridMode(grid)
        binding.recyclerView.layoutManager = if (grid) {
            GridLayoutManager(requireContext(), 2)
        } else {
            LinearLayoutManager(requireContext())
        }
    }

    private fun setupRecyclerView() {
        documentAdapter = DocumentAdapter(
            onItemClick = { openDocument(it) },
            onItemLongClick = { showDocumentOptions(it); true }
        )
        binding.recyclerView.apply {
            adapter = documentAdapter
            layoutManager = LinearLayoutManager(requireContext())
            setHasFixedSize(true)
        }
        binding.swipeRefresh.setOnRefreshListener {
            viewModel.loadDocuments()
        }
    }

    private fun setupChipFilters() {
        val filters = listOf(
            "all" to "All",
            "pdf" to "PDF",
            "word" to "Word",
            "excel" to "Excel",
            "ppt" to "PowerPoint",
            "image" to "Images",
            "text" to "Text"
        )
        filters.forEach { (key, label) ->
            val chip = Chip(requireContext()).apply {
                text = label
                isCheckable = true
                isChecked = key == "all"
                setOnCheckedChangeListener { _, checked ->
                    if (checked) viewModel.setFilter(key)
                }
            }
            binding.chipGroupFilter.addView(chip)
        }
    }

    private fun setupFab() {
        binding.fabOpenFile.setOnClickListener {
            val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
                addCategory(Intent.CATEGORY_OPENABLE)
                type = "*/*"
                putExtra(Intent.EXTRA_MIME_TYPES, FileUtils.SUPPORTED_MIME_TYPES)
            }
            startActivityForResult(intent, PICK_DOCUMENT)
        }
    }

    private fun observeViewModel() {
        viewModel.filteredDocuments.observe(viewLifecycleOwner) { docs ->
            documentAdapter.submitList(docs)
            binding.emptyState.isVisible = docs.isEmpty() && viewModel.isLoading.value == false
        }
        viewModel.isLoading.observe(viewLifecycleOwner) { loading ->
            binding.swipeRefresh.isRefreshing = loading
        }
    }

    private fun checkPermissionAndLoad() {
        if (PermissionUtils.hasStoragePermission(requireContext())) {
            viewModel.loadDocuments()
        } else {
            PermissionUtils.requestStoragePermission(requireActivity())
        }
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == PICK_DOCUMENT && resultCode == Activity.RESULT_OK) {
            data?.data?.let { uri ->
                requireContext().contentResolver.takePersistableUriPermission(
                    uri, Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
                val mimeType = requireContext().contentResolver.getType(uri) ?: return
                val name = FileUtils.getFileNameFromUri(requireContext(), uri)
                openDocumentByUri(uri.toString(), name, mimeType)
            }
        }
    }

    private fun openDocument(doc: FileUtils.DocumentFile) {
        openDocumentByUri("file://${doc.path}", doc.name, doc.mimeType)
        addToRecent(doc)
    }

    private fun openDocumentByUri(uriString: String, name: String, mimeType: String) {
        when {
            FileUtils.isPdf(mimeType) -> {
                startActivity(Intent(requireContext(), PdfViewerActivity::class.java).apply {
                    putExtra(PdfViewerActivity.EXTRA_URI, uriString)
                    putExtra(PdfViewerActivity.EXTRA_TITLE, name)
                })
            }
            FileUtils.isImage(mimeType) -> {
                startActivity(Intent(requireContext(), ImageViewerActivity::class.java).apply {
                    putExtra(ImageViewerActivity.EXTRA_URI, uriString)
                    putExtra(ImageViewerActivity.EXTRA_TITLE, name)
                })
            }
            else -> {
                startActivity(Intent(requireContext(), TextViewerActivity::class.java).apply {
                    putExtra(TextViewerActivity.EXTRA_URI, uriString)
                    putExtra(TextViewerActivity.EXTRA_TITLE, name)
                    putExtra(TextViewerActivity.EXTRA_MIME, mimeType)
                })
            }
        }
    }

    private fun addToRecent(doc: FileUtils.DocumentFile) {
        CoroutineScope(Dispatchers.IO).launch {
            repository.addToRecent(
                RecentDocument(
                    path = doc.path,
                    name = doc.name,
                    mimeType = doc.mimeType,
                    size = doc.size
                )
            )
        }
    }

    private fun showDocumentOptions(doc: FileUtils.DocumentFile) {
        // Show bottom sheet with options
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == PermissionUtils.REQUEST_STORAGE_PERMISSION) {
            viewModel.loadDocuments()
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
