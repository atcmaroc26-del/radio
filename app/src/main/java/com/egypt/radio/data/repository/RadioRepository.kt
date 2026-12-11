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
    val favoriteStationsAZ: Flow<List<RadioStation>> = radioDao.getFavoriteStationsAZ()
    val favoriteStationsMostPlayed: Flow<List<RadioStation>> = radioDao.getFavoriteStationsMostPlayed()
    val allPlaylists: Flow<List<Playlist>> = radioDao.getAllPlaylists()
    val recentlyPlayed: Flow<List<RadioStation>> = radioDao.getRecentlyPlayed()
    val mostPlayed: Flow<List<RadioStation>> = radioDao.getMostPlayed()

    suspend fun toggleFavorite(stationId: String) {
        val existing = radioDao.getStationById(stationId)
        if (existing != null) {
            radioDao.updateFavoriteStatus(stationId, !existing.isFavorite)
        }
    }

    suspend fun toggleFavorite(station: RadioStation) {
        val existing = radioDao.getStationById(station.id)
        if (existing == null) {
            radioDao.insertStations(listOf(station.copy(isFavorite = true)))
        } else {
            radioDao.updateFavoriteStatus(station.id, !existing.isFavorite)
        }
    }

    suspend fun updateLastPlayed(stationId: String) {
        radioDao.updateLastPlayed(stationId, System.currentTimeMillis())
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
        playlist?.let { radioDao.deletePlaylist(it) }
    }

    suspend fun addStationToPlaylist(playlistId: String, stationId: String): Boolean {
        val station = radioDao.getStationById(stationId) ?: return false
        val currentStations = radioDao.getStationsInPlaylist(playlistId).first()
        if (currentStations.any { it.id == stationId }) {
            return false
        }
        val nextPosition = currentStations.size
        radioDao.addStationToPlaylist(PlaylistStationCrossRef(playlistId, stationId, nextPosition))
        return true
    }

    suspend fun addStationToPlaylist(playlistId: String, station: RadioStation): Boolean {
        radioDao.insertStations(listOf(station))
        val currentStations = radioDao.getStationsInPlaylist(playlistId).first()
        if (currentStations.any { it.id == station.id }) {
            return false
        }
        val nextPosition = currentStations.size
        radioDao.addStationToPlaylist(PlaylistStationCrossRef(playlistId, station.id, nextPosition))
        return true
    }

    suspend fun removeStationFromPlaylist(playlistId: String, stationId: String) {
        radioDao.removeStationFromPlaylist(playlistId, stationId)
    }

    fun getStationsInPlaylist(playlistId: String): Flow<List<RadioStation>> {
        return radioDao.getStationsInPlaylist(playlistId)
    }

    suspend fun getPlaylistById(id: String): Playlist? {
        return radioDao.getPlaylistById(id)
    }

    fun getAllLocalStations(): Flow<List<RadioStation>> {
        return radioDao.getAllStations()
    }

    suspend fun initializeDatabase() {
        val initialStations = listOf(
            RadioStation(
                id = "eg_nogoum",
                name = "Nogoum FM 100.6",
                arabicName = "نجوم إف إم",
                streamUrl = "https://audio.nrpstream.com/listen/nogoumfm/radio.mp3",
                logoUrl = "https://www.radio.net/300/nogoum.png?version=fad60461cf3ab7b51c47ff0ce2c16541e394ed6b",
                category = "Music",
                arabicCategory = "موسيقى"
            ),
            RadioStation(
                id = "eg_nile",
                name = "Nile FM 104.2",
                arabicName = "نايل إف إم",
                streamUrl = "https://audio.nrpstream.com/listen/nile_fm/radio.mp3",
                logoUrl = "https://play-lh.googleusercontent.com/8hZPyBHI_8Ks7whJuhL3d1fgC_N4XAjS8lF0M-nOmXKdazYm_asorYcA3C7TgMHDdr79",
                category = "English Pop",
                arabicCategory = "أجنبي"
            ),
            RadioStation(
                id = "eg_9090",
                name = "Radio 9090 FM",
                arabicName = "الراديو 9090",
                streamUrl = "https://9090streaming.mobtada.com/9090FMEGYPT",
                logoUrl = "https://cdn-radiotime-logos.tunein.com/s210036g.png",
                category = "Talk",
                arabicCategory = "منوعات"
            ),
            RadioStation(
                id = "eg_90s",
                name = "90s FM",
                arabicName = "تسعينات إف إم",
                streamUrl = "https://eu1.fastcast4u.com/proxy/prontofm?mp=/1",
                logoUrl = "https://static2.mytuner.mobi/media/tvos_radios/w6C8abXm33.png",
                category = "Music",
                arabicCategory = "موسيقى"
            ),
            RadioStation(
                id = "eg_arab_mix",
                name = "Arab Mix FM",
                arabicName = "أراب ميكس",
                streamUrl = "https://stream.zenolive.com/efx5psd00qruv",
                logoUrl = "https://zeno.fm/_ipx/_/https://images.zeno.fm/-uRbalr-5Qoex8ND-QaGD7XvZbuBMQ-ZrRrfULVGdnM/rs:fill:288:288/g:ce:0:0/aHR0cHM6Ly9wcm94eS56ZW5vLmZtL2NvbnRlbnQvc3RhdGlvbnMvYWd4emZucGxibTh0YzNSaGRITnlNZ3NTQ2tGMWRHaERiR2xsYm5RWWdJRGd5ZVBIOVFzTUN4SU9VM1JoZEdsdmJsQnliMlpwYkdVWWdJRGcwZG5KdkFvTW9nRUVlbVZ1YncvaW1hZ2UvP3U9MTc3NjM5MDUzMDAwMA.webp",
                category = "Music",
                arabicCategory = "موسيقى"
            ),
            RadioStation(
                id = "eg_nrj",
                name = "NRJ Egypt FM 92.1",
                arabicName = "إنرجي مصر",
                streamUrl = "https://nrjstreaming.ahmed-melege.com/nrjegypt",
                logoUrl = "https://yt3.googleusercontent.com/ytc/AIdro_kY1ZkIHQQ9LPEH7_LSRG4D4hg-wc-joAyNPInbK3YjDw=s900-c-k-c0x00ffffff-no-rj",
                category = "Music",
                arabicCategory = "موسيقى"
            ),
            RadioStation(
                id = "eg_onsport",
                name = "ON Sport FM 93.7",
                arabicName = "أون سبورت",
                streamUrl = "https://carina.streamerr.co:2020/stream/OnSportFM/;",
                logoUrl = "https://play-lh.googleusercontent.com/ScrEK-542jVYYYzxn8PMxJGkc61u33koK1FM9v0rdNcWEuQeP2GqaO-N-t5sffMvdQCuZa6J7Npbcwzw3kkLP_c",
                category = "Sports",
                arabicCategory = "رياضة"
            ),
            RadioStation(
                id = "eg_quran_fm",
                name = "Quran FM",
                arabicName = "إذاعة القرآن",
                streamUrl = "https://n11.radiojar.com/8s5u5tpdtwzuv?rj-ttl=5&rj-tok=AAABnhtRMMMADluYJ7uvIBYMSA",
                logoUrl = "https://liveradiu.com/wp-content/uploads/2022/06/holy-quran-cairo.jpg",
                category = "Religious",
                arabicCategory = "ديني"
            ),
            RadioStation(
                id = "eg_nagham",
                name = "Nagham FM 105.3",
                arabicName = "نغم إف إم",
                streamUrl = "https://ahmsamir.radioca.st/stream",
                logoUrl = "https://static.wikia.nocookie.net/logopedia/images/d/db/Nagham_FM_Logo_2016.png/revision/latest/scale-to-width-down/340?cb=20250126070531",
                category = "Music",
                arabicCategory = "موسيقى"
            ),
            RadioStation(
                id = "eg_mega",
                name = "Mega FM 92.7",
                arabicName = "ميجا إف إم",
                streamUrl = "https://megafm927.radioca.st/stream",
                logoUrl = "https://egypt.mom-rsf.org/uploads/tx_lfrogmom/media/15027-1456_import.jpg",
                category = "Modern Hits",
                arabicCategory = "أحدث الأغاني"
            ),
            RadioStation(
                id = "eg_hits",
                name = "Radio Hits 88.2",
                arabicName = "راديو هيتس",
                streamUrl = "https://radiohits882.radioca.st/;",
                logoUrl = "https://static-media.streema.com/media/cache/07/17/0717fc87faf0bf7cc5dd66515f924839.png",
                category = "Modern Hits",
                arabicCategory = "أحدث الأغاني"
            ),
            RadioStation(
                id = "eg_robinson",
                name = "ROBINSON FM 102.0",
                arabicName = "روبنسون إف إم",
                streamUrl = "https://s37.derstream.net/robinsonfm.mp3",
                logoUrl = "https://www.radio.net/175/robinsonfm.png?version=5f02c6dd142720c4b5932a37e19a4620af71f570",
                category = "Music",
                arabicCategory = "موسيقى"
            ),
            RadioStation(
                id = "eg_shaabi",
                name = "Shaabi FM",
                arabicName = "شعبي إف إم",
                streamUrl = "https://radio95.radioca.st/;?triton-uid=cookie%3Ac365a34a-e14b-4edf-8bef-da18a96d2b62&aw_0_req_lsid=078b494422b9f4eb3cd039baa51ddeef",
                logoUrl = "https://pbs.twimg.com/profile_images/1009825262945685504/aEI77zcP_400x400.jpg",
                category = "Music",
                arabicCategory = "موسيقى"
            ),
            RadioStation(
                id = "eg_gouna",
                name = "El Gouna Radio",
                arabicName = "راديو الجونة",
                streamUrl = "https://stream-286.zeno.fm/bsvre10feq8uv?zt=eyJhbGciOiJIUzI1NiJ9.eyJzdHJlYW0iOiJic3ZyZTEwZmVxOHV2IiwiaG9zdCI6InN0cmVhbS0yODYuemVuby5mbSIsInJ0dGwiOjUsImp0aSI6InRpOFZreHY0UVN5Z1Q2U1RmbTNTTUEiLCJpYXQiOjE3Nzg1NzUxMTgsImV4cCI6MTc3ODU3NTE3OH0.aqRXadepvi-ulM-hv3VwPmTQKKQizHhkQJfb-CI49Mw&aw_0_req_lsid=47b4b1e261cf62aaabebebf42c7be30c",
                logoUrl = "https://static-media.streema.com/media/cache/df/91/df91d8587cf531311a20fc00600007db.jpg",
                category = "Music",
                arabicCategory = "موسيقى"
            ),
            RadioStation(
                id = "eg_hosary",
                name = "Hosary Quran",
                arabicName = "إذاعة الشيخ الحصري",
                streamUrl = "https://stream.zeno.fm/vsfa9n4g698uv?dyn-uid=209494078759864151&an-uid=5967953589792262933&dot-uid=0d5a22040089c4e4aa43e504&amb-uid=3590507027028748167&dbm-uid=CAESEAVCxALuxaUh8dXrqehllcI&cto-uid=8d2c991d-e174-463f-bb05-23effbe0f815-6a02e24f-5452&bsw-uid=c3a04236-97c9-4d96-a781-fb7a4d15a2b4&aw_0_req_lsid=47b4b1e261cf62aaabebebf42c7be30c",
                logoUrl = "https://play-lh.googleusercontent.com/9FBqiOH8Bs-BpTNN8O1fM784E397gsHHVxFj3sYNMWiacGuTlBtxc0nQIzZKXDhcpQ=w240-h480-rw",
                category = "Religious",
                arabicCategory = "ديني"
            ),
            RadioStation(
                id = "eg_kawkab",
                name = "Kawkab El Sharq Echo",
                arabicName = "كوكب الشرق صدى صوت",
                streamUrl = "https://stream.zeno.fm/xu1k6s61rxhvv?dyn-uid=209494078759864151&an-uid=5967953589792262933&dot-uid=0d5a22040089c4e4aa43e504&amb-uid=3590507027028748167&dbm-uid=CAESEAVCxALuxaUh8dXrqehllcI&cto-uid=8d2c991d-e174-463f-bb05-23effbe0f815-6a02e24f-5452&bsw-uid=c3a04236-97c9-4d96-a781-fb7a4d15a2b4&aw_0_req_lsid=47b4b1e261cf62aaabebebf42c7be30c",
                logoUrl = "https://zeno.fm/_ipx/_/https://images.zeno.fm/VcEz9TFJviIsdnf_qfgIs_lAmk2KQAvw0PZEd1dbV68/rs:fill:288:288/g:ce:0:0/aHR0cHM6Ly9wcm94eS56ZW5vLmZtL2NvbnRlbnQvc3RhdGlvbnMvYWd4emZucGxibTh0YzNSaGRITnlNZ3NTQ2tGMWRHaERiR2xsYm5RWWdJRElsdmY3andvTUN4SU9VM1JoZEdsdmJsQnliMlpwYkdVWWdJREkxcnJpbHdvTW9nRUVlbVZ1YncvaW1hZ2UvP3U9MTY2MTg1NTc1NjAwMA.webp",
                category = "Music",
                arabicCategory = "موسيقى"
            ),
            RadioStation(
                id = "eg_cairo_islamic",
                name = "Cairo Islamic Radio",
                arabicName = "راديو القاهرة الإسلامي",
                streamUrl = "https://stream-283.zeno.fm/jwvrbg1mghotv?zt=eyJhbGciOiJIUzI1NiJ9.eyJzdHJlYW0iOiJqd3ZyYmcxbWdob3R2IiwiaG9zdCI6InN0cmVhbS0yODMuemVuby5mbSIsInJ0dGwiOjUsImp0aSI6IktlbU5sQjA5UUFhT1lUMnEzMDY3MXciLCJpYXQiOjE3Nzk4ODMzNTMsImV4cCI6MTc3OTg4MzQxM30.Sp3OcGyJYbEvn7yUNqPKs9fCIGT0HHqYXu__oukI02k",
                logoUrl = "https://zeno.fm/_ipx/_/https://images.zeno.fm/erD8_5ne6E_o2PxqBkUJ_nVm9_xU6JIu1o5V68jP7po/rs:fill:288:288/g:ce:0:0/aHR0cHM6Ly9wcm94eS56ZW5vLmZtL2NvbnRlbnQvc3RhdGlvbnMvMGMxN2I1YzktNmVlZC00ZTljLTkxMmMtODdjZTMxYzdjNjllL2ltYWdlLz91PTE3NzYzOTA4NjAwMDA.webp",
                category = "Religious",
                arabicCategory = "ديني"
            ),
            RadioStation(
                id = "eg_days_old",
                name = "Days Old Radio",
                arabicName = "راديو الأيام القديمة",
                streamUrl = "https://stream-282.zeno.fm/aqx3usbtsg0uv?zt=eyJhbGciOiJIUzI1NiJ9.eyJzdHJlYW0iOiJhcXgzdXNidHNnMHV2IiwiaG9zdCI6InN0cmVhbS0yODIuemVuby5mbSIsInJ0dGwiOjUsImp0aSI6ImdvRURCd0x6VG8tYUxRZE1OSmFDemciLCJpYXQiOjE3Nzk4ODM0MTQsImV4cCI6MTc3OTg4MzQ3NH0.XB6svK9R_oAPSI0hoxmtZJid6ZAxfkx0GVGgdA0lfjA",
                logoUrl = "https://zeno.fm/_ipx/_/https://images.zeno.fm/kM9XBi48wHNd45VCJW-hYW0KnT5uD-QDXqLGdTG2do4/rs:fill:288:288/g:ce:0:0/aHR0cHM6Ly9wcm94eS56ZW5vLmZtL2NvbnRlbnQvc3RhdGlvbnMvYWd4emZucGxibTh0YzNSaGRITnlNZ3NTQ2tGMWRHaERiR2xsYm5RWWdJRFFucFM3NWdnTUN4SU9VM1JoZEdsdmJsQnliMlpwYkdVWWdJRFEzc2lKb2dzTW9nRUVlbVZ1YncvaW1hZ2UvP3U9MTY2MTMxMzQ5NjAwMA.webp",
                category = "Music",
                arabicCategory = "موسيقى"
            ),
            RadioStation(
                id = "eg_fayrouz",
                name = "Fayrouz",
                arabicName = "فيروز",
                streamUrl = "https://stream-178.zeno.fm/xkhnk4vee18uv?zt=eyJhbGciOiJIUzI1NiJ9.eyJzdHJlYW0iOiJ4a2huazR2ZWUxOHV2IiwiaG9zdCI6InN0cmVhbS0xNzguemVuby5mbSIsInJ0dGwiOjUsImp0aSI6IkxvWVpmMENZVHZHSnpFZmZidG9vb1EiLCJpYXQiOjE3Nzk4ODM0NDQsImV4cCI6MTc3OTg4MzUwNH0.Ets52uf8j4gv1f456r4UtULo9b_uPhYFavG83QwsTzI&acu-uid=1465571098461&dyn-uid=1311523936061541329&an-uid=212271687332743386&dot-uid=0d68220400571e1c0d774922&amb-uid=2361267735888270664&dbm-uid=CAESEIointqJxUlIAh_MkUaVTlw&cto-uid=9531cec1-b3e8-4570-85d8-9ca14f2389eb-6a1618ce-5452&bsw-uid=c1e668bb-14c5-4bc0-95d4-e24ab1ea4727&aw_0_req_lsid=078b494422b9f4eb3cd039baa51ddeef",
                logoUrl = "https://zeno.fm/_ipx/_/https://images.zeno.fm/kICUQNPH5XOK_skHLNl93EqCqOKhFe0mE4eqNtk2AR4/rs:fill:288:288/g:ce:0:0/aHR0cHM6Ly9wcm94eS56ZW5vLmZtL2NvbnRlbnQvc3RhdGlvbnMvYWd4emZucGxibTh0YzNSaGRITnlNZ3NTQ2tGMWRHaERiR2xsYm5RWWdJQ1FyNEhUeFFzTUN4SU9VM1JoZEdsdmJsQnliMlpwYkdVWWdJQ3c5ZXVTdmdnTW9nRUVlbVZ1YncvaW1hZ2UvP3U9MTY2MTcwMzIzMzAwMA.webp",
                category = "Music",
                arabicCategory = "موسيقى"
            )
        )
        
        radioDao.clearAllStations()
        radioDao.insertStations(initialStations)
    }
}
