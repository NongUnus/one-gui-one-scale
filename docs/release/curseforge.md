# One GUI One Scale

Make the sidebar scoreboard smaller or the action bar easier to read while keeping your preferred Minecraft GUI scale. One GUI One Scale (OGOS) is a client-side Fabric mod that remembers your settings between sessions.

## Eight independent settings

| Setting | Controls |
| --- | --- |
| Player List | Tab overlay |
| Scoreboard | Sidebar scores and heading |
| Boss Bar | Bars and boss names |
| Action Bar | Messages above the hotbar |
| Title / Subtitle | Centered titles and subtitles |
| Closed Captions | Sound captions |
| Status Effect Icons | Active effect icons |
| Toast Notifications | Advancement, recipe, and other pop-ups |

## How to use it

In vanilla Video Settings, select **HUD GUI Scales...**. With Sodium, open **OGOS → HUD Scale** in Video Settings and select **Apply** after adjusting the sliders.

**Unchanged** follows the global GUI scale and is the default. **Auto** halves the maximum scale for your window, rounding down to at least 1. A positive integer requests a fixed scale, subject to available space.

## Installation

Use **Java 25 or later** and **Fabric Loader 0.20.1 or later**. Add Fabric API for your Minecraft version and the matching OGOS JAR to the client's `mods` folder.

Choose the **26.3 build** for Minecraft 26.3 or the **26.4 build** for Minecraft 26.4 and 26.4.1. Sodium is optional.

## Manual testing

Tested on Minecraft 26.3, 26.4, and 26.4.1 with OpenGL, Vulkan, and optional Sodium integration. Essential manual runtime checks passed on **Java 25**. Results apply to the tested hardware and drivers.
