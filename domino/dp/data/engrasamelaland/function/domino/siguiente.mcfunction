execute if score #modo dom matches 1 run return run function engrasamelaland:domino/siguiente_1v1
scoreboard players add #turno dom 1
execute if score #turno dom matches 5 run scoreboard players set #turno dom 1
scoreboard players operation #ns dom = #turno dom
execute store result score #pu dom run function engrasamelaland:domino/puede
execute if score #pu dom matches 1 run return run function engrasamelaland:domino/mostrar_turno
scoreboard players add #pases dom 1
execute store result storage engrasamelaland:dom t.n int 1 run scoreboard players get #turno dom
function engrasamelaland:domino/aviso_pase with storage engrasamelaland:dom t
execute if score #pases dom matches 4.. run return run function engrasamelaland:domino/tranque
function engrasamelaland:domino/siguiente
