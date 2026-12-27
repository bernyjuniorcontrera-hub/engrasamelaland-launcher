import json, math
from PIL import Image
import random
random.seed(3)
TW,TH=128,64
# hueso: (nombre, padre, pivote, [cubos (origen, tamaño, material)])
B=[
 ('root',None,[0,0,0],[]),
 ('leg_l','root',[2.5,4,0],[([1, 1, -1.5], [3, 3, 4], 'piel'), ([0.5, 0, -3.5], [4, 1, 4], 'piel_osc'), ([0.6, 0, -6.4], [3.8, 0.3, 3], 'membrana'), ([0, 0, -6.6], [1, 0.6, 3.3], 'piel_osc'), ([2, 0, -7.6], [1, 0.6, 4.2], 'piel_osc'), ([4, 0, -6.6], [1, 0.6, 3.3], 'piel_osc'), ([-0.25, 0, -7.4], [1.5, 0.9, 1], 'yema'), ([1.75, 0, -8.4], [1.5, 0.9, 1], 'yema'), ([3.75, 0, -7.4], [1.5, 0.9, 1], 'yema')]),
 ('leg_r','root',[-2.5,4,0],[([-4, 1, -1.5], [3, 3, 4], 'piel'), ([-4.5, 0, -3.5], [4, 1, 4], 'piel_osc'), ([-4.3999999999999995, 0, -6.4], [3.8, 0.3, 3], 'membrana'), ([-1, 0, -6.6], [1, 0.6, 3.3], 'piel_osc'), ([-3, 0, -7.6], [1, 0.6, 4.2], 'piel_osc'), ([-5, 0, -6.6], [1, 0.6, 3.3], 'piel_osc'), ([-1.25, 0, -7.4], [1.5, 0.9, 1], 'yema'), ([-3.25, 0, -8.4], [1.5, 0.9, 1], 'yema'), ([-5.25, 0, -7.4], [1.5, 0.9, 1], 'yema')]),
 ('body','root',[0,4,0],[([-5,5,-4],[10,8,8],'tunica'),([-5.5,4,-4.5],[11,2,9],'oro'),([-3,6,-4.6],[6,5,1],'barriga'),([-5.2,8.5,-4.3],[10.4,1,8.6],'faja')]),
 ('arm_l','body',[5,12,0],[([5,7.5,-1.5],[3,5,3],'tunica'),([5.1,6,-1.4],[2.8,1.5,2.8],'piel')]),
 ('arm_r','body',[-5,12,0],[([-8,7.5,-1.5],[3,5,3],'tunica'),([-8.2,5,-1.7],[3.4,2.6,3.4],'piel')]),
 ('item_r','arm_r',[-6.5,5.2,0],[]),
 ('item_l','arm_l',[6.5,6,0],[]),
 ('pipe','arm_r',[-6.5,6.3,0],[([-6.5,6.5,-0.5],[3,1,1],'pipa'),([-7.7,7.2,-1.2],[2.4,3,2.4],'pipa'),([-7.4,10.2,-0.9],[1.8,0.3,1.8],'brasa')]),
 ('staff','body',[-6.5,8.63,-4.02],[([-7,0,-4.52],[1,18,1],'madera'),([-7.5,18,-5.02],[2,2,2],'luz'),([-8,17.5,-5.52],[3,1,3],'oro')]),
 ('pipe_mouth','head',[-4,13,-5],[([-4.3,12.8,-7],[0.6,0.5,2],'pipa'),([-4.8,12.6,-8.6],[1.6,2,1.6],'pipa'),([-4.6,14.6,-8.4],[1.2,0.3,1.2],'brasa')]),
 ('head','body',[0,13,0],[([-6,13,-5],[12,5,10],'piel'),([-5.5,12.5,-5.2],[11,1.5,9],'barriga'),([-6.5,13.5,-3],[1,3,5],'piel_osc'),([5.5,13.5,-3],[1,3,5],'piel_osc'),([-1.6,16.4,-5.2],[0.6,0.5,0.4],'fosa'),([1,16.4,-5.2],[0.6,0.5,0.4],'fosa')]),
 ('eye_l','head',[3.5,18,-2.5],[([0.5,17,-5],[6,5,5],'piel'),([1,17.5,-5.4],[5,4,1],'iris')]),
 ('pupil_l','eye_l',[3.5,19.5,-5.6],[([2,19,-5.8],[3,1,1],'pupila')]),
 ('brow_l','eye_l',[3.5,22.4,-4.6],[([0.5,22,-5.5],[6,1,2],'ceja')]),
 ('eye_r','head',[-3.5,18,-2.5],[([-6.5,17,-5],[6,5,5],'piel'),([-6,17.5,-5.4],[5,4,1],'iris')]),
 ('pupil_r','eye_r',[-3.5,19.5,-5.6],[([-5,19,-5.8],[3,1,1],'pupila')]),
 ('brow_r','eye_r',[-3.5,22.4,-4.6],[([-6.5,22,-5.5],[6,1,2],'ceja')]),
 ('beard','head',[0,13,-5.6],[([-2,9,-6.3],[4,4,1],'ceja'),([-1,7.5,-6.4],[2,1.5,1],'ceja')]),
]
COL={'piel':(230,188,56),'piel_osc':(204,146,44),'tunica':(46,70,122),'oro':(214,166,42),'barriga':(240,228,190),'faja':(107,74,42),
     'madera':(110,78,44),'luz':(255,214,90),'ojo':(238,236,226),'pupila':(20,20,24),'ceja':(234,234,224),'fosa':(150,96,38),'pipa':(92,56,34),'brasa':(232,120,40),'iris':(208,150,52),'membrana':(236,204,98),'yema':(246,224,142)}

# rampas: [luz, base, sombra, sombra fuerte]; la luz tira a amarillo-lima claro y la sombra a naranja/marrón (o a morado en el azul)
RAMPA={'piel':[(248,222,112),(230,188,56),(204,146,44),(150,96,38)],
       'piel_osc':[(230,188,56),(204,146,44),(170,112,38),(128,80,34)],
       'membrana':[(246,224,142),(236,204,98),(214,170,70),(170,120,50)],
       'yema':[(252,240,180),(246,224,142),(226,196,104),(190,150,70)],
       'barriga':[(250,242,212),(240,228,190),(218,198,152),(184,160,120)],
       'tunica':[(80,114,172),(52,78,140),(40,56,112),(34,40,88)],
       'oro':[(248,216,104),(214,166,42),(172,116,32),(130,82,30)],
       'faja':[(142,102,60),(112,76,44),(84,54,34),(62,40,28)],
       'madera':[(140,102,60),(110,78,44),(84,58,34),(62,42,26)],
       'luz':[(255,240,170),(255,214,90),(240,180,60),(220,150,40)],
       'ojo':[(246,244,236),(238,236,226),(210,210,204),(170,170,168)],
       'pupila':[(40,40,46),(20,20,24),(12,12,16),(6,6,8)],
       'iris':[(240,198,92),(208,150,52),(164,102,36),(96,60,28)],
       'pipa':[(122,78,46),(92,56,34),(66,40,26),(46,28,18)],
       'brasa':[(255,196,90),(232,120,40),(150,60,30),(60,40,36)],
       'fosa':[(170,112,38),(150,96,38),(128,80,34),(110,70,30)],
       'ceja':[(246,246,238),(234,234,224),(206,208,202),(170,172,170)]}
def rgba(c): return tuple(c)+(255,)
def verruga(a,b,sx,sy):
    # verrugas en racimos fijos (no al azar): el píxel de arriba con luz y el de abajo en sombra, como un bulto
    for (vx,vy) in ((2,1),(6,3),(9,1),(4,5),(10,6),(1,7),(7,8)):
        if vx<sx and vy+1<sy:
            if (a,b)==(vx,vy): return 0
            if (a,b)==(vx,vy+1): return 2
    return None
def pintar(m,hueso,cara,a,b,cw,ch):
    R=RAMPA[m]
    if m=='piel':
        if cara in('top','north','east','west','south') and cw>=6 and ch>=3:
            k=verruga(a,b,cw,ch)
            if k is not None: return rgba(R[k])
        if hueso=='head' and cara=='top' and cw>=10 and a in (cw//2-1,cw//2): return rgba(R[2])   # raya del lomo
        return rgba(R[1])
    if m=='piel_osc':
        if hueso.startswith('leg') and cara=='top' and cw>=3 and a in (1,cw-2) and ch>=3: return rgba(R[2])   # nudillos
        return rgba(R[1])
    if m=='tunica':
        if cara=='north' and a in (0,cw-1): return rgba(R[2])     # ribete azul oscuro, igual que los pliegues de atrás
        if cara in('north','south','east','west') and ch>=4 and a%3==2: return rgba(R[2])   # pliegues de la tela
        if cara=='top': return rgba(R[0])
        return rgba(R[1])
    if m=='oro':
        if cara in('north','south','east','west') and a%4==1 and b==0: return rgba(R[0])   # brillo del metal
        if cara in('north','south','east','west') and b==ch-1: return rgba(R[2])
        return rgba(R[1])
    if m=='faja':
        if cara=='north' and cw>=8 and abs(a-cw//2)<=1: return rgba(RAMPA['oro'][1] if b==0 or abs(a-cw//2)==1 else R[2])  # hebilla
        return rgba(R[1])
    if m=='madera':
        if cara in('north','south','east','west') and (b*3+a)%5==0: return rgba(R[2])   # veta
        return rgba(R[1])
    if m=='barriga':
        if cara=='north' and ch>=3 and b%2==1 and 0<a<cw-1: return rgba(R[2]) if (a+b)%4==0 else rgba(R[1])   # pliegues de la papada
        return rgba(R[1])
    if m=='pupila':
        if cara=='north' and a==0 and b==0 and ch>=2: return rgba(RAMPA['ojo'][0])   # brillo del ojo
        return rgba(R[1])
    if m=='iris':
        # iris de sapo dorado-cobrizo: párpado de piel arriba, borde oscuro, brillo arriba a la izquierda y vetas
        if cara=='north':
            if b==0: return rgba(RAMPA['piel'][2])                     # párpado
            if (a in (0,cw-1)) and b==ch-1: return rgba(R[3])          # esquinas de abajo, borde fino
            if a in (0,cw-1) or b==ch-1: return rgba(R[2])             # borde cobrizo
            if a==1 and b==1: return rgba(R[0])                        # brillo dorado
            return rgba(R[1])
        return rgba(RAMPA['piel'][1])
    if m=='ojo':
        if cara=='north' and b==0: return rgba(RAMPA['piel'][2])    # párpado
        return rgba(R[1])
    if m=='ceja':
        if cara in('north','top') and a%2==0: return rgba(R[0])
        if cara in('north',) and b==ch-1: return rgba(R[2])
        return rgba(R[1])
    if m=='pipa':
        if cara=='top' and cw>=2: return rgba(R[3])                 # boca de la cazoleta, oscura
        if cara in('north','south','east','west') and b==0: return rgba(R[0])
        return rgba(R[1])
    if m=='brasa':
        return rgba(R[0] if (a+b)%2==0 else R[1])
    if m=='membrana':
        return rgba(R[1] if a%2==0 else R[2])     # dedos de la membrana
    return rgba(R[1])
# empaquetar UVs (box uv): ancho 2d+2w, alto d+h (redondeado hacia arriba)
cubos=[]
for name,parent,piv,cs in B:
    for o,s,m in cs: cubos.append([name,o,s,m])
def ceil(x): return int(math.ceil(x-1e-6))
x=y=fila=0; uv={}
orden=sorted(range(len(cubos)),key=lambda i:-(ceil(cubos[i][2][2])+ceil(cubos[i][2][1])))
for i in orden:
    w,h,d=[ceil(max(v,1)) for v in cubos[i][2]]
    W,H=2*d+2*w, d+h
    if x+W>TW: x=0; y+=fila; fila=0
    uv[i]=(x,y); x+=W; fila=max(fila,H)
assert y+fila<=TH, ('textura llena',y+fila)
# pintar textura
img=Image.new('RGBA',(TW,TH),(0,0,0,0)); P=img.load()
def tono(c,f): return tuple(max(0,min(255,int(v*f))) for v in c)+(255,)
for i,(name,o,s,m) in enumerate(cubos):
    w,h,d=[ceil(max(v,1)) for v in s]; u,v=uv[i]; base=COL[m]
    caras={'top':(u+d,v,w,d,1.15),'bottom':(u+d+w,v,w,d,0.7),'east':(u,v+d,d,h,0.85),'north':(u+d,v+d,w,h,1.0),'west':(u+d+w,v+d,d,h,0.85),'south':(u+2*d+w,v+d,w,h,0.8)}
    # textura pintada a mano por reglas (sin ruido): cada material con 2-3 tonos desplazados; el cel shade lo pone el shader
    for cara,(cx,cy,cw,ch,f) in caras.items():
        for a in range(cw):
            for b in range(ch):
                P[cx+a,cy+b]=pintar(m,name,cara,a,b,cw,ch)
    if name=='head' and o==[-6,13,-5]:  # boca ancha de sapo al frente, abajo, con comisuras hacia arriba
        cx,cy=u+d,v+d
        for a in range(1,w-1): P[cx+a,cy+h-1]=RAMPA['piel'][3]
        P[cx+1,cy+h-2]=RAMPA['piel'][3]; P[cx+w-2,cy+h-2]=RAMPA['piel'][3]
img.save('engrasaman.png')
# geo.json (bedrock 1.12)
bones=[]
for name,parent,piv,cs in B:
    b={'name':name,'pivot':piv}
    if parent: b['parent']=parent
    cl=[]
    for o,s,m in cs:
        i=next(j for j,c in enumerate(cubos) if c[0]==name and c[1]==o)
        cl.append({'origin':o,'size':s,'uv':list(uv[i])})
    if cl: b['cubes']=cl
    bones.append(b)
geo={'format_version':'1.12.0','minecraft:geometry':[{'description':{'identifier':'geometry.engrasaman','texture_width':TW,'texture_height':TH,
     'visible_bounds_width':3,'visible_bounds_height':3,'visible_bounds_offset':[0,1.5,0]},'bones':bones}]}
json.dump(geo,open('engrasaman.geo.json','w'),indent=1)
# vista previa en vóxeles (2 vóxeles por px para suavizar)
import itertools
VOX=[]
NAME={'piel':'yellow_concrete','piel_osc':'orange_terracotta','tunica':'blue_concrete','oro':'yellow_concrete','barriga':'white_terracotta','faja':'brown_concrete',
      'madera':'spruce_planks','luz':'glowstone','ojo':'white_concrete','pupila':'black_concrete','ceja':'snow_block','fosa':'brown_concrete','pipa':'dark_oak_planks','brasa':'orange_concrete','iris':'orange_concrete','membrana':'lime_terracotta','yema':'lime_wool'}
S=2
occ={}
for name,o,s,m in cubos:
    for X in range(int(o[0]*S),int((o[0]+s[0])*S)):
        for Y in range(int(o[1]*S),int((o[1]+s[1])*S)):
            for Z in range(int(o[2]*S),int((o[2]+s[2])*S)):
                occ[(X,Y,Z)]=NAME[m]   # lo último pinta encima
for (X,Y,Z),n in occ.items(): VOX.append([-X,Y,Z,'minecraft:'+n])
json.dump(VOX,open('vox.json','w'))
print('cubos',len(cubos),'textura usada hasta y',y+fila)
