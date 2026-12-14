function engrasamelaland:domino/pips_todos
execute if score #cap dom matches 1 run scoreboard players add #tot dom 25
scoreboard players operation #lider dom = #turno dom
execute if score #turno dom matches 1 run scoreboard players operation Sillas_1-3 dom_pts += #tot dom
execute if score #modo dom matches 0 if score #turno dom matches 3 run scoreboard players operation Sillas_1-3 dom_pts += #tot dom
execute if score #modo dom matches 1 if score #turno dom matches 3 run scoreboard players operation Sillas_2-4 dom_pts += #tot dom
execute if score #turno dom matches 2 run scoreboard players operation Sillas_2-4 dom_pts += #tot dom
execute if score #turno dom matches 4 run scoreboard players operation Sillas_2-4 dom_pts += #tot dom
execute store result storage engrasamelaland:dom g.n int 1 run scoreboard players get #turno dom
execute store result storage engrasamelaland:dom g.p int 1 run scoreboard players get #tot dom
function engrasamelaland:domino/resultado with storage engrasamelaland:dom g
execute if score #cap dom matches 1 run function engrasamelaland:domino/anuncio {texto:"¡CAPICÚA!"}
execute if score #cap dom matches 0 run function engrasamelaland:domino/anuncio {texto:"¡DOMINÓ!"}
function engrasamelaland:domino/fin_mano
