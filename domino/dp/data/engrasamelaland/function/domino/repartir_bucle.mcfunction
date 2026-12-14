execute store result storage engrasamelaland:dom r.max int 1 run scoreboard players get #k dom
scoreboard players set #m dom 27
scoreboard players operation #m dom -= #k dom
execute store result storage engrasamelaland:dom r.max int 1 run scoreboard players get #m dom
execute if score #m dom matches 0 run data modify storage engrasamelaland:dom r.i set value 0
execute if score #m dom matches 0 run function engrasamelaland:domino/sacar2 with storage engrasamelaland:dom r
execute if score #m dom matches 1.. run function engrasamelaland:domino/sacar with storage engrasamelaland:dom r
scoreboard players add #k dom 1
execute if score #k dom matches ..27 run function engrasamelaland:domino/repartir_bucle
