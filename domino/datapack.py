import os, json, shutil
B='dp/data/engrasamelaland/function/domino'
shutil.rmtree('dp',ignore_errors=True)
F={}
def f(name, *lines): F[name]='\n'.join(l for l in lines if l is not None)+'\n'
S='scoreboard players'
# ---------- carga ----------
f('load',
 'scoreboard objectives add dom dummy',
 'scoreboard objectives add dom_silla dummy',
 'scoreboard objectives add dom_tmp dummy',
 'scoreboard objectives add dom_pts dummy {"text":"Dominó","color":"yellow"}',
 'bossbar add engrasamelaland:dom "Dominó"',
 'bossbar set engrasamelaland:dom color yellow',
 f'execute unless score #meta dom matches 1.. run {S} set #meta dom 200',
 f'{S} set #-1 dom -1',
 f'{S} set #2 dom 2', f'{S} set #4 dom 4', f'{S} set #1000 dom 1000')
# ---------- crear mesa ----------
f('mesa/crear',
 '# Uso: /function engrasamelaland:domino/mesa/crear  (párate donde va el centro de la mesa)',
 'function engrasamelaland:domino/mesa/quitar',
 'execute align xz positioned ~0.5 ~ ~0.5 run function engrasamelaland:domino/mesa/armar',
 'tellraw @s {"text":"Mesa de dominó lista. Siéntense (clic en las sillas) y toquen el tapete para empezar.","color":"yellow"}')
f('mesa/armar',
 'summon marker ~ ~ ~ {Tags:["dom","dom_mesa"]}',
 'summon block_display ~ ~ ~ {Tags:["dom"],block_state:{Name:"minecraft:birch_planks"},transformation:{left_rotation:[0.0000f,0.0000f,0.0000f,1.0000f],right_rotation:[0f,0f,0f,1f],translation:[-1.0530f,0.8200f,-1.0530f],scale:[2.1060f,0.0800f,2.1060f]}}',
 'summon block_display ~ ~ ~ {Tags:["dom"],block_state:{Name:"minecraft:white_concrete"},transformation:{left_rotation:[0.0000f,0.0000f,0.0000f,1.0000f],right_rotation:[0f,0f,0f,1f],translation:[-0.8450f,0.9000f,-0.8450f],scale:[1.6900f,0.0200f,1.6900f]}}',
 'summon block_display ~ ~ ~ {Tags:["dom"],block_state:{Name:"minecraft:birch_planks"},transformation:{left_rotation:[0.0000f,0.0000f,0.0000f,1.0000f],right_rotation:[0f,0f,0f,1f],translation:[-0.9100f,0.9000f,0.8450f],scale:[1.8200f,0.0800f,0.0650f]}}',
 'summon block_display ~ ~ ~ {Tags:["dom"],block_state:{Name:"minecraft:birch_planks"},transformation:{left_rotation:[0.0000f,0.0000f,0.0000f,1.0000f],right_rotation:[0f,0f,0f,1f],translation:[-0.9100f,0.9000f,-0.9100f],scale:[1.8200f,0.0800f,0.0650f]}}',
 'summon block_display ~ ~ ~ {Tags:["dom"],block_state:{Name:"minecraft:birch_planks"},transformation:{left_rotation:[0.0000f,0.0000f,0.0000f,1.0000f],right_rotation:[0f,0f,0f,1f],translation:[0.8450f,0.9000f,-0.8450f],scale:[0.0650f,0.0800f,1.6900f]}}',
 'summon block_display ~ ~ ~ {Tags:["dom"],block_state:{Name:"minecraft:birch_planks"},transformation:{left_rotation:[0.0000f,0.0000f,0.0000f,1.0000f],right_rotation:[0f,0f,0f,1f],translation:[-0.9100f,0.9000f,-0.8450f],scale:[0.0650f,0.0800f,1.6900f]}}',
 'summon block_display ~ ~ ~ {Tags:["dom"],block_state:{Name:"minecraft:dark_oak_planks"},transformation:{left_rotation:[0.0000f,0.0000f,0.0000f,1.0000f],right_rotation:[0f,0f,0f,1f],translation:[-0.6175f,0.8990f,0.9555f],scale:[1.2350f,0.0060f,0.0520f]}}',
 'summon block_display ~ ~ ~ {Tags:["dom"],block_state:{Name:"minecraft:dark_oak_planks"},transformation:{left_rotation:[0.0000f,0.0000f,0.0000f,1.0000f],right_rotation:[0f,0f,0f,1f],translation:[-0.6175f,0.8990f,-1.0075f],scale:[1.2350f,0.0060f,0.0520f]}}',
 'summon block_display ~ ~ ~ {Tags:["dom"],block_state:{Name:"minecraft:dark_oak_planks"},transformation:{left_rotation:[0.0000f,0.0000f,0.0000f,1.0000f],right_rotation:[0f,0f,0f,1f],translation:[0.9555f,0.8990f,-0.6175f],scale:[0.0520f,0.0060f,1.2350f]}}',
 'summon block_display ~ ~ ~ {Tags:["dom"],block_state:{Name:"minecraft:dark_oak_planks"},transformation:{left_rotation:[0.0000f,0.0000f,0.0000f,1.0000f],right_rotation:[0f,0f,0f,1f],translation:[-1.0075f,0.8990f,-0.6175f],scale:[0.0520f,0.0060f,1.2350f]}}',
 'summon block_display ~ ~ ~ {Tags:["dom"],block_state:{Name:"minecraft:birch_planks"},transformation:{left_rotation:[0.0000f,0.0000f,0.0000f,1.0000f],right_rotation:[0f,0f,0f,1f],translation:[-0.6272f,0.9010f,0.9490f],scale:[0.0195f,0.0060f,0.0650f]}}',
 'summon block_display ~ ~ ~ {Tags:["dom"],block_state:{Name:"minecraft:birch_planks"},transformation:{left_rotation:[0.0000f,0.0000f,0.0000f,1.0000f],right_rotation:[0f,0f,0f,1f],translation:[-0.6272f,0.9010f,-1.0140f],scale:[0.0195f,0.0060f,0.0650f]}}',
 'summon block_display ~ ~ ~ {Tags:["dom"],block_state:{Name:"minecraft:birch_planks"},transformation:{left_rotation:[0.0000f,0.0000f,0.0000f,1.0000f],right_rotation:[0f,0f,0f,1f],translation:[0.9490f,0.9010f,-0.6272f],scale:[0.0650f,0.0060f,0.0195f]}}',
 'summon block_display ~ ~ ~ {Tags:["dom"],block_state:{Name:"minecraft:birch_planks"},transformation:{left_rotation:[0.0000f,0.0000f,0.0000f,1.0000f],right_rotation:[0f,0f,0f,1f],translation:[-1.0140f,0.9010f,-0.6272f],scale:[0.0650f,0.0060f,0.0195f]}}',
 'summon block_display ~ ~ ~ {Tags:["dom"],block_state:{Name:"minecraft:birch_planks"},transformation:{left_rotation:[0.0000f,0.0000f,0.0000f,1.0000f],right_rotation:[0f,0f,0f,1f],translation:[-0.4508f,0.9010f,0.9490f],scale:[0.0195f,0.0060f,0.0650f]}}',
 'summon block_display ~ ~ ~ {Tags:["dom"],block_state:{Name:"minecraft:birch_planks"},transformation:{left_rotation:[0.0000f,0.0000f,0.0000f,1.0000f],right_rotation:[0f,0f,0f,1f],translation:[-0.4508f,0.9010f,-1.0140f],scale:[0.0195f,0.0060f,0.0650f]}}',
 'summon block_display ~ ~ ~ {Tags:["dom"],block_state:{Name:"minecraft:birch_planks"},transformation:{left_rotation:[0.0000f,0.0000f,0.0000f,1.0000f],right_rotation:[0f,0f,0f,1f],translation:[0.9490f,0.9010f,-0.4508f],scale:[0.0650f,0.0060f,0.0195f]}}',
 'summon block_display ~ ~ ~ {Tags:["dom"],block_state:{Name:"minecraft:birch_planks"},transformation:{left_rotation:[0.0000f,0.0000f,0.0000f,1.0000f],right_rotation:[0f,0f,0f,1f],translation:[-1.0140f,0.9010f,-0.4508f],scale:[0.0650f,0.0060f,0.0195f]}}',
 'summon block_display ~ ~ ~ {Tags:["dom"],block_state:{Name:"minecraft:birch_planks"},transformation:{left_rotation:[0.0000f,0.0000f,0.0000f,1.0000f],right_rotation:[0f,0f,0f,1f],translation:[-0.2744f,0.9010f,0.9490f],scale:[0.0195f,0.0060f,0.0650f]}}',
 'summon block_display ~ ~ ~ {Tags:["dom"],block_state:{Name:"minecraft:birch_planks"},transformation:{left_rotation:[0.0000f,0.0000f,0.0000f,1.0000f],right_rotation:[0f,0f,0f,1f],translation:[-0.2744f,0.9010f,-1.0140f],scale:[0.0195f,0.0060f,0.0650f]}}',
 'summon block_display ~ ~ ~ {Tags:["dom"],block_state:{Name:"minecraft:birch_planks"},transformation:{left_rotation:[0.0000f,0.0000f,0.0000f,1.0000f],right_rotation:[0f,0f,0f,1f],translation:[0.9490f,0.9010f,-0.2744f],scale:[0.0650f,0.0060f,0.0195f]}}',
 'summon block_display ~ ~ ~ {Tags:["dom"],block_state:{Name:"minecraft:birch_planks"},transformation:{left_rotation:[0.0000f,0.0000f,0.0000f,1.0000f],right_rotation:[0f,0f,0f,1f],translation:[-1.0140f,0.9010f,-0.2744f],scale:[0.0650f,0.0060f,0.0195f]}}',
 'summon block_display ~ ~ ~ {Tags:["dom"],block_state:{Name:"minecraft:birch_planks"},transformation:{left_rotation:[0.0000f,0.0000f,0.0000f,1.0000f],right_rotation:[0f,0f,0f,1f],translation:[-0.0980f,0.9010f,0.9490f],scale:[0.0195f,0.0060f,0.0650f]}}',
 'summon block_display ~ ~ ~ {Tags:["dom"],block_state:{Name:"minecraft:birch_planks"},transformation:{left_rotation:[0.0000f,0.0000f,0.0000f,1.0000f],right_rotation:[0f,0f,0f,1f],translation:[-0.0980f,0.9010f,-1.0140f],scale:[0.0195f,0.0060f,0.0650f]}}',
 'summon block_display ~ ~ ~ {Tags:["dom"],block_state:{Name:"minecraft:birch_planks"},transformation:{left_rotation:[0.0000f,0.0000f,0.0000f,1.0000f],right_rotation:[0f,0f,0f,1f],translation:[0.9490f,0.9010f,-0.0980f],scale:[0.0650f,0.0060f,0.0195f]}}',
 'summon block_display ~ ~ ~ {Tags:["dom"],block_state:{Name:"minecraft:birch_planks"},transformation:{left_rotation:[0.0000f,0.0000f,0.0000f,1.0000f],right_rotation:[0f,0f,0f,1f],translation:[-1.0140f,0.9010f,-0.0980f],scale:[0.0650f,0.0060f,0.0195f]}}',
 'summon block_display ~ ~ ~ {Tags:["dom"],block_state:{Name:"minecraft:birch_planks"},transformation:{left_rotation:[0.0000f,0.0000f,0.0000f,1.0000f],right_rotation:[0f,0f,0f,1f],translation:[0.0785f,0.9010f,0.9490f],scale:[0.0195f,0.0060f,0.0650f]}}',
 'summon block_display ~ ~ ~ {Tags:["dom"],block_state:{Name:"minecraft:birch_planks"},transformation:{left_rotation:[0.0000f,0.0000f,0.0000f,1.0000f],right_rotation:[0f,0f,0f,1f],translation:[0.0785f,0.9010f,-1.0140f],scale:[0.0195f,0.0060f,0.0650f]}}',
 'summon block_display ~ ~ ~ {Tags:["dom"],block_state:{Name:"minecraft:birch_planks"},transformation:{left_rotation:[0.0000f,0.0000f,0.0000f,1.0000f],right_rotation:[0f,0f,0f,1f],translation:[0.9490f,0.9010f,0.0785f],scale:[0.0650f,0.0060f,0.0195f]}}',
 'summon block_display ~ ~ ~ {Tags:["dom"],block_state:{Name:"minecraft:birch_planks"},transformation:{left_rotation:[0.0000f,0.0000f,0.0000f,1.0000f],right_rotation:[0f,0f,0f,1f],translation:[-1.0140f,0.9010f,0.0785f],scale:[0.0650f,0.0060f,0.0195f]}}',
 'summon block_display ~ ~ ~ {Tags:["dom"],block_state:{Name:"minecraft:birch_planks"},transformation:{left_rotation:[0.0000f,0.0000f,0.0000f,1.0000f],right_rotation:[0f,0f,0f,1f],translation:[0.2549f,0.9010f,0.9490f],scale:[0.0195f,0.0060f,0.0650f]}}',
 'summon block_display ~ ~ ~ {Tags:["dom"],block_state:{Name:"minecraft:birch_planks"},transformation:{left_rotation:[0.0000f,0.0000f,0.0000f,1.0000f],right_rotation:[0f,0f,0f,1f],translation:[0.2549f,0.9010f,-1.0140f],scale:[0.0195f,0.0060f,0.0650f]}}',
 'summon block_display ~ ~ ~ {Tags:["dom"],block_state:{Name:"minecraft:birch_planks"},transformation:{left_rotation:[0.0000f,0.0000f,0.0000f,1.0000f],right_rotation:[0f,0f,0f,1f],translation:[0.9490f,0.9010f,0.2549f],scale:[0.0650f,0.0060f,0.0195f]}}',
 'summon block_display ~ ~ ~ {Tags:["dom"],block_state:{Name:"minecraft:birch_planks"},transformation:{left_rotation:[0.0000f,0.0000f,0.0000f,1.0000f],right_rotation:[0f,0f,0f,1f],translation:[-1.0140f,0.9010f,0.2549f],scale:[0.0650f,0.0060f,0.0195f]}}',
 'summon block_display ~ ~ ~ {Tags:["dom"],block_state:{Name:"minecraft:birch_planks"},transformation:{left_rotation:[0.0000f,0.0000f,0.0000f,1.0000f],right_rotation:[0f,0f,0f,1f],translation:[0.4313f,0.9010f,0.9490f],scale:[0.0195f,0.0060f,0.0650f]}}',
 'summon block_display ~ ~ ~ {Tags:["dom"],block_state:{Name:"minecraft:birch_planks"},transformation:{left_rotation:[0.0000f,0.0000f,0.0000f,1.0000f],right_rotation:[0f,0f,0f,1f],translation:[0.4313f,0.9010f,-1.0140f],scale:[0.0195f,0.0060f,0.0650f]}}',
 'summon block_display ~ ~ ~ {Tags:["dom"],block_state:{Name:"minecraft:birch_planks"},transformation:{left_rotation:[0.0000f,0.0000f,0.0000f,1.0000f],right_rotation:[0f,0f,0f,1f],translation:[0.9490f,0.9010f,0.4313f],scale:[0.0650f,0.0060f,0.0195f]}}',
 'summon block_display ~ ~ ~ {Tags:["dom"],block_state:{Name:"minecraft:birch_planks"},transformation:{left_rotation:[0.0000f,0.0000f,0.0000f,1.0000f],right_rotation:[0f,0f,0f,1f],translation:[-1.0140f,0.9010f,0.4313f],scale:[0.0650f,0.0060f,0.0195f]}}',
 'summon block_display ~ ~ ~ {Tags:["dom"],block_state:{Name:"minecraft:birch_planks"},transformation:{left_rotation:[0.0000f,0.0000f,0.0000f,1.0000f],right_rotation:[0f,0f,0f,1f],translation:[0.6077f,0.9010f,0.9490f],scale:[0.0195f,0.0060f,0.0650f]}}',
 'summon block_display ~ ~ ~ {Tags:["dom"],block_state:{Name:"minecraft:birch_planks"},transformation:{left_rotation:[0.0000f,0.0000f,0.0000f,1.0000f],right_rotation:[0f,0f,0f,1f],translation:[0.6077f,0.9010f,-1.0140f],scale:[0.0195f,0.0060f,0.0650f]}}',
 'summon block_display ~ ~ ~ {Tags:["dom"],block_state:{Name:"minecraft:birch_planks"},transformation:{left_rotation:[0.0000f,0.0000f,0.0000f,1.0000f],right_rotation:[0f,0f,0f,1f],translation:[0.9490f,0.9010f,0.6077f],scale:[0.0650f,0.0060f,0.0195f]}}',
 'summon block_display ~ ~ ~ {Tags:["dom"],block_state:{Name:"minecraft:birch_planks"},transformation:{left_rotation:[0.0000f,0.0000f,0.0000f,1.0000f],right_rotation:[0f,0f,0f,1f],translation:[-1.0140f,0.9010f,0.6077f],scale:[0.0650f,0.0060f,0.0195f]}}',
 'summon block_display ~ ~ ~ {Tags:["dom"],block_state:{Name:"minecraft:dark_oak_planks"},transformation:{left_rotation:[0.0000f,0.0000f,0.0000f,1.0000f],right_rotation:[0f,0f,0f,1f],translation:[0.9263f,0.8990f,0.9425f],scale:[0.1105f,0.0060f,0.0780f]}}',
 'summon block_display ~ ~ ~ {Tags:["dom"],block_state:{Name:"minecraft:dark_oak_planks"},transformation:{left_rotation:[0.0000f,0.0000f,0.0000f,1.0000f],right_rotation:[0f,0f,0f,1f],translation:[0.9425f,0.8990f,0.9263f],scale:[0.0780f,0.0060f,0.1105f]}}',
 'summon block_display ~ ~ ~ {Tags:["dom"],block_state:{Name:"minecraft:dark_oak_planks"},transformation:{left_rotation:[0.0000f,0.0000f,0.0000f,1.0000f],right_rotation:[0f,0f,0f,1f],translation:[0.9263f,0.8990f,-1.0205f],scale:[0.1105f,0.0060f,0.0780f]}}',
 'summon block_display ~ ~ ~ {Tags:["dom"],block_state:{Name:"minecraft:dark_oak_planks"},transformation:{left_rotation:[0.0000f,0.0000f,0.0000f,1.0000f],right_rotation:[0f,0f,0f,1f],translation:[0.9425f,0.8990f,-1.0368f],scale:[0.0780f,0.0060f,0.1105f]}}',
 'summon block_display ~ ~ ~ {Tags:["dom"],block_state:{Name:"minecraft:dark_oak_planks"},transformation:{left_rotation:[0.0000f,0.0000f,0.0000f,1.0000f],right_rotation:[0f,0f,0f,1f],translation:[-1.0368f,0.8990f,0.9425f],scale:[0.1105f,0.0060f,0.0780f]}}',
 'summon block_display ~ ~ ~ {Tags:["dom"],block_state:{Name:"minecraft:dark_oak_planks"},transformation:{left_rotation:[0.0000f,0.0000f,0.0000f,1.0000f],right_rotation:[0f,0f,0f,1f],translation:[-1.0205f,0.8990f,0.9263f],scale:[0.0780f,0.0060f,0.1105f]}}',
 'summon block_display ~ ~ ~ {Tags:["dom"],block_state:{Name:"minecraft:dark_oak_planks"},transformation:{left_rotation:[0.0000f,0.0000f,0.0000f,1.0000f],right_rotation:[0f,0f,0f,1f],translation:[-1.0368f,0.8990f,-1.0205f],scale:[0.1105f,0.0060f,0.0780f]}}',
 'summon block_display ~ ~ ~ {Tags:["dom"],block_state:{Name:"minecraft:dark_oak_planks"},transformation:{left_rotation:[0.0000f,0.0000f,0.0000f,1.0000f],right_rotation:[0f,0f,0f,1f],translation:[-1.0205f,0.8990f,-1.0368f],scale:[0.0780f,0.0060f,0.1105f]}}',
 'summon block_display ~ ~ ~ {Tags:["dom"],block_state:{Name:"minecraft:stripped_birch_wood"},transformation:{left_rotation:[0.0000f,0.0000f,0.3277f,0.9448f],right_rotation:[0f,0f,0f,1f],translation:[-0.5087f,-0.0547f,0.8500f],scale:[1.3744f,0.1000f,0.0700f]}}',
 'summon block_display ~ ~ ~ {Tags:["dom"],block_state:{Name:"minecraft:stripped_birch_wood"},transformation:{left_rotation:[0.0000f,0.0000f,-0.3277f,0.9448f],right_rotation:[0f,0f,0f,1f],translation:[-0.5706f,0.7962f,0.7700f],scale:[1.3744f,0.1000f,0.0700f]}}',
 'summon block_display ~ ~ ~ {Tags:["dom"],block_state:{Name:"minecraft:stripped_birch_wood"},transformation:{left_rotation:[0.0000f,0.0000f,0.0000f,1.0000f],right_rotation:[0f,0f,0f,1f],translation:[-0.4550f,0.0800f,0.8150f],scale:[0.9100f,0.0800f,0.0600f]}}',
 'summon block_display ~ ~ ~ {Tags:["dom"],block_state:{Name:"minecraft:stripped_birch_wood"},transformation:{left_rotation:[0.0000f,0.0000f,0.3277f,0.9448f],right_rotation:[0f,0f,0f,1f],translation:[-0.5087f,-0.0547f,-0.8400f],scale:[1.3744f,0.1000f,0.0700f]}}',
 'summon block_display ~ ~ ~ {Tags:["dom"],block_state:{Name:"minecraft:stripped_birch_wood"},transformation:{left_rotation:[0.0000f,0.0000f,-0.3277f,0.9448f],right_rotation:[0f,0f,0f,1f],translation:[-0.5706f,0.7962f,-0.9200f],scale:[1.3744f,0.1000f,0.0700f]}}',
 'summon block_display ~ ~ ~ {Tags:["dom"],block_state:{Name:"minecraft:stripped_birch_wood"},transformation:{left_rotation:[0.0000f,0.0000f,0.0000f,1.0000f],right_rotation:[0f,0f,0f,1f],translation:[-0.4550f,0.0800f,-0.8750f],scale:[0.9100f,0.0800f,0.0600f]}}',
 'summon block_display ~ ~ ~ {Tags:["dom"],block_state:{Name:"minecraft:red_concrete"},transformation:{left_rotation:[0.0000f,1.0000f,0.0000f,0.0000f],right_rotation:[0f,0f,0f,1f],translation:[0.3100f,0.4900f,1.9900f],scale:[0.6200f,0.0600f,0.5800f]}}',
 'summon block_display ~ ~ ~ {Tags:["dom"],block_state:{Name:"minecraft:red_concrete"},transformation:{left_rotation:[0.0000f,1.0000f,0.0000f,0.0000f],right_rotation:[0f,0f,0f,1f],translation:[0.3235f,0.0000f,1.9920f],scale:[0.0800f,0.5000f,0.0800f]}}',
 'summon block_display ~ ~ ~ {Tags:["dom"],block_state:{Name:"minecraft:red_concrete"},transformation:{left_rotation:[0.0000f,1.0000f,0.0000f,0.0000f],right_rotation:[0f,0f,0f,1f],translation:[0.3235f,0.0000f,1.4880f],scale:[0.0800f,0.5000f,0.0800f]}}',
 'summon block_display ~ ~ ~ {Tags:["dom"],block_state:{Name:"minecraft:red_concrete"},transformation:{left_rotation:[0.0000f,1.0000f,0.0000f,0.0000f],right_rotation:[0f,0f,0f,1f],translation:[-0.2435f,0.0000f,1.9920f],scale:[0.0800f,0.5000f,0.0800f]}}',
 'summon block_display ~ ~ ~ {Tags:["dom"],block_state:{Name:"minecraft:red_concrete"},transformation:{left_rotation:[0.0000f,1.0000f,0.0000f,0.0000f],right_rotation:[0f,0f,0f,1f],translation:[-0.2435f,0.0000f,1.4880f],scale:[0.0800f,0.5000f,0.0800f]}}',
 'summon block_display ~ ~ ~ {Tags:["dom"],block_state:{Name:"minecraft:red_concrete"},transformation:{left_rotation:[-0.0000f,0.9976f,0.0698f,0.0000f],right_rotation:[0f,0f,0f,1f],translation:[0.3300f,0.9557f,2.0563f],scale:[0.6600f,0.1200f,0.0700f]}}',
 'summon block_display ~ ~ ~ {Tags:["dom"],block_state:{Name:"minecraft:red_concrete"},transformation:{left_rotation:[-0.0000f,0.9976f,0.0698f,0.0000f],right_rotation:[0f,0f,0f,1f],translation:[0.3400f,0.5276f,2.0099f],scale:[0.0800f,0.5000f,0.0700f]}}',
 'summon block_display ~ ~ ~ {Tags:["dom"],block_state:{Name:"minecraft:red_concrete"},transformation:{left_rotation:[-0.0000f,0.9976f,0.0698f,0.0000f],right_rotation:[0f,0f,0f,1f],translation:[-0.2600f,0.5276f,2.0099f],scale:[0.0800f,0.5000f,0.0700f]}}',
 'summon block_display ~ ~ ~ {Tags:["dom"],block_state:{Name:"minecraft:red_concrete"},transformation:{left_rotation:[-0.0000f,0.9976f,0.0698f,0.0000f],right_rotation:[0f,0f,0f,1f],translation:[0.1750f,0.5585f,2.0069f],scale:[0.0500f,0.4000f,0.0500f]}}',
 'summon block_display ~ ~ ~ {Tags:["dom"],block_state:{Name:"minecraft:red_concrete"},transformation:{left_rotation:[-0.0000f,0.9976f,0.0698f,0.0000f],right_rotation:[0f,0f,0f,1f],translation:[0.0750f,0.5585f,2.0069f],scale:[0.0500f,0.4000f,0.0500f]}}',
 'summon block_display ~ ~ ~ {Tags:["dom"],block_state:{Name:"minecraft:red_concrete"},transformation:{left_rotation:[-0.0000f,0.9976f,0.0698f,0.0000f],right_rotation:[0f,0f,0f,1f],translation:[-0.0250f,0.5585f,2.0069f],scale:[0.0500f,0.4000f,0.0500f]}}',
 'summon block_display ~ ~ ~ {Tags:["dom"],block_state:{Name:"minecraft:red_concrete"},transformation:{left_rotation:[-0.0000f,0.9976f,0.0698f,0.0000f],right_rotation:[0f,0f,0f,1f],translation:[-0.1250f,0.5585f,2.0069f],scale:[0.0500f,0.4000f,0.0500f]}}',
 'summon block_display ~ ~ ~ {Tags:["dom"],block_state:{Name:"minecraft:red_concrete"},transformation:{left_rotation:[0.0000f,1.0000f,0.0000f,0.0000f],right_rotation:[0f,0f,0f,1f],translation:[0.3650f,0.7400f,1.9500f],scale:[0.0700f,0.0600f,0.5000f]}}',
 'summon block_display ~ ~ ~ {Tags:["dom"],block_state:{Name:"minecraft:red_concrete"},transformation:{left_rotation:[0.0000f,1.0000f,0.0000f,0.0000f],right_rotation:[0f,0f,0f,1f],translation:[0.3650f,0.5300f,1.5150f],scale:[0.0700f,0.2200f,0.0700f]}}',
 'summon block_display ~ ~ ~ {Tags:["dom"],block_state:{Name:"minecraft:red_concrete"},transformation:{left_rotation:[0.0000f,1.0000f,0.0000f,0.0000f],right_rotation:[0f,0f,0f,1f],translation:[-0.2950f,0.7400f,1.9500f],scale:[0.0700f,0.0600f,0.5000f]}}',
 'summon block_display ~ ~ ~ {Tags:["dom"],block_state:{Name:"minecraft:red_concrete"},transformation:{left_rotation:[0.0000f,1.0000f,0.0000f,0.0000f],right_rotation:[0f,0f,0f,1f],translation:[-0.2950f,0.5300f,1.5150f],scale:[0.0700f,0.2200f,0.0700f]}}',
 'summon block_display ~ ~ ~ {Tags:["dom"],block_state:{Name:"minecraft:red_concrete"},transformation:{left_rotation:[0.0000f,-0.7071f,0.0000f,0.7071f],right_rotation:[0f,0f,0f,1f],translation:[1.9900f,0.4900f,-0.3100f],scale:[0.6200f,0.0600f,0.5800f]}}',
 'summon block_display ~ ~ ~ {Tags:["dom"],block_state:{Name:"minecraft:red_concrete"},transformation:{left_rotation:[0.0000f,-0.7071f,0.0000f,0.7071f],right_rotation:[0f,0f,0f,1f],translation:[1.9920f,0.0000f,-0.3235f],scale:[0.0800f,0.5000f,0.0800f]}}',
 'summon block_display ~ ~ ~ {Tags:["dom"],block_state:{Name:"minecraft:red_concrete"},transformation:{left_rotation:[0.0000f,-0.7071f,0.0000f,0.7071f],right_rotation:[0f,0f,0f,1f],translation:[1.4880f,0.0000f,-0.3235f],scale:[0.0800f,0.5000f,0.0800f]}}',
 'summon block_display ~ ~ ~ {Tags:["dom"],block_state:{Name:"minecraft:red_concrete"},transformation:{left_rotation:[0.0000f,-0.7071f,0.0000f,0.7071f],right_rotation:[0f,0f,0f,1f],translation:[1.9920f,0.0000f,0.2435f],scale:[0.0800f,0.5000f,0.0800f]}}',
 'summon block_display ~ ~ ~ {Tags:["dom"],block_state:{Name:"minecraft:red_concrete"},transformation:{left_rotation:[0.0000f,-0.7071f,0.0000f,0.7071f],right_rotation:[0f,0f,0f,1f],translation:[1.4880f,0.0000f,0.2435f],scale:[0.0800f,0.5000f,0.0800f]}}',
 'summon block_display ~ ~ ~ {Tags:["dom"],block_state:{Name:"minecraft:red_concrete"},transformation:{left_rotation:[-0.0493f,-0.7054f,-0.0493f,0.7054f],right_rotation:[0f,0f,0f,1f],translation:[2.0563f,0.9557f,-0.3300f],scale:[0.6600f,0.1200f,0.0700f]}}',
 'summon block_display ~ ~ ~ {Tags:["dom"],block_state:{Name:"minecraft:red_concrete"},transformation:{left_rotation:[-0.0493f,-0.7054f,-0.0493f,0.7054f],right_rotation:[0f,0f,0f,1f],translation:[2.0099f,0.5276f,-0.3400f],scale:[0.0800f,0.5000f,0.0700f]}}',
 'summon block_display ~ ~ ~ {Tags:["dom"],block_state:{Name:"minecraft:red_concrete"},transformation:{left_rotation:[-0.0493f,-0.7054f,-0.0493f,0.7054f],right_rotation:[0f,0f,0f,1f],translation:[2.0099f,0.5276f,0.2600f],scale:[0.0800f,0.5000f,0.0700f]}}',
 'summon block_display ~ ~ ~ {Tags:["dom"],block_state:{Name:"minecraft:red_concrete"},transformation:{left_rotation:[-0.0493f,-0.7054f,-0.0493f,0.7054f],right_rotation:[0f,0f,0f,1f],translation:[2.0069f,0.5585f,-0.1750f],scale:[0.0500f,0.4000f,0.0500f]}}',
 'summon block_display ~ ~ ~ {Tags:["dom"],block_state:{Name:"minecraft:red_concrete"},transformation:{left_rotation:[-0.0493f,-0.7054f,-0.0493f,0.7054f],right_rotation:[0f,0f,0f,1f],translation:[2.0069f,0.5585f,-0.0750f],scale:[0.0500f,0.4000f,0.0500f]}}',
 'summon block_display ~ ~ ~ {Tags:["dom"],block_state:{Name:"minecraft:red_concrete"},transformation:{left_rotation:[-0.0493f,-0.7054f,-0.0493f,0.7054f],right_rotation:[0f,0f,0f,1f],translation:[2.0069f,0.5585f,0.0250f],scale:[0.0500f,0.4000f,0.0500f]}}',
 'summon block_display ~ ~ ~ {Tags:["dom"],block_state:{Name:"minecraft:red_concrete"},transformation:{left_rotation:[-0.0493f,-0.7054f,-0.0493f,0.7054f],right_rotation:[0f,0f,0f,1f],translation:[2.0069f,0.5585f,0.1250f],scale:[0.0500f,0.4000f,0.0500f]}}',
 'summon block_display ~ ~ ~ {Tags:["dom"],block_state:{Name:"minecraft:red_concrete"},transformation:{left_rotation:[0.0000f,-0.7071f,0.0000f,0.7071f],right_rotation:[0f,0f,0f,1f],translation:[1.9500f,0.7400f,-0.3650f],scale:[0.0700f,0.0600f,0.5000f]}}',
 'summon block_display ~ ~ ~ {Tags:["dom"],block_state:{Name:"minecraft:red_concrete"},transformation:{left_rotation:[0.0000f,-0.7071f,0.0000f,0.7071f],right_rotation:[0f,0f,0f,1f],translation:[1.5150f,0.5300f,-0.3650f],scale:[0.0700f,0.2200f,0.0700f]}}',
 'summon block_display ~ ~ ~ {Tags:["dom"],block_state:{Name:"minecraft:red_concrete"},transformation:{left_rotation:[0.0000f,-0.7071f,0.0000f,0.7071f],right_rotation:[0f,0f,0f,1f],translation:[1.9500f,0.7400f,0.2950f],scale:[0.0700f,0.0600f,0.5000f]}}',
 'summon block_display ~ ~ ~ {Tags:["dom"],block_state:{Name:"minecraft:red_concrete"},transformation:{left_rotation:[0.0000f,-0.7071f,0.0000f,0.7071f],right_rotation:[0f,0f,0f,1f],translation:[1.5150f,0.5300f,0.2950f],scale:[0.0700f,0.2200f,0.0700f]}}',
 'summon block_display ~ ~ ~ {Tags:["dom"],block_state:{Name:"minecraft:red_concrete"},transformation:{left_rotation:[0.0000f,0.0000f,0.0000f,1.0000f],right_rotation:[0f,0f,0f,1f],translation:[-0.3100f,0.4900f,-1.9900f],scale:[0.6200f,0.0600f,0.5800f]}}',
 'summon block_display ~ ~ ~ {Tags:["dom"],block_state:{Name:"minecraft:red_concrete"},transformation:{left_rotation:[0.0000f,0.0000f,0.0000f,1.0000f],right_rotation:[0f,0f,0f,1f],translation:[-0.3235f,0.0000f,-1.9920f],scale:[0.0800f,0.5000f,0.0800f]}}',
 'summon block_display ~ ~ ~ {Tags:["dom"],block_state:{Name:"minecraft:red_concrete"},transformation:{left_rotation:[0.0000f,0.0000f,0.0000f,1.0000f],right_rotation:[0f,0f,0f,1f],translation:[-0.3235f,0.0000f,-1.4880f],scale:[0.0800f,0.5000f,0.0800f]}}',
 'summon block_display ~ ~ ~ {Tags:["dom"],block_state:{Name:"minecraft:red_concrete"},transformation:{left_rotation:[0.0000f,0.0000f,0.0000f,1.0000f],right_rotation:[0f,0f,0f,1f],translation:[0.2435f,0.0000f,-1.9920f],scale:[0.0800f,0.5000f,0.0800f]}}',
 'summon block_display ~ ~ ~ {Tags:["dom"],block_state:{Name:"minecraft:red_concrete"},transformation:{left_rotation:[0.0000f,0.0000f,0.0000f,1.0000f],right_rotation:[0f,0f,0f,1f],translation:[0.2435f,0.0000f,-1.4880f],scale:[0.0800f,0.5000f,0.0800f]}}',
 'summon block_display ~ ~ ~ {Tags:["dom"],block_state:{Name:"minecraft:red_concrete"},transformation:{left_rotation:[-0.0698f,0.0000f,0.0000f,0.9976f],right_rotation:[0f,0f,0f,1f],translation:[-0.3300f,0.9557f,-2.0563f],scale:[0.6600f,0.1200f,0.0700f]}}',
 'summon block_display ~ ~ ~ {Tags:["dom"],block_state:{Name:"minecraft:red_concrete"},transformation:{left_rotation:[-0.0698f,0.0000f,0.0000f,0.9976f],right_rotation:[0f,0f,0f,1f],translation:[-0.3400f,0.5276f,-2.0099f],scale:[0.0800f,0.5000f,0.0700f]}}',
 'summon block_display ~ ~ ~ {Tags:["dom"],block_state:{Name:"minecraft:red_concrete"},transformation:{left_rotation:[-0.0698f,0.0000f,0.0000f,0.9976f],right_rotation:[0f,0f,0f,1f],translation:[0.2600f,0.5276f,-2.0099f],scale:[0.0800f,0.5000f,0.0700f]}}',
 'summon block_display ~ ~ ~ {Tags:["dom"],block_state:{Name:"minecraft:red_concrete"},transformation:{left_rotation:[-0.0698f,0.0000f,0.0000f,0.9976f],right_rotation:[0f,0f,0f,1f],translation:[-0.1750f,0.5585f,-2.0069f],scale:[0.0500f,0.4000f,0.0500f]}}',
 'summon block_display ~ ~ ~ {Tags:["dom"],block_state:{Name:"minecraft:red_concrete"},transformation:{left_rotation:[-0.0698f,0.0000f,0.0000f,0.9976f],right_rotation:[0f,0f,0f,1f],translation:[-0.0750f,0.5585f,-2.0069f],scale:[0.0500f,0.4000f,0.0500f]}}',
 'summon block_display ~ ~ ~ {Tags:["dom"],block_state:{Name:"minecraft:red_concrete"},transformation:{left_rotation:[-0.0698f,0.0000f,0.0000f,0.9976f],right_rotation:[0f,0f,0f,1f],translation:[0.0250f,0.5585f,-2.0069f],scale:[0.0500f,0.4000f,0.0500f]}}',
 'summon block_display ~ ~ ~ {Tags:["dom"],block_state:{Name:"minecraft:red_concrete"},transformation:{left_rotation:[-0.0698f,0.0000f,0.0000f,0.9976f],right_rotation:[0f,0f,0f,1f],translation:[0.1250f,0.5585f,-2.0069f],scale:[0.0500f,0.4000f,0.0500f]}}',
 'summon block_display ~ ~ ~ {Tags:["dom"],block_state:{Name:"minecraft:red_concrete"},transformation:{left_rotation:[0.0000f,0.0000f,0.0000f,1.0000f],right_rotation:[0f,0f,0f,1f],translation:[-0.3650f,0.7400f,-1.9500f],scale:[0.0700f,0.0600f,0.5000f]}}',
 'summon block_display ~ ~ ~ {Tags:["dom"],block_state:{Name:"minecraft:red_concrete"},transformation:{left_rotation:[0.0000f,0.0000f,0.0000f,1.0000f],right_rotation:[0f,0f,0f,1f],translation:[-0.3650f,0.5300f,-1.5150f],scale:[0.0700f,0.2200f,0.0700f]}}',
 'summon block_display ~ ~ ~ {Tags:["dom"],block_state:{Name:"minecraft:red_concrete"},transformation:{left_rotation:[0.0000f,0.0000f,0.0000f,1.0000f],right_rotation:[0f,0f,0f,1f],translation:[0.2950f,0.7400f,-1.9500f],scale:[0.0700f,0.0600f,0.5000f]}}',
 'summon block_display ~ ~ ~ {Tags:["dom"],block_state:{Name:"minecraft:red_concrete"},transformation:{left_rotation:[0.0000f,0.0000f,0.0000f,1.0000f],right_rotation:[0f,0f,0f,1f],translation:[0.2950f,0.5300f,-1.5150f],scale:[0.0700f,0.2200f,0.0700f]}}',
 'summon block_display ~ ~ ~ {Tags:["dom"],block_state:{Name:"minecraft:red_concrete"},transformation:{left_rotation:[0.0000f,0.7071f,0.0000f,0.7071f],right_rotation:[0f,0f,0f,1f],translation:[-1.9900f,0.4900f,0.3100f],scale:[0.6200f,0.0600f,0.5800f]}}',
 'summon block_display ~ ~ ~ {Tags:["dom"],block_state:{Name:"minecraft:red_concrete"},transformation:{left_rotation:[0.0000f,0.7071f,0.0000f,0.7071f],right_rotation:[0f,0f,0f,1f],translation:[-1.9920f,0.0000f,0.3235f],scale:[0.0800f,0.5000f,0.0800f]}}',
 'summon block_display ~ ~ ~ {Tags:["dom"],block_state:{Name:"minecraft:red_concrete"},transformation:{left_rotation:[0.0000f,0.7071f,0.0000f,0.7071f],right_rotation:[0f,0f,0f,1f],translation:[-1.4880f,0.0000f,0.3235f],scale:[0.0800f,0.5000f,0.0800f]}}',
 'summon block_display ~ ~ ~ {Tags:["dom"],block_state:{Name:"minecraft:red_concrete"},transformation:{left_rotation:[0.0000f,0.7071f,0.0000f,0.7071f],right_rotation:[0f,0f,0f,1f],translation:[-1.9920f,0.0000f,-0.2435f],scale:[0.0800f,0.5000f,0.0800f]}}',
 'summon block_display ~ ~ ~ {Tags:["dom"],block_state:{Name:"minecraft:red_concrete"},transformation:{left_rotation:[0.0000f,0.7071f,0.0000f,0.7071f],right_rotation:[0f,0f,0f,1f],translation:[-1.4880f,0.0000f,-0.2435f],scale:[0.0800f,0.5000f,0.0800f]}}',
 'summon block_display ~ ~ ~ {Tags:["dom"],block_state:{Name:"minecraft:red_concrete"},transformation:{left_rotation:[-0.0493f,0.7054f,0.0493f,0.7054f],right_rotation:[0f,0f,0f,1f],translation:[-2.0563f,0.9557f,0.3300f],scale:[0.6600f,0.1200f,0.0700f]}}',
 'summon block_display ~ ~ ~ {Tags:["dom"],block_state:{Name:"minecraft:red_concrete"},transformation:{left_rotation:[-0.0493f,0.7054f,0.0493f,0.7054f],right_rotation:[0f,0f,0f,1f],translation:[-2.0099f,0.5276f,0.3400f],scale:[0.0800f,0.5000f,0.0700f]}}',
 'summon block_display ~ ~ ~ {Tags:["dom"],block_state:{Name:"minecraft:red_concrete"},transformation:{left_rotation:[-0.0493f,0.7054f,0.0493f,0.7054f],right_rotation:[0f,0f,0f,1f],translation:[-2.0099f,0.5276f,-0.2600f],scale:[0.0800f,0.5000f,0.0700f]}}',
 'summon block_display ~ ~ ~ {Tags:["dom"],block_state:{Name:"minecraft:red_concrete"},transformation:{left_rotation:[-0.0493f,0.7054f,0.0493f,0.7054f],right_rotation:[0f,0f,0f,1f],translation:[-2.0069f,0.5585f,0.1750f],scale:[0.0500f,0.4000f,0.0500f]}}',
 'summon block_display ~ ~ ~ {Tags:["dom"],block_state:{Name:"minecraft:red_concrete"},transformation:{left_rotation:[-0.0493f,0.7054f,0.0493f,0.7054f],right_rotation:[0f,0f,0f,1f],translation:[-2.0069f,0.5585f,0.0750f],scale:[0.0500f,0.4000f,0.0500f]}}',
 'summon block_display ~ ~ ~ {Tags:["dom"],block_state:{Name:"minecraft:red_concrete"},transformation:{left_rotation:[-0.0493f,0.7054f,0.0493f,0.7054f],right_rotation:[0f,0f,0f,1f],translation:[-2.0069f,0.5585f,-0.0250f],scale:[0.0500f,0.4000f,0.0500f]}}',
 'summon block_display ~ ~ ~ {Tags:["dom"],block_state:{Name:"minecraft:red_concrete"},transformation:{left_rotation:[-0.0493f,0.7054f,0.0493f,0.7054f],right_rotation:[0f,0f,0f,1f],translation:[-2.0069f,0.5585f,-0.1250f],scale:[0.0500f,0.4000f,0.0500f]}}',
 'summon block_display ~ ~ ~ {Tags:["dom"],block_state:{Name:"minecraft:red_concrete"},transformation:{left_rotation:[0.0000f,0.7071f,0.0000f,0.7071f],right_rotation:[0f,0f,0f,1f],translation:[-1.9500f,0.7400f,0.3650f],scale:[0.0700f,0.0600f,0.5000f]}}',
 'summon block_display ~ ~ ~ {Tags:["dom"],block_state:{Name:"minecraft:red_concrete"},transformation:{left_rotation:[0.0000f,0.7071f,0.0000f,0.7071f],right_rotation:[0f,0f,0f,1f],translation:[-1.5150f,0.5300f,0.3650f],scale:[0.0700f,0.2200f,0.0700f]}}',
 'summon block_display ~ ~ ~ {Tags:["dom"],block_state:{Name:"minecraft:red_concrete"},transformation:{left_rotation:[0.0000f,0.7071f,0.0000f,0.7071f],right_rotation:[0f,0f,0f,1f],translation:[-1.9500f,0.7400f,-0.2950f],scale:[0.0700f,0.0600f,0.5000f]}}',
 'summon block_display ~ ~ ~ {Tags:["dom"],block_state:{Name:"minecraft:red_concrete"},transformation:{left_rotation:[0.0000f,0.7071f,0.0000f,0.7071f],right_rotation:[0f,0f,0f,1f],translation:[-1.5150f,0.5300f,-0.2950f],scale:[0.0700f,0.2200f,0.0700f]}}',
 'summon interaction ~ ~0.82 ~ {Tags:["dom","dom_i","dom_centro"],width:1.69f,height:0.12f}',
 *[l for n,(x,z,yaw) in enumerate([(0,1.7,180),(1.7,0,90),(0,-1.7,0),(-1.7,0,-90)],1) for l in [

   f'summon armor_stand ~{x} ~0.3 ~{z} {{Tags:["dom","dom_asiento","s{n}"],Invisible:1b,Marker:1b,NoGravity:1b,Rotation:[{yaw}f,0f]}}',
   f'summon interaction ~{x} ~ ~{z} {{Tags:["dom","dom_i","dom_silla","s{n}"],width:0.9f,height:1.0f}}']],
 'summon interaction ~ ~0.92 ~ {Tags:["dom","dom_i","dom_punta","pR"],width:0.3f,height:0.15f}',
 'summon interaction ~ ~0.92 ~ {Tags:["dom","dom_i","dom_punta","pL"],width:0.3f,height:0.15f}',
 'tp @e[tag=dom_punta] ~ ~-50 ~',
 f'{S} set #estado dom 1', f'{S} set #prueba dom 0',
 f'{S} reset * dom_silla', f'{S} set Pareja\\u00201-3 dom_pts 0')
f('mesa/quitar',
 'function engrasamelaland:domino/limpiar_mano',
 'kill @e[tag=dom]', f'{S} reset * dom_silla', f'{S} set #estado dom 0',
 'bossbar set engrasamelaland:dom visible false')
# fix sidebar names (spaces not allowed in score holder) -> use simple names
F['mesa/armar']=F['mesa/armar'].replace(f'{S} set Pareja\\u00201-3 dom_pts 0\n','')
# ---------- clics ----------
f('click',
 'tag @s add dom_yo',
 *[f'execute if entity @e[tag=dom_hit,tag=dom_silla,tag=s{n}] run function engrasamelaland:domino/sentar {{n:{n}}}' for n in range(1,5)],
 'execute if entity @e[tag=dom_hit,tag=dom_centro] run function engrasamelaland:domino/centro',
 'execute if entity @e[tag=dom_hit,tag=pR] run function engrasamelaland:domino/jugar {lado:"r"}',
 'execute if entity @e[tag=dom_hit,tag=pL] run function engrasamelaland:domino/jugar {lado:"l"}',
 'tag @s remove dom_yo')
f('tick',
 'execute as @e[type=interaction,tag=dom_i] if data entity @s interaction run function engrasamelaland:domino/toque',
 'execute as @e[type=interaction,tag=dom_i] if data entity @s attack run function engrasamelaland:domino/golpe')
f('toque',
 'tag @s add dom_hit',
 'execute on target run function engrasamelaland:domino/click',
 'data remove entity @s interaction',
 'tag @s remove dom_hit')
f('golpe',
 'execute on attacker if entity @s[gamemode=creative] run function engrasamelaland:domino/mesa/borrar',
 'execute if entity @s run data remove entity @s attack')
f('mesa/borrar',
 'function engrasamelaland:domino/mesa/quitar',
 'tellraw @s {"text":"Mesa de dominó eliminada.","color":"gray"}')
f('sentar',
 f'$execute if entity @a[tag=!dom_yo,scores={{dom_silla=$(n)}}] run return run tellraw @s {{"text":"Esa silla está ocupada.","color":"gray"}}',
 f'$execute if score #estado dom matches 2 if score @s dom_silla matches 1.. unless score @s dom_silla matches $(n) run return run tellraw @s {{"text":"No puedes cambiar de silla en medio de la partida.","color":"gray"}}',
 f'execute if score #estado dom matches 2 unless score @s dom_silla matches 1.. run return run tellraw @s {{"text":"Hay una partida en curso. Espera a que termine.","color":"gray"}}',
 f'$scoreboard players set @s dom_silla $(n)',
 'ride @s dismount',
 '$ride @s mount @e[type=armor_stand,tag=dom_asiento,tag=s$(n),limit=1]')
f('centro',
 # empezar partida
 'execute if score #estado dom matches 1 run return run function engrasamelaland:domino/empezar',
 # siguiente mano
 'execute if score #estado dom matches 3 run return run function engrasamelaland:domino/nueva_mano',
 # salida
 'execute if score #estado dom matches 2 if score #fichas dom matches 0 run return run function engrasamelaland:domino/jugar {lado:"c"}')
f('empezar',
 f'execute store result score #n dom if entity @a[scores={{dom_silla=1..4}}]',
 f'execute if score #n dom matches ..3 unless entity @s[tag=dom_admin] run return run tellraw @s [{{"text":"Faltan jugadores: hay ","color":"gray"}},{{"score":{{"name":"#n","objective":"dom"}}}},{{"text":" de 4 sentados."}}]',
 f'execute if score #n dom matches ..3 run {S} set #prueba dom 1',
 f'execute if score #prueba dom matches 1 run tag @s add dom_tester',
 f'execute if score #prueba dom matches 1 run tellraw @s {{"text":"Modo prueba: te tocan las 4 manos. Cada ficha dice de qué silla es.","color":"aqua"}}',
 f'{S} set Sillas_1-3 dom_pts 0', f'{S} set Sillas_2-4 dom_pts 0',
 'scoreboard objectives setdisplay sidebar dom_pts',
 f'{S} set #primera dom 1',
 'function engrasamelaland:domino/nueva_mano')
f('admin','# Para probar solo: /function engrasamelaland:domino/admin  y luego toca el tapete','tag @s add dom_admin','tellraw @s {"text":"Modo prueba activado para ti: puedes empezar sin 4 jugadores.","color":"aqua"}')
f('limpiar_mano',
 'clear @a *[custom_data~{dom:{}}]',
 'kill @e[tag=dom_ficha]',
 'kill @e[type=item,nbt={Item:{components:{"minecraft:custom_data":{dom:{}}}}}]',
 'execute as @e[tag=dom_mesa,limit=1] at @s run tp @e[tag=dom_punta] ~ ~-50 ~')
# ---------- repartir ----------
deck=[{"a":a,"b":b,"c":1000+a*10+b} for a in range(7) for b in range(a,7)]
f('nueva_mano',
 'function engrasamelaland:domino/limpiar_mano',
 'data modify storage engrasamelaland:dom mazo set value '+json.dumps(deck).replace('"a"','a').replace('"b"','b').replace('"c"','c'),
 f'{S} set #k dom 0',
 'function engrasamelaland:domino/repartir_bucle',
 f'{S} set #fichas dom 0', f'{S} set #pases dom 0',
 f'execute if score #primera dom matches 1 run {S} operation #turno dom = #seis dom',
 f'execute if score #primera dom matches 0 run {S} operation #turno dom = #lider dom',
 f'{S} set #estado dom 2',
 'bossbar set engrasamelaland:dom visible true',
 'bossbar set engrasamelaland:dom players @a[scores={dom_silla=1..4}]',
 'bossbar set engrasamelaland:dom players @a[tag=dom_tester]',
 'execute if score #prueba dom matches 0 run bossbar set engrasamelaland:dom players @a[scores={dom_silla=1..4}]',
 'function engrasamelaland:domino/mostrar_turno',
 'execute if score #primera dom matches 1 run tellraw @a[scores={dom_silla=1..4}] {"text":"Primera mano: sale el doble seis. Tócalo en el tapete.","color":"yellow"}',
 'execute if score #primera dom matches 0 run tellraw @a[scores={dom_silla=1..4}] {"text":"Sale el que ganó la mano. Pon cualquier ficha tocando el tapete.","color":"yellow"}')
f('repartir_bucle',
 f'execute store result storage engrasamelaland:dom r.max int 1 run {S} get #k dom',
 # max = 27-k
 f'{S} set #m dom 27', f'{S} operation #m dom -= #k dom',
 'execute store result storage engrasamelaland:dom r.max int 1 run scoreboard players get #m dom',
 'execute if score #m dom matches 0 run data modify storage engrasamelaland:dom r.i set value 0',
 'execute if score #m dom matches 0 run function engrasamelaland:domino/sacar2 with storage engrasamelaland:dom r',
 'execute if score #m dom matches 1.. run function engrasamelaland:domino/sacar with storage engrasamelaland:dom r',
 f'{S} add #k dom 1',
 'execute if score #k dom matches ..27 run function engrasamelaland:domino/repartir_bucle')
f('sacar',
 '$execute store result storage engrasamelaland:dom r.i int 1 run random value 0..$(max)',
 'function engrasamelaland:domino/sacar2 with storage engrasamelaland:dom r')
f('sacar2',
 '$data modify storage engrasamelaland:dom f set from storage engrasamelaland:dom mazo[$(i)]',
 '$data remove storage engrasamelaland:dom mazo[$(i)]',
 # silla = k%4 +1
 f'{S} operation #s dom = #k dom', f'{S} operation #s dom %= #4 dom', f'{S} add #s dom 1',
 'execute store result storage engrasamelaland:dom f.s int 1 run scoreboard players get #s dom',
 f'execute if data storage engrasamelaland:dom f{{a:6,b:6}} run {S} operation #seis dom = #s dom',
 'execute if score #prueba dom matches 0 run function engrasamelaland:domino/dar with storage engrasamelaland:dom f',
 'execute if score #prueba dom matches 1 run function engrasamelaland:domino/dar_prueba with storage engrasamelaland:dom f')
f('dar',
 '$give @a[scores={dom_silla=$(s)},limit=1] paper[custom_model_data=$(c),custom_data={dom:{a:$(a),b:$(b),s:$(s)}},item_name=\'"$(a) | $(b)"\',max_stack_size=1] 1')
f('dar_prueba',
 '$give @a[tag=dom_tester,limit=1] paper[custom_model_data=$(c),custom_data={dom:{a:$(a),b:$(b),s:$(s)}},item_name=\'"$(a) | $(b)  (silla $(s))"\',max_stack_size=1] 1')
# ---------- turno ----------
f('mostrar_turno',
 'execute store result storage engrasamelaland:dom t.n int 1 run scoreboard players get #turno dom',
 'function engrasamelaland:domino/mostrar_turno2 with storage engrasamelaland:dom t')
f('mostrar_turno2',
 '$bossbar set engrasamelaland:dom name [{"text":"Turno: silla $(n)  ","color":"yellow"},{"selector":"@a[scores={dom_silla=$(n)}]","color":"white"}]',
 '$execute as @a[scores={dom_silla=$(n)}] at @s run playsound minecraft:block.note_block.hat master @s ~ ~ ~ 1 1.4')
# ---------- jugar ----------
f('jugar',
 'execute unless score #estado dom matches 2 run return 0',
 'execute unless items entity @s weapon.mainhand *[custom_data~{dom:{}}] run return run tellraw @s {"text":"Agarra una ficha en la mano y toca dónde la quieres poner.","color":"gray"}',
 f'execute store result score #a dom run data get entity @s SelectedItem.components."minecraft:custom_data".dom.a',
 f'execute store result score #b dom run data get entity @s SelectedItem.components."minecraft:custom_data".dom.b',
 f'execute store result score #fs dom run data get entity @s SelectedItem.components."minecraft:custom_data".dom.s',
 f'execute unless score #fs dom = #turno dom run return run tellraw @s {{"text":"No es tu turno (o esa ficha no es de la silla que juega).","color":"gray"}}',
 '$function engrasamelaland:domino/jugar_$(lado)')
f('jugar_c',
 'execute unless score #fichas dom matches 0 run return 0',
 'execute if score #primera dom matches 1 unless score #a dom matches 6 run return run tellraw @s {"text":"La primera mano sale con el doble seis.","color":"gray"}',
 'execute if score #primera dom matches 1 unless score #b dom matches 6 run return run tellraw @s {"text":"La primera mano sale con el doble seis.","color":"gray"}',
 # centro
 f'{S} set #x dom 0', f'{S} set #z dom 0',
 f'{S} set #dbl dom 0', 'execute if score #a dom = #b dom run scoreboard players set #dbl dom 1',
 # yaw: fila este-oeste; normal: b hacia el este (270); doble: atravesada (0)
 f'execute if score #dbl dom matches 0 run {S} set #yaw dom 270',
 f'execute if score #dbl dom matches 1 run {S} set #yaw dom 0',
 'function engrasamelaland:domino/poner',
 f'{S} operation #R dom = #b dom', f'{S} operation #L dom = #a dom',
 # cursores: medio largo 210 normal, 110 doble
 f'{S} set #hl dom 116', f'execute if score #dbl dom matches 1 run {S} set #hl dom 60',
 f'{S} operation #cxR dom = #hl dom', f'{S} set #czR dom 0', f'{S} set #dR dom 0',
 f'{S} set #cxL dom 0', f'{S} operation #cxL dom -= #hl dom', f'{S} set #czL dom 0', f'{S} set #dL dom 2',
 f'{S} set #lxR dom 0', f'{S} set #lzR dom 0', f'{S} operation #lhR dom = #hl dom', f'{S} operation #lwR dom = #dbl dom',
 f'{S} set #lxL dom 0', f'{S} set #lzL dom 0', f'{S} operation #lhL dom = #hl dom', f'{S} operation #lwL dom = #dbl dom',
 f'{S} set #primera dom 0',
 'function engrasamelaland:domino/despues')
# lado R y L comparten lógica con sufijo
for side in 'RL':
    t=1 if side=='R' else 1
    f(f'jugar_{side.lower()}',
      f'execute if score #fichas dom matches 0 run return 0',
      f'{S} set #ok dom 0', f'{S} set #cap dom 0',
      # capicúa: última ficha y pega en ambos lados distintos
      f'execute store result score #mias dom run clear @s *[custom_data~{{dom:{{}}}}] 0',
      f'execute if score #prueba dom matches 1 run function engrasamelaland:domino/contar_silla',
      f'execute if score #mias dom matches 1 unless score #L dom = #R dom run function engrasamelaland:domino/ver_capicua',
      f'{S} operation #e dom = #{side} dom',
      # a pega: frente = b ; b pega: frente = a
      f'execute if score #a dom = #e dom run {S} set #ok dom 1',
      f'execute if score #ok dom matches 0 if score #b dom = #e dom run {S} set #ok dom 2',
      f'execute if score #ok dom matches 0 run return run tellraw @s {{"text":"Esa ficha no pega en esa punta.","color":"gray"}}',
      f'{S} set #dbl dom 0', 'execute if score #a dom = #b dom run scoreboard players set #dbl dom 1',
      f'execute if score #ok dom matches 1 run {S} operation #{side} dom = #b dom',
      f'execute if score #ok dom matches 2 run {S} operation #{side} dom = #a dom',
      f'function engrasamelaland:domino/avanzar_{side.lower()}',
      'function engrasamelaland:domino/poner',
      'function engrasamelaland:domino/despues')
    o='L' if side=='R' else 'R'
    # avanzar: calcula centro (#x,#z) y yaw, actualiza cursor
    f(f'avanzar_{side.lower()}',
      f'{S} set #hl dom 116', f'execute if score #dbl dom matches 1 run {S} set #hl dom 60',
      # posición tentativa = cursor + dir*hl ; si se pasa del borde, dobla
      f'{S} operation #d dom = #d{side} dom',
      f'{S} operation #cx dom = #cx{side} dom', f'{S} operation #cz dom = #cz{side} dom',
      'function engrasamelaland:domino/mover_hl2',
      f'{S} set #giro dom 0',
      f'execute if score #px dom matches 600.. run {S} set #giro dom 1',
      f'execute if score #px dom matches ..-600 run {S} set #giro dom 1',
      f'execute if score #pz dom matches 600.. run {S} set #giro dom 1',
      f'execute if score #pz dom matches ..-600 run {S} set #giro dom 1',
      f'execute if score #giro dom matches 1 run function engrasamelaland:domino/girar_{side.lower()}',
      # centro = cursor + dir*hl
      f'{S} operation #d dom = #d{side} dom',
      f'{S} operation #cx dom = #cx{side} dom', f'{S} operation #cz dom = #cz{side} dom',
      'function engrasamelaland:domino/mover_hl',
      f'{S} operation #x dom = #cx dom', f'{S} operation #z dom = #cz dom',
      f'{S} operation #lx{side} dom = #cx dom', f'{S} operation #lz{side} dom = #cz dom',
      f'{S} operation #lh{side} dom = #hl dom', f'{S} operation #lw{side} dom = #dbl dom',
      'function engrasamelaland:domino/mover_hl',
      f'{S} operation #cx{side} dom = #cx dom', f'{S} operation #cz{side} dom = #cz dom',
      # yaw: frente hacia dir. yawb = [270,0,90,180][d]; si frente es a (ok=2) +180; doble +90
      f'execute if score #d dom matches 0 run {S} set #yaw dom 270',
      f'execute if score #d dom matches 1 run {S} set #yaw dom 0',
      f'execute if score #d dom matches 2 run {S} set #yaw dom 90',
      f'execute if score #d dom matches 3 run {S} set #yaw dom 180',
      f'execute if score #ok dom matches 2 run {S} add #yaw dom 180',
      f'execute if score #dbl dom matches 1 run {S} add #yaw dom 90')
    # girar: dir+1 ; nuevo cursor desde la última ficha: centro_ult + olddir*(lh-100) + newdir*(ancho_ult+10)
    f(f'girar_{side.lower()}',
      f'{S} operation #d dom = #d{side} dom',
      f'{S} operation #cx dom = #lx{side} dom', f'{S} operation #cz dom = #lz{side} dom',
      f'{S} operation #hl2 dom = #lh{side} dom', f'{S} remove #hl2 dom 100',
      'function engrasamelaland:domino/mover_n',
      f'{S} add #d{side} dom 1', f'execute if score #d{side} dom matches 4 run {S} set #d{side} dom 0',
      f'{S} operation #d dom = #d{side} dom',
      f'{S} set #hl2 dom 60', f'execute if score #lw{side} dom matches 1 run {S} set #hl2 dom 120',
      'function engrasamelaland:domino/mover_n',
      f'{S} operation #cx{side} dom = #cx dom', f'{S} operation #cz{side} dom = #cz dom')
# mover helpers: cx,cz += dir(d)*n
def mover(name,var,out=None):
    lines=[]
    tx= out[0] if out else '#cx'; tz= out[1] if out else '#cz'
    if out: lines+= [f'{S} operation {tx} dom = #cx dom', f'{S} operation {tz} dom = #cz dom']
    lines+=[f'execute if score #d dom matches 0 run {S} operation {tx} dom += {var} dom',
            f'execute if score #d dom matches 1 run {S} operation {tz} dom += {var} dom',
            f'execute if score #d dom matches 2 run {S} operation {tx} dom -= {var} dom',
            f'execute if score #d dom matches 3 run {S} operation {tz} dom -= {var} dom']
    f(name,*lines)
mover('mover_hl','#hl')
mover('mover_n','#hl2')
# tentativa: borde de la ficha = cursor + dir*2*hl
f('mover_hl2', f'{S} operation #hl2 dom = #hl dom', f'{S} operation #hl2 dom *= #2 dom',
  f'{S} operation #px dom = #cx dom', f'{S} operation #pz dom = #cz dom',
  f'execute if score #d dom matches 0 run {S} operation #px dom += #hl2 dom',
  f'execute if score #d dom matches 1 run {S} operation #pz dom += #hl2 dom',
  f'execute if score #d dom matches 2 run {S} operation #px dom -= #hl2 dom',
  f'execute if score #d dom matches 3 run {S} operation #pz dom -= #hl2 dom')
# poner ficha (item_display) en #x,#z con #yaw
f('poner',
 'execute store result storage engrasamelaland:dom p.x double 0.001 run scoreboard players get #x dom',
 'execute store result storage engrasamelaland:dom p.z double 0.001 run scoreboard players get #z dom',
 'execute store result storage engrasamelaland:dom p.yaw float 1 run scoreboard players get #yaw dom',
 'execute store result storage engrasamelaland:dom p.a int 1 run scoreboard players get #a dom',
 'execute store result storage engrasamelaland:dom p.b int 1 run scoreboard players get #b dom',
 'item replace entity @s weapon.mainhand with air',
 'execute as @e[tag=dom_mesa,limit=1] at @s run function engrasamelaland:domino/poner2 with storage engrasamelaland:dom p',
 'execute as @e[tag=dom_mesa,limit=1] at @s run playsound minecraft:block.wood.place master @a ~ ~ ~ 1 1.6',
 f'{S} add #fichas dom 1')
f('poner2',
 '$execute positioned ~$(x) ~0.92 ~$(z) run function engrasamelaland:domino/ficha/$(a)_$(b) {yaw:$(yaw)}')
W,L,H,P=0.11,0.22,0.04,0.021
def bdf(block,t,sc):
    fl=lambda v:'['+','.join(f'{x:.4f}f' for x in v)+']'
    return '$summon block_display ~ ~ ~ {Tags:["dom","dom_ficha"],Rotation:[$(yaw)f,0f],block_state:{Name:"minecraft:'+block+'"},transformation:{left_rotation:[0f,0f,0f,1f],right_rotation:[0f,0f,0f,1f],translation:'+fl(t)+',scale:'+fl(sc)+'}}'
PIPS={0:[],1:[(0,0)],2:[(-1,-1),(1,1)],3:[(-1,-1),(0,0),(1,1)],4:[(-1,-1),(1,-1),(-1,1),(1,1)],5:[(-1,-1),(1,-1),(0,0),(-1,1),(1,1)],6:[(-1,-1),(-1,0),(-1,1),(1,-1),(1,0),(1,1)]}
dd=W*0.3
for a in range(7):
    for b in range(a,7):
        ls=[bdf('white_concrete',[-W/2,0,-L/2],[W,H,L]),
            bdf('black_concrete',[-W*0.4,H,-0.003],[W*0.8,0.003,0.006])]
        for v,zc in ((a,-L/4),(b,L/4)):
            for (px,pz) in PIPS[v]:
                ls.append(bdf('black_concrete',[px*dd-P/2,H,zc+pz*dd-P/2],[P,0.003,P]))
        f(f'ficha/{a}_{b}',*ls)
# después de jugar: mover puntas, ver si ganó, pasar turno
f('despues',
 f'{S} set #pases dom 0',
 'function engrasamelaland:domino/mover_puntas',
 # ¿se quedó sin fichas la silla que jugó?
 f'{S} operation #ns dom = #turno dom',
 'function engrasamelaland:domino/contar_silla_n',
 'execute if score #cnt dom matches 0 run return run function engrasamelaland:domino/domino_gana',
 'function engrasamelaland:domino/siguiente')
f('mover_puntas',
 *[l for side in 'RL' for l in [
   f'{S} operation #d dom = #d{side} dom', f'{S} operation #cx dom = #cx{side} dom', f'{S} operation #cz dom = #cz{side} dom',
   f'{S} set #hl dom 84', 'function engrasamelaland:domino/mover_hl',
   f'execute store result storage engrasamelaland:dom q.x double 0.001 run scoreboard players get #cx dom',
   f'execute store result storage engrasamelaland:dom q.z double 0.001 run scoreboard players get #cz dom',
   f'data modify storage engrasamelaland:dom q.t set value "p{side}"',
   'execute as @e[tag=dom_mesa,limit=1] at @s run function engrasamelaland:domino/mover_punta with storage engrasamelaland:dom q']])
f('mover_punta',
 '$tp @e[type=interaction,tag=$(t)] ~$(x) ~0.92 ~$(z)')
# contar fichas de una silla (#ns) entre todos los jugadores -> #cnt
f('contar_silla_n',
 'execute store result storage engrasamelaland:dom cs.s int 1 run scoreboard players get #ns dom',
 'function engrasamelaland:domino/contar_silla_n2 with storage engrasamelaland:dom cs')
f('contar_silla_n2',
 f'{S} set #cnt dom 0',
 '$execute as @a store result score @s dom_tmp run clear @s *[custom_data~{dom:{s:$(s)}}] 0',
 f'{S} operation #cnt dom += @a dom_tmp')
f('contar_silla',
 f'{S} operation #ns dom = #turno dom','function engrasamelaland:domino/contar_silla_n', f'{S} operation #mias dom = #cnt dom')
f('ver_capicua',
 f'{S} set #c1 dom 0', f'{S} set #c2 dom 0',
 f'execute if score #a dom = #L dom run {S} set #c1 dom 1', f'execute if score #b dom = #L dom run {S} set #c1 dom 1',
 f'execute if score #a dom = #R dom run {S} set #c2 dom 1', f'execute if score #b dom = #R dom run {S} set #c2 dom 1',
 f'execute if score #c1 dom matches 1 if score #c2 dom matches 1 run {S} set #cap dom 1')
# ¿puede jugar la silla #ns?
f('puede',
 'execute store result storage engrasamelaland:dom pu.s int 1 run scoreboard players get #ns dom',
 'execute store result storage engrasamelaland:dom pu.l int 1 run scoreboard players get #L dom',
 'execute store result storage engrasamelaland:dom pu.r int 1 run scoreboard players get #R dom',
 'return run function engrasamelaland:domino/puede2 with storage engrasamelaland:dom pu')
f('puede2',
 *[f'$execute if entity @a[nbt={{Inventory:[{{components:{{"minecraft:custom_data":{{dom:{{s:$(s),{k}:$({v})}}}}}}}}]}}] run return 1' for k in 'ab' for v in 'lr'],
 'return 0')
f('siguiente',
 f'{S} add #turno dom 1', f'execute if score #turno dom matches 5 run {S} set #turno dom 1',
 f'{S} operation #ns dom = #turno dom',
 'execute store result score #pu dom run function engrasamelaland:domino/puede',
 'execute if score #pu dom matches 1 run return run function engrasamelaland:domino/mostrar_turno',
 f'{S} add #pases dom 1',
 'execute store result storage engrasamelaland:dom t.n int 1 run scoreboard players get #turno dom',
 'function engrasamelaland:domino/aviso_pase with storage engrasamelaland:dom t',
 'execute if score #pases dom matches 4.. run return run function engrasamelaland:domino/tranque',
 'function engrasamelaland:domino/siguiente')
f('aviso_pase',
 '$tellraw @a[scores={dom_silla=1..4}] [{"text":"Silla $(n) ","color":"gray"},{"selector":"@a[scores={dom_silla=$(n)}]","color":"gray"},{"text":" pasó.","color":"gray"}]')
# puntos: suma de pips de la silla #ns -> #sum
pip_lines=[]
for k in 'ab':
    for v in range(1,7):
        pip_lines+= [f'$execute as @a store result score @s dom_tmp run clear @s *[custom_data~{{dom:{{s:$(s),{k}:{v}}}}}] 0',
                     f'scoreboard players set #t dom 0', f'scoreboard players operation #t dom += @a dom_tmp',
                     f'scoreboard players set #v dom {v}', f'scoreboard players operation #t dom *= #v dom',
                     f'scoreboard players operation #sum dom += #t dom']
f('pips_silla', 'execute store result storage engrasamelaland:dom ps.s int 1 run scoreboard players get #ns dom','scoreboard players set #sum dom 0','function engrasamelaland:domino/pips_silla2 with storage engrasamelaland:dom ps')
f('pips_silla2',*pip_lines)
f('pips_todos',
 f'{S} set #p1 dom 0',
 *[l for n in range(1,5) for l in [f'{S} set #ns dom {n}','function engrasamelaland:domino/pips_silla',f'{S} operation #p{n} dom = #sum dom']],
 f'{S} operation #tot dom = #p1 dom', f'{S} operation #tot dom += #p2 dom', f'{S} operation #tot dom += #p3 dom', f'{S} operation #tot dom += #p4 dom',
 f'{S} operation #pA dom = #p1 dom', f'{S} operation #pA dom += #p3 dom',
 f'{S} operation #pB dom = #p2 dom', f'{S} operation #pB dom += #p4 dom')
f('domino_gana',
 'function engrasamelaland:domino/pips_todos',
 f'execute if score #cap dom matches 1 run {S} add #tot dom 25',
 f'{S} operation #lider dom = #turno dom',
 f'execute if score #turno dom matches 1 run {S} operation Sillas_1-3 dom_pts += #tot dom',
 f'execute if score #turno dom matches 3 run {S} operation Sillas_1-3 dom_pts += #tot dom',
 f'execute if score #turno dom matches 2 run {S} operation Sillas_2-4 dom_pts += #tot dom',
 f'execute if score #turno dom matches 4 run {S} operation Sillas_2-4 dom_pts += #tot dom',
 'execute store result storage engrasamelaland:dom g.n int 1 run scoreboard players get #turno dom',
 'execute store result storage engrasamelaland:dom g.p int 1 run scoreboard players get #tot dom',
 'function engrasamelaland:domino/resultado with storage engrasamelaland:dom g',
 'execute if score #cap dom matches 1 run function engrasamelaland:domino/anuncio {texto:"¡CAPICÚA!"}',
 'execute if score #cap dom matches 0 run function engrasamelaland:domino/anuncio {texto:"¡DOMINÓ!"}',
 'function engrasamelaland:domino/fin_mano')
f('anuncio',
 '$title @a[scores={dom_silla=1..4}] title {"text":"$(texto)","font":"engrasamelaland:anuncio"}',
 '$title @a[tag=dom_tester] title {"text":"$(texto)","font":"engrasamelaland:anuncio"}',
 'execute as @a[scores={dom_silla=1..4}] at @s run playsound minecraft:ui.toast.challenge_complete master @s ~ ~ ~ 1 1')
f('resultado',
 '$tellraw @a[scores={dom_silla=1..4}] [{"text":"Silla $(n) ","color":"yellow"},{"selector":"@a[scores={dom_silla=$(n)}]"},{"text":" se pegó: +$(p) puntos para su pareja.","color":"yellow"}]',
 '$title @a[scores={dom_silla=1..4}] subtitle {"text":"+$(p) puntos","color":"white"}')
f('tranque',
 'function engrasamelaland:domino/pips_todos',
 'function engrasamelaland:domino/anuncio {texto:"¡TRANQUE!"}',
 f'execute if score #pA dom < #pB dom run {S} operation Sillas_1-3 dom_pts += #tot dom',
 f'execute if score #pB dom < #pA dom run {S} operation Sillas_2-4 dom_pts += #tot dom',
 f'execute if score #pA dom < #pB dom run {S} set #lider dom 1',
 f'execute if score #pB dom < #pA dom run {S} set #lider dom 2',
 'execute store result storage engrasamelaland:dom g.a int 1 run scoreboard players get #pA dom',
 'execute store result storage engrasamelaland:dom g.b int 1 run scoreboard players get #pB dom',
 'execute store result storage engrasamelaland:dom g.p int 1 run scoreboard players get #tot dom',
 'function engrasamelaland:domino/resultado_tranque with storage engrasamelaland:dom g',
 'function engrasamelaland:domino/fin_mano')
f('resultado_tranque',
 '$tellraw @a[scores={dom_silla=1..4}] {"text":"Tranque. Pareja A (sillas 1 y 3) tiene $(a), pareja B (2 y 4) tiene $(b). Gana la que tenga menos y se lleva $(p). Si empatan, nadie suma.","color":"yellow"}')
f('fin_mano',
 f'{S} set #estado dom 3',
 'bossbar set engrasamelaland:dom name {"text":"Mano terminada: toquen el tapete para la siguiente","color":"yellow"}',
 f'execute if score Sillas_1-3 dom_pts >= #meta dom run return run function engrasamelaland:domino/ganan {{p:"A",s:"1 y 3"}}',
 f'execute if score Sillas_2-4 dom_pts >= #meta dom run return run function engrasamelaland:domino/ganan {{p:"B",s:"2 y 4"}}')
f('ganan',
 '$title @a[scores={dom_silla=1..4}] subtitle {"text":"Gana la pareja $(p) (sillas $(s))","color":"white"}',
 'function engrasamelaland:domino/anuncio {texto:"¡PARTIDA!"}',
 f'{S} set #estado dom 1', f'{S} set #primera dom 1',
 'bossbar set engrasamelaland:dom name {"text":"Partida terminada: toquen el tapete para otra","color":"yellow"}')
f('meta','# Uso: /function engrasamelaland:domino/meta {puntos:200}  (100, 120, 150 o 200)','$scoreboard players set #meta dom $(puntos)','$tellraw @s {"text":"La partida ahora es a $(puntos).","color":"yellow"}')
exec(open('overrides.py').read())
# write
for name,body in F.items():
    p=f'{B}/{name}.mcfunction'; os.makedirs(os.path.dirname(p),exist_ok=True); open(p,'w').write(body)
os.makedirs('dp/data/minecraft/tags/function',exist_ok=True)
json.dump({"values":["engrasamelaland:domino/load"]},open('dp/data/minecraft/tags/function/load.json','w'))
json.dump({"values":["engrasamelaland:domino/tick"]},open('dp/data/minecraft/tags/function/tick.json','w'))
json.dump({"pack":{"pack_format":48,"description":"Engrasamelaland - mesa de dominó"}},open('dp/pack.mcmeta','w'))
print(len(F),'funciones')
