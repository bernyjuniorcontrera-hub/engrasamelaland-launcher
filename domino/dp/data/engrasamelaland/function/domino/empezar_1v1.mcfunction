scoreboard players set #n dom 0
execute if entity @a[scores={dom_silla=1}] run scoreboard players add #n dom 1
execute if entity @a[scores={dom_silla=3}] run scoreboard players add #n dom 1
execute if score #n dom matches ..1 unless entity @s[tag=dom_admin] run return run tellraw @s {"text":"En 1 vs 1 hacen falta jugadores en las sillas 1 y 3.","color":"gray"}
scoreboard players set #prueba dom 0
execute if score #n dom matches ..1 run scoreboard players set #prueba dom 1
execute if score #prueba dom matches 1 run tag @s add dom_tester
scoreboard players set Sillas_1-3 dom_pts 0
scoreboard players set Sillas_2-4 dom_pts 0
scoreboard objectives setdisplay sidebar dom_pts
function engrasamelaland:domino/nombre/j1
function engrasamelaland:domino/nombre/j3
tellraw @a[scores={dom_silla=1..4}] [{"text":"1 vs 1: ","color":"yellow"},{"selector":"@a[scores={dom_silla=1}]","color":"aqua"},{"text":" contra ","color":"gray"},{"selector":"@a[scores={dom_silla=3}]","color":"gold"}]
scoreboard players set #primera dom 1
function engrasamelaland:domino/nueva_mano
