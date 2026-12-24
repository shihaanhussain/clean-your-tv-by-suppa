# SuppA · Help, setup & privacy

Setup options, troubleshooting, privacy details and credits for SuppA 2.1.2. Back to the [README](../README.md), or see [Features & Live TV](features.md) and [Build & tools](build-and-tools.md).

## Install from a computer

The scripts below install SuppA from a PC or Mac over ADB. On Android 13+, you don't need a computer to unlock the restricted **SuppA button** Accessibility service anymore: [unlock it with your phone](#unlock-the-home-button-with-your-phone).

<details>
<summary><b>From a Mac (ADB toolkit)</b></summary>

<br>

Enable **Network debugging** on the Shield first: *Settings → Device Preferences → About*, click *Build* 7 times, then *Developer options → Network debugging*.

1. Install ADB (no JDK or Android SDK needed):
   ```bash
   brew install --cask android-platform-tools
   ```
2. Download `SuppA.apk` from [the latest release](https://github.com/shihaanhussain/clean-your-tv-by-suppa/releases/latest) into `windows/` (or the repo root).
3. Save your TV's IP and keys in `~/.config/suppa-kit/config.env` (outside the repo):
   ```bash
   mkdir -p ~/.config/suppa-kit
   cat <<'EOF' > ~/.config/suppa-kit/config.env
   IP=192.168.1.50:5555
   TMDB_KEY=your_tmdb_api_key
   # Optional:
   # LIVETV=https://your-livetv-worker.workers.dev
   # NEXTDNS_ID=your_profile_id
   EOF
   ```
4. Run `mac/install-suppa.command`. It backs up your current Home and accessibility settings, installs the APK, pushes your keys over local ADB, sets SuppA as Home, and enables its Home-button service (keeping any other accessibility services enabled).

To build from source instead, run `mac/build-and-install.command` (see [Build & test](build-and-tools.md#build-and-test)).

</details>

<details>
<summary><b>From Windows</b></summary>

<br>

`use-suppa-home` has been run on a real TV; the others come from Vesper Home and haven't been since the rename. Please open an issue if anything breaks.

1. Download `SuppA.apk` from [the latest release](https://github.com/shihaanhussain/clean-your-tv-by-suppa/releases/latest) into `windows/`.
2. Run `windows/get-adb.bat`, then `windows/find-projector.bat` (or `windows/pair-device.bat` for Wireless debugging on Android 11+).
3. Run `windows/setup-config.bat` to save your TV's IP and keys in `windows/config.bat` (ignored by git).
4. Run `windows/install-suppa.bat`.

</details>

The install scripts send keys directly from your computer to your TV over local ADB, and SuppA only uses each one with its own service: the TMDB key with TMDB, the NextDNS profile ID for Private DNS, and your Live TV worker for Live TV.

## Updating and going back

- **Updating:** With **Check for updates** on (**Settings → Backup & updates**), SuppA looks on GitHub once a day at most and asks before it installs anything. By hand: download the new `SuppA.apk` from [the latest release](https://github.com/shihaanhussain/clean-your-tv-by-suppa/releases/latest) and install it over the old one, for example with `windows/update-suppa.bat`. Your settings and pictures stay.
- **Returning to your original launcher:** On Google TV or Android TV with Google's launcher, open **Settings → Device & remote → Uninstall SuppA**. SuppA verifies Google Home is re-enabled before opening Android's uninstall screen (if that check fails, follow the on-screen recovery prompt; Network debugging may be needed if Google Home is still disabled). On Fire TV, use **Settings → Device & remote → Uninstall SuppA** or uninstall from the TV's app settings as usual. On other TVs without Google's launcher, make sure another launcher is active first, then uninstall normally. From a computer, you can also run `mac/use-original-home.command` or `windows/use-original-home.bat` (or `uninstall-suppa`).

## Privacy

No SuppA account, no analytics, no crash reporting. Every network request SuppA makes (or triggers via Android) is listed here:

| Service | When | Purpose |
|---|---|---|
| **TMDB** (your own key) | Always | Artwork, logos, details, search, and service rows. Continue watching titles are also looked up for artwork, sorting, and "Because you watched…" picks. |
| Third-party fallback catalogue | Only without a TMDB key, or if TMDB returns no rows | Streaming service rows |
| **Open-Meteo**; **ipapi.co**, **geojs.io**, **ipwho.is** | While Weather is enabled. IP lookups are skipped once you set a city (**Settings → Home & ambient → Weather location**). | Forecast and location |
| **ESPN** (its open score feed; no key or account) | Only while **Football scores** is on: every minute during a match, else at the next kick-off or every 30 min, while Home is showing; and when you open **Football team** | Scores and team names |
| Android speech recognition | When using voice search | Your TV's speech provider (Google on Shield) may send audio to its servers |
| GitHub and Wikimedia | Showing service tiles | Service logos and artwork |
| Your YouTube app (YouTube, SmartTube, TizenTube Cobalt…) | When opening a trailer | Playing the trailer |
| GitHub (public Live TV lists & guide data) | When you open the built-in TV guide or preview public channels | Free public channels and EPG |
| Each free channel's own stream and logo servers | When you watch or preview a public channel | Playing the channel |
| Your Live TV worker | Only if configured | Self-hosted public channels and EPG |
| **NextDNS** | Only while **Ad & tracker blocking** is on | Android sends the TV's DNS lookups to your NextDNS profile (Private DNS). SuppA itself doesn't contact NextDNS. |
| Your playlist and guide URLs | Only if added: daily, 30 min after a failed download, and on **Reload now**; streams/logos when watching or previewing | Your IPTV channels |
| Your add-ons | Only if added: manifest daily, Watchlist/Spotlight lists ~every 30 min while Home is open (~5 min after failure) and on reload, channel lists when opened in the guide, EPG for focused channels, streams when watching | Channels, EPG, and lists |

- **SuppA button** (Accessibility service) listens for remote keys to handle Home and your remapped buttons, and can open recent apps or sleep the TV when triggered by you or a timer/Bedtime. On TVs that drop the repeats of a held **Volume** button, it also steps the volume while you hold it. It can't read the screen, and nothing leaves the TV.
- **Song at the top** (off until you pick what it shows under **Settings → Home & ambient**) needs Android's **Notification access**. SuppA asks, then switches it on for itself over the TV's own debugging, as it does **Usage access**. Where that doesn't work (Google TV on Android 13 and later, or with debugging off), or the prompt isn't allowed, it opens the TV's own **Notification access** page so you can allow it there; until then the song stays off. If the TV calls it a restricted setting, setting up the Home button (with Phone setup or the computer script) may unlock it. A Fire TV doesn't let SuppA switch it on. The access covers notifications too, but SuppA reads none of them: it only looks at what your music app is playing (song, artist and the cover the app shares) to show it on screen. It doesn't fetch covers from web links, skips sessions that say they're video, saves no playback details and sends nothing. Turning the song off in SuppA leaves the access on; take it back on the TV's **Notification access** page.
- **Continue watching** reads from Android's local Watch Next provider on the TV (populated by Nuvio, VesperTV, Jellyfin apps, etc.).
- **Phone setup** runs a temporary local web server on your Wi-Fi only while the QR dialog is open, protected by a fresh random token and shut down when you press Done. Your phone talks only to the TV; the TV then validates keys/cities/add-ons directly with their services. Backups and restores transfer directly between phone and TV.
- **Phone remote** (off until you turn it on) keeps a small web server open on your Wi-Fi while it is on. Its address holds a long random code, and nothing answers without it. Your phone talks only to the TV, over plain HTTP like phone setup, so don't type passwords on a network you share with strangers. While it is on, Android lets **SuppA button** type into the text box you're in; SuppA never reads or keeps what is there.
- **Child lock** keeps its PIN scrambled on the TV, never in a backup. The kids' home, its apps and which profile is a child's aren't in one either.
- **Backups & secrets:** TMDB keys, NextDNS IDs and keys, private playlist URLs, and add-on URLs stay out of backups unless you explicitly opt in (and can be encrypted with an AES-256 passphrase). Wallpapers and the TV-only **Hide setup checklist** toggle aren't backed up.

<a id="unlock-the-home-button-with-your-phone"></a>

## Unlock the Home button with your phone

On Android 13+, Android restricts the sideloaded **SuppA button** Accessibility service (choosing the default launcher is a separate step). You can unlock it from your phone without a computer:

1. On the TV, go to **Settings → Backup & updates → Setup checklist → Home button** (or **Settings → Device & remote → Home screen & button**), pick **With your phone**, and scan the QR code.
2. On your phone, under **Home button**, tap **Open on the TV**. Developer options open on the TV (turn on **Enable developer options** first if it's off).
3. Scroll down to **Wireless debugging**, press **OK**, and enable it. Allow debugging if prompted.
4. Right below that, pick **Pair device with pairing code** and leave the 6-digit code on screen.
5. Enter the 6 digits on your phone and tap **Set up the Home button**.

SuppA unlocks and enables the Home button service, and on Google TV lets Google's home display over other apps, so the remote's app buttons keep working. Then it turns Wireless debugging back off. It uses a one-time key that isn't saved; you can remove the leftover *SuppA-Home* entry under paired devices if you like. Your other accessibility services stay untouched.

- **Stay in SuppA until step 2 finishes.** Leaving SuppA early prevents the phone from opening Developer options (just reopen the QR code if that happens).
- **Requires Wi-Fi.** Even on Ethernet, connect Wi-Fi temporarily if **Wireless debugging** won't turn on.
- **If setup fails or you stop halfway:** Wireless debugging can stay enabled; SuppA warns you so you can turn it off in Developer options.
- **Tested on:** Chromecast with Google TV (Android 14) and Android TV 14 emulator. Menu labels can vary by brand; [open an issue](https://github.com/shihaanhussain/clean-your-tv-by-suppa/issues) if yours differs.
- **Fire TV:** Not applicable (Amazon locks the Home button).
- **Reverting:** Turn off **SuppA button** in Android's Accessibility settings. These steps don't change your default home app; if you changed that separately, switch it back in TV settings.

## Troubleshooting

- **ADB says "unauthorized":** Accept *Allow debugging* on the TV and check *Always allow*.
- **Wireless debugging (Android 11+):** Pair once with `adb pair <ip>:<pair-port>` or `windows/pair-device.bat`. The port may change after a reboot.
- **Phone setup page won't load:**
  - Make sure the phone is on the **same Wi-Fi** as the TV (not a guest network), with mobile data and any VPN turned off.
  - In Chrome on iPhone, allow **Local Network** under *Settings → Privacy & Security*, or use Safari.
  - Alternatively, press **Type TMDB key on TV** in the QR dialog.
- **Weather missing:** Set your city manually under **Settings → Home & ambient → Weather location** (some ISPs and ad blockers block IP geolocation).
- **Continue watching is empty:** Make sure **Continue watching access** is enabled under **Settings → Backup & updates → Setup checklist** (still works even if the checklist is hidden). This lets SuppA read Nuvio, VesperTV, Jellyfin apps, and other Watch Next apps (Stremio doesn't publish Watch Next as of v1.14). On Nuvio Arc, the row follows Nuvio's active profile within a few seconds of switching.
- **VesperTV missing under Open with… or Player app:** Opening titles requires [VesperTV 1.0.77](https://github.com/NoXqc/VesperTV/releases/tag/1.0.77) or newer ([setup steps](../README.md#with-vespertv)).
- **Plain recovery screen ("SuppA kept stopping"):** If Home crashes 3 times in 5 minutes, SuppA shows a plain fallback list of your apps plus **Android settings**, **SuppA settings**, and **Try SuppA again**. **Try SuppA again** gives you one attempt. Installing a newer build brings Home back (check **SuppA settings → Backup & updates → About & updates** or undo your last settings change). The bottom line prints a local error summary you can include in a bug report (nothing is sent automatically).
- **Forgot the child lock PIN:** from a computer, run `adb shell am broadcast -n tv.suppa.home/.ConfigReceiver --es kid_pin clear`. That turns the child lock off, and the kids' home with it. A child's profile stays, as an ordinary one.
- **Home button opens Google TV after an update:** On Android 13+, installing an update can switch off and lock **SuppA button**. [Unlock it with your phone](#unlock-the-home-button-with-your-phone), or run `windows/use-suppa-home.bat` or `mac/use-suppa-home.command`.
- **The remote's YouTube or Netflix button does nothing (Google TV):** These buttons go through Google's home, and Android blocks it from opening apps once SuppA is your home screen. Run `windows/use-suppa-home.bat` or `mac/use-suppa-home.command`, or `adb shell appops set com.google.android.apps.tv.launcherx SYSTEM_ALERT_WINDOW allow`. That lets Google's home display over other apps. SuppA 2.1.2 and newer do this when you make SuppA your home screen; updating alone doesn't. To undo it, use the same command with `default` instead of `allow`.
- **Home button stops working after force-stop:** Force-stopping SuppA disables its Accessibility service. Re-enable **SuppA button** under **Settings → Device & remote → Home screen & button**, or run `mac/use-suppa-home.command` / `windows/use-suppa-home.bat`.
- **Home button won't switch to SuppA at all:**
  - **Android TV / Google TV (Android 13+):** If **SuppA button** is greyed out as a *restricted setting* or snaps back off, [unlock it with your phone](#unlock-the-home-button-with-your-phone), or over ADB run `adb shell appops set tv.suppa.home ACCESS_RESTRICTED_SETTINGS allow` and enable it in Accessibility (or run `mac/use-suppa-home.command` / `windows/use-suppa-home.bat`). Without Network debugging (which Google TV 13+ doesn't have), **Settings → Device & remote → Home screen & button** takes you to the phone steps, or to Accessibility when going back.
  - **Fire TV:** Fire OS doesn't allow custom default launchers, so the Home button always opens Amazon's home screen. Open SuppA from **Your Apps & Channels** (pin it near the front). **Remote buttons** require enabling the Accessibility service over ADB from a computer; Network debugging alone can't power off a Fire TV, and power-off via the service hasn't been tested on Fire TV yet ([What works on each TV](../README.md#what-works-on-each-tv)).

## Credits and licence

SuppA is built on [Vesper Home](https://github.com/KC900/vesper-home) 1.9.0 (GPL-3.0), and most of its features and code come from there. It is a separate project: the Vesper Home contributors don't make or support it.

Vesper Home started as a fork of [Horizon Home Kit](https://github.com/jyotiprakash101/horizon-home-kit) by jyotiprakash101 (MIT), originally built for an XGIMI projector. After rebuilding Home, Settings, search and details, and adding Shield controls and the Mac toolkit, it grew into its own launcher. The optional Live TV guide and Windows scripts originate from Horizon Home Kit.

- **Veil:** Parts of SuppA are based on [Veil](https://github.com/trbrnt/Veil) by trbrnt (GPL-3.0) via Horizon Home Kit, including the themes and palettes, base typography/glass values, and the initial artwork-colour extraction and Home button service.
- **Movie & TV metadata and artwork:** [TMDB](https://www.themoviedb.org). *This product uses the TMDB API but is not endorsed or certified by TMDB.*
- **Weather & location:** [Open-Meteo](https://open-meteo.com), [ipapi.co](https://ipapi.co), [GeoJS](https://www.geojs.io), and [ipwho.is](https://ipwho.is).
- **Players:** [Nuvio](https://nuvio.tv), Nuvio Arc, and [VesperTV](https://github.com/NoXqc/VesperTV).
- **Live TV channels & EPG:** [iptv-org](https://github.com/iptv-org), [Free-TV/IPTV](https://github.com/Free-TV/IPTV), [AdeelWajid/iptv_validated_list](https://github.com/AdeelWajid/iptv_validated_list), [i.mjh.nz](https://github.com/matthuisman/i.mjh.nz), [epg.pw](https://epg.pw), and epgshare01.
- **Photos in the README and the tour:** from [Unsplash](https://unsplash.com), under the [Unsplash License](https://unsplash.com/license), by [@kevinhufnagl](https://unsplash.com/@kevinhufnagl), [@samimatias](https://unsplash.com/@samimatias), [@themikk](https://unsplash.com/@themikk), [@vorosbenisop](https://unsplash.com/@vorosbenisop), [@auchynnikau](https://unsplash.com/@auchynnikau) and [@nasa](https://unsplash.com/@nasa). They don't come with the app.
- **Font:** Archivo (SIL Open Font License 1.1).

Licensed under **GPL-3.0** ([`LICENSE`](../LICENSE)). Third-party notices for Horizon Home Kit (MIT), Veil, and Archivo are in [`NOTICE`](../NOTICE), with the font licence in [`OFL-Archivo.txt`](../launcher/assets/licenses/OFL-Archivo.txt) (all three are bundled inside the app as well). Not affiliated with NVIDIA, Google, XGIMI, TMDB, Nuvio, VesperTV, or any streaming service. SuppA hosts no video: films and shows open in your player app, and Live TV plays from the guide or your own sources.
