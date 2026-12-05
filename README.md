# Liquid Glass Sample (Kotlin + Canvas + OpenGL ES/GLSL + Java)

**Min SDK 21 / Android 5.0+** → jalan di Android 12 ke bawah (dan yang lebih baru). Nol dependensi.
No `RenderEffect` / AGSL (those need Android 12/13+).

## Build
- Android Studio: Open folder → Run. (JDK 17, AGP 8.2.2, Gradle 8.2)
- GitHub Actions: push → `.github/workflows/build.yml` menghasilkan `app-debug.apk`.
- CLI: `gradle assembleDebug`

## Komponen / Components
| # | Komponen | File |
|---|----------|------|
| 1 | Glass Card | GlassCard.kt (+ GlassCardJava.java) |
| 2 | Glass Button | GlassButton.kt |
| 3 | Glass Slider | GlassSlider.kt |
| 4 | Glass Switch | GlassSwitch.kt |
| 5 | Navigation Bar | GlassNavBar.kt |
| 6 | Dialog & Modal | GlassDialog.kt |
| 7 | Bottom Sheet | GlassBottomSheet.kt |
| 8 | Tab Bar | GlassTabBar.kt |
| 9 | Input Field | GlassInput.kt |
| 10 | Progress Bar | GlassProgress.kt |
| 11 | Dropdown | GlassDropdown.kt |
| 12 | Refraksi GLSL | GlassLensView.kt |

## Arsitektur / Architecture
- `GlassBackdrop` — backdrop prosedural + versi blur (box blur 3x) → blur asli tanpa RenderEffect.
- `GlassPainter` — renderer Canvas bersama: shadow → blur → tint → rim refraksi → fringe kromatik → glow → specular.
- `GlassLensView` — GLSurfaceView (GLES 2.0): refraksi per-piksel, dispersi RGB, frosted blur, specular.
- `GlassCardJava` — integrasi Java memakai `GlassPainter` yang sama.

Catatan: GlassLensView adalah SurfaceView, bisa sedikit tertinggal saat di-scroll.
