$bossbar set engrasamelaland:dom name [{"text":"Turno: silla $(n)  ","color":"yellow"},{"selector":"@a[scores={dom_silla=$(n)}]","color":"white"}]
$execute as @a[scores={dom_silla=$(n)}] at @s run playsound minecraft:block.note_block.hat master @s ~ ~ ~ 1 1.4
