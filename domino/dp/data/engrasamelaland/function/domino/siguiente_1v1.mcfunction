scoreboard players add #turno dom 2
execute if score #turno dom matches 5.. run scoreboard players remove #turno dom 4
scoreboard players operation #ns dom = #turno dom
execute store result score #pu dom run function engrasamelaland:domino/puede
execute if score #pu dom matches 1 run return run function engrasamelaland:domino/mostrar_turno
execute store result score #pozo dom if entity @e[type=interaction,tag=dom_pozo]
execute if score #pozo dom matches 1.. run function engrasamelaland:domino/mostrar_turno
execute if score #pozo dom matches 1.. store result storage engrasamelaland:dom t.n int 1 run scoreboard players get #turno dom
execute if score #pozo dom matches 1.. run return run function engrasamelaland:domino/aviso_cargar with storage engrasamelaland:dom t
function engrasamelaland:domino/pasar_1v1
