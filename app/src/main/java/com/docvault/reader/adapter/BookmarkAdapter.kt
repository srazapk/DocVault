package com.docvault.reader.adapter

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.docvault.reader.databinding.ItemBookmarkBinding
import com.docvault.reader.data.db.entity.Bookmark
import com.docvault.reader.utils.FileUtils

class BookmarkAdapter(
    private val onItemClick: (Bookmark) -> Unit,
    private val onDeleteClick: (Bookmark) -> Unit
) : ListAdapter<Bookmark, BookmarkAdapter.BookmarkViewHolder>(DiffCallback()) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): BookmarkViewHolder {
        val binding = ItemBookmarkBinding.inflate(
            LayoutInflater.from(parent.context), parent, false
        )
        return BookmarkViewHolder(binding)
    }

    override fun onBindViewHolder(holder: BookmarkViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    inner class BookmarkViewHolder(
        private val binding: ItemBookmarkBinding
    ) : RecyclerView.ViewHolder(binding.root) {

        fun bind(bookmark: Bookmark) {
            with(binding) {
                tvBookmarkLabel.text = bookmark.label.ifEmpty { "Page ${bookmark.page + 1}" }
                tvDocName.text = bookmark.documentName
                tvPageNumber.text = "Page ${bookmark.page + 1}"
                tvDate.text = FileUtils.formatDateTime(bookmark.createdAt)

                root.setOnClickListener { onItemClick(bookmark) }
                btnDelete.setOnClickListener { onDeleteClick(bookmark) }
            }
        }
    }

    class DiffCallback : DiffUtil.ItemCallback<Bookmark>() {
        override fun areItemsTheSame(a: Bookmark, b: Bookmark) = a.id == b.id
        override fun areContentsTheSame(a: Bookmark, b: Bookmark) = a == b
    }
}
