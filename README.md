<p align="center">
  <img src="src/main/resources/assets/one-gui-one-scale/icon.png" alt="Handwritten OGOS logo" width="160">
</p>
<h1 align="center">One GUI One Scale</h1>
<p align="center"><strong>One GUI. One Scale. Your choice.</strong></p>

**One GUI One Scale (OGOS)** is a client-side Fabric mod that gives eight Minecraft HUD elements their own scales. Shrink a crowded player list or enlarge closed captions while keeping your preferred global and debug GUI scales.

## Compatibility

| Minecraft | OGOS build |
| --- | --- |
| 26.3 | 26.3 (`main`) |
| 26.4 or 26.4.1 | 26.4 (`mc/26.4`) |

Tested on Minecraft 26.3, 26.4, and 26.4.1 with OpenGL, Vulkan, and optional Sodium integration. Essential manual runtime checks passed on **Java 25**. Results apply to the tested hardware and drivers.

## Installation

Use **Java 25 or later**, **Fabric Loader 0.20.1 or later**, and **Fabric API** for your Minecraft version. Sodium is optional.

1. Install Fabric Loader for your Minecraft version.
2. Place the matching OGOS JAR and Fabric API JAR in your client's `mods` folder.
3. Launch the Fabric profile. Only the client needs OGOS.

## HUD GUI Scales

- **Vanilla video settings** — Open **Options → Video Settings → HUD GUI Scales...** and cycle through the values for each element.
- **With Sodium** — Open **Options → Video Settings → OGOS → HUD Scale**, adjust the sliders, and select **Apply**.

| HUD element | What it scales |
| --- | --- |
| Player List | The overlay shown while holding Tab |
| Scoreboard | The sidebar heading and scores |
| Boss Bar | Boss bars and their names |
| Action Bar | Messages above the hotbar |
| Title / Subtitle | Centered titles and subtitles together |
| Closed Captions | Sound captions in the bottom-right corner |
| Status Effect Icons | Effect icons in the top-right corner |
| Toast Notifications | Pop-ups such as advancements and recipe unlocks |

OGOS saves your choices in `config/one-gui-one-scale.properties`.

- **Unchanged** (default) follows Minecraft's global GUI scale.
- **Auto** halves the maximum GUI scale for the current window, rounds down, and uses at least 1. A maximum of 5 gives a scale of 2.
- **Fixed scale** lets you choose a positive integer such as 1, 2, or 3. The window size and available space can limit the displayed size.

## Screenshots

### Vanilla Settings

![Minecraft's HUD GUI Scales menu with all eight controls, including the player list at 1 and titles at 4](docs/screenshots/vanilla-settings.png)

### Sodium Integration

![The OGOS HUD Scale page in Sodium, with the scoreboard and boss bar set to 2 and the player list set to Unchanged](docs/screenshots/sodium-settings.png)

### Before and After

The boss bar, sidebar scoreboard, and status effect icons are smaller in the second screenshot. The hotbar stays the same size.

| Before | After |
| :---: | :---: |
| ![Larger boss bar, leaderboard, and status effect icons](docs/screenshots/before.png) | ![Smaller boss bar, leaderboard, and status effect icons](docs/screenshots/after.png) |

## Building from source

Run `./gradlew build` with JDK 25 on the branch for your Minecraft version. The mod JAR is `build/libs/one-gui-one-scale-1.0.0.jar`.

## License and credits

OGOS is by **NongUnus** and is released under [CC0 1.0 Universal](LICENSE). Mojang's independent debug GUI scale in Minecraft 26.3 inspired the design.
