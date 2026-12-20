package com.aura.daily

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.CheckBox
import android.widget.EditText
import android.widget.Spinner
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.content.res.ResourcesCompat

/** Add a new personal metaphor, or edit / delete one (pass its id in EXTRA_ID). */
class EditMetaphorActivity : AppCompatActivity() {

    private lateinit var lib: Library
    private var editing: Metaphor? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_edit)
        lib = Library(this)
        editing = intent.getStringExtra(MainActivity.EXTRA_ID)?.let { lib.byId(it) }
            ?.takeIf { it.category == Category.PERSONAL }

        val fTitle = findViewById<EditText>(R.id.fTitle)
        val fMeaning = findViewById<EditText>(R.id.fMeaning)
        val fBangla = findViewById<EditText>(R.id.fBangla)
        val fTip = findViewById<EditText>(R.id.fTip)
        val fArabic = findViewById<EditText>(R.id.fArabic)
        val fReference = findViewById<EditText>(R.id.fReference)
        val fBackground = findViewById<Spinner>(R.id.fBackground)
        val fShowToday = findViewById<CheckBox>(R.id.fShowToday)
        val deleteBtn = findViewById<Button>(R.id.deleteBtn)

        ResourcesCompat.getFont(this, R.font.noto_sans_bengali)?.let { fBangla.typeface = it }
        ResourcesCompat.getFont(this, R.font.amiri_regular)?.let { fArabic.typeface = it }

        // Background choices: the group default, then every theme.
        val names = listOf("Same as its group (set in Settings)") + Themes.all.map {
            if (it.id == Themes.PHOTO_ID) "My photo (the group's photo from Settings)" else it.name
        }
        fBackground.adapter = object : ArrayAdapter<String>(this, android.R.layout.simple_spinner_item, names) {
            override fun getView(position: Int, convertView: View?, parent: ViewGroup): View =
                super.getView(position, convertView, parent).also {
                    (it as TextView).setTextColor(ContextCompat.getColor(context, R.color.chalk))
                }
        }.apply { setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item) }

        editing?.let { m ->
            findViewById<TextView>(R.id.heading).text = "Edit my metaphor"
            fTitle.setText(m.title)
            fMeaning.setText(m.meaning)
            fBangla.setText(m.bangla)
            fTip.setText(m.tip)
            fArabic.setText(m.arabic)
            fReference.setText(m.reference)
            val i = Themes.all.indexOfFirst { it.id == m.background }
            fBackground.setSelection(if (i >= 0) i + 1 else 0)
            fShowToday.isChecked = lib.scheduledFor(lib.today())?.id == m.id
            deleteBtn.visibility = View.VISIBLE
        }

        findViewById<Button>(R.id.saveBtn).setOnClickListener {
            val title = fTitle.text.toString().trim()
            if (title.isEmpty()) {
                fTitle.error = "Write the metaphor first"
                return@setOnClickListener
            }
            val pos = fBackground.selectedItemPosition
            val saved = lib.savePersonal(
                Metaphor(
                    title = title,
                    meaning = fMeaning.text.toString().trim(),
                    bangla = fBangla.text.toString().trim(),
                    tip = fTip.text.toString().trim(),
                    arabic = fArabic.text.toString().trim(),
                    reference = fReference.text.toString().trim(),
                    category = Category.PERSONAL,
                    id = editing?.id ?: "",
                    background = if (pos <= 0) "" else Themes.all[pos - 1].id,
                ),
            )
            val today = lib.today()
            val wasToday = lib.scheduledFor(today)?.id == saved.id
            if (fShowToday.isChecked) lib.schedule(today, saved.id)
            else if (wasToday) lib.unschedule(today)
            // Redraw the lock screen if today's picture may have changed.
            if (lib.todayMetaphor().id == saved.id || wasToday) Scheduler.applyNow(this)

            Toast.makeText(this, "Saved", Toast.LENGTH_SHORT).show()
            setResult(RESULT_OK, Intent().putExtra(MainActivity.EXTRA_ID, saved.id))
            finish()
        }

        deleteBtn.setOnClickListener {
            val m = editing ?: return@setOnClickListener
            AlertDialog.Builder(this)
                .setMessage("Delete \"${m.title}\"?")
                .setPositiveButton("Delete") { _, _ ->
                    lib.deletePersonal(m.id)
                    Scheduler.applyNow(this)
                    setResult(RESULT_OK)
                    finish()
                }
                .setNegativeButton("Cancel", null)
                .show()
        }
    }
}
