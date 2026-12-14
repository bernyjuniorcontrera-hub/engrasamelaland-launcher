scoreboard players set #estado dom 3
bossbar set engrasamelaland:dom name {"text":"Mano terminada: toquen el tapete para la siguiente","color":"yellow"}
execute if score #modo dom matches 1 if score Sillas_1-3 dom_pts >= #meta dom run return run function engrasamelaland:domino/ganan1 {n:1}
execute if score #modo dom matches 1 if score Sillas_2-4 dom_pts >= #meta dom run return run function engrasamelaland:domino/ganan1 {n:3}
execute if score Sillas_1-3 dom_pts >= #meta dom run return run function engrasamelaland:domino/ganan {p:"A",s:"1 y 3"}
execute if score Sillas_2-4 dom_pts >= #meta dom run return run function engrasamelaland:domino/ganan {p:"B",s:"2 y 4"}
