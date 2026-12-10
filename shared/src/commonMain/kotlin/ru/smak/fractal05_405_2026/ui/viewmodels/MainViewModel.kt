package ru.smak.fractal05_405_2026.ui.viewmodels

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.unit.IntSize
import androidx.lifecycle.ViewModel
import ru.smak.fractal05_405_2026.application.Converter
import ru.smak.fractal05_405_2026.domain.DynamicIterationsCalculator
import ru.smak.fractal05_405_2026.domain.Plane
import ru.smak.fractal05_405_2026.domain.RenderConfig
import ru.smak.fractal05_405_2026.ui.rendering.Rect

class MainViewModel(
    baseNMax: Int = 200,
) : ViewModel() {
    private var baseXMin: Double = -2.0
    private var baseXMax: Double = 1.0
    private var baseYMin: Double = -1.0
    private var baseYMax: Double = 1.0
    var plane: Plane by mutableStateOf(
        Plane(baseXMin, baseXMax, baseYMin, baseYMax)
    )

    val currentRenderConfig: RenderConfig
        get() = RenderConfig(nMax = currentNMax)

    private val iterationsCalculator = DynamicIterationsCalculator(
        baseNMax = baseNMax,
        maxNMax = 4000,
        initialXLength = 3.0,
        initialYLength = 2.0,
    )

    var isDynamicIterationsEnabled by mutableStateOf(true)
        private set

    val currentNMax: Int
        get() = if (isDynamicIterationsEnabled) {
            iterationsCalculator.calculate(plane)
        } else {
            iterationsCalculator.baseNMax
        }

    var showSelection by mutableStateOf(false)

    var selectionRect by mutableStateOf(Rect())

    private var panLastPoint: Offset? = null

    private fun recomputePlane() {
        val w = plane.width
        val h = plane.height
        if (w <= 0 || h <= 0) return

        val targetRatio = w.toDouble() / h.toDouble()
        val baseW = baseXMax - baseXMin
        val baseH = baseYMax - baseYMin
        val baseRatio = baseW / baseH

        val nxMin: Double
        val nxMax: Double
        val nyMin: Double
        val nyMax: Double

        if (baseRatio > targetRatio) {
            val newH = baseW / targetRatio
            val extra = (newH - baseH) / 2.0
            nxMin = baseXMin
            nxMax = baseXMax
            nyMin = baseYMin - extra
            nyMax = baseYMax + extra
        } else {
            val newW = baseH * targetRatio
            val extra = (newW - baseW) / 2.0
            nxMin = baseXMin - extra
            nxMax = baseXMax + extra
            nyMin = baseYMin
            nyMax = baseYMax
        }

        plane = plane.copy(
            xMin = nxMin,
            xMax = nxMax,
            yMin = nyMin,
            yMax = nyMax,
            width = w,
            height = h,
        )
    }

    fun startPan(point: Offset) {
        panLastPoint = point
    }

    fun endPan() {
        panLastPoint = null
    }

    fun pan(point: Offset) {
        val last = panLastPoint ?: return
        val dxScr = point.x - last.x
        val dyScr = point.y - last.y
        panLastPoint = point

        // тянем изображение вправо (dxScr > 0) -> окно уезжает влево по x
        val dxCrt = -(dxScr / plane.xDen)
        val dyCrt =  (dyScr / plane.yDen)

        plane = plane.copy(
            xMin = plane.xMin + dxCrt,
            xMax = plane.xMax + dxCrt,
            yMin = plane.yMin + dyCrt,
            yMax = plane.yMax + dyCrt,
        )
    }

    fun setDynamicIterations(enabled: Boolean) {
        isDynamicIterationsEnabled = enabled
    }

    fun toggleDynamicIterations() {
        isDynamicIterationsEnabled = !isDynamicIterationsEnabled
    }

    fun onCanvasSizeChange(size: IntSize) {
        if (size.width <= 0 || size.height <= 0) return
        plane = plane.copy(width = size.width, height = size.height)
        recomputePlane()
    }

    fun addSelectionPoint(point: Offset) {
        selectionRect = selectionRect.addPoint(point)
    }

    fun clearSelection() {
        if (selectionRect.isDefined) {
            val xMin = Converter.xScrToCrt(selectionRect.topLeft!!.x, plane)
            val yMax = Converter.yScrToCrt(selectionRect.topLeft!!.y, plane)
            val xMax = Converter.xScrToCrt(selectionRect.bottomRight!!.x, plane)
            val yMin = Converter.yScrToCrt(selectionRect.bottomRight!!.y, plane)

            baseXMin = xMin
            baseXMax = xMax
            baseYMin = yMin
            baseYMax = yMax

            recomputePlane()
        }

        selectionRect = selectionRect.clear()
    }
}