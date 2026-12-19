scoreboard players add @s engrasa_saldo 0
scoreboard players operation @s engrasa_o = @s engrasa_saldo
scoreboard players operation @s engrasa_o /= #81 engrasa_tmp
scoreboard players operation @s engrasa_c = @s engrasa_saldo
scoreboard players operation @s engrasa_c %= #81 engrasa_tmp
scoreboard players operation @s engrasa_p = @s engrasa_c
scoreboard players operation @s engrasa_p /= #9 engrasa_tmp
scoreboard players operation @s engrasa_c %= #9 engrasa_tmp
