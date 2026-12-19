scoreboard players add @s engrasa_saldo 0
execute store result score #n engrasa_tmp run clear @s treasure2:copper_coin
scoreboard players operation @s engrasa_saldo += #n engrasa_tmp
execute store result score #n engrasa_tmp run clear @s treasure2:silver_coin
scoreboard players operation #n engrasa_tmp *= #9 engrasa_tmp
scoreboard players operation @s engrasa_saldo += #n engrasa_tmp
execute store result score #n engrasa_tmp run clear @s treasure2:gold_coin
scoreboard players operation #n engrasa_tmp *= #81 engrasa_tmp
scoreboard players operation @s engrasa_saldo += #n engrasa_tmp
