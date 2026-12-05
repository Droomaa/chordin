package com.chordin.app.ui.learn

import org.junit.Assert.assertEquals
import org.junit.Test

class CameraPermissionStateTest {

    @Test
    fun granted() {
        assertEquals(CameraPermissionState.Granted, CameraPermissionState.from(granted = true, requestedBefore = true, shouldShowRationale = false))
    }

    @Test
    fun `never asked is NotRequested`() {
        assertEquals(CameraPermissionState.NotRequested, CameraPermissionState.from(granted = false, requestedBefore = false, shouldShowRationale = false))
    }

    @Test
    fun `denied with rationale is Denied`() {
        assertEquals(CameraPermissionState.Denied, CameraPermissionState.from(granted = false, requestedBefore = true, shouldShowRationale = true))
    }

    @Test
    fun `denied without rationale after asking is PermanentlyDenied`() {
        assertEquals(CameraPermissionState.PermanentlyDenied, CameraPermissionState.from(granted = false, requestedBefore = true, shouldShowRationale = false))
    }
}
