scoreboard players set #k250 dom 250
scoreboard players set #k125 dom 125
scoreboard players operation #off dom = #j dom
scoreboard players operation #off dom *= #k250 dom
scoreboard players operation #t dom = #c dom
scoreboard players remove #t dom 1
scoreboard players operation #t dom *= #k125 dom
scoreboard players operation #off dom -= #t dom
scoreboard players operation #moff dom = #off dom
scoreboard players operation #moff dom *= #-1 dom
execute if score #rs dom matches 1 run scoreboard players operation #x dom = #moff dom
execute if score #rs dom matches 1 run scoreboard players set #z dom 1890
execute if score #rs dom matches 1 run scoreboard players set #yw dom 180
execute if score #rs dom matches 2 run scoreboard players set #x dom 1890
execute if score #rs dom matches 2 run scoreboard players operation #z dom = #off dom
execute if score #rs dom matches 2 run scoreboard players set #yw dom 90
execute if score #rs dom matches 3 run scoreboard players operation #x dom = #off dom
execute if score #rs dom matches 3 run scoreboard players set #z dom -1890
execute if score #rs dom matches 3 run scoreboard players set #yw dom 0
execute if score #rs dom matches 4 run scoreboard players set #x dom -1890
execute if score #rs dom matches 4 run scoreboard players operation #z dom = #moff dom
execute if score #rs dom matches 4 run scoreboard players set #yw dom -90
execute store result storage engrasamelaland:dom ro.x double 0.0005 run scoreboard players get #x dom
execute store result storage engrasamelaland:dom ro.z double 0.0005 run scoreboard players get #z dom
execute store result storage engrasamelaland:dom ro.yaw float 1 run scoreboard players get #yw dom
execute store result storage engrasamelaland:dom ro.a int 1 run scoreboard players get @s dom_a
execute store result storage engrasamelaland:dom ro.b int 1 run scoreboard players get @s dom_b
function engrasamelaland:domino/reord2 with storage engrasamelaland:dom ro
scoreboard players add #j dom 1
