scoreboard players set #c dom 0
execute as @e[type=interaction,tag=dom_fm,tag=!dom_pozo] if score @s dom_s = #rs dom run scoreboard players add #c dom 1
scoreboard players set #j dom 0
execute as @e[type=interaction,tag=dom_fm,tag=!dom_pozo] if score @s dom_s = #rs dom run function engrasamelaland:domino/reord1
