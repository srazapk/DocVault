package com.docvault.reader.ui.recent

import android.content.Intent
import android.os.Bundle
import android.view.*
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.recyclerview.widget.LinearLayoutManager
import com.docvault.reader.R
import com.docvault.reader.adapter.RecentDocAdapter
import com.docvault.reader.data.db.entity.RecentDocument
import com.docvault.reader.databinding.FragmentRecentBinding
import com.docvault.reader.ui.viewer.ImageViewerActivity
import com.docvault.reader.ui.viewer.PdfViewerActivity
import com.docvault.reader.ui.viewer.TextViewerActivity
import com.docvault.reader.utils.FileUtils
import com.google.android.material.dialog.MaterialAlertDialogBuilder

class RecentFragment : Fragment() {

    private var _binding: FragmentRecentBinding? = null
    private val binding get() = _binding!!
    private val viewModel: RecentViewModel by viewModels()
    private lateinit var adapter: RecentDocAdapter

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentRecentBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        setupToolbar()
        setupRecyclerView()
        observeViewModel()
    }

    private fun setupToolbar() {
        binding.toolbar.inflateMenu(R.menu.menu_recent)
        binding.toolbar.setOnMenuItemClickListener { item ->
            when (item.itemId) {
                R.id.action_clear_all -> {
                    MaterialAlertDialogBuilder(requireContext())
                        .setTitle("Clear History")
                        .setMessage("Remove all recent documents?")
                        .setPositiveButton("Clear") { _, _ -> viewModel.clearAllRecent() }
                        .setNegativeButton("Cancel", null)
                        .show()
                    true
                }
                R.id.action_favorites -> {
                    viewModel.toggleFavoritesFilter()
                    true
                }
                else -> false
            }
        }
    }

    private fun setupRecyclerView() {
        adapter = RecentDocAdapter(
            onItemClick = { openDocument(it) },
            onFavoriteClick = { viewModel.toggleFavorite(it) },
            onDeleteClick = { viewModel.removeFromRecent(it) }
        )
        binding.recyclerView.apply {
            this.adapter = this@RecentFragment.adapter
            layoutManager = LinearLayoutManager(requireContext())
            setHasFixedSize(true)
        }
    }

    private fun observeViewModel() {
        viewModel.showFavoritesOnly.observe(viewLifecycleOwner) { favOnly ->
            binding.toolbar.title = if (favOnly) "Favorites" else "Recent"
            if (favOnly) {
                viewModel.favoriteDocuments.observe(viewLifecycleOwner) { docs ->
                    adapter.submitList(docs)
                    binding.emptyState.isVisible = docs.isEmpty()
                    binding.tvEmptyMessage.text = "No favorites yet\nTap ★ on a document to favorite it"
                }
            } else {
                viewModel.recentDocuments.observe(viewLifecycleOwner) { docs ->
                    adapter.submitList(docs)
                    binding.emptyState.isVisible = docs.isEmpty()
                    binding.tvEmptyMessage.text = "No recent documents\nOpen files to see them here"
                }
            }
        }
    }

    private fun openDocument(doc: RecentDocument) {
        val uriString = "file://${doc.path}"
        when {
            FileUtils.isPdf(doc.mimeType) -> {
                startActivity(Intent(requireContext(), PdfViewerActivity::class.java).apply {
                    putExtra(PdfViewerActivity.EXTRA_URI, uriString)
                    putExtra(PdfViewerActivity.EXTRA_TITLE, doc.name)
                    putExtra(PdfViewerActivity.EXTRA_START_PAGE, doc.lastPage)
                })
            }
            FileUtils.isImage(doc.mimeType) -> {
                startActivity(Intent(requireContext(), ImageViewerActivity::class.java).apply {
                    putExtra(ImageViewerActivity.EXTRA_URI, uriString)
                    putExtra(ImageViewerActivity.EXTRA_TITLE, doc.name)
                })
            }
            else -> {
                startActivity(Intent(requireContext(), TextViewerActivity::class.java).apply {
                    putExtra(TextViewerActivity.EXTRA_URI, uriString)
                    putExtra(TextViewerActivity.EXTRA_TITLE, doc.name)
                    putExtra(TextViewerActivity.EXTRA_MIME, doc.mimeType)
                })
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
