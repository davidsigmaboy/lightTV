package com.example.tvlauncher

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.StateListDrawable
import android.media.tv.TvContract
import android.media.tv.TvInputManager
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.text.TextUtils
import android.text.format.DateFormat
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.HorizontalScrollView
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import java.util.Date

/**
 * Minimal Google TV / Android TV home screen that mimics a "Sources" panel
 * and a bottom app bar. Uses only platform APIs: no Compose, no Leanback, no images
 * loaded from the network, so the APK and memory footprint stay small.
 */
class MainActivity : Activity() {

    private lateinit var clock: TextView
    private lateinit var sourcesPanel: View
    private lateinit var sourcesRow: LinearLayout
    private lateinit var sourcesButton: View

    private val focusRing = 0xFF1A9BA8.toInt()
    private val textDark = 0xFF333333.toInt()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(buildUi())
    }

    override fun onResume() {
        super.onResume()
        clock.text = DateFormat.format("HH:mm", Date())
    }

    @Suppress("DEPRECATION")
    override fun onBackPressed() {
        // Back closes the sources panel first; the launcher itself never exits on back.
        if (sourcesPanel.visibility == View.VISIBLE) hideSources() else super.onBackPressed()
    }

    // ---------- UI construction ----------

    private fun buildUi(): View {
        clock = TextView(this).apply {
            textSize = 24f
            setTextColor(Color.WHITE)
            typeface = Typeface.DEFAULT_BOLD
        }
        val topBar = LinearLayout(this).apply {
            gravity = Gravity.END
            setPadding(dp(48), dp(32), dp(48), 0)
            addView(clock)
        }

        sourcesPanel = buildSourcesPanel().apply { visibility = View.GONE }

        return LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundResource(R.drawable.bg_wallpaper)
            addView(topBar, LinearLayout.LayoutParams(MATCH, WRAP))
            addView(View(this@MainActivity), LinearLayout.LayoutParams(MATCH, 0, 1f))
            addView(sourcesPanel, LinearLayout.LayoutParams(MATCH, WRAP))
            addView(buildTaskbar(), LinearLayout.LayoutParams(MATCH, dp(120)))
        }
    }

    private fun buildSourcesPanel(): View {
        val title = TextView(this).apply {
            text = getString(R.string.sources_title)
            textSize = 22f
            setTextColor(textDark)
        }
        sourcesRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        val scroller = HorizontalScrollView(this).apply {
            isHorizontalScrollBarEnabled = false
            addView(sourcesRow)
        }
        return LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundResource(R.drawable.bg_panel)
            setPadding(dp(48), dp(24), dp(48), dp(28))
            addView(title)
            addView(scroller, LinearLayout.LayoutParams(MATCH, WRAP).apply { topMargin = dp(16) })
        }
    }

    private fun buildTaskbar(): View {
        val bar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setBackgroundColor(0xF2F4F6FA.toInt())
            setPadding(dp(40), 0, dp(40), 0)
        }
        sourcesButton = tile(
            label = getString(R.string.sources_title),
            bg = Color.WHITE,
            fg = textDark,
            widthDp = 200,
        ) { toggleSources() }
        bar.addView(sourcesButton)

        AppConfig.bottomTiles.forEach { spec ->
            bar.addView(
                tile(spec.title, spec.background, spec.foreground, widthDp = 220, sub = spec.subtitle) {
                    launch(spec.packageName, spec.url)
                }
            )
        }
        return bar
    }

    // ---------- Sources panel ----------

    private fun toggleSources() {
        if (sourcesPanel.visibility == View.VISIBLE) hideSources() else showSources()
    }

    private fun showSources() {
        populateSources()
        sourcesPanel.visibility = View.VISIBLE
        sourcesRow.post { sourcesRow.getChildAt(0)?.requestFocus() }
    }

    private fun hideSources() {
        sourcesPanel.visibility = View.GONE
        sourcesButton.requestFocus()
    }

    /** Rebuilt on every open so newly plugged-in HDMI devices appear. */
    private fun populateSources() {
        sourcesRow.removeAllViews()

        addSource(getString(R.string.src_tv), getDrawable(android.R.drawable.ic_menu_view), tint = true) {
            launch(packageName = AppConfig.LIVE_TV_PACKAGE)
        }

        // Passthrough inputs (HDMI 1, HDMI 2, ...) as reported by the TV framework.
        val tvManager = getSystemService(TV_INPUT_SERVICE) as? TvInputManager
        tvManager?.tvInputList
            ?.filter { it.isPassthroughInput }
            ?.forEach { info ->
                addSource(info.loadLabel(this).toString(), info.loadIcon(this), tint = false) {
                    startSafely(
                        Intent(Intent.ACTION_VIEW, TvContract.buildChannelUriForPassthroughInput(info.id))
                    )
                }
            }

        addSource(getString(R.string.src_settings), getDrawable(android.R.drawable.ic_menu_preferences), tint = true) {
            startSafely(Intent(Settings.ACTION_SETTINGS))
        }
    }

    private fun addSource(label: String, icon: Drawable?, tint: Boolean, onClick: () -> Unit) {
        val circle = FrameLayout(this).apply {
            background = stateBackground(Color.WHITE, oval = true)
            isFocusable = true
            isClickable = true
            setOnClickListener { onClick() }
            setOnFocusChangeListener { v, hasFocus -> animateScale(v, hasFocus) }
            addView(
                ImageView(this@MainActivity).apply {
                    setImageDrawable(icon?.mutate())
                    if (tint) setColorFilter(0xFF444444.toInt())
                    scaleType = ImageView.ScaleType.FIT_CENTER
                },
                FrameLayout.LayoutParams(dp(56), dp(56), Gravity.CENTER)
            )
        }
        val column = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            addView(circle, LinearLayout.LayoutParams(dp(120), dp(120)))
            addView(
                TextView(this@MainActivity).apply {
                    text = label
                    textSize = 18f
                    setTextColor(textDark)
                    gravity = Gravity.CENTER
                    maxLines = 1
                    ellipsize = TextUtils.TruncateAt.END
                },
                LinearLayout.LayoutParams(dp(150), WRAP).apply { topMargin = dp(8) }
            )
        }
        sourcesRow.addView(column, LinearLayout.LayoutParams(WRAP, WRAP).apply { marginEnd = dp(28) })
    }

    // ---------- Tiles ----------

    private fun tile(
        label: String,
        bg: Int,
        fg: Int,
        widthDp: Int,
        sub: String? = null,
        onClick: () -> Unit,
    ): View {
        return LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            background = stateBackground(bg, oval = false)
            isFocusable = true
            isClickable = true
            setPadding(dp(16), dp(8), dp(16), dp(8))
            setOnClickListener { onClick() }
            setOnFocusChangeListener { v, hasFocus -> animateScale(v, hasFocus) }
            addView(
                TextView(this@MainActivity).apply {
                    text = label
                    setTextColor(fg)
                    textSize = 20f
                    typeface = Typeface.DEFAULT_BOLD
                    gravity = Gravity.CENTER
                    maxLines = 1
                    ellipsize = TextUtils.TruncateAt.END
                }
            )
            if (sub != null) {
                addView(
                    TextView(this@MainActivity).apply {
                        text = sub
                        setTextColor(fg)
                        textSize = 14f
                        gravity = Gravity.CENTER
                        maxLines = 1
                        ellipsize = TextUtils.TruncateAt.END
                    }
                )
            }
            layoutParams = LinearLayout.LayoutParams(dp(widthDp), dp(88)).apply { marginEnd = dp(20) }
        }
    }

    // ---------- Helpers ----------

    /** Solid fill normally; teal ring when focused (D-pad selection). */
    private fun stateBackground(color: Int, oval: Boolean): StateListDrawable {
        fun makeShape(ring: Boolean) = GradientDrawable().apply {
            setShape(if (oval) GradientDrawable.OVAL else GradientDrawable.RECTANGLE)
            setColor(color)
            if (!oval) cornerRadius = dp(10).toFloat()
            if (ring) setStroke(dp(4), focusRing)
        }
        return StateListDrawable().apply {
            addState(intArrayOf(android.R.attr.state_focused), makeShape(ring = true))
            addState(intArrayOf(), makeShape(ring = false))
        }
    }

    private fun animateScale(v: View, hasFocus: Boolean) {
        val target = if (hasFocus) 1.08f else 1f
        v.animate().scaleX(target).scaleY(target).setDuration(120).start()
    }

    /** Opens an app's TV (Leanback) entry point, falling back to its phone entry point. */
    private fun launch(packageName: String? = null, url: String? = null) {
        val intent = when {
            url != null -> Intent(Intent.ACTION_VIEW, Uri.parse(url))
            packageName != null ->
                packageManager.getLeanbackLaunchIntentForPackage(packageName)
                    ?: packageManager.getLaunchIntentForPackage(packageName)
            else -> null
        }
        if (intent == null) {
            Toast.makeText(this, "Не установлено: ${packageName ?: url}", Toast.LENGTH_SHORT).show()
        } else {
            startSafely(intent)
        }
    }

    private fun startSafely(intent: Intent) {
        try {
            startActivity(intent)
        } catch (e: ActivityNotFoundException) {
            Toast.makeText(this, "Нет приложения для этого действия", Toast.LENGTH_SHORT).show()
        }
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()

    private companion object {
        const val MATCH = ViewGroup.LayoutParams.MATCH_PARENT
        const val WRAP = ViewGroup.LayoutParams.WRAP_CONTENT
    }
}
