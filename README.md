<p align="center"><img src="logo/retro-lens-1024.png" width="160" alt="Retro Lens logo"></p>

# Retro Lens

**Bring back the picture you remember.** One tap switches RetroArch on your Android handheld between
old-TV and monitor looks, from a fuzzy aerial-lead telly to a sharp studio monitor.

Old games were drawn for old screens. On a modern display they look too sharp, too flat and nothing like
you remember. Retro Lens picks the right RetroArch shader and settings for each look and applies them
to every system at once, so you never have to dig through shader menus.

![Retro Lens demo](media/demo.gif)

<sub>[Full-quality demo video](media/demo.mp4)</sub>

## The looks

| Classic TV | CRT monitors | Clean & handheld |
|---|---|---|
| **RF** (aerial lead), **Composite** (yellow plug), **S-Video**, **SCART RGB**, **Portable TV** | **Crisp** (best RGB), **PVM** (broadcast), **Royale** (detailed), **Lottes** (bright), **Mega Bezel** (framed TV) | **Pixels** (square pixels), **Smooth**, **Scanlines**, **LCD** (handheld screens) |

- **PAL or NTSC signal** for the TV looks, so colours and blur match the telly you grew up with
- **Game Boy screen colours:** original green (DMG), Pocket, Light or Color
- **Picture quality picked for your device:** Retro Lens reads your chipset and chooses lighter or fuller
  versions of each look, and warns you before you pick one your device may struggle with
- **Live previews** of every look, recorded on a real handheld, with pinch-to-zoom to see the detail
- **Fully controller-friendly:** D-pad to move, A to apply, X to zoom, L1/R1 to switch category
- **Custom:** mix and match a different look per system

## Screenshots

| | |
|---|---|
| ![Classic TV: RF](media/1-classic-rf.png) | ![Classic TV: Portable TV](media/2-classic-portable.png) |
| ![CRT monitors: Royale](media/3-crt-royale.png) | ![CRT monitors: Mega Bezel](media/4-crt-megabezel.png) |
| ![Clean & handheld: LCD](media/5-clean-lcd.png) | ![Zoomed preview](media/6-zoom.png) |
| ![Settings](media/7-settings.png) | |

## Getting started

1. Install RetroArch (the standalone app) and Retro Lens. Download the APK from [Releases](../../releases).
2. Open Retro Lens. The welcome screen explains what it does and asks for file access once: Retro Lens
   swaps RetroArch's shader files on your storage. It only changes RetroArch's shaders and the
   Game Boy screen colours, nothing else.
3. If RetroArch's shaders aren't on your shared storage yet, Retro Lens offers to download the
   libretro shader collection (about 55 MB). Files you already have are never replaced.
4. Tap a style to preview it, tap it again to use it, then start a game.

Tested on the Retroid Pocket Flip 2 and Retroid Pocket Duo (Android 13+). Requires Android 11 or newer.

## Building

No Gradle needed. With the Android SDK and a JDK installed:

```sh
ANDROID_SDK=/path/to/sdk KEYSTORE=/path/to/your.keystore ./build.sh 1.9.7
```

## Credits

- Made by JustJameGames, built with AI assistance from [Claude](https://claude.ai) by Anthropic.
- Shaders by the [libretro slang-shaders](https://github.com/libretro/slang-shaders) authors, including
  crt-royale, crt-guest-advanced, crt-lottes, the Mega Bezel Reflection Shader, koko-aio and zfast-crt.
  Retro Lens downloads them from libretro; it doesn't bundle them.
- [RetroArch](https://www.retroarch.com/) by libretro.
- Game footage in the previews is from the original games, shown only to demonstrate each look.
  All games and characters belong to their respective owners.

Retro Lens is an independent project, not affiliated with or endorsed by libretro or any game publisher.

## Licence

Retro Lens's code is released under the [GNU General Public License v3.0](LICENSE).
Copyright (C) 2026 JustJameGames.

The licence covers the Retro Lens code and logo only. The game footage in the preview clips and
screenshots belongs to the games' owners, and the libretro shaders Retro Lens downloads keep their
own licences.

## Support

If Retro Lens brought back the picture you remember, you can
[support it on Ko-fi](https://ko-fi.com/justjamegames). ☕
