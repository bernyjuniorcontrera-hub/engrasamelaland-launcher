tag @s add dom_yo
execute if entity @e[tag=dom_hit,tag=dom_silla,tag=s1] run function engrasamelaland:domino/sentar {n:1}
execute if entity @e[tag=dom_hit,tag=dom_silla,tag=s2] run function engrasamelaland:domino/sentar {n:2}
execute if entity @e[tag=dom_hit,tag=dom_silla,tag=s3] run function engrasamelaland:domino/sentar {n:3}
execute if entity @e[tag=dom_hit,tag=dom_silla,tag=s4] run function engrasamelaland:domino/sentar {n:4}
execute if entity @e[tag=dom_hit,tag=dom_centro] run function engrasamelaland:domino/centro
execute if entity @e[tag=dom_hit,tag=pR] run function engrasamelaland:domino/jugar {lado:"r"}
execute if entity @e[tag=dom_hit,tag=pL] run function engrasamelaland:domino/jugar {lado:"l"}
execute if entity @e[tag=dom_hit,tag=dom_fm,tag=!dom_pozo] run function engrasamelaland:domino/tomar
execute if entity @e[tag=dom_hit,tag=dom_pozo] run function engrasamelaland:domino/cargar
tag @s remove dom_yo
