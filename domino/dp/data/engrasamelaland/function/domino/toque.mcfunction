tag @s add dom_hit
execute on target run function engrasamelaland:domino/click_der
execute if entity @s run data remove entity @s interaction
execute if entity @s run tag @s remove dom_hit
