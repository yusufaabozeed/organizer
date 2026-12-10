package com.example.smartorganizer

import android.app.AlertDialog
import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import android.text.Editable
import android.text.TextWatcher
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.chip.Chip
import com.google.android.material.chip.ChipGroup

class MainActivity : AppCompatActivity() {

    private var allApps: List<AppEntry> = emptyList()
    private val displayedApps = mutableListOf<AppEntry>()
    private lateinit var adapter: AppGridAdapter
    private lateinit var tvSummary: TextView
    private var selectedCategory: AppCategory? = null
    private var searchQuery: String = ""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        tvSummary = findViewById(R.id.tvOrganizerSummary)
        val etSearch: EditText = findViewById(R.id.etSearchApps)
        val chipGroup: ChipGroup = findViewById(R.id.chipGroupCategories)
        val rvApps: RecyclerView = findViewById(R.id.rvAppsGrid)

        rvApps.layoutManager = GridLayoutManager(this, 4)
        adapter = AppGridAdapter(
            apps = displayedApps,
            onClick = { app -> launchApp(app) },
            onLongClick = { app -> showMoveCategoryDialog(app) }
        )
        rvApps.adapter = adapter

        findViewById<Button>(R.id.btnSetDefaultHome).setOnClickListener {
            try {
                startActivity(Intent(Settings.ACTION_HOME_SETTINGS))
            } catch (_: Exception) {
                Toast.makeText(this, "افتح الإعدادات > التطبيقات الافتراضية > الشاشة الرئيسية", Toast.LENGTH_LONG).show()
            }
        }

        findViewById<Button>(R.id.btnResetSort).setOnClickListener {
            AppCategorizer.clearAllOverrides(this)
            reloadApps()
            Toast.makeText(this, "تمت إعادة الفرز التلقائي ✓", Toast.LENGTH_SHORT).show()
        }

        setupCategoryChips(chipGroup)

        etSearch.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                searchQuery = s?.toString()?.trim()?.lowercase() ?: ""
                applyFilters()
            }
            override fun afterTextChanged(s: Editable?) {}
        })

        reloadApps()
    }

    override fun onResume() {
        super.onResume()
        reloadApps()
    }

    private fun setupCategoryChips(chipGroup: ChipGroup) {
        chipGroup.removeAllViews()
        val allChip = Chip(this).apply {
            text = "الكل"
            isCheckable = true
            isChecked = true
            setOnClickListener {
                selectedCategory = null
                applyFilters()
            }
        }
        chipGroup.addView(allChip)

        for (cat in AppCategory.values()) {
            val chip = Chip(this).apply {
                text = cat.titleAr
                isCheckable = true
                setOnClickListener {
                    selectedCategory = cat
                    applyFilters()
                }
            }
            chipGroup.addView(chip)
        }
    }

    private fun reloadApps() {
        allApps = AppCategorizer.loadAndCategorizeApps(this)
        applyFilters()
    }

    private fun applyFilters() {
        displayedApps.clear()
        val filtered = allApps.filter { app ->
            val matchCat = selectedCategory == null || app.category == selectedCategory
            val matchSearch = searchQuery.isEmpty() || app.label.lowercase().contains(searchQuery)
            matchCat && matchSearch
        }
        displayedApps.addAll(filtered)
        adapter.notifyDataSetChanged()

        val catLabel = selectedCategory?.titleAr ?: "كل التطبيقات"
        tvSummary.text = "$catLabel: ${displayedApps.size} تطبيق (اضغط مطولاً لنقل أي تطبيق)"
    }

    private fun launchApp(app: AppEntry) {
        val launchIntent = packageManager.getLaunchIntentForPackage(app.packageName)
        if (launchIntent != null) {
            startActivity(launchIntent)
        } else {
            Toast.makeText(this, "تعذر فتح ${app.label}", Toast.LENGTH_SHORT).show()
        }
    }

    private fun showMoveCategoryDialog(app: AppEntry) {
        val categories = AppCategory.values()
        val titles = categories.map { it.titleAr }.toTypedArray()
        AlertDialog.Builder(this)
            .setTitle("نقل "${app.label}" إلى قسم:")
            .setItems(titles) { _, which ->
                val chosen = categories[which]
                app.category = chosen
                AppCategorizer.saveCategoryOverride(this, app.packageName, chosen)
                applyFilters()
                Toast.makeText(this, "تم النقل إلى ${chosen.titleAr}", Toast.LENGTH_SHORT).show()
            }
            .setNegativeButton("إلغاء", null)
            .show()
    }
}
