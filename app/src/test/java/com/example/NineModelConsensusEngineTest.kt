package com.example

import com.example.core.UnitsAndMath
import com.example.domain.ModelFetchStatus
import com.example.domain.ModelForecastResult
import com.example.domain.NineModelConsensusEngine
import com.example.domain.NwpModelSpec
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class NineModelConsensusEngineTest {

    private fun fakeModel(
        id: String,
        temp: Double?,
        precip24h: Double?,
        status: ModelFetchStatus = ModelFetchStatus.AVAILABLE
    ): ModelForecastResult {
        val spec = NwpModelSpec.ALL_NINE.first { it.id == id }
        return ModelForecastResult(
            modelId = spec.id,
            displayName = spec.displayName,
            shortName = spec.shortName,
            agency = spec.agency,
            resolutionLabel = spec.resolutionLabel,
            status = status,
            currentTempC = temp,
            next24hPrecipSumMm = precip24h
        )
    }

    @Test
    fun `missing models are never treated as zero and are explicitly reported`() {
        val results = listOf(
            fakeModel("ecmwf_ifs", 20.0, 2.0),
            fakeModel("gfs_global", 22.0, null), // missing precip
            fakeModel("icon_global", 21.0, 0.0),
            fakeModel("gem_global", null, null, status = ModelFetchStatus.UNAVAILABLE)
        )

        val consensus = NineModelConsensusEngine.compute(results = results)

        assertEquals(3, consensus.availableModelsCount)
        assertEquals(6, consensus.missingModelNames.size)
        assertTrue(consensus.missingModelNames.contains("CMC GEM"))
        assertEquals(21.0, consensus.avgTempC!!, 0.001)
        // Only 2 models have non-null precip (2.0 and 0.0), mean must be 1.0 (NOT 2.0/3)
        assertEquals(2, consensus.modelsWithPrecipData)
        assertEquals(1.0, consensus.meanPrecip24hMm!!, 0.001)
        assertEquals(1, consensus.modelsSupportingRain)
    }

    @Test
    fun `outlier temperature forecast is detected accurately`() {
        val results = listOf(
            fakeModel("ecmwf_ifs", 25.0, 0.0),
            fakeModel("ecmwf_aifs", 25.2, 0.0),
            fakeModel("gfs_global", 25.1, 0.0),
            fakeModel("icon_global", 24.9, 0.0),
            fakeModel("gem_global", 25.0, 0.0),
            fakeModel("ukmo_global", 25.3, 0.0),
            fakeModel("jma_gsm", 24.8, 0.0),
            fakeModel("meteofrance_arpege", 25.1, 0.0),
            fakeModel("cma_grapes", 32.5, 0.0) // clear warm outlier
        )

        val consensus = NineModelConsensusEngine.compute(results = results)
        assertEquals(9, consensus.availableModelsCount)
        assertTrue(consensus.outlierModelNames.contains("CMA GRAPES"))
        val cma = consensus.models.first { it.modelId == "cma_grapes" }
        assertTrue(cma.isOutlierTemp)
    }

    @Test
    fun `empty available list returns null averages safely`() {
        val consensus = NineModelConsensusEngine.compute(results = emptyList())
        assertEquals(0, consensus.availableModelsCount)
        assertNull(consensus.avgTempC)
        assertNull(consensus.meanPrecip24hMm)
        assertNull(consensus.agreementScorePercent)
    }

    @Test
    fun `meteorological thermodynamic helpers compute accurate values`() {
        val rh = UnitsAndMath.computeRelativeHumidity(20.0, 20.0)
        assertNotNull(rh)
        assertEquals(100.0, rh!!, 0.1)

        val lcl = UnitsAndMath.computeLclMeters(30.0, 20.0)
        assertEquals(1250.0, lcl!!, 0.1)

        val kIndex = UnitsAndMath.computeKIndex(t850 = 18.0, td850 = 12.0, t700 = 8.0, td700 = 4.0, t500 = -12.0)
        assertEquals(38.0, kIndex!!, 0.1)

        val tt = UnitsAndMath.computeTotalTotals(t850 = 18.0, td850 = 12.0, t500 = -12.0)
        assertEquals(54.0, tt!!, 0.1)

        val shear = UnitsAndMath.computeBulkShear(10.0, 180.0, 30.0, 270.0)
        assertNotNull(shear)
        assertTrue(shear!! > 25.0)
    }
}
