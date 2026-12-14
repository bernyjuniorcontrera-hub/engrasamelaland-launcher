scoreboard players add #pases dom 1
execute store result storage engrasamelaland:dom t.n int 1 run scoreboard players get #turno dom
function engrasamelaland:domino/aviso_pase with storage engrasamelaland:dom t
execute if score #pases dom matches 2.. run return run function engrasamelaland:domino/tranque
function engrasamelaland:domino/siguiente_1v1
