package com.dinesh.foldcolorlab.display

import android.content.Context
import android.hardware.display.DisplayManager
import android.view.Display
import com.dinesh.foldcolorlab.data.PanelTarget
import kotlin.math.min

/**
 * Dynamically classifies the active Fold 8 panel as COVER (~5.5") or INNER (~7.6")
 * strictly by physical pixel dimensions — zero hardcoded display IDs.
 */
object FoldPanelClassifier {

    data class PanelInfo(
        val displayId: Int,
        val physicalWidth: Int,
        val physicalHeight: Int,
        val panelType: PanelTarget
    ) {
        val shorterEdge: Int get() = min(physicalWidth, physicalHeight)
        val longerEdge: Int get() = maxOf(physicalWidth, physicalHeight)
        val label: String get() = "${panelType.label} (${physicalWidth}×${physicalHeight})"
    }

    fun classifyActivePanel(context: Context): PanelInfo {
        val dm = context.getSystemService(Context.DISPLAY_SERVICE) as DisplayManager
        val displays = dm.displays.filter { it.state != Display.STATE_OFF }
            .ifEmpty { dm.displays.toList() }

        if (displays.isEmpty()) {
            return PanelInfo(Display.DEFAULT_DISPLAY, 0, 0, PanelTarget.INNER)
        }

        val measurements = displays.map { display ->
            val mode = display.mode
            Triple(display.displayId, mode.physicalWidth, mode.physicalHeight)
        }

        val active = displays.firstOrNull { it.displayId == Display.DEFAULT_DISPLAY } ?: displays.first()
        val activeMode = active.mode
        val activeShort = min(activeMode.physicalWidth, activeMode.physicalHeight)

        // Compare against all known display widths when multiple built-in panels are reported
        val uniqueShortEdges = measurements.map { min(it.second, it.third) }.distinct().sorted()
        val panelType = when {
            uniqueShortEdges.size >= 2 -> {
                if (activeShort <= uniqueShortEdges.first()) PanelTarget.COVER else PanelTarget.INNER
            }
            // Single logical display fallback: typical aspect ratio or width heuristic for Fold 8
            // Inner (~7.6") is nearly square (ratio <= 1.35); Cover (~5.5") is taller/narrower (> 1.45).
            else -> {
                val w = activeMode.physicalWidth.toFloat().coerceAtLeast(1f)
                val h = activeMode.physicalHeight.toFloat().coerceAtLeast(1f)
                val aspect = maxOf(w, h) / min(w, h)
                if (aspect > 1.45f) PanelTarget.COVER else PanelTarget.INNER
            }
        }

        return PanelInfo(
            displayId = active.displayId,
            physicalWidth = activeMode.physicalWidth,
            physicalHeight = activeMode.physicalHeight,
            panelType = panelType
        )
    }
}
