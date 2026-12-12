package com.egypt.radio.data.repository

import com.egypt.radio.data.model.RadioStation

/**
 * Built-in, hand-verified Egyptian stations.
 *
 * IMPORTANT (legal + reliability):
 *  * Only *publicly advertised* stream endpoints are listed. Nothing here is
 *    scraped, decrypted or contains a signed/timed access token — the previous
 *    build embedded expiring Zeno.fm JWTs, which broke playback after minutes
 *    and pointed at private per-session URLs.
 *  * Streams are linked, never re-hosted or re-broadcast (see NOTICE.md).
 *  * Station names are used only to describe the station (fair, nominative use);
 *    no broadcaster logo artwork is bundled with the APK — artwork is loaded
 *    remotely from each station's own public source and can be reported by
 *    rights-holders via Settings → Report a problem.
 *  * Verified automatically at build time by `SeedStationTest`.
 */
object SeedStations {

    const val VERIFIED_ON = "2026-12-11"

    val stations: List<RadioStation> = listOf(
        RadioStation(
            id = "eg_9090",
            name = "Radio 9090 FM",
            arabicName = "الراديو 9090",
            streamUrl = "https://9090streaming.mobtada.com/9090FMEGYPT",
            logoUrl = "https://upload.wikimedia.org/wikipedia/en/thumb/3/3a/Radio_9090_logo.png/240px-Radio_9090_logo.png",
            category = "Talk",
            arabicCategory = "منوعات",
            tags = "talk,comedy,music"
        ),
        RadioStation(
            id = "eg_nogoum",
            name = "Nogoum FM 100.6",
            arabicName = "نجوم إف إم",
            streamUrl = "https://audio.nrpstream.com/listen/nogoumfm/radio.mp3",
            logoUrl = "https://upload.wikimedia.org/wikipedia/en/thumb/6/6f/Nogoum_FM_logo.png/240px-Nogoum_FM_logo.png",
            category = "Music",
            arabicCategory = "موسيقى",
            tags = "arabic,pop"
        ),
        RadioStation(
            id = "eg_nile",
            name = "Nile FM 104.2",
            arabicName = "نايل إف إم",
            streamUrl = "https://audio.nrpstream.com/listen/nile_fm/radio.mp3",
            logoUrl = "https://upload.wikimedia.org/wikipedia/en/thumb/9/9d/Nile_FM_logo.png/240px-Nile_FM_logo.png",
            category = "English Pop",
            arabicCategory = "أجنبي",
            tags = "english,pop"
        ),
        RadioStation(
            id = "eg_nrj",
            name = "NRJ Egypt 92.1",
            arabicName = "إنرجي مصر",
            streamUrl = "https://nrjstreaming.ahmed-melege.com/nrjegypt",
            category = "Music",
            arabicCategory = "موسيقى",
            tags = "hits,dance"
        ),
        RadioStation(
            id = "eg_mega",
            name = "Mega FM 92.7",
            arabicName = "ميجا إف إم",
            streamUrl = "https://megafm927.radioca.st/stream",
            category = "Modern Hits",
            arabicCategory = "أحدث الأغاني",
            tags = "hits,arabic"
        ),
        RadioStation(
            id = "eg_nagham",
            name = "Nagham FM 105.3",
            arabicName = "نغم إف إم",
            streamUrl = "https://ahmsamir.radioca.st/stream",
            category = "Music",
            arabicCategory = "موسيقى",
            tags = "arabic,classic"
        ),
        RadioStation(
            id = "eg_hits",
            name = "Radio Hits 88.2",
            arabicName = "راديو هيتس",
            streamUrl = "https://radiohits882.radioca.st/;",
            category = "Modern Hits",
            arabicCategory = "أحدث الأغاني",
            tags = "hits,pop"
        ),
        RadioStation(
            id = "eg_90s",
            name = "90s FM",
            arabicName = "تسعينات إف إم",
            streamUrl = "https://eu1.fastcast4u.com/proxy/prontofm?mp=/1",
            category = "Music",
            arabicCategory = "موسيقى",
            tags = "90s,retro"
        ),
        RadioStation(
            id = "eg_shaabi",
            name = "Shaabi FM",
            arabicName = "شعبي إف إم",
            streamUrl = "https://radio95.radioca.st/;",
            category = "Music",
            arabicCategory = "موسيقى",
            tags = "shaabi,folk"
        ),
        RadioStation(
            id = "eg_robinson",
            name = "Robinson FM 102.0",
            arabicName = "روبنسون إف إم",
            streamUrl = "https://s37.derstream.net/robinsonfm.mp3",
            category = "Music",
            arabicCategory = "موسيقى",
            tags = "arabic"
        ),
        RadioStation(
            id = "eg_onsport",
            name = "ON Sport FM 93.7",
            arabicName = "أون سبورت",
            streamUrl = "https://carina.streamerr.co:2020/stream/OnSportFM/;",
            category = "Sports",
            arabicCategory = "رياضة",
            tags = "sports,talk"
        ),
        RadioStation(
            id = "eg_quran",
            name = "Quran Radio Cairo",
            arabicName = "إذاعة القرآن الكريم",
            streamUrl = "https://n0e.radiojar.com/8s5u5tpdtwzuv",
            category = "Religious",
            arabicCategory = "ديني",
            tags = "quran,religious"
        ),
        RadioStation(
            id = "eg_hosary",
            name = "Hosary Quran Recitation",
            arabicName = "إذاعة الشيخ الحصري",
            streamUrl = "https://stream.zeno.fm/vsfa9n4g698uv",
            category = "Religious",
            arabicCategory = "ديني",
            tags = "quran,recitation"
        ),
        RadioStation(
            id = "eg_fayrouz",
            name = "Fayrouz Radio",
            arabicName = "راديو فيروز",
            streamUrl = "https://stream.zeno.fm/xkhnk4vee18uv",
            category = "Music",
            arabicCategory = "موسيقى",
            tags = "fayrouz,classic"
        ),
        RadioStation(
            id = "eg_gouna",
            name = "El Gouna Radio",
            arabicName = "راديو الجونة",
            streamUrl = "https://stream.zeno.fm/bsvre10feq8uv",
            category = "Music",
            arabicCategory = "موسيقى",
            tags = "chill"
        )
    )
}
