package com.docvault.reader.adapter

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.docvault.reader.databinding.ItemRecentBinding
import com.docvault.reader.data.db.entity.RecentDocument
import com.docvault.reader.utils.FileUtils

class RecentDocAdapter(
    private val onItemClick: (RecentDocument) -> Unit,
    private val onFavoriteClick: (RecentDocument) -> Unit,
    private val onDeleteClick: (RecentDocument) -> Unit
) : ListAdapter<RecentDocument, RecentDocAdapter.RecentViewHolder>(DiffCallback()) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecentViewHolder {
        val binding = ItemRecentBinding.inflate(
            LayoutInflater.from(parent.context), parent, false
        )
        return RecentViewHolder(binding)
    }

    override fun onBindViewHolder(holder: RecentViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    inner class RecentViewHolder(
        private val binding: ItemRecentBinding
    ) : RecyclerView.ViewHolder(binding.root) {

        fun bind(doc: RecentDocument) {
            with(binding) {
                tvFileName.text = doc.name
                tvFileSize.text = FileUtils.formatFileSize(doc.size)
                tvLastOpened.text = FileUtils.formatDateTime(doc.lastOpened)
                tvFileExt.text = doc.name.substringAfterLast('.', "?").uppercase()

                if (doc.totalPages > 0) {
                    tvProgress.text = "${doc.lastPage + 1}/${doc.totalPages}"
                    progressBar.max = doc.totalPages
                    progressBar.progress = doc.lastPage + 1
                } else {
                    tvProgress.text = ""
                    progressBar.progress = 0
                }

                val color = FileUtils.getFileTypeColor(doc.mimeType)
                ivFileIcon.setColorFilter(color)
                tvFileExt.setBackgroundColor(color)
                viewColorBar.setBackgroundColor(color)

                btnFavorite.setImageResource(
                    if (doc.isFavorite) android.R.drawable.btn_star_big_on
                    else android.R.drawable.btn_star_big_off
                )

                root.setOnClickListener { onItemClick(doc) }
                btnFavorite.setOnClickListener { onFavoriteClick(doc) }
                btnDelete.setOnClickListener { onDeleteClick(doc) }
            }
        }
    }

    class DiffCallback : DiffUtil.ItemCallback<RecentDocument>() {
        override fun areItemsTheSame(a: RecentDocument, b: RecentDocument) = a.path == b.path
        override fun areContentsTheSame(a: RecentDocument, b: RecentDocument) = a == b
    }
}
