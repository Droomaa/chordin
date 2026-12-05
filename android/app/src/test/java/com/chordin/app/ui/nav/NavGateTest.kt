package com.chordin.app.ui.nav

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class NavGateTest {

    @Test
    fun `subscribe entry hidden for premium`() {
        assertFalse(NavGate.showSubscribeEntry(isPremium = true))
    }

    @Test
    fun `subscribe entry shown for free user`() {
        assertTrue(NavGate.showSubscribeEntry(isPremium = false))
    }

    @Test
    fun `subscribe route redirects premium user to home`() {
        assertEquals("home", NavGate.subscribeRoute(isPremium = true, origin = "profile"))
    }

    @Test
    fun `subscribe route for free user carries encoded origin`() {
        assertEquals("subscribe?origin=learn%2Fsong%2F31", NavGate.subscribeRoute(isPremium = false, origin = "learn/song/31"))
    }

    @Test
    fun `free user sees five tabs with plus`() {
        assertEquals(
            listOf(Tab.HOME, Tab.LIBRARY, Tab.LEARN, Tab.PLUS, Tab.PROFILE),
            NavGate.tabs(isPremium = false),
        )
        assertEquals(1, NavGate.slots(Tab.PROFILE, isPremium = false))
    }

    @Test
    fun `premium user loses plus tab and profile spans two slots`() {
        assertEquals(listOf(Tab.HOME, Tab.LIBRARY, Tab.LEARN, Tab.PROFILE), NavGate.tabs(isPremium = true))
        assertEquals(2, NavGate.slots(Tab.PROFILE, isPremium = true))
        assertEquals(1, NavGate.slots(Tab.HOME, isPremium = true))
    }

    @Test
    fun `active tab follows route pattern`() {
        assertEquals(Tab.HOME, NavGate.tabFor(Routes.HOME))
        assertEquals(Tab.PLUS, NavGate.tabFor(Routes.SUBSCRIBE_PATTERN))
        assertEquals(Tab.PROFILE, NavGate.tabFor(Routes.PROFILE))
        assertEquals(null, NavGate.tabFor(Routes.LEARN_SONG))
        assertEquals(null, NavGate.tabFor(null))
    }
}
