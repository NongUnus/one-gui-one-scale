# One GUI One Scale

One GUI One Scale (OGOS) is a client-side Fabric mod for Minecraft 26.4 and 26.4.1 by NongUnus. It lets you scale eight HUD elements independently of the global GUI scale and the debug screen scale.

## Installation

Use Minecraft 26.4 or 26.4.1 with Java 25, Fabric Loader 0.20.1 or later, and Fabric API for your Minecraft version. Place the OGOS mod JAR in the client's `mods` folder. Sodium is optional.

Minecraft 26.4 passed manual testing. Minecraft 26.4.1 passed static checks and regression tests and awaits in-game testing.

## Settings

Open **Options → Video Settings**. With Sodium installed, open the **OGOS** page and select **HUD Scale**.

Choose a scale for the player list (Tab), sidebar scoreboard, boss bars, action bar, titles and subtitles, closed captions, status effect icons, or toast notifications.

- **Unchanged** uses Minecraft's global GUI scale. This is the default.
- **Auto** uses half the maximum GUI scale for the current window, rounded down to a minimum of 1.
- **An integer** requests that scale for the selected element. The window size and available space can limit the rendered scale.

OGOS saves your choices in `config/one-gui-one-scale.properties`. Closed Captions uses the existing `soundSubtitlesScale` key.

## Building

Run `./gradlew clean build` with JDK 25. The mod JAR is `build/libs/one-gui-one-scale-1.0.0.jar`.

## License

[CC0 1.0 Universal](LICENSE)
