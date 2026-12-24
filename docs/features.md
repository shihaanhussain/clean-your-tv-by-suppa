# SuppA TV · Features & Live TV

Full overview of what's in SuppA 2.1.1. Back to the [README](../README.md), or see [Help & privacy](help-and-privacy.md) and [Build & tools](build-and-tools.md).

## Home

- **App layout:** Your apps in one of three layouts, with the time, the weather and the date in the picture, and up to 12 unfinished shows. **One quiet row**: each app's logo on a dark tile, or only the logos (**App row style**), and only the name of the one you're on. Its time stands where you choose (**Time position**) and as large as you choose (**Time size**). **Just names**: a list, with the time small at the top right. **Wide panels**: each app in its icon's colours, the one you're on open. **Up** goes to the buttons (**Pick for me**, **Search**, **Settings**, your profile, HDMI, Pictures, and the one that switches between the quiet row and the names), **Down** to the shows and then the shelves. In the list **Up** and **Down** go along the apps and **Right** goes to the shows. In the quiet row and the list the buttons and the shows only appear when you go to them. The page keeps its size whatever **Interface size** and screen edge you pick. **Settings → Home & ambient → App layout** also has **Icons with Spotlight**; what the Spotlight and the dock do below then applies on Home at rest.
- **Spotlight:** Full-screen trending, new and popular movies and shows with official title logos and "Because you watched…" picks. Set a content region (*Auto* uses your TV's country) for local releases and country-specific picks. **New at home** highlights digital releases from the last 45 days in your region. Any speed you pick under **Settings → Spotlight & feeds → Change title every** holds day and night; on the default speed, Evening mode slows rotation from 12 s to 20 s after sunset. The Spotlight keeps rotating while you rest on **More info**, a Cinema Dock app or the top bar's buttons, and stays put on **Live TV** and **All apps**.
  - **Second country:** Under **Settings → Spotlight & feeds → Second country**, movies and series made in a second country take turns with your region's in the Spotlight (labelled "From \<country\>"), and service pages add **Series from** and **Movies from** rows for it. Release dates and services still follow your main region. Needs a TMDB key.
  - **Titles from:** Under **Settings → Spotlight & feeds → Titles from**, each profile can feed Spotlight (and Ambient) from **SuppA's picks**, **Continue watching** (with episode progress), **Watchlist**, or a movie/series add-on list. Custom lists show in their own order without filters or For you mixed in, and fall back to SuppA's picks if empty.
- **Cinema Dock:** Holds up to 20 of your apps alongside an optional **Live TV** tile (toggle under **Settings → Apps & Live TV → Live TV on Home**) and **All apps**. Hold **OK** on an app on Home or in All apps to pin, unpin, move, hide, or open App info. Use **Change order** in All apps to sort a group manually (shared across profiles).
- **Most used apps first:** Under **Settings → Home & ambient**, off by default. The apps you open most move to the front each time you come back to Home, an opening from two weeks ago counts half, and the TV's Settings stays last. Moving an app yourself turns it off; turning it off in Settings brings your own order back. The counts stay on the TV.
- **App folders:** Hold **OK** on an app and pick **Put in a folder**. A folder holds up to 12 apps, shows the first four, and moves and sorts like an app. Taking out its last app removes it.
- **Football scores:** **Settings → Home & ambient → Football scores**, off by default, with the **One quiet row** layout. One line under the date with today's Premier League and Champions League matches: a live one with its minute, else the next kick-off in your time, else a result. Several at once take turns, a minute each. **Football team** keeps it to one team. No match today, no line. Scores refresh every minute while a match is on and Home is showing.
- **Opens at power-on:** **Settings → Look & feel → Opens at power-on** opens an app you pick when the TV turns on, after the opening and the profile picker. **Home** still goes to SuppA.
- **Phone remote** (Android 13+, needs **SuppA button**): **Settings → Device & remote → Phone remote** shows a code. Scan it and your phone has the arrows, OK, Back, Home, play, volume and a box to type on the TV. Typing works where the app uses Android's own text boxes; apps that draw their own keyboard (YouTube, Netflix) take only the arrows. **New code** locks out phones that had the old one.
- **Child lock** (needs **SuppA button**): **Settings → Device & remote → Child lock PIN**. **Locked apps** ask for the PIN each time they open, and **TV time a day** counts the time any app is on screen, warns 5 minutes before, then asks for the PIN: 15 minutes, an hour, or the rest of the day more. Five wrong PINs mean a minute's wait. Home and Android's settings aren't TV time; lock Android's settings too, or a child can switch **SuppA button** off there. It keeps young children out; it isn't proof against someone who knows Android.
- **Kids' home** (needs the child lock): **Settings → Device & remote → Kids' home**, off by default. Large tiles of only the apps you pick under **Apps for the kids** (up to 12; the Play Store and the TV maker's own tools aren't offered), and what's left of the day when **TV time a day** is set. Any other app, and Android's settings, ask for the PIN; the Settings button and Google's side panel lead back to it. **Grown-ups** and the PIN lead out. It stays on after a restart. SuppA can't see inside an app, so give YouTube and Netflix a kids' profile of their own. What the kids open doesn't count for **Most used apps first**.
- **Child's profile** (needs the child lock): **Settings → Device & remote → Child's profile** makes one: a name, then its apps (up to 12). Choosing it opens the kids' home with those apps, without a PIN. **Grown-ups** and the PIN lead to your own profile, or to the list when there is more than one. It switches **Ask who's watching on wake** on: when the TV starts, every other profile, **Add profile** and **Manage profiles** ask for the PIN, and until someone answers no app opens without it. **TV time a day** then counts only while a child's profile is in use, and each child has their own minutes. More children: the same row again. An existing profile: **Settings → Profiles**, open it, **Make it a child's profile**. A backup keeps the profile, but not that it's a child's or its apps.
- **Quick menu:** Hold **OK** on the Settings gear on Home for **Turn off**, **Sleep timer**, **Wi-Fi**, **Sound**, **Recent apps**, and system settings. Unsupported items are hidden automatically ([What works on each TV](../README.md#what-works-on-each-tv)).
- **Shelves:** On Cinema Dock, pressing **Down** opens one shelf at a time (a small label underneath shows the next shelf). **Up** steps back, **Back** returns straight to the dock, and each shelf remembers your position until you return to the dock. Turn off **Settings → Home & ambient → One shelf at a time** so **Down** opens every populated shelf together. Classic layout always shows all rows at once.
  - **Continue watching:** Pulls progress from Nuvio, VesperTV, Jellyfin apps (Wholphin, Moonfin, Zerk Play) and other Android Watch Next apps (saved-only watchlist items stay in their own app). Resumes in the source app and shows time left or percent watched. Nuvio titles load full-size TMDB backdrops when you have a TMDB key; other apps use the art they provide. Hold **OK** on a card to hide it, or filter apps under **Settings → Apps & Live TV → Apps that fill in**.
  - **Watchlist / For you:** Your saved titles alongside local **For you** recommendations generated on your TV from what you watch and save. You can also add up to 3 movie/series lists from **Stremio-compatible add-ons** (up to 30 titles each) under **Settings → Spotlight & feeds → Lists from add-ons**.
  - **22 streaming services:** Browse Top 10, popular, new and top-rated rows by service and region (for discovery only; no subscriptions or streams included).
- **Pick for me:** The button at the top asks **Film or series?** and what you're in the mood for (anything, something light, something gripping), then opens a title from your Watchlist and For you. **OK** twice picks anything. **Another one** on the page picks again. When nothing on your lists fits, it says so and picks from all of them.
- **Film and series page:** The picture fills the screen, and **Down** brings up the cast and similar titles. **Settings → Home & ambient → Film and series page** has the smaller card over Home as well.
- **Details & people:** Logo, rating, synopsis, trailers, collection order (**More from \<collection\>**), **More like this**, regional release/air dates, **Open with…** (Nuvio forks, Stremio, [VesperTV](../README.md#with-vespertv)), and full cast/director filmographies.
- **Search:** Voice (remote microphone) or keyboard search across movies, shows, people, and installed apps.


## Look and feel

- **Interface size:** Pick **Compact**, **Normal** or **Large** under **Settings → Home & ambient → Interface size** to scale text, cards and the dock across every screen (titles and outer margins stay fixed; Large requires Cinema Dock).
- **9 themes:** Bronze (SuppA's own), Ember, Veil, Aurora, Haze, Glacier, Bloom, Mono and Gilded, with optional backdrop tinting (**Settings → Look & feel → Colours from artwork**).
- **True black:** **Settings → Look & feel → True black**, off by default. Panels and shades turn pure black, for an OLED screen; the theme keeps its accent and the app tiles their dark glass. It counts for the whole TV, not per profile.
- **Finish:** Choose **Frost** (dark glass), **Crystal** (clear glass; bends the backdrop at the edges on Android 10+) or **Basalt** (matte dark stone) per profile under **Settings → Look & feel → Finish**.
- **Atmosphere, Ambient & timers:** Optional effects (Live Weather, Special Days, Christmas, Storm, Cosy, Cinema Night, Autumn), **Evening mode** after sunset (also in the TV screensaver), in-app **Ambient mode** (**Settings → Home & ambient → Ambient mode after**; **OK** over Home opens Details, while **OK** over another app wakes the TV; your remote's music buttons go to the app that's playing and Ambient stays up; a movie or show that comes around again can show another clean TMDB backdrop), system screensaver (**Settings → Home & ambient → TV screensaver**; Amazon's Ambient Experience overrides this on Fire TVs that have it), **Sleep timer** (bottom of Settings, or hold **OK** on Home's gear for a specific clock time), and daily **Bedtime** under **Settings → Device & remote**.
- **Custom wallpapers:** Upload up to 60 images via **Phone setup & backup (QR)**, then pick **Settings → Look & feel → Backdrop**.
- **Icon packs:** Apply compatible Android icon packs (ADW/Nova format) under **Settings → Look & feel → Icon pack**. Custom phone-uploaded icons keep priority.
- **Welcome animation:** Short 5-second SuppA logo opening on startup (skip with any button except volume/mute; toggle under **Settings → Look & feel → Welcome animation**).
- **Focus & Reduced motion:** Smooth gliding focus ring that stays on your card across refreshes. Enable **Settings → Look & feel → Reduced motion** (per profile) to disable the gliding ring, card zoom, shelf slides, smooth scrolling, and backdrop drift.
- **Auto-contrast over bright art:** Adds a soft shade only behind the title or clock when the backdrop is bright there, on Home and in Ambient.
- **Song at the top:** Under **Settings → Home & ambient → Song at the top**, show what's playing as **Song and artist**, **With the cover** or **Only the cover**, in the clock capsule on Home and as a quiet line in Ambient (off by default; needs Android's Notification access, see [Help & privacy](help-and-privacy.md#privacy); not on Fire TV).
- **Low-memory TVs:** On Fire TV Sticks and other low-RAM devices, Home frees backdrop/poster bitmaps while another app is open, prioritizes visible cards, and keeps backdrop images in their own share of the cache so they don't push posters out.
- **Your Home beside its settings:** On **Look & feel** and **Home & ambient** the list moves aside and your real Home stands next to it, small, so you see each change as you make it.
- **Settings & Search settings:** Two-panel layout with 6 pages (**Look & feel**, **Home & ambient**, **Spotlight & feeds**, **Apps & Live TV**, **Device & remote**, **Backup & updates**) plus **Profiles** on top and a system settings shortcut at the bottom. Per-profile options show a small name badge when multiple profiles exist. Use **Search settings** (voice or keyboard) to jump straight to any option.
- **Languages:** Follows your TV's language across Dutch, French, German, Italian, Spanish, Portuguese (Brazil) and Polish, otherwise English. If a translation reads wrong, [open an issue](https://github.com/shihaanhussain/clean-your-tv-by-suppa/issues). Titles and descriptions follow **Content language**.



## Profiles and backups (optional)

- **Family profiles:** Add people under **Settings → Profiles**. Each profile has its own Watchlist, **For you** picks, Continue watching, Live TV favourites, theme, atmosphere, finish, content language, and spotlight settings (marked with a small name badge in Settings). Everything else (TMDB key, content region, weather, player app, playlist, add-ons, installed apps) is shared. Switch from the avatar beside Search or enable **Ask who's watching on wake**.
- **Independent from player profiles:** Switching profiles in SuppA doesn't change the profile inside Nuvio or another player app.
- **Avatars:** Pick a colour and initial, one of 24 built-in avatars, or upload a photo from your phone (stored locally on the TV).
- **Continue watching ownership:** New titles attach to whoever was active, and titles opened by two people appear on both rows. Older pre-profile titles stay shared until sorted (hold **OK** on a card for **Not mine**, **It's \<name\>'s**, or **Show for everyone**).
- **Backup & restore:** Save settings, profiles, watchlists, Live TV favourites, and avatar photos to a single file on your phone via **Settings → Backup & updates → Phone setup & backup**, and restore it on the same or another TV. Keys and private links are excluded unless you opt in (with optional AES-256 passphrase encryption). Custom wallpapers and the TV-only **Hide setup checklist** toggle stay out of backups.


## NVIDIA Shield controls

- **Home button:** With **SuppA button** enabled in Accessibility (never reads the screen), single-press opens SuppA, double-press opens recent apps, and hold opens All apps. On Android 13+, [unlock it once with your phone](help-and-privacy.md#unlock-the-home-button-with-your-phone).
- **Remote buttons:** Under **Settings → Device & remote → Remote buttons**, remap spare keys to any app, **All apps**, **Live TV**, SuppA settings, **SuppA**, or disable them (works inside any app). Core keys (Home, Back, D-pad, OK, volume, mute, power) stay untouched. Requires **SuppA button** (see [What works on each TV](../README.md#what-works-on-each-tv) for Fire TV).
- **Netflix button kill switch:** **Disable Netflix button** under **Settings → Device & remote → Remote buttons** **also disables the Netflix app** while enabled (sign-in and data stay intact; turning it off brings Netflix back). Leave it off if you use Netflix.
- **Storage & device tweaks:** View free space, run **Clear app caches** (keeps you signed in), inspect **Biggest apps**, enable **Ad & tracker blocking** (NextDNS; if the TV already uses another private DNS, SuppA names it and asks before replacing it), change **Animation speed**, turn off **Google TV recommendations**, or use **Uninstall SuppA** to restore Google's launcher cleanly.

> [!NOTE]
> System-level tweaks (**Disable Netflix button**, **Ad & tracker blocking**, **Animation speed**, **Clear app caches**) require **Network debugging**. NVIDIA Shield and most Android TV boxes have it; Google TV devices with only Wireless debugging don't.

## More screens

<details>
<summary><b>Streaming services, cast pages, search, All apps and Live TV</b></summary>






</details>

## Live TV (optional)

Live TV is completely optional and can be hidden under **Settings → Apps & Live TV → Live TV on Home**. To launch another TV app instead, set **Settings → Apps & Live TV → Live TV opens → Another app…** (this also changes what a remapped **Live TV** remote button opens).

- **Free public channels:** [`livetv-addon/`](../livetv-addon/README.md) is a small Cloudflare Worker you can self-host for public channels, EPG guides, an overlay guide while watching, and Home tile previews.
- **Custom M3U playlist:** Add your M3U/M3U8 URL (and optional XMLTV guide) under **Settings → Backup & updates → Phone setup & backup → Advanced (Live TV & NextDNS) → My playlist**. Channels show up in the guide as **My playlist** with your groups, favourites, zapping, and Home tile previews.

<details>
<summary><b>How My playlist works</b></summary>

<br>

- **Links:** Supports M3U and M3U8. Leave the guide URL blank to use the `url-tvg` / `x-tvg-url` defined inside the playlist. Local network servers (Threadfin, xTeVe, Tvheadend, `192.168.x.x:port/…`) don't need `http://`. Saving a new playlist replaces the old one and its guide link.
- **Live channels only:** VOD movies and series (`/movie/`, `/series/`, `.mkv`, `.avi`) are skipped. Supports up to 20,000 channels; multiple streams for the same channel appear under **Try another link**.
- **Headers:** Supports `#EXTVLCOPT:http-user-agent` / `http-referrer`, matching `#EXTINF` attributes, and Kodi-style `link|User-Agent=…&Referer=…`.
- **EPG guide:** Streams plain or gzipped XMLTV files (even hundreds of MB) once a day and keeps ~30 hours for your channels.
  - Matches on `tvg-id` first, then channel name (`One.be` also matches `One.be@HD` and `One.be@SD`). Unmatched channels show "No TV guide".
  - Interrupted downloads retry a few hours later (then the next day if they fail again).
- **Reloads:** Reloads daily, 30 minutes after a failed download, or on demand via **Settings → Apps & Live TV → My playlist → Reload now**. If a reload fails, Settings shows why while your saved channels keep working.
- **Playback:** Uses Android's built-in player.
  - HLS (`.m3u8`) works best and automatically picks the sharpest stream variant. Non-HLS links (`.ts`, Xtream `/live/…`) go straight to the player without opening an extra connection first.
  - Guide and Home tile previews use one active connection. If your provider allows only one connection, close other players first.
  - If `.ts` streams don't play well, ask your provider for the HLS/m3u8 link format.
- **Privacy:** Playlist URLs usually contain your login. They stay in SuppA's private storage, are never logged, and only show the channel count after saving. Android cloud backup is disabled for SuppA (though full device-to-device transfers may still copy app data). Remove anytime via **Settings → Apps & Live TV → My playlist → Remove from this TV**.
- SuppA doesn't bundle, recommend, or configure any playlists or providers.

</details>

- **Stremio-compatible TV add-ons:** Paste a Nuvio or Stremio-compatible `manifest.json` link under **Phone setup & backup (QR) → Add-ons** (neither app needs to be installed). Channel lists show up under **My add-ons** in the guide.

<details>
<summary><b>How Stremio-compatible add-ons work</b></summary>

<br>

- **Picking lists:** Go to **Settings → Spotlight & feeds → Lists from add-ons** (or select **Pick its lists for the Watchlist shelf** inside an add-on's menu).
- **Shared across TV:** Add up to 6 add-ons TV-wide (Nuvio and Stremio-compatible links work without either app installed). `tv` catalogues go to Live TV; movie and series lists can be picked per profile for the Watchlist shelf (up to 30 cards per list). Stream-only add-ons aren't saved.
- **Channels:** Loaded page by page (up to 3,000 per list) and cached locally with the add-on's groups as categories. A refresh that fails or returns fewer channels keeps the previously saved list in place.
- **Guide & playback:** Fetches EPG data from each channel's `meta` (`videos`) for focused and nearby channels. Stream URLs fetch on tune (HTTP/HTTPS with add-on headers) and cache for 10 minutes.
- **Configured links:** Add-ons that require configuration first must be configured on their own page; paste the final `manifest.json` link from their **Install** or **Copy link** button.
- **Reloads & health:** Manifests refresh daily. Under **Settings → Spotlight & feeds → Add-ons** you can reload or remove an add-on right away, and selecting one shows when it last worked or what failed, based on normal usage (no background checks).
- **Privacy:** Add-on links can contain an API key or password. They stay in private storage, are never logged or shown again after saving, and stay out of backups unless you opt in to include secrets. Saved Watchlist items resolve via TMDB so private add-on artwork URLs aren't written into backups.

</details>
