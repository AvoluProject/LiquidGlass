package com.forreal.liquidglass

import android.app.Activity
import android.graphics.Color
import android.graphics.Typeface
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.view.ViewGroup.LayoutParams.MATCH_PARENT
import android.view.ViewGroup.LayoutParams.WRAP_CONTENT
import android.view.WindowManager
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast

/**
 * Liquid Glass demo — semua komponen dalam satu layar. / All components on one screen.
 * Min SDK 21 → works on Android 12 and below (and newer).
 */
class MainActivity : Activity() {

    private lateinit var root: FrameLayout
    private lateinit var scroll: ScrollView
    private lateinit var column: LinearLayout
    private lateinit var navBar: GlassNavBar
    private lateinit var tabBar: GlassTabBar
    private lateinit var sheet: GlassBottomSheet
    private lateinit var lens: GlassLensView
    private lateinit var searchInput: GlassInput
    private val anchors = ArrayList<View>()
    private var statusH = 0

    private fun px(v: Int) = dp(v).toInt()

    private fun statusBarHeight(): Int {
        val id = resources.getIdentifier("status_bar_height", "dimen", "android")
        return if (id > 0) resources.getDimensionPixelSize(id) else px(24)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = Color.TRANSPARENT
        window.navigationBarColor = Color.parseColor("#0B0B1E")
        window.decorView.systemUiVisibility =
            View.SYSTEM_UI_FLAG_LAYOUT_STABLE or View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
        window.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_PAN)
        statusH = statusBarHeight()

        root = FrameLayout(this)
        root.addView(BackdropView(this), FrameLayout.LayoutParams(MATCH_PARENT, MATCH_PARENT))

        scroll = ScrollView(this).apply { isVerticalScrollBarEnabled = false }
        column = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(px(6), statusH + px(76), px(6), px(120))
        }
        scroll.addView(column, FrameLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT))
        root.addView(scroll, FrameLayout.LayoutParams(MATCH_PARENT, MATCH_PARENT))

        // ---- Overlays ----
        navBar = GlassNavBar(this).apply {
            topInset = statusH
            onBack = { confirmExit() }
            onSearch = {
                scroll.smoothScrollTo(0, (searchInput.top - statusH - px(90)).coerceAtLeast(0))
                searchInput.editText.requestFocus()
            }
            onMore = { sheet.show(GlassBottomSheet.State.PEEK) }
        }
        tabBar = GlassTabBar(this).apply {
            tabs = listOf(
                GlassTabBar.Tab("Home", GlassIcons.HOME),
                GlassTabBar.Tab("Controls", GlassIcons.SLIDERS),
                GlassTabBar.Tab("Overlay", GlassIcons.LAYERS),
                GlassTabBar.Tab("Lens", GlassIcons.LENS)
            )
            onSelect = { i ->
                val target = anchors[i]
                scroll.smoothScrollTo(0, (target.top - statusH - px(80)).coerceAtLeast(0))
            }
        }
        sheet = GlassBottomSheet(this)

        buildContent()
        buildSheetContent()

        root.addView(navBar, FrameLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT, Gravity.TOP))
        root.addView(tabBar, FrameLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT, Gravity.BOTTOM))
        root.addView(sheet, FrameLayout.LayoutParams(MATCH_PARENT, MATCH_PARENT))
        setContentView(root)
    }

    // ---------- helpers ----------
    private fun label(s: String, size: Float, bold: Boolean = false, alpha: Int = 255) =
        TextView(this).apply {
            text = s; textSize = size
            setTextColor(Color.argb(alpha, 255, 255, 255))
            if (bold) typeface = Typeface.DEFAULT_BOLD
            setShadowLayer(4f, 0f, 1f, 0x44000000)
        }

    private fun add(v: View, top: Int = 0, height: Int = WRAP_CONTENT) {
        column.addView(v, LinearLayout.LayoutParams(MATCH_PARENT, height).apply { topMargin = px(top) })
    }

    private fun header(en: String, id: String): View {
        val box = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(px(16), px(26), px(16), px(2))
        }
        box.addView(label(en, 24f, true))
        box.addView(label(id, 13f, false, 170))
        add(box)
        return box
    }

    private fun caption(s: String) {
        add(label(s, 12f, true, 160).apply { setPadding(px(18), px(12), px(18), 0) })
    }

    private fun toast(s: String) = Toast.makeText(this, s, Toast.LENGTH_SHORT).show()

    private fun cardBody(title: String, body: String): LinearLayout =
        LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            addView(label(title, 19f, true))
            addView(label(body, 14f, false, 205).apply { setPadding(0, px(6), 0, 0) })
        }

    private fun switchRow(title: String, sub: String, on: Boolean, cb: (Boolean) -> Unit): LinearLayout =
        LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            val col = LinearLayout(context).apply {
                orientation = LinearLayout.VERTICAL
                addView(label(title, 16f, true))
                addView(label(sub, 12f, false, 165))
            }
            addView(col, LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f))
            addView(GlassSwitch(context).apply {
                setCheckedState(on, false)
                onToggle = cb
            })
        }

    private fun confirmExit() {
        GlassDialog.alert(
            this, "Exit demo?", "Tutup aplikasi sample ini? / Close this sample app?",
            "Exit", "Stay", onPositive = { finish() }
        ).show()
    }

    // ---------- content ----------
    private fun buildContent() {
        // === Home: Glass Card ===
        anchors += header("Glass Card", "Kartu kaca · blur backdrop + refraksi tepi")
        add(GlassCard(this).apply {
            addView(cardBody("Liquid Glass",
                "Backdrop blur, rim refraksi, fringe kromatik & highlight specular — murni Canvas. " +
                "Jalan di Android 5.0 sampai Android 12 ke bawah (juga versi terbaru)."),
                FrameLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT))
        })
        add(GlassCardJava.create(this, "GlassCardJava",
            "Komponen yang sama ditulis dengan Java / The same component written in Java."))

        // === Controls ===
        anchors += header("Controls", "Button · Slider · Switch · Input · Progress · Dropdown")

        caption("GLASS BUTTONS")
        val btnRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        btnRow.addView(GlassButton(this).apply {
            text = "Glass"; setOnClickListener { toast("Glass button") }
        }, LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f))
        btnRow.addView(GlassButton(this).apply {
            text = "Primary"; accent = GlassColors.alpha(GlassColors.BLUE, 150)
            setOnClickListener { toast("Primary button") }
        }, LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f))
        btnRow.addView(GlassButton(this).apply {
            text = "Danger"; accent = GlassColors.alpha(GlassColors.RED, 140)
            setOnClickListener { toast("Danger button") }
        }, LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f))
        add(btnRow)

        caption("GLASS SLIDER + PROGRESS")
        val valueLabel = label("Brightness · 50%", 14f, true).apply { setPadding(px(18), 0, px(18), 0) }
        val progress = GlassProgress(this).apply { setProgress(0.5f, false) }
        val slider = GlassSlider(this).apply {
            setValue(0.5f)
            onChange = { v ->
                valueLabel.text = "Brightness · ${(v * 100).toInt()}%"
                progress.setProgress(v, false)
            }
        }
        add(valueLabel); add(slider); add(progress)
        caption("INDETERMINATE")
        add(GlassProgress(this).apply { indeterminate = true; accent = GlassColors.GREEN })

        caption("GLASS SWITCH")
        add(GlassCard(this).apply {
            setContentPadding(8f)
            val col = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }
            col.addView(switchRow("Auto-move lens", "Lensa bergerak otomatis", true) { on ->
                lens.autoMove = on
            })
            col.addView(switchRow("Chromatic dispersion", "Pemisahan warna di tepi lensa", true) { on ->
                lens.dispersion = if (on) 1f else 0f
            })
            addView(col, FrameLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT))
        })

        caption("INPUT FIELD")
        searchInput = GlassInput(this).apply { hint = "Search / Cari…" }
        add(searchInput)
        add(GlassInput(this).apply { leadingIcon = GlassIcons.USER; hint = "Username" })

        caption("DROPDOWN")
        add(GlassDropdown(this).apply {
            items = listOf("Liquid Glass", "Frosted", "Clear", "Tinted")
            onSelected = { _, s -> toast("Style: $s") }
        })

        // === Overlay ===
        anchors += header("Dialog · Modal · Sheet", "Lapisan overlay berbahan kaca")
        val ovRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        ovRow.addView(GlassButton(this).apply {
            text = "Dialog"
            setOnClickListener {
                GlassDialog.alert(context, "Delete item?",
                    "Aksi ini tidak bisa dibatalkan. / This action cannot be undone.",
                    "Delete", "Cancel", onPositive = { toast("Deleted") }).show()
            }
        }, LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f))
        ovRow.addView(GlassButton(this).apply {
            text = "Modal"
            setOnClickListener {
                val list = LinearLayout(context).apply {
                    orientation = LinearLayout.VERTICAL
                    setPadding(0, px(8), 0, px(8))
                }
                for (i in 1..8) {
                    list.addView(GlassCard(context).apply {
                        setContentPadding(6f)
                        addView(cardBody("Item $i", "Konten modal yang bisa di-scroll / scrollable modal content"),
                            FrameLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT))
                    })
                }
                GlassDialog.modal(context, "Modal", list).show()
            }
        }, LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f))
        ovRow.addView(GlassButton(this).apply {
            text = "Sheet"; accent = GlassColors.alpha(GlassColors.BLUE, 150)
            setOnClickListener { sheet.show(GlassBottomSheet.State.PEEK) }
        }, LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f))
        add(ovRow)

        // === Lens (OpenGL ES / GLSL) ===
        anchors += header("Refraction Lab", "OpenGL ES 2.0 + GLSL · geser lensanya / drag the lens")
        lens = GlassLensView(this)
        add(lens, 10, px(300))

        caption("REFRACTION")
        add(GlassSlider(this).apply { setValue(0.5f); onChange = { lens.strength = 0.2f + it * 1.6f } })
        caption("DISPERSION")
        add(GlassSlider(this).apply { setValue(0.5f); onChange = { lens.dispersion = it * 2f } })
        caption("FROST")
        add(GlassSlider(this).apply { setValue(0.35f); onChange = { lens.frost = 0.5f + it * 5f } })
    }

    private fun buildSheetContent() {
        sheet.content.apply {
            addView(label("Bottom Sheet", 22f, true).apply { setPadding(px(6), px(4), 0, 0) })
            addView(label("Tarik ke atas untuk memperluas, ke bawah untuk menutup.\nDrag up to expand, down to dismiss.",
                14f, false, 200).apply { setPadding(px(6), px(6), px(6), px(10)) })
            val s = GlassSlider(context).apply { setValue(0.7f) }
            addView(s)
            addView(GlassDropdown(context).apply { items = listOf("Option A", "Option B", "Option C") })
            val row = LinearLayout(context).apply { orientation = LinearLayout.HORIZONTAL }
            row.addView(GlassButton(context).apply {
                text = "Expand"; setOnClickListener { sheet.goTo(GlassBottomSheet.State.EXPANDED) }
            }, LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f))
            row.addView(GlassButton(context).apply {
                text = "Close"; accent = GlassColors.alpha(GlassColors.BLUE, 150)
                setOnClickListener { sheet.hide() }
            }, LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f))
            addView(row)
        }
    }

    override fun onBackPressed() {
        if (sheet.isOpen) sheet.hide() else super.onBackPressed()
    }

    override fun onResume() { super.onResume(); lens.onResume() }
    override fun onPause() { lens.onPause(); super.onPause() }
}
