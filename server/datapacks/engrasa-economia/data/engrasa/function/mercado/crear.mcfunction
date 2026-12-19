# Uso (OP): /function engrasa:mercado/crear  -> pone un mercader donde estas parado
summon minecraft:villager ~ ~ ~ {Tags:["engrasa_mercader"],NoAI:1b,Invulnerable:1b,Silent:1b,PersistenceRequired:1b,CustomNameVisible:1b,CustomName:'{"text":"Mercader ambulante","color":"gold"}',VillagerData:{profession:"minecraft:cleric",level:5,type:"minecraft:plains"},Xp:250}
function engrasa:mercado/rotar
