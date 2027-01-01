"""Pasa la capa del boceto al mod: textura (y su parte que brilla) y MallaCapa.java con las piezas fijas."""

from capa import *
import sys;MC=sys.modules["capa"]
A='/home/claude/artefactos/mod-artefactos/src/main/';T=128
hoja=np.zeros((T,T,4));pos={};cx=cy=alto=0
def meter(t):
    global cx,cy,alto
    k=(t.shape,t.tobytes())
    if k in pos:return pos[k]
    h,w=t.shape[:2]
    if cx+w>T:cx,cy,alto=0,cy+alto,0
    assert cy+h<=T,'no cabe';hoja[cy:cy+h,cx:cx+w]=t;pos[k]=(cx,cy,w,h);cx+=w;alto=max(alto,h);return pos[k]
def forro(t):
    q=t.copy();q[...,:3]=OS[1];q[:,::3,:3]=OS[2];q[...,3]=(t[...,3]>0)*255;return q
sil=[]
def fijas(Q,p,centro,filas=3):
    o=[]
    for c,t in Q:
        u,v,w,h=meter(t);n=np.cross(c[1]-c[0],c[3]-c[0]);n/=np.linalg.norm(n);m=c.mean(0)
        if n@(m-np.array(centro))<0:n=-n
        trap=abs(np.linalg.norm(c[1]-c[0])-np.linalg.norm(c[2]-c[3]))>.05;k=max(1,h//filas) if trap else 1
        for i in range(k):
            a,b=i*h//k,(i+1)*h//k;L=lambda q:(c[0]+(c[3]-c[0])*q/h,c[1]+(c[2]-c[1])*q/h);(x0,x1),(x3,x2)=L(a),L(b)
            br=(t[a:b,:,3]==254).any();o.append([*(np.concatenate((x0,x1,x2,x3))-np.tile(p,4)),*n,u,v+a,u+w,v+b,1 if br else 0])
    return o
# piezas fijas: capucha (cabeza), cuello+broche (cuerpo) y la tela de cada brazo
cab=fijas(capucha(),(0,0,0),(0,-4,0))
def separa():
    """Cuello y brazos salen de capa(): se recogen interceptando mover()."""
    G=[];orig=MC.mover
    def esp(Q,R,p=(0,0,0)):G.append((list(Q),p));return orig(Q,R,p)
    MC.mover=esp;Q=MC.capa();MC.mover=orig;return G,Q
G,Q=separa();capu,bd,bi=G[0][0],G[1],G[2]
n=len(capu);cu=fijas(Q[n:n+5+5],(0,0,0),(0,0,0))
D=fijas(bd[0],(-5,2,0),(-6.4,4,0));I=fijas(bi[0],(5,2,0),(6.4,4,0))
# telas que se mueven: solo su sitio en la textura (fuera y forro)
R={}
for nom,t in dict(FRENTE_D=tela(5,18,11,'d',pliegue=5),FRENTE_I=tela(5,18,12,'i',pliegue=5),COSTADO=tela(7,18,21,pliegue=5),ESPALDA=tela(12,21,33,pliegue=5),ALA_D=tela(16,20,49,pliegue=5),ALA_I=tela(16,20,51,pliegue=5)).items():
    R[nom]=meter(t);R[nom+'_F']=meter(forro(t))
f=lambda x:('%.3f'%x).rstrip('0').rstrip('.')+'F'
arr=lambda n,L:'    static final float[] %s = {\n%s\n    };\n'%(n,',\n'.join('        '+', '.join(f(x) for x in q) for q in L))
j='package com.bejota.artefactos;\n\n/** Generado desde el boceto de la capa (exporta.py). Cada fila: 4 esquinas xyz, normal xyz, u0 v0 u1 v1 (en píxeles) y si lleva brasa. */\nfinal class MallaCapa {\n    private MallaCapa() {}\n    static final int FILA = 20;\n'
for nom,(u,v,w,h) in R.items():j+=f'    static final int[] {nom} = {{{u}, {v}, {w}, {h}}};\n'
j+=arr('CAPUCHA',cab)+arr('CUELLO',cu)+arr('BRAZO_D',D)+arr('BRAZO_I',I)+'}\n'
open(A+'java/com/bejota/artefactos/MallaCapa.java','w').write(j)
P=A+'resources/assets/artefactos/textures/entity/';luz=hoja.copy();luz[hoja[...,3]!=254]=0
for n_,h_ in(('capa_ceniza',hoja),('capa_ceniza_luz',luz)):
    z=np.clip(h_,0,255).astype('uint8');z[...,3]=(z[...,3]>0)*255;Image.fromarray(z).save(P+n_+'.png')
print(len(cab),len(cu),len(D),len(I),'alto usado',cy+alto)
