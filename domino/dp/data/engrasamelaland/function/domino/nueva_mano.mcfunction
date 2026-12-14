function engrasamelaland:domino/limpiar_mano
data modify storage engrasamelaland:dom mazo set value [{a: 0, b: 0, c: 1000}, {a: 0, b: 1, c: 1001}, {a: 0, b: 2, c: 1002}, {a: 0, b: 3, c: 1003}, {a: 0, b: 4, c: 1004}, {a: 0, b: 5, c: 1005}, {a: 0, b: 6, c: 1006}, {a: 1, b: 1, c: 1011}, {a: 1, b: 2, c: 1012}, {a: 1, b: 3, c: 1013}, {a: 1, b: 4, c: 1014}, {a: 1, b: 5, c: 1015}, {a: 1, b: 6, c: 1016}, {a: 2, b: 2, c: 1022}, {a: 2, b: 3, c: 1023}, {a: 2, b: 4, c: 1024}, {a: 2, b: 5, c: 1025}, {a: 2, b: 6, c: 1026}, {a: 3, b: 3, c: 1033}, {a: 3, b: 4, c: 1034}, {a: 3, b: 5, c: 1035}, {a: 3, b: 6, c: 1036}, {a: 4, b: 4, c: 1044}, {a: 4, b: 5, c: 1045}, {a: 4, b: 6, c: 1046}, {a: 5, b: 5, c: 1055}, {a: 5, b: 6, c: 1056}, {a: 6, b: 6, c: 1066}]
data modify storage engrasamelaland:dom reparto set value []
scoreboard players set #k dom 0
function engrasamelaland:domino/repartir_bucle
scoreboard players set #estado dom 4
execute as @e[tag=dom_mesa,limit=1] at @s run function engrasamelaland:domino/barajar/a
