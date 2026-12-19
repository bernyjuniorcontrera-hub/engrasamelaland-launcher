execute unless entity @s[tag=engrasa_tiene] run return run tellraw @s {"text":"Necesitas tu monedero en el inventario.","color":"gray"}
scoreboard players add @s engrasa_saldo 0
execute if score @s engrasa_sacar > @s engrasa_saldo run return run tellraw @s {"text":"No tienes tantas monedas en el monedero.","color":"gray"}
scoreboard players operation @s engrasa_saldo -= @s engrasa_sacar
scoreboard players operation #a engrasa_tmp = @s engrasa_sacar
function engrasa:monedero/entregar
scoreboard players set @s engrasa_pausa 1200
tellraw @s {"text":"Listo. El monedero no guardará monedas solo durante 1 minuto para que puedas comprar.","color":"gray"}
