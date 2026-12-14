$scoreboard players set #sn dom $(n)
execute if score #modo dom matches 1 if score #sn dom matches 2 run return run tellraw @s {"text":"En 1 vs 1 se juega en las sillas 1 y 3.","color":"gray"}
execute if score #modo dom matches 1 if score #sn dom matches 4 run return run tellraw @s {"text":"En 1 vs 1 se juega en las sillas 1 y 3.","color":"gray"}
$execute if entity @a[tag=!dom_yo,scores={dom_silla=$(n)}] run return run tellraw @s {"text":"Esa silla está ocupada.","color":"gray"}
$execute unless entity @s[tag=dom_admin] if score #estado dom matches 2 if score @s dom_silla matches 1.. unless score @s dom_silla matches $(n) run return run tellraw @s {"text":"No puedes cambiar de silla en medio de la partida.","color":"gray"}
execute unless entity @s[tag=dom_admin] if score #estado dom matches 2 unless score @s dom_silla matches 1.. run return run tellraw @s {"text":"Hay una partida en curso. Espera a que termine.","color":"gray"}
$scoreboard players set @s dom_silla $(n)
ride @s dismount
$ride @s mount @e[type=armor_stand,tag=dom_asiento,tag=s$(n),limit=1]
