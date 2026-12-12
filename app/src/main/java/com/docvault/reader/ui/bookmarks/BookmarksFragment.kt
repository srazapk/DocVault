package com.docvault.reader.ui.bookmarks

import android.content.Intent
import android.os.Bundle
import android.view.*
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.recyclerview.widget.LinearLayoutManager
import com.docvault.reader.adapter.BookmarkAdapter
import com.docvault.reader.data.db.entity.Bookmark
import com.docvault.reader.databinding.FragmentBookmarksBinding
import com.docvault.reader.ui.viewer.PdfViewerActivity

class BookmarksFragment : Fragment() {

    private var _binding: FragmentBookmarksBinding? = null
    private val binding get() = _binding!!
    private val viewModel: BookmarksViewModel by viewModels()
    private lateinit var adapter: BookmarkAdapter

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentBookmarksBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        setupRecyclerView()
        observeViewModel()
    }

    private fun setupRecyclerView() {
        adapter = BookmarkAdapter(
            onItemClick = { openBookmark(it) },
            onDeleteClick = { viewModel.deleteBookmark(it) }
        )
        binding.recyclerView.apply {
            this.adapter = this@BookmarksFragment.adapter
            layoutManager = LinearLayoutManager(requireContext())
        }
    }

    private fun observeViewModel() {
        viewModel.allBookmarks.observe(viewLifecycleOwner) { bookmarks ->
            adapter.submitList(bookmarks)
            binding.emptyState.isVisible = bookmarks.isEmpty()
        }
    }

    private fun openBookmark(bookmark: Bookmark) {
        startActivity(Intent(requireContext(), PdfViewerActivity::class.java).apply {
            putExtra(PdfViewerActivity.EXTRA_URI, "file://${bookmark.documentPath}")
            putExtra(PdfViewerActivity.EXTRA_TITLE, bookmark.documentName)
            putExtra(PdfViewerActivity.EXTRA_START_PAGE, bookmark.page)
        })
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
