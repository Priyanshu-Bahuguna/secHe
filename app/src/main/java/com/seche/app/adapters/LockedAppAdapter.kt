package com.seche.app.adapters

import android.content.pm.PackageManager
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.seche.app.databinding.ItemLockedAppBinding
import com.seche.app.db.LockedApp

class LockedAppAdapter(
    private val pm: PackageManager,
    private val onRemove: (String) -> Unit
) : ListAdapter<LockedApp, LockedAppAdapter.VH>(DIFF) {

    companion object {
        val DIFF = object : DiffUtil.ItemCallback<LockedApp>() {
            override fun areItemsTheSame(a: LockedApp, b: LockedApp) = a.packageName == b.packageName
            override fun areContentsTheSame(a: LockedApp, b: LockedApp) = a == b
        }
    }

    inner class VH(val binding: ItemLockedAppBinding) : RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) = VH(
        ItemLockedAppBinding.inflate(LayoutInflater.from(parent.context), parent, false)
    )

    override fun onBindViewHolder(holder: VH, position: Int) {
        val app = getItem(position)
        holder.binding.tvAppName.text = app.appName
        holder.binding.tvPackageName.text = app.packageName
        try {
            holder.binding.ivAppIcon.setImageDrawable(pm.getApplicationIcon(app.packageName))
        } catch (e: PackageManager.NameNotFoundException) {
            holder.binding.ivAppIcon.setImageResource(android.R.drawable.sym_def_app_icon)
        }
        holder.binding.ivLockIcon.setOnClickListener { onRemove(app.packageName) }
    }
}
