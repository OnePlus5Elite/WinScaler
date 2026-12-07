<p align="center">
  <img src="docs/images/banner.png" alt="WinScaler" width="100%">
</p>

<h1 align="center">WinScaler</h1>

<p align="center">
  Windows games and apps on Android — Wine + Box64 / FEXCore.<br>
  Clean interface, automatic Adreno / Mali setup, package-name variants.
</p>

<p align="center">
  <a href="https://github.com/OnePlus5Elite/WinScaler-/actions/workflows/build.yml"><img src="https://github.com/OnePlus5Elite/WinScaler-/actions/workflows/build.yml/badge.svg" alt="Build"></a>
  <img src="https://img.shields.io/badge/platform-Android-3DDC84?logo=android&logoColor=white" alt="Android">
  <img src="https://img.shields.io/badge/license-GPL--3.0-blue" alt="License">
</p>

---

Based on [Winlator Ludashi 4.1](https://github.com/StevenMXZ/Winlator-Ludashi) by StevenMXZ,
itself a fork of Winlator Bionic by Pipetto-crypto and the original Winlator by BrunoSX.

## Features

- Windows games and apps on Android via Wine + Box64 / FEXCore
- Automatic Adreno / Mali setup
- Multiple package-name variants that install separately (own containers and data)

## Planned

- GPU profile on first launch (Adreno / Mali / other), changeable later with a warning
- Driver & wrapper manager, drivers from repositories, readable driver names with a short note
- ReShade, LSFG, alternative display backend
- Mali support ported from [Winlator Mali](https://github.com/GunaCharanTeja/WinlatorMali)

## Variants

Each variant is the same app under a different package name and installs separately.

| Variant | Package |
|---|---|
| `standard` | `com.winlator.winscaler` |
| `antutu` | `com.antutu.ABenchMark` |
| `antutuAlt` | `com.antutu.benchmark.full` |
| `ludashi` | `com.ludashi.benchmark` |
| `ludashi2` | `com.ludashi.benchmark2` |
| `genshin` | `com.miHoYo.GenshinImpact` |
| `pubg` | `com.tencent.ig` (also works for Red Magic game mode) |
| `geekbench6` | `com.primatelabs.geekbench6` |
| `vivo` | `com.netease.moba.vivo` (vivo / iQOO built-in frame interpolation) |

## Building

APKs are built by GitHub Actions: every push builds `standard`; pushing a tag `v*` builds every variant and publishes a release.

```bash
./gradlew assembleStandardRelease
```

## License

GPL-3.0 (see [`LICENSE`](LICENSE)). The Winlator base is MIT ([`LICENSE-WINLATOR-MIT`](LICENSE-WINLATOR-MIT)); other parts and their licenses are listed in [`THIRD_PARTY_NOTICES.md`](THIRD_PARTY_NOTICES.md).

## Credits

BrunoSX (Winlator), Pipetto-crypto (Winlator Bionic), StevenMXZ (Winlator Ludashi),
GunaCharanTeja (Winlator Mali), avavo (WinXclipse, GPL-3.0: Wrapper-Default, Kirimu, Ludashi 2.4 and Ref4ik v6 wrappers, Xclipse / July 13 BCn layer builds; wrappers by Leegao, Kirimu, REF4IK, BCn layer by Leegao / Fcharan), The412Banner (Bannerlator; win-fg frame generation, MIT — `app/src/main/assets/win-fg/LICENSE.txt`, adapts AMD FidelityFX FSR3 optical flow, MIT), ptitSeb (Box64), FEX-Emu, Mesa, DXVK, VKD3D-Proton.
