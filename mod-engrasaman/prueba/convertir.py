"""Pasa el modelo de Engrasaman (huesos de modelo.py, formato bedrock) a un proyecto de Customizable Player Models."""
import json, random, zipfile, copy, sys, importlib.util
sys.argv=['modelo.py']
src=open('modelo.py').read()
ns={}
exec(src, ns)                       # genera engrasaman.png y deja B, cubos, uv
B, cubos, uv = ns['B'], ns['cubos'], ns['uv']
random.seed(7)
ej=json.load(open('/tmp/cpmex/a/config.json'))
plantilla=copy.deepcopy(ej['elements'][0]['children'][0])   # un cubo de ejemplo, para tener todos los campos
for k in ('children',): plantilla.pop(k,None)

def v(x,y,z): return {'x':float(x),'y':float(y),'z':float(z)}
def jav(p): return (p[0], 24-p[1], p[2])          # punto bedrock (y arriba desde los pies) -> java (y abajo desde el cuello)

PIV={b[0]:b[2] for b in B}; PADRE={b[0]:b[1] for b in B}
# a qué parte del jugador va cada hueso de la rana
RAIZ={'leg_l':'left_leg','leg_r':'right_leg','body':'body','arm_l':'left_arm','arm_r':'right_arm','head':'head'}
VANILLA={'head':(0,0,0),'body':(0,0,0),'right_arm':(-5,2,0),'left_arm':(5,2,0),'right_leg':(-1.9,12,0),'left_leg':(1.9,12,0)}
FUERA={'staff','item_r','item_l'}                 # sin bastón; la pipa de la mano va en el brazo y la de la boca escondida

def elemento(nombre,pos,off,size,u=0,vv=0,tex=False):
    e=copy.deepcopy(plantilla)
    e.update(name=nombre,pos=v(*pos),offset=v(*off),size=v(*size),u=u,v=vv,texture=tex,rotation=v(0,0,0),storeID=random.getrandbits(62),show=True,hidden=False)
    e['children']=[]
    return e

def hueso(nombre):
    pj=jav(PIV[nombre])
    hijos=[]
    for i,(bn,o,s,m) in enumerate(cubos):
        if bn!=nombre: continue
        mn=(o[0],24-(o[1]+s[1]),o[2])
        off=(mn[0]-pj[0],mn[1]-pj[1],mn[2]-pj[2])
        u,vv=uv[i]
        hijos.append(elemento(f'{nombre}_{m}_{len(hijos)}',(0,0,0),off,s,u,vv,True))
    for b in B:
        if b[1]==nombre and b[0] not in FUERA:
            hj=hueso(b[0]); cj=jav(PIV[b[0]])
            hj['pos']=v(cj[0]-pj[0],cj[1]-pj[1],cj[2]-pj[2])
            hijos.append(hj)
    e=elemento(nombre,(0,0,0),(0,0,0),(0,0,0))
    e['children']=hijos
    return e

cfg=copy.deepcopy(ej)
cfg['modelId']='bejota-engrasaman'
cfg['skinSize']={'x':128,'y':64}
cfg['skinType']='default'
cfg['textures']={'skin':{'customGridSize':False,'anim':[]}}
raices=[]
for rid in ['head','body','left_arm','right_arm','left_leg','right_leg']:
    base=next(copy.deepcopy(e) for e in ej['elements'] if e['id']==rid)
    hb=[k for k,r in RAIZ.items() if r==rid][0]
    pj=jav(PIV[hb]); vp=VANILLA[rid]
    base['pos']=v(pj[0]-vp[0],pj[1]-vp[1],pj[2]-vp[2])     # la articulación de la rana, no la del jugador
    base['show']=False                                       # esconder la parte de vanilla
    h=hueso(hb)
    # cuerpo: los huesos hijos que ya van en otra raíz (cabeza, brazos) no se repiten
    h['children']=[c for c in h['children'] if c['name'] not in RAIZ]
    base['children']=h['children']
    raices.append(base)
# brazo derecho: todo dentro de una pieza "brazo" levantada hacia la boca, con la pipa derecha en el puño
BRAZO_X=-105.0   # como en el modelo de GeckoLib: brazo levantado con la pipa en el puño
def buscar(e,n):
    for c in e.get('children',[]):
        if c.get('name')==n: return c
        r=buscar(c,n)
        if r: return r
rd=next(r for r in raices if r['id']=='right_arm')
brazo=elemento('brazo',(0,0,0),(0,0,0),(0,0,0)); brazo['rotation']=v(BRAZO_X,0,0)
brazo['children']=rd['children']; rd['children']=[brazo]
pipa=buscar(brazo,'pipe'); pipa['rotation']=v(-BRAZO_X,0,0)
# la boquilla de la pipa de la mano apunta hacia fuera (no hacia la cara), para que no parezca que la tiene en la boca
bq=buscar(pipa,'pipe_pipa_0'); bq['offset']['x']=-(bq['offset']['x']+bq['size']['x'])      # la pipa queda derecha aunque el brazo esté adelantado
boca=None
for r in raices:
    boca=boca or buscar(r,'pipe_mouth')
# la pipa de la boca solo con algo en la mano. En CPM esconder una pieza no esconde sus hijas: se esconden las hijas también
boca['show']=False
for c in boca['children']: c['show']=False
# tambaleo al caminar: el cuerpo y la cabeza van dentro de una pieza de balanceo que se mece de lado a lado
def envolver(rid, nombre):
    r=next(x for x in raices if x['id']==rid)
    g=elemento(nombre,(0,0,0),(0,0,0),(0,0,0)); g['children']=r['children']; r['children']=[g]
    return g
def anim_balanceo(dur, grados, bote):
    def comp(e,rz,py): return {'color':'0','pos':v(0,py,0),'rotation':v(0,0,rz),'show':True,'scale':v(1,1,1),'storeID':e['storeID']}
    fr=[]
    for rz,py in ((0,0),(grados,-bote),(0,0),(-grados,-bote)):
        fr.append({'components':[comp(torso_bal,rz,py),comp(cabeza_bal,rz*0.8,py)]})
    return {'duration':dur,'layerDefault':0.0,'frames':fr,'interpolator':'poly_loop','loop':True,'name':'','layerControlled':True,
            'isProperty':False,'priority':0,'command':False,'additive':True,'order':0}

# dónde se dibujan los objetos de las manos: el juego baja 10 px desde este punto, así que va 10 px por encima del puño
def mano(slot, x, y):
    e=elemento('item_'+slot,(x,y,0),(0,0,0),(0,0,0)); e['itemRenderer']=slot; e['texture']=False
    return e
puno_d=(-6.5-(-5)) ; puno_i=(6.5-5)
brazo['children'].append(mano('right_hand', puno_d+1.0, (24-6.3-12)-10))      # puño derecho: centro a 5,7 px del hombro
li=next(r for r in raices if r['id']=='left_arm')
li['children'].append(mano('left_hand', puno_i-1.0, (24-6.75-12)-10))         # mano izquierda: a 5,25 px del hombro

def anim_holding():
    comp=lambda e,rot,show: {'color':'0','pos':v(0,0,0),'rotation':v(*rot),'show':show,'scale':v(1,1,1),'storeID':e['storeID']}
    return {'duration':1000,'layerDefault':0.0,'frames':[{'components':[comp(brazo,(-BRAZO_X,0,0),True),comp(pipa,(0,0,0),False),comp(boca,(0,0,0),True)]
               +[comp(c,(0,0,0),False) for c in pipa['children']]+[comp(c,(0,0,0),True) for c in boca['children']]}],
            'interpolator':'poly_loop','loop':False,'name':'','layerControlled':True,'isProperty':False,'priority':0,'command':False,'additive':True,'order':0}

# armadura: se dejan las partes de armadura del ejemplo, sin cubos (vanilla la dibuja sobre las partes movidas)
arm=[copy.deepcopy(e) for e in ej['elements'] if e['id'].startswith('armor_')]
for a in arm: a['children']=[]
cfg['elements']=raices+arm
# tamaño de la rana: 1,4 bloques de alto, ojos a 1,2 (necesita /cpm scaling en el servidor)
cfg['scalingEx']['hitbox_height']=0.78; cfg['scalingEx']['eye_height']=0.74
with zipfile.ZipFile('cpm/Engrasaman.cpmproject','w',zipfile.ZIP_DEFLATED) as z:
    z.writestr('config.json',json.dumps(cfg,indent=1))
    z.write('engrasaman.png','skin.png')
    z.writestr('description.json',json.dumps({'name':'Engrasaman','desc':'La rana sabia de Villa Engrasa','cam':json.load(open('/tmp/cpmex/a/description.json'))['cam']}))
    z.writestr('animations/v_holding_right__engrasaman.json',json.dumps(anim_holding(),indent=1))
    z.writestr('anim_enc.json',open('/tmp/cpmex/a/anim_enc.json').read())
print('ok', sum(1 for _ in cubos))
