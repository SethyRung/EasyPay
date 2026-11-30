package com.sethy.easypay.ui.home.components

import org.junit.Assert.assertEquals
import org.junit.Test

class HomeGreetingTest {
    @Test
    fun greeting_changes_at_noon_and_five_pm() {
        assertEquals("Good morning!", greetingForHour(0))
        assertEquals("Good morning!", greetingForHour(11))
        assertEquals("Good afternoon!", greetingForHour(12))
        assertEquals("Good afternoon!", greetingForHour(16))
        assertEquals("Good evening!", greetingForHour(17))
        assertEquals("Good evening!", greetingForHour(23))
    }
}
