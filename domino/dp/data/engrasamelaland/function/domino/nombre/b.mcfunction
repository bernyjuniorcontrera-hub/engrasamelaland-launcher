summon item_display ~ ~-3 ~ {Tags:["dom_tmpn"]}
item replace entity @e[type=item_display,tag=dom_tmpn,limit=1] contents with minecraft:paper
item modify entity @e[type=item_display,tag=dom_tmpn,limit=1] contents {"function":"minecraft:set_name","entity":"this","target":"custom_name","name":{"text":"","color":"gold","extra":[{"selector":"@a[scores={dom_silla=2}]"},{"text":" y "},{"selector":"@a[scores={dom_silla=4}]"}]}}
data modify storage engrasamelaland:dom nm.n set from entity @e[type=item_display,tag=dom_tmpn,limit=1] item.components."minecraft:custom_name"
data modify storage engrasamelaland:dom nm.h set value "Sillas_2-4"
kill @e[type=item_display,tag=dom_tmpn]
function engrasamelaland:domino/nombre_dn with storage engrasamelaland:dom nm
