$tellraw @a[scores={dom_silla=1..4}] [{"text":"Silla $(n) ","color":"yellow"},{"selector":"@a[scores={dom_silla=$(n)}]"},{"text":" se pegó: +$(p) puntos.","color":"yellow"}]
$title @a[scores={dom_silla=1..4}] subtitle {"text":"+$(p) puntos","color":"white"}
