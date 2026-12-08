package com.homefit.app

import com.homefit.app.ui.weight.weightToY
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Ось Y графика веса: больший вес выше, падение веса - вниз по экрану. */
class WeightChartTest {

    private val bottom = 128.5f
    private val range = 7f

    @Test
    fun `падение веса рисуется вниз`() {
        // 21 ноя 133.5 кг -> 30 ноя 130.5 кг: вес уменьшился, y должен вырасти.
        val yBefore = weightToY(133.5f, bottom, range)
        val yAfter = weightToY(130.5f, bottom, range)
        assertTrue("130.5 кг должно быть ниже на экране, чем 133.5 кг", yAfter > yBefore)
    }

    @Test
    fun `рост веса рисуется вверх`() {
        assertTrue(weightToY(132f, bottom, range) < weightToY(129f, bottom, range))
    }

    @Test
    fun `границы диапазона с отступом от краёв`() {
        assertEquals(0.08f, weightToY(bottom + range, bottom, range), 1e-4f)
        assertEquals(0.88f, weightToY(bottom, bottom, range), 1e-4f)
    }

    @Test
    fun `нулевой диапазон не делит на ноль`() {
        assertEquals(0.5f, weightToY(80f, 80f, 0f), 1e-4f)
    }
}
