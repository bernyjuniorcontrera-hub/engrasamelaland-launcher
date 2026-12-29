"""Saca de la versión oficial 1.21.1 de Minecraft (la de Mojang) las texturas de bloques que usa la escena."""
import json, os, urllib.request, zipfile, io
NEC = ['andesite','stone','tuff','coarse_dirt','grass_block_top','grass_block_side','dirt','spruce_log','spruce_log_top',
       'spruce_leaves','short_grass','fern','packed_mud','gravel']
man = json.load(urllib.request.urlopen('https://piston-meta.mojang.com/mc/game/version_manifest_v2.json'))
url = next(v['url'] for v in man['versions'] if v['id'] == '1.21.1')
jar = json.load(urllib.request.urlopen(url))['downloads']['client']['url']
z = zipfile.ZipFile(io.BytesIO(urllib.request.urlopen(jar).read()))
dst = os.path.join(os.path.dirname(os.path.abspath(__file__)), 'tex')
for n in NEC: open(os.path.join(dst, n + '.png'), 'wb').write(z.read(f'assets/minecraft/textures/block/{n}.png'))
print('texturas', len(NEC))
