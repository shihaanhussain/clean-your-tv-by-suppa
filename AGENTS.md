# For coding agents

- Someone wants their TV cleaned, sped up or set up: follow [.claude/skills/clean-tv/SKILL.md](.claude/skills/clean-tv/SKILL.md). Scan first, ask before every change, switch off and never uninstall.
- The home screen is in `launcher/` (plain Java, no libraries). Build and checks: [docs/build-and-tools.md](docs/build-and-tools.md).
- The cleanup tool is `clean/clean.sh`, its list `clean/apps.tsv`. After a change: `sh clean/test/test.sh`, which uses a pretend TV.
- Never commit a TV's backup, a key or an address.
