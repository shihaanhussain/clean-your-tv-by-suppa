# Clean your TV by SuppA

A calm, open-source home screen for Android TV and Google TV. Your own pictures fill the screen, the time stands *inside* the picture, behind whoever is in it, and there is one row of apps. No ads, no tracking, no account.

SuppA is a changed version of [Vesper Home](https://github.com/KC900/vesper-home) 1.9.0. Everything Vesper does is still there; see its own [README](../README.md).

## What SuppA adds
- **Depth**: the time is drawn between the picture and a cut-out of the person or ship in front of it. A picture without a cut-out shows the time in front.
- **One row**: at rest there is only the picture, the time and your apps. The app you are on becomes a white pill with its name. Up shows the buttons, Down shows the shelves.
- **Pictures**: turn each one on or off, set how often they change, shuffle, add from a phone. Pictures that are too dark are marked.
- **Volume on a BRAVIA**: the Home button service only asks for the remote's keys while a button has a job, so holding Volume isn't slowed down.
- **12-hour clock** by default, an idle screen after three minutes, and a small shield while a VPN is on.
- Vesper's own updater is off, so it can't replace SuppA.

## Your own pictures
Put three files per picture in `Android/data/tv.suppa.home/files/pictures`, 1920 x 1080:

| File | What |
|---|---|
| `name.jpg` | the picture |
| `name.cut.png` | the same size, only the part in front of the time (optional) |
| `name.clock` | `x1 x2 y size [aarrggbb]`: where the hour and minutes start, their baseline and size; `x2` of `-1` puts them on one line |

Then run `adb shell am broadcast -n tv.suppa.home/com.vesper.home.ConfigReceiver --es pictures import`. No pictures come with SuppA: use ones you have the right to use.

## Build
`launcher/build.sh`, or on Windows in Git Bash `launcher/build-win.sh check`, which also runs the checks. Needs JDK 17, Android build-tools 34.0.0 and platform 30. The app comes out as `launcher/build/VesperHome.apk`, or `app.apk` on Windows. It installs as `tv.suppa.home`, so it can sit beside Vesper Home.

The scripts in `windows/` and `mac/`, and the guides in `docs/`, are Vesper Home's own and set up Vesper, not SuppA.

## Put it on a TV
Settings are yours to change back: nothing here removes the TV's own home screen.

```
adb install app.apk
adb shell appops set tv.suppa.home ACCESS_RESTRICTED_SETTINGS allow
```

Then turn on **SuppA button** in the TV's accessibility settings, so the Home button opens SuppA. Tested on one TV so far, a Sony BRAVIA 8 (Google TV 14).

## Thanks
- [Vesper Home](https://github.com/KC900/vesper-home) (GPL-3.0), and through it Veil and Horizon Home Kit
- Ideas, no code: [cleanyourtv](https://github.com/Gathin23/cleanyourtv) (the BRAVIA volume notes) and [cleanyourtv-app](https://github.com/udhaykumarbala/cleanyourtv-app) (a timer that puts the old home back)

Licence: GPL-3.0-only. See [LICENSE](../LICENSE) and [NOTICE](../NOTICE).
