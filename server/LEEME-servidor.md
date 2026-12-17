# Engrasamelaland — archivos para el server (Hostinger)

Estos archivos NO van en el launcher: van en el **server** (tu servidor en Hostinger (la IP:puerto exacta la da el Game Panel), Fabric 1.21.1 — ver `MODS-SERVER-1.21.1.md`).
En Hostinger: abre el **File Manager** del Game Panel → sube cada archivo a la ruta que dice arriba, luego reinicia el server.

## 1. TAB — cabecera/pie al pulsar TAB

- `config/tab/config.yml`
- `config/tab/animations.yml`

Ojo: `config.yml` trae **solo** las secciones `header-footer` y `bossbar`.
Si en Hostinger ya existe `config/tab/config.yml` (lo genera TAB solo la primera vez que arranca),
**no lo reemplaces entero**: abre el que ya existe y copia dentro estas dos secciones con el mismo nombre.
TAB 5.5.1 (la del server 1.21.1) usa el formato con `designs:` → `default:` → `header:`/`footer:`,
igual que el archivo de esta carpeta. No pongas `header:`/`footer:` directos bajo `header-footer:`:
la 5.5.1 los ignora (solo acepta `enabled` y `designs`).

`animations.yml` sí se puede reemplazar entero: trae las animaciones por defecto de TAB
más la `saludo` que usa la cabecera.

La bossbar viene apagada (`enabled: false`). Para prenderla: pon `enabled: true` en la sección
`bossbar` del `config.yml` y reinicia.

## 2. Styled Chat — formato del chat y mensajes de entrada/salida

- `config/styled-chat.json` (se puede reemplazar entero; ojo: en Styled Chat 2.6.1 el archivo va suelto en `config/`, no en carpeta)

Qué cambia respecto al chat normal:

- Cada mensaje lleva la marca `[RD]` en rojo/azul: `[RD] Nombre » mensaje`.
- Al entrar: `[+] Nombre entró a Engrasamelaland` (verde).
- Primera vez: mensaje amarillo de bienvenida + «¡Diganle hola en el chat!».
- Al salir: `[-] Nombre salió de Engrasamelaland`.
- Mensajes privados con `[MP →]` / `[MP ←]`, y `/say` con la marca `[Evento]`.
- Emoticons nuevos en el chat: `:rd:` y `:viva:`.

Si Styled Chat reescribe el archivo al arrancar con otra versión de config
(`CONFIG_VERSION_DONT_TOUCH_THIS` distinta de 3), copia solo el bloque
`"default"` → `"message_formats"`, `"link_style"` y los emoticons `rd`/`viva`
dentro del archivo que haya generado.

## 3. Mensaje de bienvenida al entrar (Essential Commands, MOTD propio)

Esto es **un fragmento**: no reemplaces el `EssentialCommands.properties` entero.
En Hostinger abre `config/EssentialCommands.properties` en el File Manager y cambia estas dos claves:

```properties
enable_motd=true
motd=<aqua><bold>¡Bienvenido a Engrasamelaland, %player:displayname%!</bold></aqua>\n<gray>Pulsa TAB para ver la info del evento y <white>K</white> para cambiar tu skin. ¡Que viva RD!</gray>
```

Con eso, al entrar el jugador recibe ese mensaje solo él, y `/motd` lo vuelve a mostrar.
(Fragmento guardado también en `motd-essentialcommands.txt` de esta carpeta.)

## 4. MOTD del server en la lista de servidores

En Hostinger (Game Panel / `server.properties` en el File Manager), pon este MOTD
(`§` = símbolo de sección, así tal cual):

```
§f§lENGRASAMELAND §7» §bEvento con sabor dominicano §7» §f¡Que viva RD!
```

No tocar `online-mode=false` (el evento es sin cuenta, con nombre nada más).

## 5. Mods del server (paquete completo en Hostinger)

La lista oficial esta en `MODS-SERVER-1.21.1.md` de esta carpeta (y en `mods-servidor.json`).
El paquete listo para subir a Hostinger va en `server-hostinger/` (carpeta del launcher):
`mods/` ya trae todos los jars de servidor, `config/` el TAB/Styled Chat/MOTD y `world/datapacks/` domino + Sleep.
Sube el contenido del zip `Engrasamelaland-hostinger.zip` extraido en la raiz del servidor
(Game Panel: **Minecraft -> Server and Startup -> Server Type = Fabric**, Minecraft 1.21.1, Java 21,
luego File Manager -> subir zip -> Extract here -> Start). Guia completa: `server-hostinger/LEEME-hostinger.md`.

**Simple Voice Chat**: necesita un puerto UDP extra en Hostinger; tras el primer arranque ponlo en
`config/voicechat/voicechat-server.properties` (clave `port=`). Sin ese puerto el server funciona igual, pero sin voz.

Mods solo cliente (van en el pack, no en el server): los de animacion/interfaz listados en MODS-SERVER.
Touch'n Motion va en ambos lados (cliente en el pack + jar en `mods/` del server).

## Paleta usada

Patria exacta: azul `#002D62`, rojo `#CE1126`, blanco `#FFFFFF`.
En textos del juego esos dos tonos quedan muy oscuros sobre fondos negros,
así que el texto usa versiones claras de la misma familia
(celeste `#6FB1FF` y coral `#FF6B6B`); las barras tricolor sí llevan el rojo exacto.

## Al terminar

Reinicia el server en Hostinger y entra con el launcher:

1. Chat: escribe algo → debe verse `[RD] TuNombre » mensaje`.
2. Pulsa TAB → cabecera tricolor con tu saludo rotando y pie con la IP.
3. Sal y vuelve a entrar → mensaje de entrada verde + bienvenida del MOTD.

Comando útil si algo no carga: mira el log de Hostinger buscando el nombre del mod
(`TAB`, `Styled Chat`). Si TAB reescribió el `config.yml`, compara la sección
`header-footer` con la tuya antes de volver a subir nada.
