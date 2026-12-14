execute if score #estado dom matches 2.. run return run tellraw @s {"text":"Termina la partida antes de cambiar de modo.","color":"gray"}
scoreboard players set #modo dom 1
tellraw @a {"text":"Dominó en modo 1 vs 1: se juega en las sillas 1 y 3, 7 fichas cada uno y 14 en el pozo. Si no llevas, cargas del pozo.","color":"yellow"}
