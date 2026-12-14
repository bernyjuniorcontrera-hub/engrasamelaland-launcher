execute if score #modo dom matches 1 run return run function engrasamelaland:domino/empezar_1v1
execute store result score #n dom if entity @a[scores={dom_silla=1..4}]
execute if score #n dom matches ..3 unless entity @s[tag=dom_admin] run return run tellraw @s [{"text":"Faltan jugadores: hay ","color":"gray"},{"score":{"name":"#n","objective":"dom"}},{"text":" de 4 sentados."}]
execute if score #n dom matches ..3 run scoreboard players set #prueba dom 1
execute if score #prueba dom matches 1 run tag @s add dom_tester
execute if score #prueba dom matches 1 run tellraw @s {"text":"Modo prueba: te tocan las 4 manos. Cada ficha dice de qué silla es.","color":"aqua"}
scoreboard players set Sillas_1-3 dom_pts 0
scoreboard players set Sillas_2-4 dom_pts 0
scoreboard objectives setdisplay sidebar dom_pts
function engrasamelaland:domino/equipos
scoreboard players set #primera dom 1
function engrasamelaland:domino/nueva_mano
