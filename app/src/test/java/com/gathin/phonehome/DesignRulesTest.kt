package com.gathin.phonehome

import com.gathin.phonehome.data.model.DockRules
import com.gathin.phonehome.data.model.WindowLayout
import com.gathin.phonehome.data.model.WindowSizeClass
import com.gathin.phonehome.ui.components.effectiveHomeLuminance
import com.gathin.phonehome.ui.components.homeWallpaperScrim
import com.gathin.phonehome.ui.theme.AppShapes
import com.gathin.phonehome.ui.theme.Motion
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * Design rules that must not regress (DESIGN.md, docs/design/ROUTER.md, learn-taste: a check beats a sentence).
 */
class DesignRulesTest {

    @Test
    fun darkThemeLabelsStayLightOnAnyWallpaper() {
        // Regression for v2.1.1: a bright wallpaper under the dark scrim made labels black on a dark backdrop.
        var lum = 0f
        while (lum <= 1f) {
            val effective = effectiveHomeLuminance(lum, darkTheme = true)
            assertTrue("effective luminance $effective at wallpaper $lum", effective < 0.5f)
            lum += 0.02f
        }
    }

    @Test
    fun lightThemeLabelsStayDarkOnAnyWallpaper() {
        var lum = 0f
        while (lum <= 1f) {
            val effective = effectiveHomeLuminance(lum, darkTheme = false)
            assertTrue("effective luminance $effective at wallpaper $lum", effective > 0.5f)
            lum += 0.02f
        }
    }

    @Test
    fun scrimStaysWithinItsDocumentedRange() {
        var lum = 0f
        while (lum <= 1f) {
            val dark = homeWallpaperScrim(lum, darkTheme = true)
            assertTrue("dark scrim $dark", dark in 0.46f..0.86f)
            val light = homeWallpaperScrim(lum, darkTheme = false)
            assertTrue("light scrim $light", light in 0.62f..0.90f)
            lum += 0.02f
        }
    }

    @Test
    fun motionTokensKeepTheirOrder() {
        assertTrue(Motion.PressMs in 100..160)
        assertTrue(Motion.PressMs <= Motion.FastMs)
        assertTrue(Motion.FastMs <= Motion.BaseMs)
        assertTrue(Motion.BaseMs <= Motion.OverlayMs)
        assertTrue(Motion.PressScale in 0.85f..0.99f)
        // Entering never starts from scale(0): a deflated glass still has a shape.
        assertTrue(Motion.EnterScale in 0.90f..0.99f)
    }

    @Test
    fun shapeScaleIsOrdered() {
        assertTrue(AppShapes.S < AppShapes.M)
        assertTrue(AppShapes.M < AppShapes.L)
        assertTrue(AppShapes.L < AppShapes.Xl)
    }

    @Test
    fun adaptiveBreakpointsAndDockFollowDesignTokens() {
        assertEquals(600, WindowLayout.MEDIUM_MIN_WIDTH_DP)
        assertEquals(840, WindowLayout.EXPANDED_MIN_WIDTH_DP)
        assertEquals(WindowSizeClass.COMPACT, WindowLayout.sizeClass(599))
        assertEquals(WindowSizeClass.MEDIUM, WindowLayout.sizeClass(600))
        assertEquals(WindowSizeClass.EXPANDED, WindowLayout.sizeClass(840))
        assertEquals(5, DockRules.MAX_APPS)

        val phonePortrait = WindowLayout.home(smallestWidthDp = 390, windowWidthDp = 390f, landscape = false, gridSetting = 0)
        assertTrue(phonePortrait.columns in 4..5)
        assertEquals(0, phonePortrait.sidePanelWidthDp)

        val phoneLandscape = WindowLayout.home(smallestWidthDp = 390, windowWidthDp = 800f, landscape = true, gridSetting = 0)
        assertTrue(phoneLandscape.columns in 7..11)
        assertEquals(260, phoneLandscape.sidePanelWidthDp)

        val tabletLandscape = WindowLayout.home(smallestWidthDp = 800, windowWidthDp = 1280f, landscape = true, gridSetting = 0)
        assertTrue(tabletLandscape.columns in 7..11)
        assertEquals(320, tabletLandscape.sidePanelWidthDp)
        assertEquals(720, tabletLandscape.contentMaxWidthDp)

        // A tablet in a narrow split window behaves like a compact phone.
        val narrowSplit = WindowLayout.home(smallestWidthDp = 800, windowWidthDp = 400f, landscape = false, gridSetting = 0)
        assertEquals(WindowSizeClass.COMPACT, narrowSplit.sizeClass)
    }

    /**
     * Raw hex colours are legacy debt: existing files are grandfathered, new UI files must use the tokens from
     * ui/theme/Color.kt (DESIGN.md). The source scan only runs when the test is executed from the module dir.
     */
    @Test
    fun noNewUiFileUsesRawHexColors() {
        val uiDir = listOf(
            File("src/main/java/com/gathin/phonehome/ui"),
            File("app/src/main/java/com/gathin/phonehome/ui")
        ).firstOrNull { it.isDirectory } ?: return
        val offenders = uiDir.walkTopDown()
            .filter { it.isFile && it.extension == "kt" && it.parentFile?.name != "theme" }
            .filter { file -> file.readLines().any { it.contains("Color(0x") } }
            .map { it.name }
            .filter { it !in LEGACY_HEX_FILES }
            .toList()
        assertTrue("Raw hex colours in new UI files (use ui/theme/Color.kt tokens): $offenders", offenders.isEmpty())
    }

    /**
     * res/values/colors.xml is the machine-readable mirror of the palette used by the design-token checks;
     * every colour there (except the launcher icon background) must exist in the UI sources.
     */
    @Test
    fun designTokensInColorsXmlMatchUiSources() {
        val root = listOf(File("."), File("app"))
            .firstOrNull { File(it, "src/main/res/values/colors.xml").isFile } ?: return
        val colorsXml = File(root, "src/main/res/values/colors.xml").readText()
        val uiDir = File(root, "src/main/java/com/gathin/phonehome")
        val sourceHex = Regex("0x([0-9A-Fa-f]{8})").findAll(
            uiDir.walkTopDown().filter { it.isFile && it.extension == "kt" }.joinToString("\n") { it.readText() }
        ).map { it.groupValues[1].uppercase() }.toSet()
        val xmlColors = Regex("""<color name="(\w+)">#(?:FF)?([0-9A-Fa-f]{6}|[0-9A-Fa-f]{8})</color>""")
            .findAll(colorsXml)
            .filter { it.groupValues[1] != "ic_launcher_background" }
            .toList()
        assertTrue(xmlColors.isNotEmpty())
        val mismatched = xmlColors.filter { m ->
            val hex = m.groupValues[2].uppercase()
            val canonical = if (hex.length == 6) "FF$hex" else hex
            canonical !in sourceHex
        }.map { it.groupValues[1] }
        assertTrue("colors.xml tokens not found in ui sources: $mismatched", mismatched.isEmpty())
    }

    private companion object {
        val LEGACY_HEX_FILES = setOf(
            "AppActionsDialog.kt", "AppTile.kt", "Badges.kt", "BuiltInWidgets.kt", "ClockWidget.kt",
            "DashboardScreen.kt", "DockBar.kt", "FolderPickerPopup.kt", "FolderPopup.kt", "Glass.kt",
            "GlassDialog.kt", "HomeGrid.kt", "LauncherRoot.kt", "Season.kt", "SeniorHomeScreen.kt",
            "WeatherDetailDialog.kt", "WidgetStyle.kt"
        )
    }
}
