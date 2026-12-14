scoreboard objectives add dom dummy
scoreboard objectives add dom_silla dummy
scoreboard objectives add dom_tmp dummy
scoreboard objectives add dom_pts dummy {"text":"Dominó","color":"yellow"}
bossbar add engrasamelaland:dom "Dominó"
bossbar set engrasamelaland:dom color yellow
execute unless score #meta dom matches 1.. run scoreboard players set #meta dom 200
scoreboard players set #-1 dom -1
scoreboard players set #2 dom 2
scoreboard players set #4 dom 4
scoreboard players set #1000 dom 1000
scoreboard objectives add dom_a dummy
scoreboard objectives add dom_b dummy
scoreboard objectives add dom_s dummy
execute unless score #modo dom matches 0.. run scoreboard players set #modo dom 0
