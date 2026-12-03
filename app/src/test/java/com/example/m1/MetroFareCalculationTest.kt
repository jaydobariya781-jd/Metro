package com.example.m1

import com.example.m1.admin.StationManager
import com.example.m1.admin.StationModel
import org.junit.Assert.assertEquals
import org.junit.Test

class MetroFareCalculationTest {

    private fun sampleNetwork(): List<StationModel> = listOf(
        // Blue Line
        StationModel("ST-05", "Thaltej Gam", "THG", StationManager.LINE_BLUE, "Elevated", true),
        StationModel("ST-06", "Thaltej", "THL", StationManager.LINE_BLUE, "Elevated", true),
        StationModel("ST-07", "Doordarshan Kendra", "DDK", StationManager.LINE_BLUE, "Elevated", true),
        StationModel("ST-08", "Gurukul Road", "GKR", StationManager.LINE_BLUE, "Elevated", true),
        StationModel("ST-09", "Gujarat University", "GJU", StationManager.LINE_BLUE, "Elevated", true),
        StationModel("ST-10", "Commerce Six Road", "CSR", StationManager.LINE_BLUE, "Elevated", true),
        StationModel("ST-11", "SP Stadium", "SPS", StationManager.LINE_BLUE, "Elevated", true),
        StationModel("ST-12", "Old High Court", "OHC", StationManager.LINE_BLUE, "Elevated", true),
        StationModel("ST-13", "Shahpur", "SHP", StationManager.LINE_BLUE, "Underground", true),
        StationModel("ST-14", "Gheekanta", "GHK", StationManager.LINE_BLUE, "Underground", true),
        StationModel("ST-15", "Kalupur Railway Station", "KLP", StationManager.LINE_BLUE, "Underground", true),
        StationModel("ST-17", "Apparel Park", "APK", StationManager.LINE_BLUE, "Elevated", true),
        StationModel("ST-18", "Amraiwadi", "AMW", StationManager.LINE_BLUE, "Elevated", true),
        StationModel("ST-19", "Rabari Colony", "RBC", StationManager.LINE_BLUE, "Elevated", true),
        StationModel("ST-20", "Vastral", "VST", StationManager.LINE_BLUE, "Elevated", true),
        StationModel("ST-21", "Nirant Cross Road", "NCR", StationManager.LINE_BLUE, "Elevated", true),
        StationModel("ST-22", "Vastral Gam", "VSG", StationManager.LINE_BLUE, "Elevated", true),
        // Red Line
        StationModel("ST-23", "APMC", "APM", StationManager.LINE_RED, "Elevated", true),
        StationModel("ST-24", "Jivraj Park", "JVP", StationManager.LINE_RED, "Elevated", true),
        StationModel("ST-25", "Rajiv Nagar", "RJN", StationManager.LINE_RED, "Elevated", true),
        StationModel("ST-26", "Shreyas", "SHR", StationManager.LINE_RED, "Elevated", true),
        StationModel("ST-27", "Paldi", "PLD", StationManager.LINE_RED, "Elevated", true),
        StationModel("ST-28", "Gandhigram", "GDG", StationManager.LINE_RED, "Elevated", true),
        StationModel("ST-29", "Usmanpura", "USM", StationManager.LINE_RED, "Elevated", true),
        StationModel("ST-30", "Vijay Nagar", "VJN", StationManager.LINE_RED, "Elevated", true),
        StationModel("ST-31", "Vadaj", "VDJ", StationManager.LINE_RED, "Elevated", true),
        StationModel("ST-32", "Ranip", "RNP", StationManager.LINE_RED, "Elevated", true),
        StationModel("ST-33", "Sabarmati Railway Station", "SRS", StationManager.LINE_RED, "Elevated", true),
        // Green Line
        StationModel("ST-35", "Koteshwar Road", "KTR", StationManager.LINE_GREEN, "Elevated", true),
        StationModel("ST-36", "Vishwakarma College", "VKC", StationManager.LINE_GREEN, "Elevated", true),
        StationModel("ST-39", "GNLU", "GNL", StationManager.LINE_GREEN, "Elevated", true),
        StationModel("ST-41", "GIFT City", "GFT", StationManager.LINE_GREEN, "Elevated", true)
    )

    @Test
    fun blueLineSameCorridorCalculatesCorrectStopsAndSlab() {
        val network = sampleNetwork()
        // Old High Court -> Kalupur Railway Station = 3 stops -> ₹15
        val stops = MetroData.calculateStops(network, "Old High Court", "Kalupur Railway Station")
        assertEquals(3, stops)
        assertEquals(15.0, MetroData.calculateFareForStations(network, "Old High Court", "Kalupur Railway Station", 1), 0.001)
    }

    @Test
    fun redLineViaOldHighCourtCalculatesCorrectStopsAndSlab() {
        val network = sampleNetwork()
        // Paldi -> Old High Court = 2 stops (Paldi -> Gandhigram -> Old High Court) -> ₹10
        assertEquals(2, MetroData.calculateStops(network, "Paldi", "Old High Court"))
        assertEquals(10.0, MetroData.calculateFareForStations(network, "Paldi", "Old High Court", 1), 0.001)

        // APMC -> Ranip spans across Old High Court on Red Line (10 stops -> ₹25)
        assertEquals(10, MetroData.calculateStops(network, "APMC", "Ranip"))
        assertEquals(25.0, MetroData.calculateFareForStations(network, "APMC", "Ranip", 1), 0.001)
    }

    @Test
    fun blueToRedInterchangeViaOldHighCourtSumsBothLegs() {
        val network = sampleNetwork()
        // Paldi (Red: 2 stops to OHC) + Kalupur (Blue: 3 stops from OHC) = 5 stops -> ₹15
        assertEquals(5, MetroData.calculateStops(network, "Paldi", "Kalupur Railway Station"))
        assertEquals(15.0, MetroData.calculateFareForStations(network, "Paldi", "Kalupur Railway Station", 1), 0.001)

        // APMC (Red: 6 stops to OHC) + Vastral Gam (Blue: 9 stops from OHC) = 15 stops -> ₹30
        assertEquals(15, MetroData.calculateStops(network, "APMC", "Vastral Gam"))
        assertEquals(30.0, MetroData.calculateFareForStations(network, "APMC", "Vastral Gam", 1), 0.001)
    }

    @Test
    fun greenLineCrossCorridorAndMultipliersWorkCleanly() {
        val network = sampleNetwork()
        // Koteshwar Road -> GIFT City = 3 stops on Green Line -> ₹15 single, 2 passengers return = ₹60
        assertEquals(3, MetroData.calculateStops(network, "Koteshwar Road", "GIFT City"))
        assertEquals(60.0, MetroData.calculateFareForStations(network, "Koteshwar Road", "GIFT City", 2, isReturn = true), 0.001)

        // Sabarmati Railway Station (end of Red) -> Koteshwar Road (start of Green) = 1 stop -> ₹10
        assertEquals(1, MetroData.calculateStops(network, "Sabarmati Railway Station", "Koteshwar Road"))
    }

    @Test
    fun newlyAddedAndRenamedStationsCalculateCorrectly() {
        val modifiedNetwork = sampleNetwork().map {
            if (it.id == "ST-15") it.copy(name = "Kalupur Junction") else it
        } + StationModel("ST-99", "Bopal Terminal", "BPL", StationManager.LINE_BLUE, "Elevated", true)

        // Newly added Bopal Terminal on Blue Line -> Old High Court (via Blue Line, 10 stops -> ₹25)
        val stopsToOhc = MetroData.calculateStops(modifiedNetwork, "Bopal Terminal", "Old High Court")
        assertEquals(10, stopsToOhc)
        assertEquals(25.0, MetroData.calculateFareForStations(modifiedNetwork, "Bopal Terminal", "Old High Court", 1), 0.001)

        // Renamed Kalupur Junction still keeps exact 3-stop Blue distance from Old High Court
        assertEquals(3, MetroData.calculateStops(modifiedNetwork, "Old High Court", "Kalupur Junction"))
    }
}
