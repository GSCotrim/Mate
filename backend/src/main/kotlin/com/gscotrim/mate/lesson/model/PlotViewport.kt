package com.gscotrim.mate.lesson.model

private const val FIELD_X = "x"
private const val FIELD_Y = "y"

data class PlotViewport(val x: AxisRange, val y: AxisRange) {

    fun violations(): List<SpecViolation> =
        x.violations().under(FIELD_X) + y.violations().under(FIELD_Y)
}
