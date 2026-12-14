$title @a[scores={dom_silla=1..4}] subtitle [{"text":"Gana ","color":"white"},{"selector":"@a[scores={dom_silla=$(n)}]"},{"text":" (silla $(n))"}]
function engrasamelaland:domino/anuncio {texto:"¡PARTIDA!"}
scoreboard players set #estado dom 1
scoreboard players set #primera dom 1
bossbar set engrasamelaland:dom name {"text":"Partida terminada: toquen el tapete para otra","color":"yellow"}
