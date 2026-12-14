# Uso: /function engrasamelaland:domino/meta {puntos:200}  (100, 120, 150 o 200)
$scoreboard players set #meta dom $(puntos)
$tellraw @s {"text":"La partida ahora es a $(puntos).","color":"yellow"}
