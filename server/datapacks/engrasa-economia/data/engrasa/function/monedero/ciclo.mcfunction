scoreboard players enable @a engrasa_sacar
scoreboard players enable @a engrasa_monedero
# quien lleva el monedero
tag @a remove engrasa_tiene
execute as @a if items entity @s container.* *[minecraft:custom_data~{engrasa_monedero:1b}] run tag @s add engrasa_tiene
execute as @a if items entity @s weapon.offhand *[minecraft:custom_data~{engrasa_monedero:1b}] run tag @s add engrasa_tiene
# clic derecho con el monedero: menu
execute as @a[scores={engrasa_uso=1..}] if items entity @s weapon.mainhand *[minecraft:custom_data~{engrasa_monedero:1b}] run function engrasa:monedero/menu
execute as @a[scores={engrasa_uso=1..}] unless items entity @s weapon.mainhand *[minecraft:custom_data~{engrasa_monedero:1b}] if items entity @s weapon.offhand *[minecraft:custom_data~{engrasa_monedero:1b}] run function engrasa:monedero/menu
scoreboard players set @a[scores={engrasa_uso=1..}] engrasa_uso 0
# botones del chat
execute as @a[scores={engrasa_sacar=1..}] run function engrasa:monedero/sacar
execute as @a[scores={engrasa_monedero=1..}] run function engrasa:monedero/accion
scoreboard players set @a engrasa_sacar 0
scoreboard players set @a engrasa_monedero 0
# pausa tras sacar monedas (para poder comprar)
scoreboard players remove @a[scores={engrasa_pausa=1..}] engrasa_pausa 5
# guardar automatico
execute as @a[tag=engrasa_tiene] unless score @s engrasa_pausa matches 1.. run function engrasa:monedero/guardar
# contador en pantalla con el monedero en la mano
execute as @a[tag=engrasa_tiene] if items entity @s weapon.mainhand *[minecraft:custom_data~{engrasa_monedero:1b}] run function engrasa:monedero/hud
execute as @a[tag=engrasa_tiene] unless items entity @s weapon.mainhand *[minecraft:custom_data~{engrasa_monedero:1b}] if items entity @s weapon.offhand *[minecraft:custom_data~{engrasa_monedero:1b}] run function engrasa:monedero/hud
schedule function engrasa:monedero/ciclo 5t replace
