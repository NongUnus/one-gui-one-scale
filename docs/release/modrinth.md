# One GUI One Scale

Scale eight Minecraft HUD elements independently with this client-side Fabric mod. Make the Tab list smaller on busy servers or enlarge sound captions while keeping your usual GUI scale.

## What you can scale

- Player list (Tab) and sidebar scoreboard
- Boss bars and action bar messages
- Titles and subtitles together, with a separate setting for closed captions
- Status effect icons and toast notifications

## Settings

Open **Options → Video Settings → HUD GUI Scales...**. With Sodium, open **Options → Video Settings → OGOS → HUD Scale** and apply your changes.

Each setting defaults to **Unchanged**, which follows the global GUI scale. **Auto** uses half the window's maximum GUI scale, rounded down to a minimum of 1. Choose a number for a fixed scale. Available space can limit the displayed size.

OGOS saves your choices between sessions. Minecraft's debug screen has its own scale.

## Requirements

Install the matching OGOS build and Fabric API in your client's `mods` folder. Use Java 25 or later and Fabric Loader 0.20.1 or later.

- **Minecraft 26.3** — use the 26.3 build.
- **Minecraft 26.4 or 26.4.1** — use the 26.4 build.

Sodium is optional. Only the client needs OGOS.

## Manual testing

Tested on Minecraft 26.3, 26.4, and 26.4.1 with OpenGL, Vulkan, and optional Sodium integration. Essential manual runtime checks passed on **Java 25**. Results apply to the tested hardware and drivers.
