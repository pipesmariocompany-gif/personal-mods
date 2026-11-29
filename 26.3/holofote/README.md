# Holofote 0.7.0

An invisible spotlight block with volumetric light, in a Cinema style or a stylized PSX style.

- **Needs:** Minecraft 26.3, Fabric Loader 0.20+, Fabric API, Java 25. Flashback 0.43.6+ and Iris are optional. OpenGL only. For servers, the mod goes on the server and on every client.
- **Get the block:** creative Functional Blocks tab, or `/give @s holofote:holofote`. No crafting recipe.
- **Place:** the beam points where you are looking, and the light turns on with an animation. After that it only blinks at random now and then.
- **Configure:** right-click the block. On/off, style, yaw, pitch, point it the way you are looking, angle, range, soft edge, random blink, intensity, color, volume, dust, backlight scattering and lens glow. Changes show right away. The in-game screen is in Portuguese.
- **Invisible:** no collision and nothing to see once placed, like the vanilla light block. Only while the Holofote item is in your **main hand** do you see a dot in the center of all six faces (grey when off) and the selection box. So hold the item to configure or break it. The lens glow is part of the light; set "Brilho da lente" to 0 to remove it.
- **Cinema style:** smooth volumetric light, 8 samples at 33% resolution, dust, backlight scattering and block shadows.
- **PSX style:** light on 144 lines, 7 samples, banded edge, chunky dust at 8 fps, dithering, 15-bit color and a 4-point lens star.
- **Blinks:** they depend on the game time and the block position, so they are meant to repeat the same way in a replay.
- **Limits:** the 8 lights most relevant to the camera are drawn at once (with the item in hand, the dots show on every block). The light does **not** light up the world: no light level change, no effect on mob spawning.
- **Flashback:** the Holofote editor element is still there (PSX look without a shaderpack, Cinema with one). F8 drops a test light, Shift+F8 clears it.
- **Quality settings:** `config/holofote-0.7.properties`. It is a new file name, so settings from the old file are not read. F8 reloads it.

## Source and building

```powershell
powershell -ExecutionPolicy Bypass -File build.ps1
```

No Gradle: it compiles with the Java 25 that ships with the Minecraft launcher, against the files of an installed Fabric 26.3 profile. The default profile name is `main 26.3` (change it with `-Profile "name"`). The profile's `mods` folder needs the Fabric API and Flashback jars to compile. The jar goes to `build/`.

Before this version the repo only had jars. This source was recovered from `holofote-0.6.1.jar` with the Vineflower decompiler and then ported, so the older parts have names like `var0`. Code comments are in Portuguese.

## Status

Tested on 2026-11-29 (26.3, Radeon 540X) in an automated test world, not yet in normal play.

- **Checked:** both styles; Sodium + Iris with shaders off and with BSL 10.1.8; right-click screen; style and on/off changes sent over the network; turn-on animation; placing with the item; block drop (through `/loot`); starting the game with and without Flashback.
- **Checked on the final build** (Flashback + Sodium + Iris, shaders off): with an empty hand you aim through the block; with the item in the main hand you can target it and right-click opens the screen without placing another one; with the item only in the offhand you aim through it. BSL and the no-Flashback start were not re-tested after the invisibility change.
- **GPU cost:** about 5.5 ms for the Cinema pass (1 light, 1280x720, shaders off, test capped at 60 FPS). The PSX pass was not measured.
- **Not tested:** Flashback replay and keyframes, saving and reopening a world, dedicated server, other shaderpacks, F8, dragging the sliders with the mouse, the "Virar pro meu olhar" button, breaking the block with the item, FPS.
