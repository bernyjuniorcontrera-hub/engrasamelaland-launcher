scoreboard players set #pases dom 0
function engrasamelaland:domino/mover_puntas
scoreboard players operation #ns dom = #turno dom
function engrasamelaland:domino/contar_silla_n
execute if score #cnt dom matches 0 run return run function engrasamelaland:domino/domino_gana
function engrasamelaland:domino/siguiente
