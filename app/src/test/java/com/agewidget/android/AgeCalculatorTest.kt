package com.agewidget.android

import com.agewidget.android.core.AgeCalculator
import com.agewidget.android.model.AgeWidgetConfig
import com.agewidget.android.model.ConfigStore
import com.agewidget.android.model.UpdateCadence
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDateTime

class AgeCalculatorTest {

    @Test
    fun standardAgeCalculation() {
        // 1. Standard age calculation matching 25.10.24.12 style
        val birth = LocalDateTime.of(2001, 1, 3, 7, 0, 0)
        val now = LocalDateTime.of(2026, 11, 27, 19, 30, 0)
        val age = AgeCalculator.calculate(birth, now)

        assertEquals(25, age.years)
        assertEquals(10, age.months)
        assertEquals(24, age.days)
        assertEquals(12, age.hours)
    }

    @Test
    fun exactBirthdayBoundary() {
        // 2. Exact birthday boundary (same hour) + segment formatting
        val birth = LocalDateTime.of(2000, 5, 10, 14, 0, 0)
        val now = LocalDateTime.of(2025, 5, 10, 14, 0, 0)
        val age = AgeCalculator.calculate(birth, now)

        assertEquals(25, age.years)
        assertEquals(0, age.months)
        assertEquals(0, age.days)
        assertEquals(0, age.hours)
        assertEquals("00", age.formatSegment(age.months, padTwoDigits = true))
        assertEquals("0", age.formatSegment(age.months, padTwoDigits = false))
    }

    @Test
    fun oneHourBeforeBirthday() {
        // 3. One hour before birthday
        val birth = LocalDateTime.of(2000, 5, 10, 14, 0, 0)
        val now = LocalDateTime.of(2025, 5, 10, 13, 59, 0)
        val age = AgeCalculator.calculate(birth, now)

        assertEquals(24, age.years)
        assertEquals(11, age.months)
        assertEquals(29, age.days)
        assertEquals(23, age.hours)
    }

    @Test
    fun leapDayBirthOnNonLeapYear() {
        // 4. Leap day birth on non-leap year
        val birth = LocalDateTime.of(2000, 2, 29, 0, 0, 0)
        val now = LocalDateTime.of(2001, 3, 1, 5, 0, 0)
        val age = AgeCalculator.calculate(birth, now)

        assertEquals(1, age.years)
        assertEquals(0, age.months)
        assertEquals(1, age.days)
        assertEquals(5, age.hours)
    }

    @Test
    fun futureBirthDateClampedToZero() {
        // 5. Future birth date clamped to zero
        val birth = LocalDateTime.of(2030, 1, 1, 0, 0, 0)
        val now = LocalDateTime.of(2026, 11, 27, 19, 30, 0)
        val age = AgeCalculator.calculate(birth, now)

        assertEquals(0, age.years)
        assertEquals(0, age.months)
        assertEquals(0, age.days)
        assertEquals(0, age.hours)
    }

    @Test
    fun timerWakeupHourly() {
        // 6. Timer wakeup calculation: Hourly
        val now = LocalDateTime.of(2026, 11, 27, 19, 45, 0)
        val ms = AgeCalculator.getMillisUntilNextUpdate(now, UpdateCadence.HOURLY, 0)
        // 15 minutes = 900,000ms + 250ms buffer = 900,250ms
        assertEquals(900_250L, ms)
    }

    @Test
    fun timerWakeupDailyMidnight() {
        // 7. Timer wakeup calculation: Daily (midnight vs birth hour)
        val now = LocalDateTime.of(2026, 11, 27, 22, 0, 0)
        val ms = AgeCalculator.getMillisUntilNextUpdate(now, UpdateCadence.DAILY, 0)
        // 2 hours = 7,200,000ms + 250ms buffer = 7,200,250ms
        assertEquals(7_200_250L, ms)
    }

    @Test
    fun timerWakeupEveryMinute() {
        // 8. Timer wakeup calculation: EveryMinute
        val now = LocalDateTime.of(2026, 11, 27, 19, 45, 20)
        val ms = AgeCalculator.getMillisUntilNextUpdate(now, UpdateCadence.EVERY_MINUTE, 0)
        assertEquals(40_250L, ms)
    }

    @Test
    fun configBirthDateFallbackAndColorParsing() {
        val valid = AgeWidgetConfig(birthDate = "1999-12-31", birthHour = 15)
        assertEquals(LocalDateTime.of(1999, 12, 31, 15, 0), valid.getBirthDateTime())

        val invalid = AgeWidgetConfig(birthDate = "not-a-date", birthHour = 99)
        assertEquals(LocalDateTime.of(2001, 1, 1, 23, 0), invalid.getBirthDateTime())

        assertEquals(0xFFFF3B30.toInt(), ConfigStore.parseHexColor("#FF3B30", 0))
        assertEquals(0x12345678, ConfigStore.parseHexColor("bad", 0x12345678))
    }
}
