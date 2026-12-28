package com.tdvorak.nothingmodes

import android.app.Activity
import android.content.Intent
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.Typeface
import android.os.Bundle
import android.view.Gravity
import android.view.ViewGroup
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import com.tdvorak.nothingmodes.data.crash.CrashReporting
import com.tdvorak.nothingmodes.strings.R as StringsR
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Minimal, Hilt-free crash recovery prompt. It runs even when the normal
 * Application startup failed, shows the queued crash summary from the previous
 * launch, and lets the user explicitly send or discard it before retrying.
 */
class CrashRecoveryActivity : Activity() {
    private val sending = AtomicBoolean(false)
    private lateinit var statusView: TextView
    private lateinit var sendButton: Button
    private lateinit var retryButton: Button
    private lateinit var discardButton: Button

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        window.statusBarColor = Color.TRANSPARENT
        window.navigationBarColor = Color.TRANSPARENT

        val density = resources.displayMetrics.density
        fun dp(value: Int): Int = (value * density).toInt()
        val accent = Color.parseColor("#D71921")
        val surface = Color.parseColor("#17171C")
        val ink = Color.parseColor("#F5F5F2")
        val muted = Color.parseColor("#A2A2AA")

        val root = ScrollView(this).apply { setBackgroundColor(Color.parseColor("#0B0B0E")) }
        val column = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(24), dp(28), dp(24), dp(28))
            layoutParams = ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        }
        root.addView(column)
        setContentView(root)
        WindowCompat.getInsetsController(window, root).apply {
            isAppearanceLightStatusBars = false
            isAppearanceLightNavigationBars = false
        }
        ViewCompat.setOnApplyWindowInsetsListener(root) { view, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            view.setPadding(0, bars.top, 0, bars.bottom)
            insets
        }

        fun text(sizeSp: Float, color: Int, bold: Boolean = false): TextView =
            TextView(this).apply {
                textSize = sizeSp
                setTextColor(color)
                setTypeface(typeface, if (bold) Typeface.BOLD else Typeface.NORMAL)
                setLineSpacing(0f, 1.18f)
            }

        fun button(label: String, primary: Boolean): Button =
            Button(this).apply {
                text = label
                isAllCaps = false
                textSize = 15f
                setTextColor(if (primary) Color.WHITE else ink)
                backgroundTintList =
                    ColorStateList.valueOf(
                        if (primary) accent else surface,
                    )
                layoutParams =
                    LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT,
                    ).apply { topMargin = dp(10) }
            }

        column.addView(
            text(28f, ink, bold = true).apply {
                text = getString(StringsR.string.crash_title)
            },
        )
        column.addView(
            text(15f, ink).apply {
                text = getString(StringsR.string.crash_recovery_body)
                setPadding(0, dp(10), 0, dp(14))
            },
        )

        val pending = CrashReporting.pendingSummary()
        statusView =
            text(14f, muted).apply {
                text =
                    buildString {
                        append(getString(StringsR.string.crash_body))
                        if (pending != null) append("\n\n").append(pending)
                        append("\n\n").append(getString(StringsR.string.crash_report_question))
                        append("\n\n").append(getString(StringsR.string.crash_recovery_privacy))
                    }
                setBackgroundColor(surface)
                setPadding(dp(14), dp(14), dp(14), dp(14))
            }
        column.addView(statusView)

        sendButton =
            button(getString(StringsR.string.crash_send_report), primary = true).apply {
                isEnabled = CrashReporting.pendingCount() > 0
                setOnClickListener { sendQueuedReport() }
            }
        column.addView(sendButton)
        retryButton =
            button(getString(StringsR.string.crash_recovery_try_again), primary = false).apply {
                setOnClickListener { openAppAgain() }
            }
        column.addView(retryButton)
        discardButton =
            button(getString(StringsR.string.crash_dont_send), primary = false).apply {
                setOnClickListener {
                    CrashReporting.discardPending()
                    openAppAgain()
                }
            }
        column.addView(discardButton)
    }

    private fun sendQueuedReport() {
        if (!sending.compareAndSet(false, true)) return
        sendButton.isEnabled = false
        statusView.text = getString(StringsR.string.crash_recovery_sending)
        Thread {
            val (sent, remaining) = CrashReporting.submitPendingBlocking()
            runOnUiThread {
                sending.set(false)
                statusView.text =
                    if (sent > 0 && remaining == 0) {
                        getString(StringsR.string.crash_recovery_sent)
                    } else {
                        getString(StringsR.string.crash_recovery_send_failed)
                    }
                sendButton.isEnabled = remaining > 0
                retryButton.text = getString(StringsR.string.crash_recovery_open_app)
                retryButton.requestFocus()
            }
        }.start()
    }

    private fun openAppAgain() {
        CrashReporting.clearBootCrash()
        CrashReporting.beginLaunch()
        startActivity(Intent(this, MainActivity::class.java))
        finish()
    }
}
