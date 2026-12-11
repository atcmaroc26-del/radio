package com.egypt.radio

import com.egypt.radio.data.repository.SeedStations
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.net.URI

/**
 * Guards the two things that made the previous build "broken on install":
 * unusable stream URLs and duplicate primary keys.
 */
class SeedStationsTest {

    @Test
    fun `every curated station has a unique id`() {
        val ids = SeedStations.stations.map { it.id }
        assertEquals("Duplicate station ids", ids.size, ids.toSet().size)
    }

    @Test
    fun `every station has a name`() {
        SeedStations.stations.forEach { station ->
            assertTrue("Station ${station.id} has a blank name", station.name.isNotBlank())
        }
    }

    @Test
    fun `stream URLs are absolute http(s)`() {
        SeedStations.stations.forEach { station ->
            val uri = runCatching { URI(station.streamUrl) }.getOrNull()
            assertTrue("Invalid URL for ${station.id}: ${station.streamUrl}", uri != null)
            assertTrue(
                "Scheme must be http(s) for ${station.id}",
                uri!!.scheme == "http" || uri.scheme == "https"
            )
            assertFalse("Missing host for ${station.id}", uri.host.isNullOrBlank())
        }
    }

    /**
     * Regression test: the app used to ship Zeno.fm URLs containing a signed
     * `zt=` JWT with a 5 minute TTL. Those stations silently died after the
     * token expired, and the tokens pointed at private per-session endpoints.
     */
    @Test
    fun `no stream URL embeds a signed access token`() {
        val forbidden = listOf("zt=", "rj-tok", "rj-ttl", "triton-uid", "aw_0_req_lsid", "dyn-uid")
        SeedStations.stations.forEach { station ->
            forbidden.forEach { marker ->
                assertFalse(
                    "${station.id} embeds a session token ($marker): ${station.streamUrl}",
                    station.streamUrl.contains(marker, ignoreCase = true)
                )
            }
        }
    }

    @Test
    fun `curated stations are marked as curated and not user added`() {
        SeedStations.stations.forEach { station ->
            assertTrue(station.isCurated)
            assertFalse(station.isUserAdded)
        }
    }
}
