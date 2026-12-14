execute unless score #estado dom matches 2 run return 0
execute unless score #sel dom matches 1 run return run tellraw @s {"text":"Primero toca una de tus fichas para tomarla.","color":"gray"}
scoreboard players operation #a dom = #sa dom
scoreboard players operation #b dom = #sb dom
scoreboard players operation #fs dom = #ss dom
execute unless entity @s[tag=dom_tester] unless entity @s[tag=dom_admin] unless score @s dom_silla = #fs dom run return run tellraw @s {"text":"Esa ficha no es tuya.","color":"gray"}
execute if entity @s[tag=dom_admin] run scoreboard players operation #turno dom = #fs dom
execute unless score #fs dom = #turno dom run return run tellraw @s {"text":"Todavía no es tu turno.","color":"gray"}
$function engrasamelaland:domino/jugar_$(lado)
