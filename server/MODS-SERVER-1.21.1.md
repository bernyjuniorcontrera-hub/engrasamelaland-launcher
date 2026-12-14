# Server Engrasamelaland - NeoForge 1.21.1 en Hostinger (mods del servidor)

Destino actual: **Hostinger** (Game Panel, instancia Minecraft con Server Type NeoForge, Minecraft 1.21.1, NeoForge 21.1.268, Java 21, `online-mode=false`).
Paquete listo para subir: `server-hostinger/` + `Engrasamelaland-hostinger.zip` (guia en `server-hostinger/LEEME-hostinger.md`).
Lista oficial en formato maquina: `server/mods-servidor.json` (el chequeo `scripts/chequear-server.mjs` la compara con `modpack/config.json`).

## Mods del servidor (slugs de Modrinth)

- `forgified-fabric-api`
- `owo-lib`
- `lavender`
- `handcrafted`
- `comforts`
- `farmers-delight`
- `displaycase`
- `travelersbackpack`
- `waystones`
- `lootr`
- `friends-and-foes-forge`
- `naturalist`
- `simple-voice-chat`
- `carry-on`
- `variants-and-ventures`
- `ancient-structures`
- `forest-ruins`
- `emotecraft`
- `better-combat`
- `promenade`
- `supplementaries`
- `artifacts`
- `towns-and-towers`
- `terralith`
- `nullscape`
- `incendium`
- `dungeons-and-taverns`
- `explorify`
- `mob-heads`
- `camerapture`
- `essential-commands`
- `veinminer`
- `tab-was-taken`
- `styled-chat`
- `styled-nicknames`
- `fallingtree`
- `fabrictailor`
- `lithium`
- `ferrite-core`
- `servercore`
- `when-dungeons-arise`
- `morefoodmod`
- `player-revive`
- `traveler-tool-belt`
- `moving-elevators`
- `spartanshieldsunofficial`
- `terrablender`
- `corgilib`
- `oh-the-trees-youll-grow`
- `geckolib`
- `farmhouse-decorations`
- `block-pack`
- `lets-do-furniture`
- `immersive-furniture`
- `amendments`
- `dusty-decorations`
- `macaws-doors`
- `immersive-paintings`
- `connector`
- `alexs-mobs-continued`
- `curios`
- `oh-the-biomes-weve-gone`
- `spartan-weaponry-unofficial`
- `player-corpse`

## Fuera de Modrinth (CurseForge/GitHub, van como jars en `mods/`)

- StageBox 1.1.1 (Fabric 1.21.1, CurseForge)
- Touch'n Motion 1.0.5 (Fabric 1.21.1, CurseForge)

## Solo cliente (van en el pack del launcher, no en el server)

- `watermedia-binaries`

## Notas

- El puente Sinytra Connector + Forgified Fabric API corre los mods de Fabric del pack en NeoForge (Lavender, Zoomify, Fabric Tailor, MoreFood, StageBox, Touch'n Motion).
- WaterFrames/WaterVision no vienen en NeoForge (exigen WATERMeDIA 2.1.x y FancyMenu exige 3.x): salieron del pack en la migración.
- `world/datapacks/` del paquete trae domino (`Engrasamelaland-domino`) + Sleep.
- La IP:puerto exacta la asigna Hostinger; con ese dato se actualiza `launcher-info.json` (`server.address`).
