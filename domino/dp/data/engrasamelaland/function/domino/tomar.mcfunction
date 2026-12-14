execute unless score #estado dom matches 2 run return 0
scoreboard players operation #ha dom = @e[tag=dom_hit,tag=dom_fm,limit=1] dom_a
scoreboard players operation #hb dom = @e[tag=dom_hit,tag=dom_fm,limit=1] dom_b
scoreboard players operation #hs dom = @e[tag=dom_hit,tag=dom_fm,limit=1] dom_s
execute unless entity @s[tag=dom_tester] unless entity @s[tag=dom_admin] unless score @s dom_silla = #hs dom run return run tellraw @s {"text":"Esa ficha no es tuya.","color":"gray"}
execute unless entity @s[tag=dom_admin] unless score #hs dom = #turno dom run return run tellraw @s {"text":"Todavía no es tu turno.","color":"gray"}
execute if score #sel dom matches 1 if score #sa dom = #ha dom if score #sb dom = #hb dom run return run function engrasamelaland:domino/soltar
execute if score #sel dom matches 1 run function engrasamelaland:domino/soltar
scoreboard players operation #sa dom = #ha dom
scoreboard players operation #sb dom = #hb dom
scoreboard players operation #ss dom = #hs dom
scoreboard players set #sel dom 1
execute store result storage engrasamelaland:dom sl.a int 1 run scoreboard players get #sa dom
execute store result storage engrasamelaland:dom sl.b int 1 run scoreboard players get #sb dom
function engrasamelaland:domino/mover_sel {dy:0.12}
playsound minecraft:block.stone.hit master @s ~ ~ ~ 0.6 1.8
