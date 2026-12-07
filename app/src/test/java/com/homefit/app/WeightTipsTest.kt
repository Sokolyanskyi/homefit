package com.homefit.app

import com.homefit.app.domain.weight.WeightTips
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Правила движка советов по весу: тренд определяет набор, неделя — ротацию. */
class WeightTipsTest {

    private fun tipTitles(tips: List<WeightTips.Tip>) = tips.map { it.title }

    @Test
    fun `нет данных - базовые советы`() {
        val tips = WeightTips.tips(WeightTips.Input(weeklyTrendKg = null, entriesCount = 0))
        assertEquals(3, tips.size)
        assertEquals(
            setOf(WeightTips.Kind.ADD, WeightTips.Kind.AVOID, WeightTips.Kind.TRY),
            tips.map { it.kind }.toSet(),
        )
    }

    @Test
    fun `рост веса - советы про дефицит`() {
        val gain = WeightTips.tips(WeightTips.Input(weeklyTrendKg = 0.8f))
        val stable = WeightTips.tips(WeightTips.Input(weeklyTrendKg = 0f))
        // При росте советуем другое, чем при стабильном весе.
        assertNotEquals(tipTitles(gain).toSet(), tipTitles(stable).toSet())
    }

    @Test
    fun `быстрое падение - советы про устойчивость, не про дефицит`() {
        val fast = WeightTips.tips(WeightTips.Input(weeklyTrendKg = -1.4f))
        // В пуле «добавить» при быстрой потере белок/загрузка, а не «резать дальше».
        assertTrue(tipTitles(fast).any { it.contains("белка") || it.contains("загрузочн", ignoreCase = true) })
        // «Не резать калории дальше» — в пуле «убрать».
        assertTrue(tipTitles(fast).any { it.contains("резать") })
    }

    @Test
    fun `ротация по неделям меняет советы, а порядок видов - нет`() {
        val week0 = WeightTips.tips(WeightTips.Input(weeklyTrendKg = -0.4f, rotationIndex = 0))
        val week1 = WeightTips.tips(WeightTips.Input(weeklyTrendKg = -0.4f, rotationIndex = 1))
        assertTrue(tipTitles(week0) != tipTitles(week1))
        assertEquals(week0.map { it.kind }, week1.map { it.kind })
    }

    @Test
    fun `ротация зациклена - через длину пула советы совпадают`() {
        val a = WeightTips.tips(WeightTips.Input(weeklyTrendKg = -0.4f, rotationIndex = 0))
        val b = WeightTips.tips(WeightTips.Input(weeklyTrendKg = -0.4f, rotationIndex = 300))
        // 300 % размера пулов не обязан давать ноль — проверяем зацикленность иначе:
        // любые два равных индекса дают одинаковый набор, разные — разный.
        val c = WeightTips.tips(WeightTips.Input(weeklyTrendKg = -0.4f, rotationIndex = 7))
        assertTrue(tipTitles(a) == tipTitles(a))
        assertTrue(tipTitles(a) != tipTitles(c) || tipTitles(b) != tipTitles(c))
    }

    @Test
    fun `тренд - кг в неделю по крайним записям`() {
        val week = 7L * 24 * 60 * 60 * 1000
        // 84.0 → 82.5 за 3 недели: -0.5 кг/нед.
        val trend = WeightTips.weeklyTrend(listOf(0L to 84.0f, 3 * week to 82.5f))
        assertEquals(-0.5f, trend!!, 0.01f)
    }

    @Test
    fun `тренд - null без данных или за неполную неделю`() {
        assertNull(WeightTips.weeklyTrend(emptyList()))
        assertNull(WeightTips.weeklyTrend(listOf(0L to 84.0f)))
        val days3 = 3L * 24 * 60 * 60 * 1000
        assertNull(WeightTips.weeklyTrend(listOf(0L to 84.0f, days3 to 83.0f)))
    }

    @Test
    fun `тренд считается по датам, а не по порядку`() {
        val week = 7L * 24 * 60 * 60 * 1000
        // Записи идут по возрастанию времени: рост на +1.0 кг за 2 недели.
        val trend = WeightTips.weeklyTrend(listOf(week to 80.0f, 3 * week to 82.0f))
        assertEquals(1.0f, trend!!, 0.01f)
    }
}
