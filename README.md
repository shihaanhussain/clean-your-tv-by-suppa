# Clean your TV by SuppA

A calm, open-source home screen for Android TV and Google TV. Your own pictures fill the screen, the time sits where the picture is calmest, and your apps are one quiet row, just their names, or wide panels in their own colours: whichever you feel like. No ads, no tracking, no account.

[![SuppA TV on a projector: the app row, the pictures changing, just names, themes and snow](docs/images/tour.webp)](https://github.com/shihaanhussain/clean-your-tv-by-suppa/releases/latest/download/suppa-tour.mp4)

**[Download SuppA.apk](https://github.com/shihaanhussain/clean-your-tv-by-suppa/releases/latest)** · [Watch the tour (58 seconds, no sound)](https://github.com/shihaanhussain/clean-your-tv-by-suppa/releases/latest/download/suppa-tour.mp4) · [Clean your TV](#clean-your-tv) · [Install](#install) · [Your own pictures](#pictures) · [Features](docs/features.md) · [Privacy](docs/help-and-privacy.md#privacy) · [Changelog](CHANGELOG.md)

**SuppA TV** (SuppA for short) is built on [Vesper Home](https://github.com/KC900/vesper-home) 1.9.0 and shares most of its features. It is a separate project: the Vesper Home contributors don't make or support it.

| One quiet row | Just names |
|---|---|
| ![One row of app logos under a starry sky, with the time at the top left](docs/images/quiet-row.webp) | ![App names in a list on the left, with the time at the top right](docs/images/just-names.webp) |
| **Themes, finishes and weather in Settings** | **Snow that settles on your apps** |
| ![Settings, open on Look & feel](docs/images/settings.webp) | ![Snow lying on the app tiles in front of a mountain lake](docs/images/snow.webp) |

Recorded on an Epson projector. The photos aren't part of SuppA; [who took them](docs/help-and-privacy.md#credits-and-licence).

## What makes it SuppA TV
- **Depth**: set the time to **Big** and it stands *inside* the picture, behind a cut-out of whoever is in front. A picture without a cut-out shows the time in front.
- **Apps first, your way**: **One quiet row** of clean logos (on dark tiles, or only the logos), **Just names** in a list, or **Wide panels** in the colours of each app's icon. A button at the top of Home switches between the first two.
- **One page**: the time with the weather and the date, your apps, and the shows you haven't finished. Up goes to the buttons, Down to the shows and then the shelves.
- **Most used apps first** (optional): the row sorts itself by what you open, and the TV's Settings stays last. Your own order comes back when you turn it off.
- **App folders**, and an app of your choice **at power-on**.
- **Your phone as the remote and keyboard** (Android 13+): scan a code, no app to install.
- **Football scores** in one line under the date, on match days only.
- **Child lock**: a PIN for the apps you pick, a TV time a day, a **kids' home** with only their apps, and a **child's own profile** that opens straight into it while yours asks for the PIN.
- **Your pictures or film artwork**: setup asks what you want behind your apps.
- **Pick for me**: two quick questions, then a title from your own Watchlist and For you, its picture across the whole screen.
- **See it as you change it**: your real Home stands small beside the look settings. **True black** for OLED screens is one of them.
- **Pictures**: turn each one on or off, set how often they change, shuffle, add from a phone, or remove them all at once. Pictures that are too dark are marked.
- **Volume on a BRAVIA**: the Home button service only asks for the remote's keys while a button has a job, so holding Volume isn't slowed down.
- **12-hour clock** with AM and PM by default, small or big, wherever you want it over the picture, and a small shield while a VPN is on.
- **You choose when to update**: SuppA looks on GitHub for a new version once a day at most, and only installs it when you say so. Turn that off under **Settings → Backup & updates → Check for updates**.

<a id="install"></a>
<a id="set-up-your-tv"></a>
## Install & setup

Tested on a Sony BRAVIA 8 and an Epson projector (both Google TV 14). SuppA's menus follow your TV's language: English, Dutch, French, German, Italian, Spanish, Portuguese (Brazil) or Polish. Installing it doesn't remove the TV's own home screen.

1. Get `SuppA.apk` from [the latest release](https://github.com/shihaanhussain/clean-your-tv-by-suppa/releases/latest) and install it on the TV, [from a computer](docs/help-and-privacy.md#install-from-a-computer) or with any sideloading app.
2. Open **SuppA TV** and pick **Open setup checklist**. Add a free [TMDB API key](https://www.themoviedb.org/settings/api) for film artwork: scan the QR code with a phone on the same Wi-Fi, or type it on the TV.
3. From the checklist, turn on **SuppA button**, so the Home button opens SuppA, and allow **Continue watching access**.

**Good to know:**
- **Android 13+** locks **SuppA button** for apps installed this way. [Unlock it with your phone](docs/help-and-privacy.md#unlock-the-home-button-with-your-phone), or over ADB run `adb shell appops set tv.suppa.home ACCESS_RESTRICTED_SETTINGS allow`.
- **Fire TV:** Amazon locks the Home button, so open SuppA like a normal app.
- **Uninstalling:** on a TV with Google's launcher, use **Settings → Device & remote → Uninstall SuppA**, so Google's home screen comes back cleanly.

<a id="clean-your-tv"></a>
## Clean the TV first
Most TVs come with shop demos, ad trackers and help tiles that run in the background. `clean/clean.sh` shows what's on yours and switches off only what you say. Nothing is uninstalled, and everything can come back.

**With [Claude Code](https://claude.com/claude-code):** download this repository, open the folder in Claude Code and say *clean my TV*. It connects, scans, shows you the list in plain words, backs up, asks before each group, and then installs SuppA.

**By hand,** with [adb](https://developer.android.com/tools/releases/platform-tools) and your TV's address:

```bash
sh clean/clean.sh scan 192.168.1.20      # what's on it and what slows it down; changes nothing
sh clean/clean.sh backup 192.168.1.20    # saves its app lists and settings
sh clean/clean.sh off 192.168.1.20 com.example.demo    # 6 at most; checks Home, and turns them back on if it broke
sh clean/clean.sh undo 192.168.1.20      # turns everything back on
```

It refuses the apps a TV needs (inputs, remote, sound, network, store, home screen). Works on Android TV, Google TV and Android projectors, and in part on Fire TV; not on Samsung, LG, Roku or Vizio. Turn debugging off on the TV when you're done.

<a id="pictures"></a>
## Your own pictures
No pictures come with SuppA: use ones you have the right to use. The simplest way is **Pictures** on Home, which adds them from a phone.

For the time to stand *inside* a picture, put three files per picture in `Android/data/tv.suppa.home/files/pictures`, 1920 x 1080:

| File | What |
|---|---|
| `name.jpg` | the picture |
| `name.cut.png` | the same size, only the part in front of the time (optional) |
| `name.clock` | `x1 x2 y size [aarrggbb]`: where the hour and minutes start, their baseline and size; `x2` of `-1` puts them on one line |

Then run `adb shell am broadcast -n tv.suppa.home/.ConfigReceiver --es pictures import`. SuppA takes the files in and empties the folder.

<a id="what-works-on-each-tv"></a>
<details>
<summary><b>What works on each TV</b></summary>

<br>

| | Android TV and Shield | Google TV | Fire TV |
|---|---|---|---|
| Home, Search, Live TV, profiles, Settings | Yes | Yes | Yes, opened as an app |
| SuppA’s menus in your language | Yes | Yes | Yes |
| The Home button opens SuppA | Yes (Android 13+: unlock **SuppA button** once with your phone if the TV has Wireless debugging and Wi-Fi) | Yes (Android 13+: unlock **SuppA button** once with your phone if the TV has Wireless debugging and Wi-Fi) | No: Amazon keeps the Home button |
| Remote buttons with a job | Yes | Yes | Not from the TV’s settings (see below) |
| Turn off, sleep timer and Bedtime | Yes, with **SuppA button** (Android 9+) or Network debugging | Yes, with **SuppA button** on (Google TV 13+ has no Network debugging) | Not from the TV’s settings (see below) |
| Ambient as the TV’s own screensaver | Yes (pick **SuppA TV Ambient** in the TV’s screensaver settings) | Yes (**Use SuppA’s Ambient**, needs network debugging or ADB) | No: Amazon’s Ambient Experience shows its own. Ambient still comes on over SuppA’s Home |

**Fire TV, for advanced users:** Fire TV's Accessibility menu doesn't list SuppA's **Home button** service, and Network debugging alone can't power off a Fire TV. You can enable the service over ADB from a computer, which enables **Remote buttons** (the Home button still opens Amazon's launcher). Tested on a Fire TV Stick 4K with Fire OS 8. Turning the TV off uses the same service (Fire OS 7+) and hasn't been tested on a Fire TV yet. A Fire OS update may turn it back off.

Check your current settings first and write both answers down. These commands don't change anything:

```bash
adb shell settings get secure enabled_accessibility_services
adb shell settings get secure accessibility_enabled
```

**Does the first answer name a service,** like a screen reader? Skip the next block: it would switch that service off. Keep it in front of SuppA's with a colon between them: `adb shell settings put secure enabled_accessibility_services FIRST_ANSWER:tv.suppa.home/tv.suppa.home.HomeButtonService`, then `adb shell settings put secure accessibility_enabled 1`.

**Only if the first answer is `null` or empty:**

```bash
adb shell settings put secure enabled_accessibility_services tv.suppa.home/tv.suppa.home.HomeButtonService
adb shell settings put secure accessibility_enabled 1
```

**To undo,** put both answers back with the same `put` commands (`enabled_accessibility_services` first). If an answer was `null` or empty, run `adb shell settings delete secure` with that setting's name instead.

</details>

<a id="what-you-get"></a>
<a id="make-it-yours"></a>
## Live TV, lists & look

Add live channels, pull in lists from Stremio-compatible add-ons, set up family profiles, and tweak the layout and look of Home.

Anything that uses the phone page is under **Settings → Backup & updates → Phone setup & backup (QR)**. Just scan the code with a phone on the same Wi-Fi.

<a id="live-tv-optional"></a>
<details>
<summary><b>Live TV</b></summary>

Go to **Settings → Apps & Live TV → Open TV guide** and pick a country at the top to browse free public channels (no playlist or server required).

On the Cinema Dock, highlighting **Live TV** shows a muted live preview when available; press **OK** while the preview is playing to open that channel. While watching, press **OK** for the channel overlay or **Back** for the full guide. Hold **OK** on a channel in the guide to favourite it or try another stream link.

- **Don't see the tile?** Turn on **Settings → Apps & Live TV → Live TV on Home**.
- **Using a TV add-on?** On the phone page, paste its Nuvio or Stremio-compatible `manifest.json` link under **Add-ons** and tap **Add add-on** (no Stremio or Nuvio app needed). Its channel lists show up in the guide's country selector.
- **Prefer another Live TV app?** Set **Settings → Apps & Live TV → Live TV opens → Another app…** to Nuvio, VesperTV, or any IPTV app with its own guide. That also changes what a remapped **Live TV** remote button opens.
- **Self-hosting the [Live TV add-on](livetv-addon/README.md)?** On the phone page, open **Advanced (Live TV & NextDNS)**, enter your **Live TV add-on URL** and save. You can also add it to Nuvio via **Settings → Apps & Live TV → Install Live TV in Nuvio**.

[Full Live TV guide](docs/features.md#live-tv-optional)

</details>

<details>
<summary><b>IPTV playlist (M3U) & EPG guide</b></summary>

1. On the phone page, open **Advanced (Live TV & NextDNS)** and paste your **M3U or M3U8** link into **My playlist**.
2. Add a **Guide (XMLTV) link** if you have one, or leave it blank to use the guide URL inside the playlist. Tap **Save settings**.
3. On the TV, open the Live TV guide and pick **My playlist** in the country selector.

Playlist groups become categories in the guide. Only live channels are imported (VOD movies/series are skipped). Saving a new link replaces the old one. Keep your playlist URL private, since it usually contains your credentials.

[Playlist formats, playback and troubleshooting](docs/features.md#live-tv-optional)

</details>

<details>
<summary><b>Watchlist & add-on lists</b></summary>

Open any title and press **+ Watchlist** to save it to your profile. You can also pull in lists from Nuvio or Stremio-compatible add-ons without installing either app.

1. On the phone page, paste the add-on's `manifest.json` link under **Add-ons** and tap **Add add-on** (keep the link private, since it may contain an API key or login).
2. On the TV, go to **Settings → Spotlight & feeds → Lists from add-ons**, pick up to 3 lists for your profile, and select **Done**.
3. On Home, select **OK to switch** at the start of the Watchlist shelf to cycle between your Watchlist, For you, and your add-on lists.

If a list stops updating, go to **Settings → Spotlight & feeds → Add-ons** and select it to check when it last worked or what failed.

</details>

<details>
<summary><b>Family profiles</b></summary>

Add profiles under **Settings → Profiles**. Each person can pick an initial, one of 24 built-in avatars, or upload a photo from their phone. Switch from the avatar icon next to Search, or turn on **Ask who's watching on wake**.

Profiles keep separate Watchlists, For you picks, Continue watching rows, Live TV favourites, themes, and content languages. Switching profiles in SuppA doesn't change the active profile inside your player app.


</details>

<details>
<summary><b>Layouts, themes & wallpapers</b></summary>

- **App layout:** **Settings → Home & ambient → App layout** has **One quiet row**, **Just names**, **Wide panels** and **Icons with Spotlight** (one row of small icons, with the Spotlight above it when you have no pictures of your own). With the quiet row, **App row style** picks **Dark tiles** or **Logos only**, **Time position** is **Automatic** (in the middle when the picture is empty there, otherwise on the calmer side), **Left**, **Centre**, **Right** or **Up top**, and **Time size** is **Tiny line**, **Small** or **Big**. From Home, press **Up** and pick the button that switches between the first two.
- **Cinema Dock or Classic:** Turn off **Settings → Home & ambient → Cinema Dock layout** to use Classic (all rows visible at once). On Cinema Dock, pressing **Down** shows one shelf at a time; turn off **One shelf at a time** if you'd rather open all shelves together. You can also put apps first, show titles/years on posters, or adjust screen margins if your TV crops the edges.
- **Themes & motion:** Pick from 9 themes in **Settings → Look & feel**, and optionally turn on **Colours from artwork** to tint the UI to the current backdrop. **Reduced motion** disables the drifting backdrop, card zoom, and gliding focus ring.
- **Finish:** Under **Settings → Look & feel → Finish**, choose between **Frost** (dark glass), **Crystal** (clear glass; bends the backdrop along the edges on Android 10+) and **Basalt** (matte dark stone).
- **Interface size:** Under **Settings → Home & ambient → Interface size**, choose **Compact**, **Normal** or **Large** (Large requires Cinema Dock).
- **Custom wallpapers:** Upload up to 60 images from your phone, then pick **Settings → Look & feel → Backdrop → Your wallpapers**. Uploaded wallpapers are shared across profiles.
- **Icons:** Apply an **Icon pack** under **Settings → Look & feel**, or upload individual custom icons from your phone (including for Live TV, All apps, and Settings).

[More appearance options](docs/features.md#look-and-feel)

</details>

<a id="movie-night"></a>
## Discovery, playback & sleep timer

Search across movies, shows, people and apps, browse 22 streaming catalogues, resume what you were watching, and set timers or Ambient mode.

<details>
<summary><b>Search & streaming catalogues</b></summary>

Use voice or keyboard **Search** to find movies, shows, actors, directors, and installed apps. Clicking any actor or director opens their filmography.

- **Streaming services:** Browse 22 service catalogues (rows like Top 10 and new releases depend on service and region). Hold **OK** on a service tile to pin it to the front or hide it.
- **Details:** Shows trailers, age ratings, regional release dates (or next episode air dates), collection order, and similar titles.

SuppA is for browsing and discovery; you bring your own player app and sources.

</details>

<details>
<summary><b>Spotlight, language & region</b></summary>

Under **Settings → Spotlight & feeds**, choose movies, series or both, set a minimum rating, and adjust rotation timing. **Change title every** controls how fast Spotlight cycles while **More info** is focused; **New titles every** refreshes the pool on fixed clock intervals (e.g. every 6 hours at 0:00, 6:00, 12:00, 18:00).

**Titles from** lets you feed Spotlight from **SuppA's picks**, **Continue watching**, your **Watchlist**, or a movie/series add-on list. Custom lists appear in their own order (skipping duplicates and titles without artwork), without rating/type filters or For you mixed in, falling back to **SuppA's picks** if empty.

- **Content language** is per profile and sets TMDB titles and descriptions where available.
- **App menus** follow your TV's system language (English, Dutch, French, German, Italian, Spanish, Portuguese (Brazil) or Polish). If a translation reads weirdly, [open an issue](https://github.com/shihaanhussain/clean-your-tv-by-suppa/issues).
- **Content region** (**Settings → Spotlight & feeds → Content region**) is TV-wide and controls local release dates, service catalogues, and **New at home** digital releases.

</details>

<details>
<summary><b>Continue watching & For you</b></summary>

**Continue watching** pulls progress from apps that publish to Android TV's Watch Next. Select a card to resume in the app it came from. Hold **OK** to hide a title, or (with profiles enabled) assign it to someone else or **Show for everyone**.

**For you** builds local recommendations on your TV based on your Watchlist and Continue watching. Hold **OK** on any pick to mark **Not interested**. Under **Settings → Spotlight & feeds**, you can mix For you picks into Spotlight or turn them off.

Under **Settings → Apps & Live TV**, you can restore hidden titles, toggle **Fill in from other apps**, and pick which apps are allowed under **Apps that fill in**.

</details>

<a id="with-vespertv"></a>
<details>
<summary><b>Using SuppA with VesperTV</b></summary>

<br>

[VesperTV](https://github.com/NoXqc/VesperTV) is a separate free, open-source IPTV and media player for Android TV by another developer. Open films and shows from SuppA in VesperTV, resume playback, or launch it from Live TV:

- **Open titles in VesperTV:** Hold **OK** on a movie or show and pick **Open in VesperTV** (or **Open with…**), or make it your default under **Settings → Apps & Live TV → Player app**. It opens the title page in VesperTV, or tells you if none of your playlists/add-ons have it.
- **Continue watching:** With **Continue watching access** and **Fill in from other apps** enabled, VesperTV playback progress appears on Home and resumes on **OK**. Saved-only watchlist items stay in VesperTV.
- **Live TV:** Set **Settings → Apps & Live TV → Live TV opens → Another app…** to VesperTV if you want the Live TV tile (and any remapped Live TV button) to launch it.

**Note:** Opening titles from SuppA requires [VesperTV 1.0.77](https://github.com/NoXqc/VesperTV/releases/tag/1.0.77) or newer.

</details>

<details>
<summary><b>Picking a player per title</b></summary>

Set your default player under **Settings → Apps & Live TV → Player app**. For a single title, hold **OK** on the play button in Details to use **Open with…** without changing your default.

Nuvio (including Arc, KE, One and Enhanced), Stremio, and [VesperTV](#with-vespertv) can open titles directly. VesperTV and compatible Nuvio/Jellyfin clients share Continue watching progress; Stremio opens titles but doesn't share Watch Next progress. You can pin Plex or Kodi to the dock as normal apps, though SuppA doesn't browse their libraries.

</details>

<details>
<summary><b>Evening mode, Ambient & sleep timer</b></summary>

- **Welcome animation:** Plays briefly on startup (skip with any button except volume/mute, or turn off under **Settings → Look & feel → Welcome animation**).
- **Evening mode & Atmosphere:** After sunset, Evening mode warms and dims the backdrop, and SuppA’s Ambient when it’s the TV’s screensaver. Under **Settings → Look & feel → Atmosphere**, you can also turn on effects like Cinema Night or Live Weather (set your city under **Settings → Home & ambient → Weather location**).
- **Ambient mode:** Set an idle delay under **Settings → Home & ambient → Ambient mode after** to fade the UI out. You can show a clock and enable **Art-Frame backdrop rotation** to cycle artwork or your own wallpapers every minute. Press **OK** over Home to open the shown title's Details page; as a screensaver over another app, **OK** just wakes the TV. In Home’s Ambient, your remote’s music buttons go to the app that’s playing and Ambient stays up. A movie or show that comes around again can show another clean backdrop (with a TMDB key).
- **Song at the top:** Under **Settings → Home & ambient → Song at the top**, show what’s playing in the clock capsule on Home and as a quiet line in Ambient: song and artist, with or without the cover, or only the cover. Off by default; needs Android’s **Notification access** ([Privacy](docs/help-and-privacy.md#privacy)), so not on Fire TV.
- **System screensaver:** Set SuppA as your TV's screensaver under **Settings → Home & ambient → TV screensaver** (Amazon's Ambient Experience overrides this on Fire TVs that have it; in-app Ambient still works over SuppA's Home).
- **Sleep timer:** At the bottom of Settings (30, 60 or 90 minutes, or **After** the current title plus 3 minutes for credits when Continue watching reports time left). For a specific clock time, hold **OK** on the gear icon on Home and pick **Sleep timer → Choose a time…**. You can extend or cancel an active timer right from Home.
- **Bedtime:** Under **Settings → Device & remote**, schedule a daily turn-off time. On Android 12 and 13 this relies on Android's **Alarms & reminders** permission (if turned off for SuppA, the TV may turn off about 10 minutes late, or later in power-saving mode). An hour beforehand, a countdown appears on Home so you can extend or cancel for the night. You can still turn the TV back on.
- **Power-off requirements:** Shield and other Android TVs need **SuppA button** (Android 9+) or **Network debugging**; Google TV 13+ needs **SuppA button** (no Network debugging); on Fire TV, Network debugging alone can't turn the TV off and power-off via the ADB-enabled service hasn't been tested yet ([What works on each TV](#what-works-on-each-tv)).

</details>

<a id="apps-and-tv-controls"></a>
## Apps & TV controls

Organize your apps, remap spare remote buttons, switch HDMI inputs, clean up storage, or enable NextDNS ad blocking on supported devices.

<details>
<summary><b>Pin, group & hide apps</b></summary>

In **All apps**, hold **OK** on any app to **Pin to Cinema Dock**. The dock holds up to twenty apps (**Icons with Spotlight** shows the first ten). Hold **OK** on a docked icon to move it left or right.

Apps are grouped into Watch, Play, Listen and Tools. Use **Change order** to sort a group manually with the arrows. Hidden apps can be restored anytime under **Settings → Apps & Live TV → Hidden items**.

</details>

<details>
<summary><b>Quick menu, remote buttons, Shield remote & HDMI</b></summary>

Hold **OK** on the Settings gear on Home for a quick menu (**Turn off**, **Sleep timer**, **Wi-Fi**, **Sound**, **Recent apps**, and system settings). Items your TV doesn't support are automatically hidden (for example, **Recent apps** needs **SuppA button** running on a device that exposes Android TV recents like the Shield, and **Sound** is hidden on Shield and Fire OS 8 where apps can't open the sound panel).

Under **Settings → Device & remote → Remote buttons**, you can assign spare remote buttons to launch an app, **All apps**, **Live TV**, SuppA settings, or disable the button completely. Core keys (Home, Back, D-pad, OK, volume, mute, power) stay untouched. Requires **SuppA button** enabled (see [What works on each TV](#what-works-on-each-tv) for Fire TV).

On the **NVIDIA Shield**, turning on **SuppA button** in Accessibility maps single-press Home to SuppA, double-press to recent apps, and long-press to All apps. The service never reads the screen. You can also remap the Shield's Netflix button (keeping Netflix installed), or turn on **Disable Netflix button** under **Settings → Device & remote → Remote buttons**, which **also disables the Netflix app** until you switch it back off.

On TVs that expose HDMI inputs to Android, an **HDMI** button appears at the top of Home (with a port picker if multiple ports are reported). Availability and actual switching depend on the TV. Hide it anytime under **Settings → Home & ambient → HDMI button**.

</details>

<details>
<summary><b>Block ads & trackers with NextDNS</b></summary>

On devices with **Network debugging**, SuppA can apply your NextDNS profile TV-wide. What gets blocked depends on your NextDNS profile.

1. Copy your profile ID from your NextDNS account. On the phone page, open **Advanced (Live TV & NextDNS)**, paste it into **NextDNS Profile ID**, and save.
2. On the TV, turn on **Settings → Device & remote → Ad & tracker blocking** and confirm. If the TV already uses another private DNS, SuppA names it and asks before replacing it. Use **Ad & tracker blocking** again to turn it off.

Requires Network debugging (Wireless debugging alone won't work). [Device requirements](docs/features.md#nvidia-shield-controls) · [Privacy](docs/help-and-privacy.md#privacy)

</details>

<details>
<summary><b>Storage & finding settings</b></summary>

Use **Search settings** at the top of Settings (voice or keyboard) to jump straight to any option. System settings are always at the bottom of the left column.

- Under **Settings → Device & remote**, check free space or open **Biggest apps**. With **Network debugging**, you can also clear app caches, adjust animation speed, and disable **Google TV recommendations** on supported TVs.
- Done with initial setup? Turn on **Hide setup checklist** at the bottom of the checklist to tuck it away under **Settings → Backup & updates → Setup checklist**.

[Device help](docs/help-and-privacy.md#troubleshooting) · [Mac & Windows tools](docs/build-and-tools.md#mac-toolkit)

</details>

<details>
<summary><b>Backup & restore</b></summary>

On the phone page, open **Backup & Restore** and tap **Download backup**. To move to another TV, scan its QR code and tap **Restore from file**.

Backups include profiles, Watchlists, Live TV favourites, and avatar photos. API keys and private links are excluded by default; if you include them, you can encrypt them with a passphrase. Custom wallpapers stay on the original TV.

[What's included in backups](docs/features.md#profiles-and-backups-optional)

</details>

<a id="updating"></a>
<details>
<summary><b>Updating & uninstalling</b></summary>

<br>

- **Updating:** download the new `SuppA.apk` from [the latest release](https://github.com/shihaanhussain/clean-your-tv-by-suppa/releases/latest) and install it over the old one. Your settings and pictures stay.
- **Uninstalling:** see [updating and going back](docs/help-and-privacy.md#updating-and-going-back).

</details>

## Build
`launcher/check.sh` builds `launcher/build/SuppA.apk` and runs the checks. On Windows, use Git Bash and `launcher/build-win.sh check`, which makes `launcher/build/app.apk`. See [Build & tools](docs/build-and-tools.md).

## Thanks
- [Vesper Home](https://github.com/KC900/vesper-home) (GPL-3.0), which SuppA is built on, and through it [Veil](https://github.com/trbrnt/Veil) and [Horizon Home Kit](https://github.com/jyotiprakash101/horizon-home-kit).
- Ideas, no code: [cleanyourtv](https://github.com/Gathin23/cleanyourtv) (the BRAVIA volume notes) and [cleanyourtv-app](https://github.com/udhaykumarbala/cleanyourtv-app) (a timer that puts the old home back). The cleanup list was checked against cleanyourtv, [tv-detox](https://github.com/ansub/tv-detox) and dumbtv (all MIT); the wording and choices are our own.

This product uses the [TMDB](https://www.themoviedb.org) API but is not endorsed or certified by TMDB. SuppA hosts no video: films and shows open in your player app, and Live TV plays from the guide or your own sources.

Licence: GPL-3.0-only. See [LICENSE](LICENSE), [NOTICE](NOTICE) and the [full credits](docs/help-and-privacy.md#credits-and-licence).
