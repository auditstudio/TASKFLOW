package com.example

import com.example.ui.DateTimeUtils
import org.junit.Assert.*
import org.junit.Test

class ExampleUnitTest {
    @Test
    fun testAmPmFormatting() {
        assertEquals("09:00 AM", DateTimeUtils.formatTimeToAmPm("09:00"))
        assertEquals("09:00 AM", DateTimeUtils.formatTimeToAmPm("09:00 AM"))
        assertEquals("01:30 PM", DateTimeUtils.formatTimeToAmPm("13:30"))
        assertEquals("12:00 PM", DateTimeUtils.formatTimeToAmPm("12:00"))
        assertEquals("12:00 AM", DateTimeUtils.formatTimeToAmPm("00:00"))
        assertEquals("11:45 PM", DateTimeUtils.formatTimeToAmPm("23:45"))
    }

    @Test
    fun testParseTaskDateTime() {
        val parsed = DateTimeUtils.parseTaskDateTime("2026-06-12", "09:00 AM")
        assertNotNull(parsed)
        assertTrue(parsed!! > 0)
    }

    @Test
    fun testGetTimeAmPmComponents() {
        val (h1, m1, ap1) = DateTimeUtils.getTimeAmPmComponents("09:30 AM")
        assertEquals(9, h1)
        assertEquals(30, m1)
        assertEquals("AM", ap1)

        val (h2, m2, ap2) = DateTimeUtils.getTimeAmPmComponents("15:45")
        assertEquals(3, h2)
        assertEquals(45, m2)
        assertEquals("PM", ap2)
    }

    @Test
    fun testBuildTimeString() {
        assertEquals("09:05 AM", DateTimeUtils.buildTimeString(9, 5, "AM"))
        assertEquals("12:00 PM", DateTimeUtils.buildTimeString(12, 0, "PM"))
    }
}

