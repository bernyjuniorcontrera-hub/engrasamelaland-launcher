execute if score #salidor dom matches 2 run scoreboard players set #salidor dom 3
execute if score #salidor dom matches 4 run scoreboard players set #salidor dom 1
execute if score #primera dom matches 1 if score #seis dom matches 2 run tellraw @a[scores={dom_silla=1..4}] {"text":"El doble seis quedó en el pozo: sale la silla 1 con cualquier ficha.","color":"yellow"}
execute if score #primera dom matches 1 if score #seis dom matches 4 run tellraw @a[scores={dom_silla=1..4}] {"text":"El doble seis quedó en el pozo: sale la silla 1 con cualquier ficha.","color":"yellow"}
execute if score #primera dom matches 1 if score #seis dom matches 2 run scoreboard players set #salidor dom 1
execute if score #primera dom matches 1 if score #seis dom matches 4 run scoreboard players set #salidor dom 1
execute if score #primera dom matches 1 if score #salidor dom matches 1 unless score #seis dom matches 1 run scoreboard players set #primera dom 0

