execute unless score #fichas dom matches 0 run return 0
execute if score #primera dom matches 1 unless score #a dom matches 6 run return run tellraw @s {"text":"La primera mano sale con el doble seis.","color":"gray"}
execute if score #primera dom matches 1 unless score #b dom matches 6 run return run tellraw @s {"text":"La primera mano sale con el doble seis.","color":"gray"}
scoreboard players set #x dom 0
scoreboard players set #z dom 0
scoreboard players set #dbl dom 0
execute if score #a dom = #b dom run scoreboard players set #dbl dom 1
execute if score #dbl dom matches 0 run scoreboard players set #yaw dom 270
execute if score #dbl dom matches 1 run scoreboard players set #yaw dom 0
function engrasamelaland:domino/poner
scoreboard players operation #R dom = #b dom
scoreboard players operation #L dom = #a dom
scoreboard players set #ext dom 113
execute if score #dbl dom matches 1 run scoreboard players set #ext dom 58
scoreboard players operation #cxR dom = #ext dom
scoreboard players set #czR dom 0
scoreboard players set #dR dom 0
scoreboard players set #cxL dom 0
scoreboard players operation #cxL dom -= #ext dom
scoreboard players set #czL dom 0
scoreboard players set #dL dom 2
scoreboard players set #primera dom 0
function engrasamelaland:domino/despues
