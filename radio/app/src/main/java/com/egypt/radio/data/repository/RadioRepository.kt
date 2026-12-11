package com.egypt.radio.data.repository

import com.egypt.radio.data.local.RadioDao
import com.egypt.radio.data.model.Playlist
import com.egypt.radio.data.model.PlaylistStationCrossRef
import com.egypt.radio.data.model.RadioStation
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class RadioRepository @Inject constructor(
    private val radioDao: RadioDao
) {
    val allStations: Flow<List<RadioStation>> = radioDao.getAllStations()
    val favoriteStations: Flow<List<RadioStation>> = radioDao.getFavoriteStations()
    val allPlaylists: Flow<List<Playlist>> = radioDao.getAllPlaylists()
    val recentlyPlayed: Flow<List<RadioStation>> = radioDao.getRecentlyPlayed()

    suspend fun toggleFavorite(id: String) {
        val station = radioDao.getStationById(id)
        station?.let {
            radioDao.updateFavoriteStatus(id, !it.isFavorite)
        }
    }

    suspend fun updateLastPlayed(id: String) {
        radioDao.updateLastPlayed(id, System.currentTimeMillis())
    }

    suspend fun createPlaylist(name: String, description: String = "") {
        val playlist = Playlist(
            id = UUID.randomUUID().toString(),
            name = name,
            description = description
        )
        radioDao.insertPlaylist(playlist)
    }

    suspend fun updatePlaylist(playlist: Playlist) {
        radioDao.updatePlaylist(playlist)
    }

    suspend fun deletePlaylist(playlistId: String) {
        val playlist = radioDao.getPlaylistById(playlistId)
        playlist?.let {
            radioDao.deletePlaylist(it)
        }
    }

    suspend fun addStationToPlaylist(playlistId: String, stationId: String) {
        val currentStations = radioDao.getStationsInPlaylist(playlistId).first()
        val nextPosition = currentStations.size
        radioDao.addStationToPlaylist(PlaylistStationCrossRef(playlistId, stationId, nextPosition))
    }

    suspend fun removeStationFromPlaylist(playlistId: String, stationId: String) {
        radioDao.removeStationFromPlaylist(playlistId, stationId)
    }

    fun getStationsInPlaylist(playlistId: String): Flow<List<RadioStation>> {
        return radioDao.getStationsInPlaylist(playlistId)
    }

    fun getStationCountInPlaylist(playlistId: String): Flow<Int> {
        return radioDao.getStationCountInPlaylist(playlistId)
    }

    suspend fun getPlaylistById(id: String): Playlist? {
        return radioDao.getPlaylistById(id)
    }

    suspend fun initializeDatabase() {
        val currentStations = radioDao.getAllStations().first()
        if (currentStations.size < 10) {
            val initialStations = listOf(
                RadioStation(
                    id = "1",
                    name = "Nogoum FM",
                    streamUrl = "https://audio.nrpstream.com/listen/nogoumfm/radio.mp3",
                    logoUrl = "https://www.nogoumfm.net/wp-content/themes/nogoumfm/images/logo.png",
                    category = "Pop"
                ),
                RadioStation(
                    id = "2",
                    name = "Nile FM",
                    streamUrl = "https://audio.nrpstream.com/listen/nilefm/radio.mp3",
                    logoUrl = "https://www.nilefm.com/wp-content/themes/nilefm/images/logo.png",
                    category = "Pop"
                ),
                RadioStation(
                    id = "3",
                    name = "Radio Masr",
                    streamUrl = "https://live.radiomasr.net/radiomasr/64k/icecast.audio",
                    logoUrl = "https://yt3.googleusercontent.com/ytc/AIdro_m9_fG_Z-OqR-Q3Vj8VvG_V0-f_Q_x_Q_v_Q=s900-c-k-c0x00ffffff-no-rj",
                    category = "News"
                ),
                RadioStation(
                    id = "4",
                    name = "9090 FM",
                    streamUrl = "https://9090streaming.mobtada.com/9090FMEGYPT",
                    logoUrl = "https://yt3.googleusercontent.com/ytc/AIdro_l-T-N-T-N-T-N-T-N-T-N-T-N-T-N-T-N=s900-c-k-c0x00ffffff-no-rj",
                    category = "Talk"
                ),
                RadioStation(
                    id = "5",
                    name = "Nagham FM",
                    streamUrl = "https://live.naghamfm.net/naghamfm/64k/icecast.audio",
                    logoUrl = "https://yt3.googleusercontent.com/ytc/AIdro_m9_fG_Z-OqR-Q3Vj8VvG_V0-f_Q_x_Q_v_Q=s900-c-k-c0x00ffffff-no-rj",
                    category = "Classic"
                ),
                RadioStation(
                    id = "6",
                    name = "Mega FM",
                    streamUrl = "https://live.megafm.net/megafm/64k/icecast.audio",
                    logoUrl = "https://yt3.googleusercontent.com/ytc/AIdro_m9_fG_Z-OqR-Q3Vj8VvG_V0-f_Q_x_Q_v_Q=s900-c-k-c0x00ffffff-no-rj",
                    category = "Pop"
                ),
                RadioStation(
                    id = "7",
                    name = "Shaabi FM",
                    streamUrl = "https://live.shaabifm.net/shaabifm/64k/icecast.audio",
                    logoUrl = "https://yt3.googleusercontent.com/ytc/AIdro_m9_fG_Z-OqR-Q3Vj8VvG_V0-f_Q_x_Q_v_Q=s900-c-k-c0x00ffffff-no-rj",
                    category = "Shaabi"
                ),
                RadioStation(
                    id = "8",
                    name = "El Radio 9090",
                    streamUrl = "https://9090streaming.mobtada.com/9090FMEGYPT",
                    logoUrl = "https://yt3.googleusercontent.com/ytc/AIdro_l-T-N-T-N-T-N-T-N-T-N-T-N-T-N-T-N=s900-c-k-c0x00ffffff-no-rj",
                    category = "Talk"
                ),
                RadioStation(
                    id = "9",
                    name = "Quran Karim",
                    streamUrl = "https://stream.radiojar.com/8s5u5tpdtwzuv",
                    logoUrl = "https://yt3.googleusercontent.com/ytc/AIdro_m9_fG_Z-OqR-Q3Vj8VvG_V0-f_Q_x_Q_v_Q=s900-c-k-c0x00ffffff-no-rj",
                    category = "Quran"
                ),
                RadioStation(
                    id = "10",
                    name = "On Sport FM",
                    streamUrl = "https://onsport.com.eg:8080/radio",
                    logoUrl = "https://yt3.googleusercontent.com/ytc/AIdro_m9_fG_Z-OqR-Q3Vj8VvG_V0-f_Q_x_Q_v_Q=s900-c-k-c0x00ffffff-no-rj",
                    category = "Sports"
                ),
                RadioStation(
                    id = "11",
                    name = "Energy FM",
                    streamUrl = "https://energy.com.eg:8080/radio",
                    logoUrl = "https://yt3.googleusercontent.com/ytc/AIdro_m9_fG_Z-OqR-Q3Vj8VvG_V0-f_Q_x_Q_v_Q=s900-c-k-c0x00ffffff-no-rj",
                    category = "Music"
                ),
                RadioStation(
                    id = "12",
                    name = "Mix FM",
                    streamUrl = "https://mixfm.com.eg:8080/radio",
                    logoUrl = "https://yt3.googleusercontent.com/ytc/AIdro_m9_fG_Z-OqR-Q3Vj8VvG_V0-f_Q_x_Q_v_Q=s900-c-k-c0x00ffffff-no-rj",
                    category = "Music"
                ),
                RadioStation(
                    id = "13",
                    name = "Banha City",
                    streamUrl = "https://banhacity.com:8080/radio",
                    logoUrl = "https://yt3.googleusercontent.com/ytc/AIdro_m9_fG_Z-OqR-Q3Vj8VvG_V0-f_Q_x_Q_v_Q=s900-c-k-c0x00ffffff-no-rj",
                    category = "Talk"
                ),
                RadioStation(
                    id = "14",
                    name = "Radio 6060",
                    streamUrl = "https://6060fm.com:8080/radio",
                    logoUrl = "https://yt3.googleusercontent.com/ytc/AIdro_m9_fG_Z-OqR-Q3Vj8VvG_V0-f_Q_x_Q_v_Q=s900-c-k-c0x00ffffff-no-rj",
                    category = "Talk"
                ),
                RadioStation(
                    id = "15",
                    name = "Mahattat Masr",
                    streamUrl = "https://mahattatmasr.com:8080/radio",
                    logoUrl = "https://yt3.googleusercontent.com/ytc/AIdro_m9_fG_Z-OqR-Q3Vj8VvG_V0-f_Q_x_Q_v_Q=s900-c-k-c0x00ffffff-no-rj",
                    category = "Talk"
                )
            )
            radioDao.insertStations(initialStations)
        }
    }
}
