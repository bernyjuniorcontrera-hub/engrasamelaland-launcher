scoreboard players set #p1 dom 0
scoreboard players set #ns dom 1
function engrasamelaland:domino/pips_silla
scoreboard players operation #p1 dom = #sum dom
scoreboard players set #ns dom 2
function engrasamelaland:domino/pips_silla
scoreboard players operation #p2 dom = #sum dom
scoreboard players set #ns dom 3
function engrasamelaland:domino/pips_silla
scoreboard players operation #p3 dom = #sum dom
scoreboard players set #ns dom 4
function engrasamelaland:domino/pips_silla
scoreboard players operation #p4 dom = #sum dom
scoreboard players operation #tot dom = #p1 dom
scoreboard players operation #tot dom += #p2 dom
scoreboard players operation #tot dom += #p3 dom
scoreboard players operation #tot dom += #p4 dom
scoreboard players operation #pA dom = #p1 dom
scoreboard players operation #pA dom += #p3 dom
scoreboard players operation #pB dom = #p2 dom
scoreboard players operation #pB dom += #p4 dom
execute if score #modo dom matches 1 run scoreboard players operation #pA dom = #p1 dom
execute if score #modo dom matches 1 run scoreboard players operation #pB dom = #p3 dom
