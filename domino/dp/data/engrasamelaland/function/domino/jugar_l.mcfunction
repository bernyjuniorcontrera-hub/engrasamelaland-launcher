execute if score #fichas dom matches 0 run return 0
scoreboard players set #ok dom 0
scoreboard players set #cap dom 0
function engrasamelaland:domino/contar_silla
execute if score #mias dom matches 1 unless score #L dom = #R dom run function engrasamelaland:domino/ver_capicua
scoreboard players operation #e dom = #L dom
execute if score #a dom = #e dom run scoreboard players set #ok dom 1
execute if score #ok dom matches 0 if score #b dom = #e dom run scoreboard players set #ok dom 2
execute if score #ok dom matches 0 run return run tellraw @s {"text":"Esa ficha no pega en esa punta.","color":"gray"}
scoreboard players set #dbl dom 0
execute if score #a dom = #b dom run scoreboard players set #dbl dom 1
execute if score #ok dom matches 1 run scoreboard players operation #L dom = #b dom
execute if score #ok dom matches 2 run scoreboard players operation #L dom = #a dom
function engrasamelaland:domino/avanzar_l
function engrasamelaland:domino/poner
function engrasamelaland:domino/despues
