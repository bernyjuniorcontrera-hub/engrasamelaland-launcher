execute store result storage engrasamelaland:dom p.x double 0.001 run scoreboard players get #x dom
execute store result storage engrasamelaland:dom p.z double 0.001 run scoreboard players get #z dom
execute store result storage engrasamelaland:dom p.yaw float 1 run scoreboard players get #yaw dom
execute store result storage engrasamelaland:dom p.a int 1 run scoreboard players get #a dom
execute store result storage engrasamelaland:dom p.b int 1 run scoreboard players get #b dom
scoreboard players set #sel dom 0
execute as @e[tag=dom_mesa,limit=1] at @s run function engrasamelaland:domino/poner2 with storage engrasamelaland:dom p
execute as @e[tag=dom_mesa,limit=1] at @s run playsound minecraft:block.wood.place master @a ~ ~ ~ 1 1.6
scoreboard players add #fichas dom 1
scoreboard players operation #rs dom = #fs dom
function engrasamelaland:domino/reordenar
