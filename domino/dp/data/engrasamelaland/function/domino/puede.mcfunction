scoreboard players set #pu dom 0
execute as @e[type=interaction,tag=dom_fm] if score @s dom_s = #ns dom run function engrasamelaland:domino/puede2
return run scoreboard players get #pu dom
