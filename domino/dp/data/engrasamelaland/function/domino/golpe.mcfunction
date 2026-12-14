tag @s add dom_hit
execute on attacker run function engrasamelaland:domino/click_izq
execute if entity @s run data remove entity @s attack
execute if entity @s run tag @s remove dom_hit
