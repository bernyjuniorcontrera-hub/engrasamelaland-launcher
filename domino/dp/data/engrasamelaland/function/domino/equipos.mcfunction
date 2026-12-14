function engrasamelaland:domino/nombre/a
function engrasamelaland:domino/nombre/b
tellraw @a[scores={dom_silla=1..4}] {"text":"— Equipos —","color":"yellow"}
tellraw @a[scores={dom_silla=1..4}] [{"text":"Sillas 1 y 3: ","color":"gray"},{"text":"","color":"aqua","extra":[{"selector":"@a[scores={dom_silla=1}]"},{"text":" y "},{"selector":"@a[scores={dom_silla=3}]"}]}]
tellraw @a[scores={dom_silla=1..4}] [{"text":"Sillas 2 y 4: ","color":"gray"},{"text":"","color":"gold","extra":[{"selector":"@a[scores={dom_silla=2}]"},{"text":" y "},{"selector":"@a[scores={dom_silla=4}]"}]}]
