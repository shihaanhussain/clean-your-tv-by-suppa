# SuppA · Build & computer tools

Mac and Windows ADB scripts, building from source, regression checks, and APK signing. Back to the [README](../README.md), or see [Features & Live TV](features.md) and [Help & privacy](help-and-privacy.md).

## Mac toolkit

Double-click a `.command` file in [`mac/`](../mac/). Scripts that change TV settings back up your previous values to `windows/backup/` first. If the saved TV address stops answering, the scripts fall back to looking it up over mDNS.

| Script | What it does | Undo |
|---|---|---|
| `install-suppa` | Back up Home and accessibility settings, install a release APK, set up SuppA | `use-original-home`, `uninstall-suppa` |
| `build-and-install` | Build from source, then run `install-suppa` | `use-original-home`, `uninstall-suppa` |
| `use-suppa-home` / `use-original-home` | Switch Home and the Home button between SuppA and stock Google TV | each other |

[`windows/`](../windows/) has matching `.bat` scripts (`install-suppa`, `update-suppa`, `use-suppa-home`, `use-original-home`, `uninstall-suppa`).

## Build and test

No Gradle required. `launcher/build.sh` compiles directly with JDK 17 and the Android SDK (`build-tools;34.0.0` and `platforms;android-30`) in a few seconds:

```bash
launcher/build.sh   # → launcher/build/SuppA.apk
```

GitHub Actions runs automatically on pushes and PRs touching `launcher/**` or the workflow file (and can be triggered manually). To build and run all checks locally (needs Python 3.8+ for string checks):

```bash
launcher/check.sh   # runs build.sh + regression tests in launcher/tests
```

On Windows, `launcher/build-win.sh check` does the same in Git Bash and makes `launcher/build/app.apk`.

**Translations** live in `launcher/translations/values-*/strings.xml` alongside English in `launcher/res/values/strings.xml`. `build.sh` runs `launcher/strings_check.py` so any changed English string fails the build until all seven languages are updated. Terms kept unchanged per language are listed in `launcher/translations/GLOSSARY.md`.

## Signing

- **Local builds & forks:** Signed automatically with `launcher/local.keystore` (git-ignored). If a release from this page is installed, uninstall it once before installing a locally signed build.
- **Releases:** Built and signed by the maintainer with a private key that isn't in the repo. A build made by GitHub Actions uses a throwaway key and isn't published, unless `SUPPA_RELEASE_KEYSTORE` and `SUPPA_RELEASE_PASS` are set as secrets.
- **Coming from Vesper Home:** SuppA uses `tv.suppa.home`, so it installs beside Vesper with fresh settings, and it can restore a Vesper backup. Uninstall Vesper afterwards so the two don't fight over the Home button.
