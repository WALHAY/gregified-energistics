<p align="center">
  <img width="512" height="512" alt="logo" src="https://github.com/user-attachments/assets/f47720a7-27af-416c-8b32-a41211df4588"/>
</p>

<p align="center"><i>Applied Energistics autocrafting for the GregTech Assembly Line</i></p>
<h1 align="center">
    <a href="https://github.com/WALHAY/Gregified-Energistics"><img src="https://img.shields.io/badge/Minecraft-1.20.1%20Forge-informational?style=for-the-badge" alt="Supported Versions"></a>
    <a href="https://github.com/WALHAY/Gregified-Energistics/blob/main/LICENSE.md"><img src="https://img.shields.io/github/license/WALHAY/Gregified-Energistics?style=for-the-badge" alt="License"></a>
    <br>
    <a href="https://www.curseforge.com/minecraft/mc-mods/gregified-energistics"><img src="https://cf.way2muchnoise.eu/1333309.svg?badge_style=for_the_badge" alt="CurseForge"></a>
    <a href="https://modrinth.com/mod/gregified-energistics"><img src="https://img.shields.io/modrinth/dt/gregified-energistics?logo=modrinth&label=&suffix=%20&style=for-the-badge&color=2d2d2d&labelColor=5ca424&logoColor=1c1c1c" alt="Modrinth"></a>
    <a href="https://github.com/WALHAY/Gregified-Energistics/releases"><img src="https://img.shields.io/github/downloads/wALHAY/Gregified-Energistics/total?sort=semver&logo=github&label=&style=for-the-badge&color=2d2d2d&labelColor=545454&logoColor=FFFFFF" alt="GitHub"></a>
</h1>

## Requirements

Install the mod on both client and server. The port targets Java 17 and Minecraft 1.20.1.

| Dependency | Tested version |
| --- | --- |
| [Forge](https://files.minecraftforge.net/net/minecraftforge/forge/index_1.20.1.html) | 47.3.0 |
| [GregTech CEu Modern](https://modrinth.com/mod/gregtechceu-modern/version/mc1.20.1-7.5.3) | 7.5.3 |
| [Applied Energistics 2 for Forge](https://modrinth.com/mod/ae2/version/QRpVsqDI) | 15.4.12 |
| [GuideME](https://modrinth.com/mod/guideme/version/i7Tp1AHw) | 20.1.15, required by AE2 |

## Assembly Line automation

In-game, hover over either bus item in your inventory and hold **G** (the default GuideME key) to open its interactive setup guide.

Replace the **first ULV item input bus**, directly under the controller's slice, with either ME bus. It holds the first recipe ingredient. Keep the remaining ULV item input buses, fluid input hatches, and the native GregTech data hatch if research is enabled. Connect an ME cable to the front of the addon bus and route the Assembly Line's outputs back into ME to complete crafting jobs.

| Machine | Tier | Pattern source |
| --- | --- | --- |
| ME Assembly Line Bus | LuV | Researched Data Sticks and AE2 processing patterns inserted into the bus |
| ME Assembly Line Optical Bus | ZPM | Recipes authorized by a powered GregTech Data Bank through its optical transmitter |

Both buses are crafted in the Assembly Line. The LuV recipe uses scanner research and the ZPM upgrade uses Research Station research. With GregTech research disabled, leave a grate in the data hatch position. The LuV bus can use manually encoded processing patterns in either mode.

Data Sticks in the LuV bus and recipes from the Data Bank generate AE2 processing patterns, including their fluid inputs. Use the same item and fluid order as the GregTech recipe when encoding patterns manually. GregTech checks research through the Assembly Line's own data hatch. The bus follows GregTech's destination order and checks that every input can fit before it accepts a craft. With ordered Assembly Line fluids enabled, use one single-tank input hatch per recipe fluid.

For patterns generated from research, AE2 automatically uses available variants accepted by the GregTech recipe. Each input takes its full quantity of a single variant. Existing substitution settings give those variants first priority. Manually encoded AE2 patterns use their encoded inputs.

The optical port starts on the side opposite the ME connection. Use a screwdriver on another side of the optical bus to select that side. The bus screen shows the blocking mode and, on the optical bus, the current port direction.

Before upgrading from a build with manual substitutions, finish any active ME jobs that use generated patterns with alternative inputs. New jobs use the updated pattern format.

Dismantling a bus retains its sources, saved preferences, configuration, and pending CPU inputs in the dropped block. Place it again to resume delivery.

## Migrating from Minecraft 1.12.2

The 1.20.1 port requires a separate world. Rebuild the Assembly Line using Modern's research and input parts and recreate the processing patterns in AE2. The old worlds, machine inventories, and active AE2 jobs have no migration path in this port.

Use GregTech Modern's **ME Pattern Buffer** and **ME Pattern Buffer Proxy** for multiblock processing previously handled by Gregified's Pattern Buffer and tiered Pattern Providers. The native buffer holds 27 patterns, accepts items and fluids, and configures a shared circuit. Build additional buffers when you need more pattern slots or different circuit settings.

## Building and development

Use a JDK 17 installation to run Gradle.

```sh
./gradlew build
./gradlew runGameTestServer
./gradlew runClient
./gradlew runServer
```

The reobfuscated mod JAR is under `build/libs/`. Development clients and servers use separate directories under `run/`.

The server config is `<world>/serverconfig/gregifiedenergistics-server.toml`. Set `assemblyLinePatternSlots` from 1 to 4096 to change the LuV bus capacity, which defaults to 36. Restart the world to apply the change. Occupied slots beyond the new capacity are retained until their contents are removed and the block is reloaded.
