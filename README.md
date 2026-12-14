# Bejota Studios

Launcher del evento **Engrasamelaland** 🇩🇴. Con un botón instala Minecraft 26.3, Fabric, Java 25 y el modpack, y entra al server solo con tu nombre (modo sin conexión).

## Para jugar

1. Descarga `Bejota-Studios-Setup.exe` desde la sección **Releases** de este repositorio.
2. Ábrelo, escribe tu nombre de jugador y dale a **JUGAR**.

La primera vez tarda unos minutos porque baja todo. Después solo baja lo que cambie.
Los archivos del juego quedan en `%APPDATA%\.engrasamelaland\game`.

## Cambiar el modpack

Todo está en [`modpack/config.json`](modpack/config.json):

- `mods`: nombres de los mods en Modrinth (lo que sale en la URL, por ejemplo `sodium`). Las dependencias se agregan solas.
- `datapacks`: datapacks de Modrinth. Van a la carpeta `datapacks/` y **Global Packs** los activa en todos los mundos.
- `resourcepacks`: el texture pack del server.
- `version`: súbela cuando cambies algo grande.

Al guardar el cambio en GitHub, la acción **"Armar pack y launcher"** arma `Engrasamelaland.mrpack` y lo publica en la release `pack`.
Los launchers ya instalados lo bajan solos la próxima vez que alguien le dé a JUGAR. No hace falta reinstalar el launcher.

El mismo `Engrasamelaland.mrpack` también se puede importar en Prism, PineconeMC o la app de Modrinth.

## Noticias del launcher

Edita [`launcher-info.json`](launcher-info.json). Los cambios salen en el launcher de todos al abrirlo.

## Desarrollo

```bash
npm install
npm test               # pruebas sin internet
npm run pack           # arma dist/Engrasamelaland.mrpack
npm start              # abre el launcher
npm run dist           # instalador de Windows
```
