scoreboard players set #k58 dom 58
scoreboard players set #k55 dom 55
scoreboard players set #k113 dom 113
scoreboard players operation #x dom = #dx dom
scoreboard players operation #x dom *= #k58 dom
scoreboard players operation #x dom += #cx dom
scoreboard players operation #z dom = #dz dom
scoreboard players operation #z dom *= #k58 dom
scoreboard players operation #z dom += #cz dom
scoreboard players add #d dom 3
execute if score #d dom matches 4.. run scoreboard players remove #d dom 4
function engrasamelaland:domino/vec
scoreboard players operation #t dom = #dx dom
scoreboard players operation #t dom *= #k55 dom
scoreboard players operation #x dom += #t dom
scoreboard players operation #t dom = #dz dom
scoreboard players operation #t dom *= #k55 dom
scoreboard players operation #z dom += #t dom
scoreboard players operation #cx dom = #dx dom
scoreboard players operation #cx dom *= #k113 dom
scoreboard players operation #cx dom += #x dom
scoreboard players operation #cz dom = #dz dom
scoreboard players operation #cz dom *= #k113 dom
scoreboard players operation #cz dom += #z dom
