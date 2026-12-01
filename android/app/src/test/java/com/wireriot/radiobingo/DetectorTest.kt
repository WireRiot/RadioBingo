package com.wireriot.radiobingo

import org.junit.Assert.assertNull
import org.junit.Test

class DetectorTest {
    @Test
    fun noMatchInEmptyText() {
        assertNull(Detector.detect(""))
    }
}
