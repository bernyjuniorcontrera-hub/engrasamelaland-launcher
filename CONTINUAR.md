# CUENTOS - por donde seguir (martes 5 de enero de 2027)

Cuando Berny diga "continúa": leer esto, decirle en 3 líneas dónde quedamos y seguir con el paso 1.

## Ya está
- Server montado en el hosting nuevo, sin comprobación de cuenta. TAB con logo a 30 (commit 97c9c89c), probado en la nube.
- Mods propios: capa nueva, espada que se calienta, basurero, libros, HUD, menú. Ramas: `cuentos` (pack), `mod-engrasacoins`, `mod-artefactos`.
- Nada publicado en `main` ni en el launcher.

## Sigue, en este orden
1. HECHO (31 dic, prueba 53065682314 en verde): hierro de brasas, pepitas, lingote, fragmentos del corazón, brillo y mango amarillo ya en el mod. Después de esa prueba solo se bajó la mena de 4 a 2 vetas por chunk (sin volver a probar). Nota: fragmentos del corazón 15% por cofre de mazmorra; pepitas 2-4 (Fortuna suma); pico de diamante; bajo la capa 16, más abajo = más.
2. Revisar la corrida "[server]" que quedó lanzada en `cuentos` (arma el prelanzamiento `servidor-cuentos` con los mods nuevos). Luego pasar al hosting los dos jars propios (`engrasacoins`, `artefactos-hoguera`) con un zip por `servidor-parche` y Unarchive. El server está APAGADO.
3. Publicar el modpack en el launcher con JUGAR apuntando al server nuevo (`scripts/menu-cuentos.py` y `launcher-info.json`). NECESITA SU SÍ: se lo preguntamos y no contestó.
4. Lista de invitados y contraseña antes de dar admin.
5. Mundo definitivo + Villa Engrasa (después del paso 1, la mena solo sale en terreno nuevo).

## Sin respuesta
- Última hoja con azul y Botas muy oscuras en la lámina de items.
- Textos nuevos de los 4 cuentos.
- Tamaño exacto del TAB de DEDsafío: no se pudo ver el VOD; se usó el del TAB anterior.

## Reglas
- Boceto antes de meter cosas al juego; una prueba por tanda; economizar.
- En el panel, para reemplazar archivos: subir un zip por enlace y darle Unarchive (sobrescribe). El zip sale de la rama `servidor-parche`.

## Anuncio en pantalla (pedido el 31 dic, SOLO BOCETO, esperando su visto bueno)
- Pidió algo "como la ruleta dedsafio" para enseñar cambios o información. Boceto: `bocetos/anuncio/` (anuncio.py, anuncio_libro.mp4, pasos.png).
- Referencia vista en recreaciones de YouTube (3 y 4): sale sola al centro, sin fondo ni cuadro, mitad del alto, 8 colores, puntero dorado; el color dice qué tocó.
- Lo nuestro: libro de CUENTOS que cae, pasa páginas de colores frenándose y se queda en la noticia. Tipos propuestos: Jefe, Mercado, Misión, Aviso, Cambio.
- Si lo aprueba: va en `engrasacoins` (HUD del cliente + paquete del server) con un comando de admin, p. ej. `/anuncio cambio "texto"`. Falta elegir sonido (descargado, no sintetizado) y sin tintes de pantalla.
- CORRECCIÓN: dijo "tampoco tipo ruleta": nada de girar ni pasar páginas con suspenso. Se le mandaron dos directas (`directo.py`): A libro que abre en la noticia, B pergamino que se desenrolla arriba sin tapar la mira. Falta que elija (o que pida otra cosa).
- "Elaboralo mas" (31 dic, 9:17 PM): se elaboró el pergamino (`pergamino2.py`, `pergamino_elaborado.mp4`, `pergamino_tipos.png`): papel quemado, rodillos, cinta con título, marco con dibujo, sello y brasas; 5 tipos por color. Falta su visto bueno para meterlo al mod `engrasacoins`.
- Sonidos del anuncio (31 dic): se le mandó `pergamino_con_sonido.mp4` (suave = campanas + tela + golpe para avisos normales; fuerte = viento + tela + fuego + golpe para jefe, todos ya en los mods) y enlaces de Pixabay (papel, sello, pluma, fanfarria). Falta que elija. Desde aquí no se pueden bajar archivos de Pixabay: que los adjunte o con su PC.
- 31 dic 9:22 PM: le gustó el sonido de enrollar; pidió animación más rápida, revisar cuándo terminan los sonidos y formular como DEDsafío DENTRO del juego. Hecho en `pergamino3.py` / `pergamino_rapido.mp4`: abre en 0.85 s, total 4.75 s, sonidos recortados a su movimiento; pantalla = tipo + nombre + frase corta; el detalle va al chat (en DEDsafío la ruleta dice el tipo por color y el mensaje sigue en el chat, según mods de fans; no se consiguió una frase exacta de la serie). Esperando visto bueno.
- 31 dic 9:27 PM: no le gusta el sonido "como pop" (golpe del sello): quitado de los dos; el sello cae sin golpe. Quedan campanas + tela (normal) y viento + tela + fuego (jefe).
- 31 dic 9:28 PM: dijo que iba muy rápido; quedó en punto medio: abre en 1.3 s, cierra en 0.8 s, total 5.65 s (26 pasos/s; VEL en pergamino3.py).
- 31 dic 9:30 PM: "no ponen el mensaje en el letrero": VERSIÓN ACTUAL = `pergamino4.py` / `pergamino_sin_texto.mp4`: pergamino más angosto y SIN letras (solo dibujo grande, color del tipo y sello); dura 4.15 s; al cerrarse sale el mensaje en el chat. Esperando visto bueno.
- 31 dic 9:33 PM: mandó un DIBUJO: letrero largo y finito, colgado de 2 cuerdas (31% y 85% del ancho), cuadro con dibujo a la izquierda, listón que sobresale y UNA línea de texto; el mensaje en el chat. VERSIÓN ACTUAL = `letrero.py` / `letrero_con_sonido.mp4` (dura 4.3 s).
- Mitologías (cuadros reales de Aquino/Tanizen): chat = iconito + frase corta en tercera persona, un color, con punto ("X se ha conectado."); placas del HUD oscuras con esquina dorada, pocas palabras + icono ("2 mensajes"). No se vio ningún anuncio grande en pantalla en esos cuadros. El chat del letrero ya va así. Esperando visto bueno.
- 31 dic 9:36 PM: pidió usar la cinta de texto anterior: VERSIÓN ACTUAL = `letrero2.py` / `letrero_cinta.mp4` (mismo letrero, título en la cinta de color).
- 31 dic 9:38 PM: "siento que no queda" (letrero con cinta RECHAZADO) y pidió buscar los anuncios de Eufonia. HALLAZGO con cuadros reales: Minecraft Extremo 3 (Eufonia), video Ka1TAiwytUU hacia la mitad: dos espadas cruzadas GIGANTES con fuego en el centro, sin marco, sin placa y sin texto, con manchas alrededor. DEDsafío 4: ruleta sola. Muerte: calavera grande sola con el mensaje en el chat.
  Fórmula: UN objeto icónico enorme y detallado, centrado (~la mitad del alto), sin letrero, sin letras, animado; el color/objeto dice qué es; el texto va al chat.
  Propuesto: libro de CUENTOS grande que se abre y suelta el dibujo, o la hoguera que se enciende y saca el dibujo. Arte pintado y detallado (no pixelado de HUD); con SpriteCook hay que pedirle permiso por los créditos. Falta que elija.
- 31 dic ~9:50 PM: eligió LA HOGUERA. Boceto `boceto/hoguera/` (hoguera.py, anim.py → anuncio_hoguera.mp4, 5 s por anuncio): hoguera del mod en gigante SIN los 4 palos parados, llamas naranjas que pasan al color del tipo (cambio morado, jefe rojo), sale el dibujo grande, mensaje en el chat. Sonidos del mod: hoguera_activar + hoguera_crepitar. Falta su visto bueno; NO está en el mod. 9:45 PM: pidió más tiempo entre la hoguera y el item (ahora sale a los 2.9 s; total ~7 s).
  SpriteCook: no se usó, 54 créditos intactos; el plan gratis tiene llenos los 10 espacios guardados (él tendría que borrar o autorizar).
- 31 dic ~9:50 PM: "hay que elegir mejor qué representa tal cosa". Propuesta en boceto/hoguera/simbolos.py → simbolos.png: jefe=cara del jefe (Lobo) rojo; cuento nuevo=libro de ese cuento azul; misión=pergamino con ! verde; mercado/banco=Engrasacoin dorado; cambio=el item entre dos flechas morado; aviso del server=campana turquesa. Falta su visto bueno (y faltan las caras de los otros jefes). El video aún lleva espada sola y tótem.
- 31 dic ~9:55 PM: "algunos no están bien representados". Le mandé opciones.png (opciones.py), 3 por tipo: cuento 1 castillo/2 caperuza/3 estrellas; misión 1 !/2 tablón/3 mapa; mercado 1 puesto/2 saco/3 monedas; cambio 1 yunque/2 mesa/3 antes→después; aviso 1 megáfono/2 letrero/3 campana. Recomendé 2-2-1-1-1. Esperando que elija.
- 31 dic ~10 PM: pidió que el dibujo se queme al aparecer y al salir. Hecho en anim.py (`quema()`): aparece de abajo arriba al rojo vivo (1.15 s) y sale chamuscándose y soltando brasas (1.5 s). Video con 3 anuncios de 8.7 s usando yunque, Lobo y caperuza (recomendados; AÚN no ha elegido símbolos). Falta visto bueno para meterlo en engrasacoins.
- 31 dic ~10:10 PM: pidió los iconos en el mismo estilo de la hoguera → rehechos como modelos 3D de cajas con texturas de Minecraft (modelos.py; lámina iconos_3d.png): Lobo, libro con Caperucita, tablón, puesto, yunque y megáfono. El video ya los usa y se queman igual. Falta su visto bueno para meterlo al mod (en el mod: exportar cada icono y la hoguera como PNG; las llamas y la quema se hacen por código).
- 31 dic ~10:15 PM: pidió sonido para cada tipo DESPUÉS del cambio de color, y sonido al quemarse el item. También mandó grabación de DEDsafío: el mensaje va como [iconito] **Cambio de Dificultad:** (negrita, color del tipo) + línea vacía + explicación en tono claro con sangría en las líneas siguientes. HECHO en anim.py (chat, TIT, MSG) y sonido.py.
  Tiempos: prende 0.9 s, color 2.3, sonido del tipo 2.85, item 3.35, se quema 7.3, dura 9.4.
  Sonidos finales en boceto/hoguera/sonidos/*.ogg (CC0, de github Robj1925/free-sfx-library: martillo soundkit + yunque VCSO, Growl_1 beast_or_animal, páginas Retail Therapy + bell tree VCSO, paper_04 + wood_hammer, bell_02 + oro_d del mod, brass-fanfare soundkit, fuego redeclipse-ambience). Falta su visto bueno.
- 31 dic ~10:20 PM: "Cuento nuevo" ELIMINADO: cuento y jefe salen el mismo sábado, es UN solo anuncio ("Jefe del sábado:", rojo, el jefe saliendo del libro de su cuento, "Un cuento nuevo se abrió y su jefe despertó. Diríjanse todos a la hoguera de Villa Engrasa."; suenan páginas y luego gruñido). Quedan 5 tipos: jefe, cambio, misión, mercado, aviso. Cada sábado cambia el jefe y el libro.
- 31 dic ~10:25 PM: pidió planear TODOS los cambios de dificultad (como DEDsafío pero chill, con la trama de Embarraman) y cambiar los nombres a los sapos. Doc "Cambios de dificultad de Cuentos": https://claude.ai/artifact/F91TaKAxKvk223xL9jxfA4 — 15 cambios (lun/mié/vie), 5 momentos (jueves), se borran al vencer al jefe del sábado. Nombres propuestos: Érase (Engrasaman) y Jamás (Embarraman); otras: Colorín/Colorado, Fábulo/Nulo. FALTA que elija nombres y apruebe; nada programado. El anuncio de la hoguera sigue pendiente de "métele al mod".
