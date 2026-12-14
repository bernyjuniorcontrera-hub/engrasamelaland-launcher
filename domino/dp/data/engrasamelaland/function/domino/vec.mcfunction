scoreboard players set #dx dom 0
scoreboard players set #dz dom 0
execute if score #d dom matches 0 run scoreboard players set #dx dom 1
execute if score #d dom matches 1 run scoreboard players set #dz dom 1
execute if score #d dom matches 2 run scoreboard players set #dx dom -1
execute if score #d dom matches 3 run scoreboard players set #dz dom -1
