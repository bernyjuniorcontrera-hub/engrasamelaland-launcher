scoreboard players operation #hl2 dom = #hl dom
scoreboard players operation #hl2 dom *= #2 dom
scoreboard players operation #px dom = #cx dom
scoreboard players operation #pz dom = #cz dom
execute if score #d dom matches 0 run scoreboard players operation #px dom += #hl2 dom
execute if score #d dom matches 1 run scoreboard players operation #pz dom += #hl2 dom
execute if score #d dom matches 2 run scoreboard players operation #px dom -= #hl2 dom
execute if score #d dom matches 3 run scoreboard players operation #pz dom -= #hl2 dom
