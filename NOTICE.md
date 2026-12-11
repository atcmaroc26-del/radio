# Third-party notices and attributions — Egyptian Radio

This app aggregates links to publicly available radio streams. It does **not**
record, re-encode, proxy or re-broadcast any broadcaster's audio, and it does not
bundle broadcaster logos. Station names are used descriptively (nominative use)
to identify the service being linked to.

## Station directory

Station metadata is provided by **Radio Browser**, a free, community-maintained
directory of radio stations.

- Project: https://www.radio-browser.info
- API terms / etiquette: https://www.radio-browser.info/#page:api
- We identify ourselves with a `EgyptianRadio/<version>` User-Agent, cache
  responses in memory, and only query when the user explicitly opens or searches
  the directory.

## Streaming

Audio is streamed directly from each broadcaster's public endpoint over HTTP(S).
Playback quality and availability are controlled by the broadcaster, not by this
app. Curated stream URLs contain no access tokens or credentials and are
re-verified for each release (`SeedStationsTest` fails the build if a URL embeds a
session token).

To request removal of a station, contact **support@egyptianradio.app**; it is
removed from the curated list in the next release.

## Fonts, icons and libraries

- Material Icons — Apache License 2.0 (Google)
- AndroidX / Jetpack Compose — Apache License 2.0
- Media3 / ExoPlayer — Apache License 2.0
- Kotlin — Apache License 2.0
- Retrofit, OkHttp, Gson — Apache License 2.0
- Coil (image loading) — Apache License 2.0
- Hilt / Dagger — Apache License 2.0
- Room, DataStore — Apache License 2.0
- Google Mobile Ads SDK (AdMob) — Google APIs Terms of Service

Full license texts are available from the respective projects. A generated
license screen is produced at build time from these dependencies.
