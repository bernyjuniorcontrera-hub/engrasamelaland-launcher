tag @s add dom_yo
execute if entity @e[tag=dom_hit,tag=pR] run function engrasamelaland:domino/jugar {lado:"r"}
execute if entity @e[tag=dom_hit,tag=pL] run function engrasamelaland:domino/jugar {lado:"l"}
execute if entity @e[tag=dom_hit,tag=dom_centro] if score #estado dom matches 2 if score #fichas dom matches 0 run function engrasamelaland:domino/jugar {lado:"c"}
tag @s remove dom_yo
