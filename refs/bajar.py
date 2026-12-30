# Baja mods de Modrinth (DEDsafío de fans + mods del pack con armaduras/escudos/accesorios) y saca sus texturas de items
import json, urllib.request, zipfile, io, os, re, sys
API = 'https://api.modrinth.com/v2'
def get(u):
    r = urllib.request.Request(u, headers={'User-Agent': 'bejota-studios/refs (engrasamelaland)'})
    return urllib.request.urlopen(r, timeout=60).read()
proyectos = set(sys.argv[1:])
# todo lo que salga buscando "dedsafio"
for q in ['dedsafio', 'dedsafío', 'dedsafio 4', 'dedsafio 3', 'dedsafio 2', 'dedsafio fan', 'nutritotem', 'deditas']:
    d = json.loads(get(f'{API}/search?query={urllib.parse.quote(q)}&limit=50&facets=' + urllib.parse.quote('[["project_type:mod","project_type:resourcepack"]]')))
    for h in d['hits']: proyectos.add(h['slug'])
print('proyectos', sorted(proyectos), flush=True)
os.makedirs('salida', exist_ok=True); lista = []
for slug in sorted(proyectos):
    try:
        vs = json.loads(get(f'{API}/project/{slug}/version'))
        if not vs: continue
        # preferir 1.21.1, si no la última
        v = next((x for x in vs if '1.21.1' in x['game_versions']), vs[0])
        f = next((x for x in v['files'] if x.get('primary')), v['files'][0])
        z = zipfile.ZipFile(io.BytesIO(get(f['url'])))
        n = 0
        for name in z.namelist():
            if (re.search(r'textures/(item|items|particle|particles|misc|gui|entity|mob_effect)/.*\.png$', name) or re.search(r'(particles/.*\.json|sounds\.json|\.ogg|\.mcmeta)$', name)) and 'programmer' not in name:
                dst = os.path.join('salida', slug, name.split('textures/')[1] if 'textures/' in name else name.split('assets/')[-1])
                os.makedirs(os.path.dirname(dst), exist_ok=True)
                open(dst, 'wb').write(z.read(name)); n += 1
        lista.append(f'{slug}\t{v["version_number"]}\t{n}')
        print(slug, v['version_number'], n, flush=True)
    except Exception as e:
        print('fallo', slug, e, flush=True)
open('salida/lista.txt', 'w').write('\n'.join(lista))
