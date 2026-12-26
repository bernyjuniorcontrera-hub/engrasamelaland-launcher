"""Descarga Minecraft + Fabric + mods para la versión del mod original y lo abre con la prueba de Fabric."""
import json, os, sys, urllib.request, zipfile, subprocess, hashlib, glob, shutil
VER = sys.argv[1]
BASE = os.path.abspath('mc'); LIB = os.path.join(BASE, 'libraries'); os.makedirs(LIB, exist_ok=True)
def get(url, dest):
    if os.path.exists(dest): return dest
    os.makedirs(os.path.dirname(dest), exist_ok=True)
    req = urllib.request.Request(url, headers={'User-Agent': 'bejota-prueba/1.0'})
    with urllib.request.urlopen(req) as r, open(dest + '.tmp', 'wb') as f: shutil.copyfileobj(r, f)
    os.replace(dest + '.tmp', dest); return dest
def js(url): return json.load(urllib.request.urlopen(urllib.request.Request(url, headers={'User-Agent': 'bejota-prueba/1.0'})))
man = js('https://piston-meta.mojang.com/mc/game/version_manifest_v2.json')
vj = js(next(v['url'] for v in man['versions'] if v['id'] == VER))
loader = js('https://meta.fabricmc.net/v2/versions/loader/' + VER)[0]['loader']['version']
fab = js(f'https://meta.fabricmc.net/v2/versions/loader/{VER}/{loader}/profile/json')
print('java', vj.get('javaVersion'), 'loader', loader)
def ok(rules):
    if not rules: return True
    res = False
    for r in rules:
        if 'os' in r and r['os'].get('name') not in (None, 'linux'): continue
        if 'features' in r: continue
        res = r['action'] == 'allow'
    return res
cp = []
for l in fab['libraries']:
    g, a, v = l['name'].split(':')[:3]
    path = f"{g.replace('.', '/')}/{a}/{v}/{a}-{v}.jar"
    cp.append(get(l.get('url', 'https://maven.fabricmc.net/') + path, os.path.join(LIB, path)))
fabnames = {':'.join(l['name'].split(':')[:2]) for l in fab['libraries']}
for l in vj['libraries']:
    if not ok(l.get('rules')): continue
    art = l.get('downloads', {}).get('artifact')
    if not art: continue
    if ':'.join(l['name'].split(':')[:2]) in fabnames: continue
    cp.append(get(art['url'], os.path.join(LIB, art['path'])))
client = get(vj['downloads']['client']['url'], os.path.join(BASE, 'versions', VER + '.jar'))
cp.append(client)
ai = vj['assetIndex']; idx = get(ai['url'], os.path.join(BASE, 'assets', 'indexes', ai['id'] + '.json'))
objs = json.load(open(idx))['objects']
for name, o in objs.items():
    if name.startswith(('minecraft/sounds/', 'minecraft/sounds.json', 'realms/')) or 'lang/' in name and not name.endswith('en_us.json'): continue
    h = o['hash']; get(f'https://resources.download.minecraft.net/{h[:2]}/{h}', os.path.join(BASE, 'assets', 'objects', h[:2], h))
game = os.path.abspath('juego'); mods = os.path.join(game, 'mods'); os.makedirs(mods, exist_ok=True)
def modrinth(slug):
    vs = js(f'https://api.modrinth.com/v2/project/{slug}/version?game_versions=%5B%22{VER}%22%5D&loaders=%5B%22fabric%22%5D')
    f = next(x for x in vs[0]['files'] if x['primary']) if vs[0]['files'] else None
    print(slug, vs[0]['version_number']); return get(f['url'], os.path.join(mods, f['filename']))
fapi = modrinth('fabric-api'); modrinth('not-enough-animations')
shutil.copy('dedsafio-player-animations-1.0.4.jar', mods)
# compilar el mod de prueba contra el juego, el loader y el módulo de gametest de Fabric API
gt = os.path.join(BASE, 'gametest'); os.makedirs(gt, exist_ok=True)
z = zipfile.ZipFile(fapi); mcp = []
for n in z.namelist():
    if n.startswith('META-INF/jars/') and 'api-base' in n:
        p = os.path.join(gt, os.path.basename(n)); open(p, 'wb').write(z.read(n)); mcp.append(p)
# el módulo de pruebas no viene dentro de fabric-api: se baja aparte del maven de Fabric
import re
fv = json.load(z.open('fabric.mod.json'))
modv = None
for n in z.namelist():
    if 'client-gametest' in n: modv = n
gtver = re.search(r'fabric-client-gametest-api-v1-version=([^\n]+)', urllib.request.urlopen(f'https://raw.githubusercontent.com/FabricMC/fabric-api/{VER}/gradle.properties').read().decode()).group(1).strip()
meta = urllib.request.urlopen('https://maven.fabricmc.net/net/fabricmc/fabric-api/fabric-client-gametest-api-v1/maven-metadata.xml').read().decode()
cands = [v for v in re.findall(r'<version>([^<]+)</version>', meta) if v.startswith(gtver + '+')]
print('gametest', gtver, cands)
gv = cands[-1]
gjar = get(f'https://maven.fabricmc.net/net/fabricmc/fabric-api/fabric-client-gametest-api-v1/{gv}/fabric-client-gametest-api-v1-{gv}.jar', os.path.join(mods, f'fabric-client-gametest-api-v1-{gv}.jar'))
mcp.append(gjar)
os.makedirs('clases', exist_ok=True)
subprocess.check_call(['javac', '-d', 'clases', '-cp', os.pathsep.join(cp + mcp), 'src/com/bejota/prueba/PruebaAgachar.java'])
with zipfile.ZipFile(os.path.join(mods, 'pruebaagachar.jar'), 'w') as o:
    o.write('fabric.mod.json', 'fabric.mod.json')
    for f in glob.glob('clases/**/*.class', recursive=True): o.write(f, os.path.relpath(f, 'clases'))
open(os.path.join(game, 'options.txt'), 'w').write('pauseOnLostFocus:false\nonboardAccessibility:false\ntutorialStep:none\n')
args = ['java', '-Xmx3G', '-Dfabric.client.gametest', '-Dfabric.client.gametest.disableJoinAsyncStackTraces',
        '-cp', os.pathsep.join(cp), fab['mainClass'],
        '--version', VER, '--gameDir', game, '--assetsDir', os.path.join(BASE, 'assets'), '--assetIndex', ai['id'],
        '--accessToken', '0', '--username', 'Prueba', '--uuid', '00000000000000000000000000000001', '--userType', 'legacy']
sys.exit(subprocess.call(args))
