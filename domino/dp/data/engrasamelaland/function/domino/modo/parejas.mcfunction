execute if score #estado dom matches 2.. run return run tellraw @s {"text":"Termina la partida antes de cambiar de modo.","color":"gray"}
scoreboard players set #modo dom 0
tellraw @a {"text":"Dominó en modo parejas (2 vs 2).","color":"yellow"}
