scoreboard players set #cnt dom 0
execute as @e[type=interaction,tag=dom_fm] if score @s dom_s = #ns dom run scoreboard players add #cnt dom 1
