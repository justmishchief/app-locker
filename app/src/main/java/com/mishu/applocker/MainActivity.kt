package com.mishu.applocker

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import android.text.InputType
import android.widget.*

class MainActivity : Activity() {
    override fun onResume() {
        super.onResume()
        when {
            !Store.hasSecret(this) -> setup()
            !Store.mainOpen -> startActivity(Intent(this, LockActivity::class.java).putExtra("pkg", packageName))
            else -> appList()
        }
    }

    override fun onStop() { super.onStop(); Store.mainOpen = false }

    private fun column() = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(48, 96, 48, 48)
        fitsSystemWindows = true
    }

    private fun field(label: String) = EditText(this).apply {
        hint = label
        inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD
    }

    private fun setup() {
        val first = field("New PIN or password (min 4)")
        val second = field("Type it again")
        val save = Button(this).apply { text = "Save" }
        save.setOnClickListener {
            val s = first.text.toString()
            if (s.length < 4 || s != second.text.toString()) second.error = "Too short or not matching"
            else { Store.save(this, s); Store.mainOpen = true; appList() }
        }
        setContentView(column().apply { addView(first); addView(second); addView(save) })
    }

    private fun appList() {
        val apps = packageManager
            .queryIntentActivities(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER), 0)
            .map { it.activityInfo.packageName to it.loadLabel(packageManager).toString() }
            .filter { it.first != packageName }
            .distinctBy { it.first }
            .sortedBy { it.second.lowercase() }
        val chosen = Store.locked(this).toMutableSet()
        val enable = Button(this).apply { text = "1. Turn on the lock service" }
        enable.setOnClickListener { startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) }
        val all = Button(this).apply { text = "2. Lock all apps" }
        all.setOnClickListener { Store.setLocked(this, apps.map { it.first }.toSet()); appList() }
        val list = column()
        list.addView(enable)
        list.addView(all)
        apps.forEach { (pkg, name) ->
            list.addView(Switch(this).apply {
                text = name
                isChecked = pkg in chosen
                setPadding(0, 32, 0, 32)
                setOnCheckedChangeListener { _, on ->
                    if (on) chosen.add(pkg) else chosen.remove(pkg)
                    Store.setLocked(context, chosen)
                }
            })
        }
        setContentView(ScrollView(this).apply { addView(list) })
    }
}
