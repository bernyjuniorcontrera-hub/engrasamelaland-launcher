function engrasamelaland:domino/limpiar_mano
kill @e[tag=dom]
scoreboard players reset * dom_silla
scoreboard players set #estado dom 0
bossbar set engrasamelaland:dom visible false
