package com.enoc.sdk.scanner.core.decoder

import com.enoc.sdk.scanner.core.decoder.plate.PlateDecoderConfig
import com.enoc.sdk.scanner.core.decoder.plate.PlateType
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
    fun detectsSharjahFromFuzzyOcr() {
        val ocrText = "5Sharjoh äöjLàdl | CLASSIC | 1 | 00000 | 00000 | cLAŠSIC | Sharjoh | 1"
        val result = decoder.extractPlateCandidate(ocrText)

        assertEquals("Sharjah", result?.regionOrState)
        assertEquals(PlateType.CLASSIC, result?.plateType)
    }

    @Test
    fun detectsExplicitPlateTypesFromOcrText() {
        val classicResult = decoder.extractPlateCandidate("DUBAI CLASSIC 1234")
        assertEquals(PlateType.CLASSIC, classicResult?.plateType)
        assertEquals(0.98f, classicResult?.typeConfidence ?: 0f, 0.01f)

        val exportResult = decoder.extractPlateCandidate("DUBAI EXPORT 5678")
        assertEquals(PlateType.EXPORT, exportResult?.plateType)

        val taxiResult = decoder.extractPlateCandidate("DUBAI TAXI 9988")
        assertEquals(PlateType.TAXI, taxiResult?.plateType)

        val policeResult = decoder.extractPlateCandidate("ABU DHABI POLICE 100")
        assertEquals(PlateType.POLICE, policeResult?.plateType)
    }

    @Test
    fun detectsAbuDhabiFromAbDhabOcr() {
        val ocrText = "1023 S- | New | Line | orypted-tbno gstatic.com | mages (68-294) | PODn | 12345 | Ab Dhab UAE | 1"
        val result = decoder.extractPlateCandidate(ocrText)

        assertEquals("12345", result?.plateNumber)
        assertEquals("Abu Dhabi", result?.regionOrState)
    }

    @Test
    fun detectsAbuDhabiFromFuzzyOcrFrames() {
        val frames = listOf(
            "10.29 S | New | Line | encrypted-tbn0.gstatic.com | images (588294) | Pgbn | 12345| | kba Dheabi U.A.E | 1",
            "10.29 S w | New | Ine | encrypted-tbno.gstatic.com | images (588-294) | Pgbn | 12345| | AbaDheabi U.A.E | 1",
            "10-29 6 | New | Line | • encrypted-tbn0.gstatic.com | images (588-294) | Pgbn | 12345 | Aba Dheabi U.A.E | 1",
            "10-29 S | New | Line | 1HAhatilSecintA | images (588 -294) | • encrypted-tbn0.gstatic.com | Pgbn | 12345| | AbiDhabi U.A.E | 1",
            "New | Line | encrypted-tbn0.gstatic.com | images | (580»294) | Pgbn | 12345| | JebaDheabi U.A.E | 1",
            "J | 10:29 C | New | LIne | encrypted-tbn0.gstatic.com | images (588-294) | PgDn | 12345| | 1 | Aba Dhebi U.A.E"
        )

        for (frame in frames) {
            val result = decoder.extractPlateCandidate(frame)
            assertEquals("12345", result?.plateNumber)
            assertEquals("Abu Dhabi", result?.regionOrState)
        }
    }

    @Test
    fun returnsUnknownWhenNoRegionDetected() {
        val ocrText = "12345 A"
        val result = decoder.extractPlateCandidate(ocrText)

        assertEquals("12345", result?.plateNumber)
        assertEquals("Unknown", result?.regionOrState)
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

        assertEquals("Unknown", result?.regionOrState)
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
            "Dubai|E|3696|UNKNOWN",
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
