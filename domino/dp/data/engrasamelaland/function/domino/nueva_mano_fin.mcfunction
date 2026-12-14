scoreboard players set #fichas dom 0
scoreboard players set #pases dom 0
scoreboard players set #sel dom 0
execute if score #primera dom matches 1 run scoreboard players operation #salidor dom = #seis dom
execute if score #primera dom matches 0 run scoreboard players operation #salidor dom = #lider dom
execute if score #modo dom matches 1 run function engrasamelaland:domino/salida_1v1
scoreboard players operation #turno dom = #salidor dom
execute if score #primera dom matches 0 run function engrasamelaland:domino/aviso_salida
scoreboard players set #estado dom 2
bossbar set engrasamelaland:dom visible true
bossbar set engrasamelaland:dom players @a[tag=dom_tester]
execute if score #prueba dom matches 0 run bossbar set engrasamelaland:dom players @a[scores={dom_silla=1..4}]
function engrasamelaland:domino/mostrar_turno
tellraw @a[scores={dom_silla=1..4}] {"text":"Clic derecho en tu ficha para tomarla y clic izquierdo donde va.","color":"yellow"}
execute if score #primera dom matches 1 run tellraw @a[scores={dom_silla=1..4}] {"text":"Primera mano: sale el doble seis, en el centro del tapete.","color":"yellow"}
