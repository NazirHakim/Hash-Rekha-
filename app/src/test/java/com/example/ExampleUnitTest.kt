package com.example

import com.example.data.SampleReadingProvider
import com.example.data.model.PalmLineType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {
    @Test
    fun sampleReading_hasAllLinesAndNormalizedPoints() {
        val sample = SampleReadingProvider.createSampleReport()
        assertEquals(6, sample.leftHand.lines.size)
        assertEquals(6, sample.rightHand.lines.size)

        val expectedKeys = PalmLineType.entries.map { it.key }.toSet()
        assertEquals(expectedKeys, sample.leftHand.lines.map { it.lineKey }.toSet())
        assertEquals(expectedKeys, sample.rightHand.lines.map { it.lineKey }.toSet())

        (sample.leftHand.lines + sample.rightHand.lines).forEach { line ->
            assertTrue(line.points.size >= 2)
            line.points.forEach { pt ->
                assertTrue(pt.x in 0f..1f)
                assertTrue(pt.y in 0f..1f)
            }
        }
    }
}
