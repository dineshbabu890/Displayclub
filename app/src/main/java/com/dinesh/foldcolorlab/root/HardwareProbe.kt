package com.dinesh.foldcolorlab.root

/**
 * Strictly read-only hardware & display service probe.
 * Never auto-fires unverified vendor binder codes (1022, 1023, etc.).
 */
class HardwareProbe(private val rootController: RootController) {

    data class ProbeSection(
        val title: String,
        val content: String
    )

    suspend fun runFullProbe(): List<ProbeSection> {
        val sections = mutableListOf<ProbeSection>()

        val colorDisplay = rootController.runRootCommand("dumpsys color_display | head -n 120")
        sections += ProbeSection(
            title = "dumpsys color_display",
            content = colorDisplay.out.ifBlank { colorDisplay.err.ifBlank { "(empty / root inactive)" } }
        )

        val settingsCmd = """
            for ns in system secure global; do
              echo "--- ${'$'}ns ---"
              settings list "${'$'}ns" | grep -iE "vivid|screen_mode|white_balance|mdnie|color|display_temp|reduce_bright" | grep -v "custom_wallpaper_color_areas" | grep -v "wallpapertheme_color" | head -n 40 || true
            done
        """.trimIndent()
        val settingsRes = rootController.runRootCommand(settingsCmd)
        sections += ProbeSection(
            title = "Display / Color Settings Keys",
            content = settingsRes.out.ifBlank { settingsRes.err.ifBlank { "(empty / root inactive)" } }
        )

        val lcdNodes = rootController.runRootCommand("ls -la /sys/class/lcd/panel/ 2>/dev/null || echo '(not accessible)'")
        sections += ProbeSection(
            title = "/sys/class/lcd/panel/",
            content = lcdNodes.out.ifBlank { "(not accessible)" }
        )

        val services = rootController.runRootCommand("service list | grep -iE 'mdnie|display|color|surface' || true")
        sections += ProbeSection(
            title = "Display Services (probe-only; vendor codes 1022/1023 not auto-fired)",
            content = services.out.ifBlank { services.err.ifBlank { "(empty)" } }
        )

        val displays = rootController.runRootCommand(
            "dumpsys display | grep -E 'DisplayDeviceInfo\\{|uniqueId=|mBaseDisplayInfo=' | head -n 16 || true"
        )
        sections += ProbeSection(
            title = "Physical Displays",
            content = displays.out.ifBlank { displays.err.ifBlank { "(empty)" } }
        )

        val cmdHelp = rootController.runRootCommand("cmd color_display help 2>&1 | head -n 30 || true")
        sections += ProbeSection(
            title = "cmd color_display capabilities (read-only)",
            content = cmdHelp.out.ifBlank { cmdHelp.err.ifBlank { "(unavailable)" } }
        )

        val drmNodes = rootController.runRootCommand(
            "ls -la /dev/dri/ /sys/class/drm/ 2>/dev/null | head -n 30 || echo '(not accessible)'"
        )
        sections += ProbeSection(
            title = "DRM / KMS Nodes (read-only discovery, never written)",
            content = drmNodes.out.ifBlank { "(not accessible)" }
        )

        return sections
    }

    fun formatForExport(sections: List<ProbeSection>): String = buildString {
        appendLine("=== FoldColorLab Hardware Probe (read-only) ===")
        appendLine("Device target: SM-F971B (One UI 9 / Android 17 / API 37)")
        appendLine("Note: Vendor binder codes (1022, 1023, etc.) are probe-only and never auto-fired.")
        appendLine()
        for (section in sections) {
            appendLine("=== ${section.title} ===")
            appendLine(section.content)
            appendLine()
        }
    }
}
