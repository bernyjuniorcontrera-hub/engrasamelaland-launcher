scoreboard players operation #d dom = #dR dom
function engrasamelaland:domino/vec
scoreboard players set #k60 dom 60
scoreboard players operation #px dom = #dx dom
scoreboard players operation #px dom *= #k60 dom
scoreboard players operation #px dom += #cxR dom
scoreboard players operation #pz dom = #dz dom
scoreboard players operation #pz dom *= #k60 dom
scoreboard players operation #pz dom += #czR dom
execute store result storage engrasamelaland:dom q.x double 0.001 run scoreboard players get #px dom
execute store result storage engrasamelaland:dom q.z double 0.001 run scoreboard players get #pz dom
data modify storage engrasamelaland:dom q.t set value "pR"
execute as @e[tag=dom_mesa,limit=1] at @s run function engrasamelaland:domino/mover_punta with storage engrasamelaland:dom q
scoreboard players operation #d dom = #dL dom
function engrasamelaland:domino/vec
scoreboard players set #k60 dom 60
scoreboard players operation #px dom = #dx dom
scoreboard players operation #px dom *= #k60 dom
scoreboard players operation #px dom += #cxL dom
scoreboard players operation #pz dom = #dz dom
scoreboard players operation #pz dom *= #k60 dom
scoreboard players operation #pz dom += #czL dom
execute store result storage engrasamelaland:dom q.x double 0.001 run scoreboard players get #px dom
execute store result storage engrasamelaland:dom q.z double 0.001 run scoreboard players get #pz dom
data modify storage engrasamelaland:dom q.t set value "pL"
execute as @e[tag=dom_mesa,limit=1] at @s run function engrasamelaland:domino/mover_punta with storage engrasamelaland:dom q
