package com.aura.daily

import android.content.Intent
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.BaseAdapter
import android.widget.Button
import android.widget.HorizontalScrollView
import android.widget.LinearLayout
import android.widget.ListView
import android.widget.TextView
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.content.res.ResourcesCompat

/** Lists every metaphor, filtered by category. Tap one to open it. */
class BrowseActivity : AppCompatActivity() {

    private lateinit var lib: Library
    private var filter: Category? = null
    private var items: List<Metaphor> = emptyList()
    private val filterButtons = mutableMapOf<Category?, Button>()
    private lateinit var adapter: MetaphorAdapter
    private lateinit var emptyText: TextView
    private var amiri: Typeface? = null

    private val editor = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { r ->
        val id = r.data?.getStringExtra(MainActivity.EXTRA_ID)
        if (id != null && lib.byId(id) != null) open(id) else reload()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        lib = Library(this)
        amiri = ResourcesCompat.getFont(this, R.font.amiri_bold)
        filter = intent.getStringExtra(EXTRA_FILTER)?.let { runCatching { Category.valueOf(it) }.getOrNull() }

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(16), dp(16), 0)
        }
        val header = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        header.addView(TextView(this).apply {
            text = "All metaphors"
            setTextColor(ContextCompat.getColor(context, R.color.chalk))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 24f)
            typeface = Typeface.create("casual", Typeface.BOLD)
        }, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        header.addView(chalkButton("+ Add my own") {
            editor.launch(Intent(this, EditMetaphorActivity::class.java))
        })
        root.addView(header)

        val chips = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        (listOf<Category?>(null) + Category.values()).forEach { c ->
            val b = chalkButton(c?.label ?: "All") { filter = c; reload() }
            chips.addView(b, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT)
                .apply { marginEnd = dp(8) })
            filterButtons[c] = b
        }
        root.addView(HorizontalScrollView(this).apply {
            isHorizontalScrollBarEnabled = false
            addView(chips)
        }, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
            .apply { topMargin = dp(12); bottomMargin = dp(8) })

        root.addView(TextView(this).apply {
            text = "Tap to open. Long-press one of your own to edit or delete it."
            setTextColor(ContextCompat.getColor(context, R.color.chalk_dim))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
        })

        emptyText = TextView(this).apply {
            text = "You haven't added any metaphors yet.\nTap \"+ Add my own\"."
            setTextColor(ContextCompat.getColor(context, R.color.chalk_dim))
            gravity = Gravity.CENTER
            setPadding(0, dp(40), 0, 0)
            visibility = View.GONE
        }
        root.addView(emptyText)

        adapter = MetaphorAdapter()
        val list = ListView(this).apply {
            this.adapter = this@BrowseActivity.adapter
            divider = null
            setOnItemClickListener { _, _, pos, _ -> open(items[pos].id) }
            setOnItemLongClickListener { _, _, pos, _ ->
                val m = items[pos]
                if (m.category == Category.PERSONAL) personalMenu(m)
                m.category == Category.PERSONAL
            }
        }
        root.addView(list, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))
        setContentView(root)
        reload()
    }

    private fun reload() {
        items = filter?.let { lib.inCategory(it) } ?: lib.all()
        filterButtons.forEach { (c, b) -> b.alpha = if (c == filter) 1f else 0.5f }
        emptyText.visibility = if (items.isEmpty() && filter == Category.PERSONAL) View.VISIBLE else View.GONE
        adapter.notifyDataSetChanged()
    }

    private fun open(id: String) {
        setResult(RESULT_OK, Intent().putExtra(MainActivity.EXTRA_ID, id))
        finish()
    }

    private fun personalMenu(m: Metaphor) {
        AlertDialog.Builder(this)
            .setTitle(m.title)
            .setItems(arrayOf("Edit", "Delete")) { _, which ->
                if (which == 0) {
                    editor.launch(Intent(this, EditMetaphorActivity::class.java).putExtra(MainActivity.EXTRA_ID, m.id))
                } else {
                    AlertDialog.Builder(this)
                        .setMessage("Delete \"${m.title}\"?")
                        .setPositiveButton("Delete") { _, _ ->
                            lib.deletePersonal(m.id)
                            Scheduler.applyNow(this)
                            reload()
                        }
                        .setNegativeButton("Cancel", null)
                        .show()
                }
            }
            .show()
    }

    private fun chalkButton(label: String, onClick: () -> Unit) = Button(this, null, 0, R.style.ChalkButton).apply {
        text = label
        setOnClickListener { onClick() }
    }

    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()

    private inner class MetaphorAdapter : BaseAdapter() {
        override fun getCount() = items.size
        override fun getItem(position: Int) = items[position]
        override fun getItemId(position: Int) = position.toLong()

        override fun getView(position: Int, convertView: View?, parent: ViewGroup?): View {
            // An outer wrapper gives spacing between rows; the inner row holds the colours.
            val outer = (convertView as? LinearLayout) ?: newRow()
            val row = outer.getChildAt(0) as LinearLayout
            val m = items[position]
            val t = lib.styleFor(m).theme
            row.background = GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT, intArrayOf(t.top, t.mid))
                .apply { cornerRadius = dp(12).toFloat() }

            val label = row.getChildAt(0) as TextView
            val ar = row.getChildAt(1) as TextView
            val title = row.getChildAt(2) as TextView
            val practised = if (lib.isPractised(m.id)) "  ·  ✓ practised" else ""
            label.text = (listOf(m.category.label.uppercase()) + listOfNotNull(m.reference.ifBlank { null }?.uppercase()))
                .joinToString("  ·  ") + practised
            label.setTextColor(t.accent)
            ar.text = m.arabic
            ar.visibility = if (m.arabic.isBlank()) View.GONE else View.VISIBLE
            ar.setTextColor(t.accent)
            title.text = m.title
            title.setTextColor(t.text)
            return outer
        }

        private fun newRow(): LinearLayout {
            val row = LinearLayout(this@BrowseActivity).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(dp(14), dp(12), dp(14), dp(12))
                addView(TextView(context).apply {
                    setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f); letterSpacing = 0.12f
                })
                addView(TextView(context).apply {
                    setTextSize(TypedValue.COMPLEX_UNIT_SP, 21f)
                    textDirection = View.TEXT_DIRECTION_RTL
                    amiri?.let { typeface = it }
                })
                addView(TextView(context).apply {
                    setTextSize(TypedValue.COMPLEX_UNIT_SP, 17f)
                    setTypeface(typeface, Typeface.BOLD)
                })
            }
            return LinearLayout(this@BrowseActivity).apply {
                setPadding(0, 0, 0, dp(8))
                addView(row, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
            }
        }
    }

    companion object {
        const val EXTRA_FILTER = "filter"
    }
}
