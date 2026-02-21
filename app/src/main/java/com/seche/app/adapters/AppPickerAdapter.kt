package com.seche.app.adapters

import android.content.pm.PackageManager
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.seche.app.activities.AppPickerActivity.AppInfo
import com.seche.app.databinding.ItemAppPickerBinding

class AppPickerAdapter(
    private val pm: PackageManager,
    private val onToggle: (String, Boolean) -> Unit
) : ListAdapter<AppInfo, AppPickerAdapter.VH>(DIFF) {

    companion object {
        val DIFF = object : DiffUtil.ItemCallback<AppInfo>() {
            override fun areItemsTheSame(a: AppInfo, b: AppInfo) = a.packageName == b.packageName
            override fun areContentsTheSame(a: AppInfo, b: AppInfo) = a == b
        }
    }

    inner class VH(val binding: ItemAppPickerBinding) : RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) = VH(
        ItemAppPickerBinding.inflate(LayoutInflater.from(parent.context), parent, false)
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

        // Avoid triggering listener during bind
        holder.binding.toggleLock.setOnCheckedChangeListener(null)
        holder.binding.toggleLock.isChecked = app.isLocked
        holder.binding.toggleLock.setOnCheckedChangeListener { _, isChecked ->
            app.isLocked = isChecked
            onToggle(app.packageName, isChecked)
        }
    }
}
