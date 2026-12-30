package com.youji.fuellog.data

import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class UpdateServiceTest {
    @Test
    fun `version comparison follows semantic ordering`() {
        assertEquals(0, UpdateService.compareVersions("1.1.0", "1.1.0"))
        assertEquals(1, UpdateService.compareVersions("1.2.0", "1.1.0"))
        assertEquals(-1, UpdateService.compareVersions("1.0.9", "1.1.0"))
        assertEquals(1, UpdateService.compareVersions("v2.0", "1.9.9"))
    }

    @Test
    fun `unconfigured update service returns not configured`() = runTest {
        val service = UpdateService(manifestUrl = null)
        val result = service.checkForUpdate()
        assertTrue(result is UpdateResult.NotConfigured)
        assertEquals("1.1.0", result.currentVersion)
    }
}
