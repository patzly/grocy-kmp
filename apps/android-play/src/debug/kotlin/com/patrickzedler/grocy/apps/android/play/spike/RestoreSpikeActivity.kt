package com.patrickzedler.grocy.apps.android.play.spike

import android.app.Activity
import android.graphics.Typeface
import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

/**
 * Temporary experiment with Restore Credentials (plan-play-anforderungen.md, step 1), opened by
 * a long press on the start screen's app bar of debug builds. Plain views: it is removed again.
 */
class RestoreSpikeActivity : Activity() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)

    private lateinit var output: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        output = TextView(this).apply {
            typeface = Typeface.MONOSPACE
            setTextIsSelectable(true)
        }
        val rpId = EditText(this).apply {
            setText(RestoreSpike.DEFAULT_RP_ID)
            hint = "rpId"
            isSingleLine = true
        }
        val spike = RestoreSpike(this) { message ->
            RestoreSpike.logToLogcat(message)
            runOnUiThread { output.append(message + "\n") }
        }
        val column = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            val padding = (16 * resources.displayMetrics.density).toInt()
            setPadding(padding, padding, padding, padding)
            addView(rpId)
            addView(button("Probe all rpIds") { spike.probe() })
            addView(button("Create key for rpId") { spike.create(rpId.text.toString()) })
            addView(button("Get key for rpId") { spike.get(rpId.text.toString()) })
            addView(button("Clear key") { spike.clear() })
            addView(output)
        }
        setContentView(
            ScrollView(this).apply {
                fitsSystemWindows = true
                addView(column)
            },
        )
        spike.logDevice()
    }

    private fun button(text: String, action: suspend () -> Unit) = Button(this).apply {
        this.text = text
        setOnClickListener {
            scope.launch {
                isEnabled = false
                try {
                    action()
                } finally {
                    isEnabled = true
                }
            }
        }
    }

    override fun onDestroy() {
        scope.cancel()
        super.onDestroy()
    }
}
