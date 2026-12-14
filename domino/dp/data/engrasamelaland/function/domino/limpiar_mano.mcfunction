clear @a *[custom_data~{dom:{}}]
kill @e[tag=dom_ficha]
kill @e[tag=dom_fm]
kill @e[tag=dom_fv]
kill @e[tag=dom_blank]
scoreboard players set #sel dom 0
execute as @e[tag=dom_mesa,limit=1] at @s run tp @e[tag=dom_punta] ~ ~-50 ~
