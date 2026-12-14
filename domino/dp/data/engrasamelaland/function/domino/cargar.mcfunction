execute unless score #estado dom matches 2 run return 0
execute unless score #modo dom matches 1 run return 0
execute unless entity @s[tag=dom_admin] unless entity @s[tag=dom_tester] unless score @s dom_silla = #turno dom run return run tellraw @s {"text":"Todavía no es tu turno.","color":"gray"}
scoreboard players operation #ns dom = #turno dom
execute store result score #pu dom run function engrasamelaland:domino/puede
execute if score #pu dom matches 1 run return run tellraw @s {"text":"Tienes con qué jugar: no puedes cargar.","color":"gray"}
execute if score #sel dom matches 1 run function engrasamelaland:domino/soltar
execute store result storage engrasamelaland:dom cg.a int 1 run scoreboard players get @e[tag=dom_hit,tag=dom_pozo,limit=1] dom_a
execute store result storage engrasamelaland:dom cg.b int 1 run scoreboard players get @e[tag=dom_hit,tag=dom_pozo,limit=1] dom_b
execute store result storage engrasamelaland:dom cg.s int 1 run scoreboard players get #turno dom
function engrasamelaland:domino/cargar2 with storage engrasamelaland:dom cg
scoreboard players operation #rs dom = #turno dom
function engrasamelaland:domino/reordenar
execute as @e[tag=dom_mesa,limit=1] at @s run playsound minecraft:block.stone.hit master @a ~ ~1 ~ 0.8 1.5
execute store result storage engrasamelaland:dom t.n int 1 run scoreboard players get #turno dom
function engrasamelaland:domino/aviso_carga with storage engrasamelaland:dom t
execute store result score #pu dom run function engrasamelaland:domino/puede
execute if score #pu dom matches 1 run return run tellraw @a[scores={dom_silla=1..4}] {"text":"Ya lleva: puede jugar.","color":"yellow"}
execute store result score #pozo dom if entity @e[type=interaction,tag=dom_pozo]
execute if score #pozo dom matches 0 run function engrasamelaland:domino/pasar_1v1
