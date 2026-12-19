# #a = cobres a entregar, en el menor numero de monedas
scoreboard players operation #o engrasa_tmp = #a engrasa_tmp
scoreboard players operation #o engrasa_tmp /= #81 engrasa_tmp
scoreboard players operation #c engrasa_tmp = #a engrasa_tmp
scoreboard players operation #c engrasa_tmp %= #81 engrasa_tmp
scoreboard players operation #p engrasa_tmp = #c engrasa_tmp
scoreboard players operation #p engrasa_tmp /= #9 engrasa_tmp
scoreboard players operation #c engrasa_tmp %= #9 engrasa_tmp
execute store result storage engrasa:monedero o int 1 run scoreboard players get #o engrasa_tmp
execute store result storage engrasa:monedero p int 1 run scoreboard players get #p engrasa_tmp
execute store result storage engrasa:monedero c int 1 run scoreboard players get #c engrasa_tmp
execute if score #o engrasa_tmp matches 1.. run function engrasa:monedero/dar_oro with storage engrasa:monedero
execute if score #p engrasa_tmp matches 1.. run function engrasa:monedero/dar_plata with storage engrasa:monedero
execute if score #c engrasa_tmp matches 1.. run function engrasa:monedero/dar_cobre with storage engrasa:monedero
