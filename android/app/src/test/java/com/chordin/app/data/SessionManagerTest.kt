package com.chordin.app.data

import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.async
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SessionManagerTest {

    @Test
    fun `onUnauthenticated clears token and emits LoggedOut`() = runTest(UnconfinedTestDispatcher()) {
        val store = FakeTokenStore("abc")
        val manager = SessionManager(store)
        val event = async { manager.events.first() }

        manager.onUnauthenticated()

        assertNull(store.token)
        assertEquals(SessionEvent.LoggedOut, event.await())
    }
}
