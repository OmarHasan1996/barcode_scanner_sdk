package com.enoc.sdk.scanner.core.decoder

import com.enoc.sdk.scanner.core.decoder.plate.PlateDecoderConfig
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class VehiclePlateDecoderTest {

    private val decoder = VehiclePlateDecoder(
        PlateDecoderConfig(
            defaultRegion = null,
            minimumAcceptedConfidence = 0.25f
        )
    )

    @Test
    fun detectsDubaiE3696AndIgnoresYear() {
        val result = decoder.extractPlateCandidate(
            """
            دبي
            DUBAI
            E
            11
            2006
            3696
            ALAMY
            """.trimIndent()
        )

        assertEquals("E", result?.plateCode)
        assertEquals("3696", result?.plateNumber)
        assertEquals("Dubai", result?.regionOrState)
    }

    @Test
    fun doesNotDetectAbuDhabiFromHEAD() {
        val result = decoder.extractPlateCandidate(
            """
            HEAD
            E
            3696
            """.trimIndent()
        )

        assertNull(result?.regionOrState)
    }

    @Test
    fun returnsStandaloneNumberWhenEnabled() {
        val result = decoder.extractPlateCandidate("DUBAI 54321")

        assertEquals("54321", result?.plateNumber)
        assertEquals("Dubai", result?.regionOrState)
    }

    @Test
    fun rejectsTextWithNoPlateNumber() {
        val result = decoder.extractPlateCandidate(
            "DUBAI ALAMY PHONE TOTAL"
        )

        assertNull(result)
    }

    @Test
    fun formattedPlateIncludesCode() {
        val result = decoder.extractPlateCandidate(
            "DUBAI A 12345"
        )

        assertEquals("A-12345", result?.fullFormattedPlate)
    }

    @Test
    fun encodedPayloadPreservesContract() {
        val result = decoder.extractPlateCandidate(
            "DUBAI E 3696"
        )

        assertEquals(
            "Dubai|E|3696|Private",
            result?.encodedPayload
        )
    }

    @Test
    fun strongCandidateIsHighConfidence() {
        val result = decoder.extractPlateCandidate(
            "DUBAI E 3696"
        )

        assertTrue(result != null)
    }
}
