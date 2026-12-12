package com.docvault.reader.adapter

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.docvault.reader.R
import com.docvault.reader.databinding.ItemDocumentBinding
import com.docvault.reader.utils.FileUtils

class DocumentAdapter(
    private val onItemClick: (FileUtils.DocumentFile) -> Unit,
    private val onItemLongClick: (FileUtils.DocumentFile) -> Boolean = { false }
) : ListAdapter<FileUtils.DocumentFile, DocumentAdapter.DocumentViewHolder>(DiffCallback()) {

    private var isGridMode = false

    fun setGridMode(grid: Boolean) {
        isGridMode = grid
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): DocumentViewHolder {
        val binding = ItemDocumentBinding.inflate(
            LayoutInflater.from(parent.context), parent, false
        )
        return DocumentViewHolder(binding)
    }

    override fun onBindViewHolder(holder: DocumentViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    inner class DocumentViewHolder(
        private val binding: ItemDocumentBinding
    ) : RecyclerView.ViewHolder(binding.root) {

        fun bind(doc: FileUtils.DocumentFile) {
            with(binding) {
                tvFileName.text = doc.name
                tvFileSize.text = FileUtils.formatFileSize(doc.size)
                tvFileDate.text = FileUtils.formatDate(doc.lastModified)
                tvFileExt.text = doc.name.substringAfterLast('.', "?").uppercase()

                val color = FileUtils.getFileTypeColor(doc.mimeType)
                ivFileType.setColorFilter(color)
                tvFileExt.setBackgroundColor(color)
                viewColorBar.setBackgroundColor(color)

                root.setOnClickListener { onItemClick(doc) }
                root.setOnLongClickListener { onItemLongClick(doc) }
            }
        }
    }

    class DiffCallback : DiffUtil.ItemCallback<FileUtils.DocumentFile>() {
        override fun areItemsTheSame(a: FileUtils.DocumentFile, b: FileUtils.DocumentFile) = a.path == b.path
        override fun areContentsTheSame(a: FileUtils.DocumentFile, b: FileUtils.DocumentFile) = a == b
    }
}
