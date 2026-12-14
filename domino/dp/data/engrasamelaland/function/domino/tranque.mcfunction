function engrasamelaland:domino/pips_todos
function engrasamelaland:domino/anuncio {texto:"¡TRANQUE!"}
execute if score #pA dom < #pB dom run scoreboard players operation Sillas_1-3 dom_pts += #tot dom
execute if score #pB dom < #pA dom run scoreboard players operation Sillas_2-4 dom_pts += #tot dom
execute store result storage engrasamelaland:dom g.a int 1 run scoreboard players get #pA dom
execute store result storage engrasamelaland:dom g.b int 1 run scoreboard players get #pB dom
execute store result storage engrasamelaland:dom g.p int 1 run scoreboard players get #tot dom
function engrasamelaland:domino/resultado_tranque with storage engrasamelaland:dom g
function engrasamelaland:domino/lider_tranque
function engrasamelaland:domino/fin_mano
