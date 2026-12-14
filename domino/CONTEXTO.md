# Contexto: Dominó dominicano para Engrasamelaland (datapack 3D)

Responde siempre en **español**.

## Qué es
Juego de dominó dominicano hecho como **datapack vanilla de Minecraft 1.21.1** (pack_format 48), en 3D con block_display / interaction.
Se prueba primero en el servidor Aternos **EngrasaPruebas** (Vanilla 1.21.1, cuenta Aternos BejotaMC) y luego se pasará al evento **Engrasamelaland** (Fabric 1.21.1, Engrasamelaland.aternos.me).
No usar mods; todo con comandos. No publicar a jugadores sin que el usuario diga "publícalo". No apagar el servidor Engrasamelaland.

## Archivos (esta carpeta)
- `datapack.py` — generador base. Al final hace `exec(open('overrides.py').read())` antes de escribir.
- `overrides.py` — TODOS los cambios recientes (mano en la mesa, barajar, 1v1, nombres, salida, colocación de la cadena…). Las funciones se definen con `f('nombre', *lineas)` o reemplazando `F['nombre']`.
- `texturas.py` / `modelos.py` — texturas y modelos del resource pack viejo (ya no se usan para la mesa; ahora las fichas son block_display).
- `Engrasamelaland-domino.zip` — datapack generado actual (subido a EngrasaPruebas `world/datapacks`).
- Generar: `python datapack.py` → carpeta `dp/` → zip del contenido de `dp/`.
- Copia en el repo: `losdo2intelibruto-ai/engrasamelaland-launcher` → `server/datapacks/Engrasamelaland-domino.zip`.

## Reglas importantes de 1.21.1
- Nombres de funciones SOLO en minúscula (si no, "Invalid path" y se ignoran).
- Carpeta `function` en singular. Texto de text_display es string JSON.
- Clics: tick revisa `interaction`/`attack` de las interaction entities; leer `on target`/`on attacker` ANTES de borrar el dato.

## Cómo se juega (estado actual)
- Comandos: `/function engrasamelaland:domino/mesa/crear` (crea mesa donde estás), `…/mesa/quitar`, `…/admin` (modo prueba/admin), `…/meta {puntos:200}`, `…/modo/1v1`, `…/modo/parejas`.
- Mesa: madera de abedul, tapete blanco con marco, repisa con ranuras, portavasos, patas en X, 4 sillas plásticas rojas.
- Clic derecho en silla = sentarse. Shift = levantarse. No se puede cambiar de silla en partida (admin sí).
- Clic derecho en el tapete = empezar → animación de barajar (28 fichas tapadas) → reparto → fichas paradas en la repisa mirando a su dueño.
- Clic derecho en tu ficha = tomarla (se levanta). Clic izquierdo en la punta de la cadena (o el tapete en la primera) = colocarla.
- Shift + clic derecho en mesa/silla (creativo) = borrar mesa.
- Admin: puede tomar fichas de cualquier mano; si juega una de otra silla el turno pasa a esa silla.
- Cadena: primera ficha en el centro (eje silla 4 ↔ silla 2). Punta R va hacia silla 2, dobla hacia silla 3, luego hacia silla 4. Punta L va hacia silla 4, dobla hacia silla 1, luego hacia silla 2. Dobles atravesados. Límite 780 mm.
- Turno rotativo a la derecha 1→2→3→4. Primera mano sale el doble seis; después **sale el que ganó la mano con la ficha que quiera** (tranque: la pareja con menos puntos, el de menos de esa pareja).
- Puntos: dominó = suma de todas las manos (+25 capicúa). Parejas 1-3 vs 2-4. Marcador con nombres reales (resueltos con item modify set_name).
- 1v1: sillas 1 y 3, 7 fichas c/u, 14 en el pozo (tapadas en repisas 2 y 4). Si no llevas, clic derecho en el pozo para cargar.

## Pendiente / ideas
- Probar a fondo 1v1 y tranques.
- Estadísticas por jugador.
- Pasar el datapack a Engrasamelaland cuando el usuario lo apruebe.
- Mods de colmado pendientes (Display Case) — esperar decisión del usuario. Music Disc Maker descartado por Berny (10 dic).
