scoreboard players set #len dom 226
execute if score #dbl dom matches 1 run scoreboard players set #len dom 116
function engrasamelaland:domino/vec
scoreboard players operation #fx dom = #len dom
scoreboard players operation #fx dom *= #dx dom
scoreboard players operation #fx dom += #cx dom
scoreboard players operation #fz dom = #len dom
scoreboard players operation #fz dom *= #dz dom
scoreboard players operation #fz dom += #cz dom
scoreboard players set #giro dom 0
execute if score #dbl dom matches 0 if score #fx dom matches 780.. run scoreboard players set #giro dom 1
execute if score #dbl dom matches 0 if score #fx dom matches ..-780 run scoreboard players set #giro dom 1
execute if score #dbl dom matches 0 if score #fz dom matches 780.. run scoreboard players set #giro dom 1
execute if score #dbl dom matches 0 if score #fz dom matches ..-780 run scoreboard players set #giro dom 1
execute if score #giro dom matches 0 run function engrasamelaland:domino/av_recto
execute if score #giro dom matches 1 run function engrasamelaland:domino/av_vuelta
execute if score #d dom matches 0 run scoreboard players set #yaw dom 270
execute if score #d dom matches 1 run scoreboard players set #yaw dom 0
execute if score #d dom matches 2 run scoreboard players set #yaw dom 90
execute if score #d dom matches 3 run scoreboard players set #yaw dom 180
execute if score #ok dom matches 2 run scoreboard players add #yaw dom 180
execute if score #dbl dom matches 1 run scoreboard players add #yaw dom 90
