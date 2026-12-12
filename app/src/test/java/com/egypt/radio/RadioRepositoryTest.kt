package com.egypt.radio

import com.egypt.radio.data.local.RadioDao
import com.egypt.radio.data.model.RadioStation
import com.egypt.radio.data.remote.RadioBrowserApi
import com.egypt.radio.data.repository.RadioRepository
import com.egypt.radio.data.repository.SeedStations
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import io.mockk.slot
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RadioRepositoryTest {

    private val dao: RadioDao = mockk(relaxed = true)
    private val api: RadioBrowserApi = mockk(relaxed = true)
    private val repository = RadioRepository(dao, api)

    @Test
    fun `initializeDatabase only inserts and never deletes`() = runTest {
        repository.initializeDatabase()

        val inserted = slot<List<RadioStation>>()
        coVerify(exactly = 1) { dao.insertStationsIgnoring(capture(inserted)) }
        assertEquals(SeedStations.stations.size, inserted.captured.size)
        // The old implementation deleted every row before re-inserting it.
        coVerify(exactly = 0) { dao.deleteUserStation(any()) }
        // Artwork is refreshed for curated rows that gained a logo URL, while
        // favourites and play counts are left untouched.
        SeedStations.stations.filter { it.logoUrl.isNotBlank() }.forEach { station ->
            coVerify(exactly = 1) { dao.updateLogoUrl(station.id, station.logoUrl) }
        }
    }

    @Test
    fun `custom station rejects non http urls`() = runTest {
        assertNull(repository.addCustomStation("Radio", "file:///sdcard/x.mp3"))
        assertNull(repository.addCustomStation("Radio", "content://media/1"))
        assertNull(repository.addCustomStation("Radio", "ftp://example.com/a.mp3"))
    }

    @Test
    fun `custom station rejects blank names`() = runTest {
        assertNull(repository.addCustomStation("   ", "https://example.com/stream.mp3"))
    }

    @Test
    fun `custom station accepts https and is marked user added`() = runTest {
        val station = repository.addCustomStation("My Radio", "https://example.com/stream.mp3")
        assertNotNull(station)
        assertTrue(station!!.isUserAdded)
        assertFalse(station.isCurated)
        assertTrue(station.id.startsWith("user_"))
        coVerify { dao.upsertStation(any()) }
    }

    @Test
    fun `adding the same station twice to a playlist reports a duplicate`() = runTest {
        val existing = RadioStation(
            id = "eg_nogoum",
            name = "Nogoum FM",
            streamUrl = "https://example.com/a.mp3"
        )
        coEvery { dao.getStationById("eg_nogoum") } returns existing
        coEvery { dao.getStationsInPlaylist("p1") } returns flowOf(listOf(existing))

        assertFalse(repository.addStationToPlaylist("p1", "eg_nogoum"))
    }

    @Test
    fun `adding to an empty playlist succeeds and appends at position zero`() = runTest {
        val existing = RadioStation(
            id = "eg_nile",
            name = "Nile FM",
            streamUrl = "https://example.com/b.mp3"
        )
        coEvery { dao.getStationById("eg_nile") } returns existing
        coEvery { dao.getStationsInPlaylist("p2") } returns flowOf(emptyList())

        assertTrue(repository.addStationToPlaylist("p2", "eg_nile"))
        coVerify {
            dao.addStationToPlaylist(
                match { it.playlistId == "p2" && it.stationId == "eg_nile" && it.position == 0 }
            )
        }
    }

    @Test
    fun `moveStation rewrites positions densely`() = runTest {
        val a = RadioStation(id = "a", name = "A", streamUrl = "https://a")
        val b = RadioStation(id = "b", name = "B", streamUrl = "https://b")
        val c = RadioStation(id = "c", name = "C", streamUrl = "https://c")
        coEvery { dao.getStationsInPlaylist("p") } returns flowOf(listOf(a, b, c))

        repository.moveStation("p", "c", -1)

        coVerify { dao.updatePosition("p", "a", 0) }
        coVerify { dao.updatePosition("p", "c", 1) }
        coVerify { dao.updatePosition("p", "b", 2) }
    }

    @Test
    fun `favourite toggles off when the station is already a favourite`() = runTest {
        coEvery { dao.getStationById("x") } returns RadioStation(
            id = "x",
            name = "X",
            streamUrl = "https://x",
            isFavorite = true
        )
        repository.toggleFavorite("x")
        coVerify { dao.updateFavoriteStatus("x", false) }
    }
}
