# LesCheck

A richer, honest device checker for Android with **Material 3**, **frosted glass UI**, **Koin DI**, and opt-in **Discord Rich Presence**.

## Principles
- **Honesty first**: values are returned through `Reading<T>` (`Available`, `Unavailable`, `RequiresRoot`, `Restricted`) — never fabricated.
- **Modern UI**: Material 3 dynamic color + custom frosted-glass surfaces.
- **Extensible**: Discord Social SDK `.aar` can be dropped into `libs/` and wired into `DiscordPresenceManager`.

## Build
GitHub Actions builds a debug APK on every push to `main` (see Actions tab → Artifacts).
