package com.lumo.home

import android.app.Activity
import android.content.Intent
import android.graphics.Color
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.text.Editable
import android.text.TextUtils
import android.text.TextWatcher
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.inputmethod.EditorInfo
import android.widget.*

class AppItem(val label: String, val pkg: String, val icon: Drawable)

class MainActivity : Activity() {
    private var all = listOf<AppItem>()
    private val shown = mutableListOf<AppItem>()
    private lateinit var search: EditText
    private lateinit var appAdapter: BaseAdapter

    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(48), dp(16), dp(16))
        }
        fun clock(f12: String, f24: String, size: Float) = TextClock(this).apply {
            format12Hour = f12; format24Hour = f24
            textSize = size; setTextColor(Color.WHITE); gravity = Gravity.CENTER
        }
        root.addView(clock("h:mm", "HH:mm", 64f))
        root.addView(clock("EEEE, d MMMM", "EEEE, d MMMM", 16f))

        search = EditText(this).apply {
            hint = "Search apps"
            setHintTextColor(0xCCFFFFFF.toInt()); setTextColor(Color.WHITE)
            isSingleLine = true; imeOptions = EditorInfo.IME_ACTION_GO
            setPadding(dp(16), dp(10), dp(16), dp(10))
            background = GradientDrawable().apply { setColor(0x55000000); cornerRadius = dp(24).toFloat() }
            addTextChangedListener(object : TextWatcher {
                override fun afterTextChanged(s: Editable?) = filter(s.toString())
                override fun beforeTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
                override fun onTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
            })
            setOnEditorActionListener { _, _, _ -> shown.firstOrNull()?.let { open(it) }; true }
        }
        root.addView(search, LinearLayout.LayoutParams(-1, -2).apply { setMargins(0, dp(16), 0, dp(16)) })

        appAdapter = object : BaseAdapter() {
            override fun getCount() = shown.size
            override fun getItem(i: Int) = shown[i]
            override fun getItemId(i: Int) = i.toLong()
            override fun getView(i: Int, v: View?, p: ViewGroup?): View {
                val a = shown[i]
                val cell = LinearLayout(this@MainActivity).apply {
                    orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER
                    setPadding(0, dp(8), 0, dp(8))
                }
                cell.addView(ImageView(this@MainActivity).apply { setImageDrawable(a.icon) },
                    LinearLayout.LayoutParams(dp(52), dp(52)))
                cell.addView(TextView(this@MainActivity).apply {
                    text = a.label; textSize = 11f; setTextColor(Color.WHITE); maxLines = 1
                    ellipsize = TextUtils.TruncateAt.END; gravity = Gravity.CENTER
                    setShadowLayer(4f, 0f, 1f, Color.BLACK)
                })
                return cell
            }
        }
        val grid = GridView(this).apply {
            numColumns = 4
            setSelector(android.R.color.transparent)
            adapter = appAdapter
            onItemClickListener = AdapterView.OnItemClickListener { _, _, i, _ -> open(shown[i]) }
            setOnItemLongClickListener { _, _, i, _ ->
                startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${shown[i].pkg}")))
                true
            }
        }
        root.addView(grid, LinearLayout.LayoutParams(-1, 0, 1f))

        root.addView(TextView(this).apply {
            text = "Wallpaper"; setTextColor(Color.WHITE); gravity = Gravity.CENTER
            setPadding(0, dp(12), 0, 0)
            setOnClickListener {
                startActivity(Intent.createChooser(Intent(Intent.ACTION_SET_WALLPAPER), "Wallpaper"))
            }
        })
        setContentView(root)
    }

    override fun onResume() {
        super.onResume()
        val pm = packageManager
        val i = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        all = pm.queryIntentActivities(i, 0)
            .filter { it.activityInfo.packageName != packageName }
            .map { AppItem(it.loadLabel(pm).toString(), it.activityInfo.packageName, it.loadIcon(pm)) }
            .sortedBy { it.label.lowercase() }
        filter(search.text.toString())
    }

    private fun filter(q: String) {
        shown.clear()
        shown.addAll(all.filter { it.label.contains(q, ignoreCase = true) })
        appAdapter.notifyDataSetChanged()
    }

    private fun open(a: AppItem) {
        packageManager.getLaunchIntentForPackage(a.pkg)?.let { startActivity(it) }
    }

    override fun onNewIntent(intent: Intent?) {
        super.onNewIntent(intent)
        search.setText("")
    }

    @Deprecated("Home screen: back just clears search")
    override fun onBackPressed() { search.setText("") }
}
