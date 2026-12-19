# Cambia lo que vende el mercader y se vuelve a programar en 1 hora (72000 ticks)
execute store result score #r engrasa_mercado run random value 1..8
execute if score #r engrasa_mercado matches 1 run function engrasa:mercado/oferta_1
execute if score #r engrasa_mercado matches 2 run function engrasa:mercado/oferta_2
execute if score #r engrasa_mercado matches 3 run function engrasa:mercado/oferta_3
execute if score #r engrasa_mercado matches 4 run function engrasa:mercado/oferta_4
execute if score #r engrasa_mercado matches 5 run function engrasa:mercado/oferta_5
execute if score #r engrasa_mercado matches 6 run function engrasa:mercado/oferta_6
execute if score #r engrasa_mercado matches 7 run function engrasa:mercado/oferta_7
execute if score #r engrasa_mercado matches 8 run function engrasa:mercado/oferta_8
schedule function engrasa:mercado/rotar 72000t replace
