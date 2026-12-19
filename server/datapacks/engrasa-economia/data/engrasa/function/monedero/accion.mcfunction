execute unless entity @s[tag=engrasa_tiene] run return run tellraw @s {"text":"Necesitas tu monedero en el inventario.","color":"gray"}
execute if score @s engrasa_monedero matches 2 run function engrasa:monedero/sacar_todo
execute if score @s engrasa_monedero matches 3 run function engrasa:monedero/guardar_ahora
