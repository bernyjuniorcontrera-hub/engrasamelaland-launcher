execute if score #estado dom matches 1 run return run function engrasamelaland:domino/empezar
execute if score #estado dom matches 3 run return run function engrasamelaland:domino/nueva_mano
execute if score #estado dom matches 2 if score #fichas dom matches 0 run return run function engrasamelaland:domino/jugar {lado:"c"}
