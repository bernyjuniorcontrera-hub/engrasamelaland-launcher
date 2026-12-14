scoreboard players set #c1 dom 0
scoreboard players set #c2 dom 0
execute if score #a dom = #L dom run scoreboard players set #c1 dom 1
execute if score #b dom = #L dom run scoreboard players set #c1 dom 1
execute if score #a dom = #R dom run scoreboard players set #c2 dom 1
execute if score #b dom = #R dom run scoreboard players set #c2 dom 1
execute if score #c1 dom matches 1 if score #c2 dom matches 1 run scoreboard players set #cap dom 1
