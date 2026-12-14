$data modify storage engrasamelaland:dom f set from storage engrasamelaland:dom mazo[$(i)]
$data remove storage engrasamelaland:dom mazo[$(i)]
scoreboard players operation #s dom = #k dom
scoreboard players operation #s dom %= #4 dom
scoreboard players add #s dom 1
scoreboard players operation #i dom = #k dom
scoreboard players operation #i dom /= #4 dom
execute store result storage engrasamelaland:dom f.s int 1 run scoreboard players get #s dom
execute store result storage engrasamelaland:dom f.i int 1 run scoreboard players get #i dom
execute if data storage engrasamelaland:dom f{a:6,b:6} run scoreboard players operation #seis dom = #s dom
data modify storage engrasamelaland:dom reparto append from storage engrasamelaland:dom f
