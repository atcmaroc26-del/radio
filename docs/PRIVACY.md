# Privacy Policy — Egyptian Radio (`com.egypt.radio`)

_Last updated: 2026-12-11_

Egyptian Radio is a simple radio streaming player. This policy explains exactly
what the app does and does not do with information. It is written to match the
Google Play **Data safety** form; if you change the app, update both.

## Summary

- **No account, no sign-in, no profile.**
- **No analytics SDK, no crash-reporting SDK, no advertising ID beyond AdMob.**
- Favourites, playlists, playback history, language, theme and equalizer settings
  are stored **only on your device**.
- The app plays streams **directly from each broadcaster**. Audio is never
  recorded, proxied or re-broadcast by us.
- The only third parties involved are **Google AdMob** (ads) and the public
  **Radio Browser** directory (station metadata).

## What is stored on your device

| Data | Where | Why | Leaves the device? |
| --- | --- | --- | --- |
| Favourite stations | Room database | Feature | No |
| Playlists and their order | Room database | Feature | No |
| Play counts / last played | Room database | "Recently played", sorting | No |
| Stations you added by URL | Room database | Feature | No |
| Language, theme, equalizer, sleep timer | DataStore / SharedPreferences | Restore settings | No |
| Ad consent choice | DataStore | Honour your choice | Shared with Google Ads SDK |

Uninstalling the app deletes all of this.

## Network requests the app makes

1. **Stream playback.** Your device connects directly to the broadcaster's
   stream URL (and to the station logo host for artwork). The broadcaster sees
   your IP address and user agent, exactly as a web browser would.
2. **Radio Browser directory** (`all.api.radio-browser.info`) — only when you
   open "Browse station directory" or search online. The request contains the
   search term and a descriptive User-Agent (`EgyptianRadio/<version>`). When you
   play a directory station, an anonymous click counter is incremented, as the
   Radio Browser project requests. No device ID is sent.
3. **Google AdMob** — see below.

The app has **no** background sync, **no** telemetry endpoint and **no** silent
reporting. The in-app "Report stream issue" action opens *your* email app with a
pre-filled message; nothing is sent unless you press send.

## Advertising (Google AdMob)

- Ads are supplied by Google. Google may collect device identifiers (including
  the advertising ID), IP address and ad-interaction data as described in
  [Google's Privacy Policy](https://policies.google.com/privacy).
- **Before you consent**, only **non-personalised** ads are requested.
- Where required by law (EEA, UK, Switzerland), a Google-certified consent form
  is shown on first launch and your choice is remembered. You can change it at
  any time via **Settings → Ad privacy settings**.
- Children: the app is not directed at children under 13 and the ad content
  rating is capped at "Teen". No child-directed treatment flags are set.

## Children's privacy

The app does not knowingly collect personal information from anyone, including
children. There is no account system and no user-generated public content.

## Your rights

Because we do not hold any personal data on a server, there is nothing for us to
export or delete. To remove all local data, uninstall the app or clear its storage
in Android settings. For ad-personalisation choices, use Settings → Ad privacy
settings or your device's ad settings.

## Rights-holders / takedown

Station names and stream links are used only to describe and connect to publicly
available broadcasts (nominative use). No broadcaster audio or logo artwork is
bundled with the app; artwork is fetched from the station's own public source at
runtime. If you own rights to a station and want it removed from the curated
list, email **support@egyptianradio.app** and it will be removed from the next
release.

## Changes

Material changes to this policy are announced in the app's "About" dialog and on
the Play listing before they take effect.

## Contact

support@egyptianradio.app
