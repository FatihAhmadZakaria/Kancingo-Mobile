package com.kancingo.app.ui.home

import org.junit.Assert.assertEquals
import org.junit.Test

class GreetingProviderTest {

    @Test
    fun `resolves morning greeting between 04 and 10`() {
        assertEquals(TimeOfDayGreeting.MORNING, GreetingProvider.resolve(4))
        assertEquals(TimeOfDayGreeting.MORNING, GreetingProvider.resolve(7))
        assertEquals(TimeOfDayGreeting.MORNING, GreetingProvider.resolve(10))
    }

    @Test
    fun `resolves afternoon greeting between 11 and 14`() {
        assertEquals(TimeOfDayGreeting.AFTERNOON, GreetingProvider.resolve(11))
        assertEquals(TimeOfDayGreeting.AFTERNOON, GreetingProvider.resolve(13))
        assertEquals(TimeOfDayGreeting.AFTERNOON, GreetingProvider.resolve(14))
    }

    @Test
    fun `resolves evening greeting between 15 and 17`() {
        assertEquals(TimeOfDayGreeting.EVENING, GreetingProvider.resolve(15))
        assertEquals(TimeOfDayGreeting.EVENING, GreetingProvider.resolve(17))
    }

    @Test
    fun `resolves night greeting between 18 and 03`() {
        assertEquals(TimeOfDayGreeting.NIGHT, GreetingProvider.resolve(18))
        assertEquals(TimeOfDayGreeting.NIGHT, GreetingProvider.resolve(23))
        assertEquals(TimeOfDayGreeting.NIGHT, GreetingProvider.resolve(0))
        assertEquals(TimeOfDayGreeting.NIGHT, GreetingProvider.resolve(3))
    }
}
