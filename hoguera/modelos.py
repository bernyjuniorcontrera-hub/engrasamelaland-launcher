"""Iconos del anuncio hechos como la hoguera: cajas 3D con texturas de Minecraft, misma luz y mismos cantos"""
import math,numpy as np
from functools import lru_cache
from PIL import Image
from hoguera import borde,OSC
BL='/tmp/ref/mc/assets/minecraft/textures/block/'
@lru_cache(None)
def T(n):
    if n.startswith('#'):                                  # color con grano, para lo que no tiene textura
        n,_,g=n.partition(':');c=np.array([int(n[i:i+2],16) for i in(1,3,5)],float);r=np.random.RandomState(sum(map(ord,n)));a=r.choice([-1,-.5,0,0,0,.5,1],(16,16))[...,None]*float(g or 9);return np.dstack([np.clip(c+a,0,255),np.full((16,16),255.)])
    n,_,t=n.partition('*');I=Image.open(BL+n+'.png').convert('RGBA');a=np.array(I.crop((0,0,16,16))).astype(float)
    if t:a[...,:3]=np.clip(a[...,:3]*np.array([float(q) for q in t.split(',')]),0,255)
    return a
def caja(x0,y0,z0,x1,y1,z1,tx,**f):
    """f: textura distinta por cara (up,south,...)"""
    return dict(a=(x0,y0,z0),b=(x1,y1,z1),t=tx,f=f,r=[])
def giro(L,eje,an,o=(0,0,0)):
    for e in L:e['r'].append((eje,an,o))
    return L
def rot(q,eje,an):
    an=math.radians(an);c,s=math.cos(an),math.sin(an);x,y,z=q[...,0],q[...,1],q[...,2]
    return np.stack([x*c+z*s,y,-x*s+z*c],-1) if eje=='y' else np.stack([x,y*c-z*s,y*s+z*c],-1) if eje=='x' else np.stack([x*c-y*s,x*s+y*c,z],-1)
CA=dict(north=(lambda a,b:((b[0],b[1],a[2]),(-1,0,0),(0,-1,0)),(0,0,-1)),south=(lambda a,b:((a[0],b[1],b[2]),(1,0,0),(0,-1,0)),(0,0,1)),west=(lambda a,b:((a[0],b[1],a[2]),(0,0,1),(0,-1,0)),(-1,0,0)),east=(lambda a,b:((b[0],b[1],b[2]),(0,0,-1),(0,-1,0)),(1,0,0)),up=(lambda a,b:((a[0],b[1],a[2]),(1,0,0),(0,0,1)),(0,1,0)),down=(lambda a,b:((a[0],a[1],b[2]),(1,0,0),(0,0,-1)),(0,-1,0)))
def render(L,S=9,pit=20,yaw=24,ss=2):
    S=S*ss;W=H=int(46*S);Z=np.full((H,W),1e9);C=np.zeros((H,W,4),'uint8')
    for e in L:
        a,b=np.array(e['a'],float),np.array(e['b'],float);dim=b-a;mn=min(dim)
        for n,(fn,nor) in CA.items():
            N=np.array(nor,float)
            for ej,an,o in e['r']:N=rot(N,ej,an)
            N=rot(rot(N,'y',yaw),'x',pit)
            if N[2]<=.01:continue
            o,u,v=(np.array(q,float) for q in fn(a,b));lu,lv=abs(u@dim),abs(v@dim)
            nu,nv=int(lu*S*1.6)+2,int(lv*S*1.6)+2;s,t=np.meshgrid((np.arange(nu)+.5)/nu,(np.arange(nv)+.5)/nv)
            Q=o+s[...,None]*u*lu+t[...,None]*v*lv
            for ej,an,oo in e['r']:oo=np.array(oo,float);Q=rot(Q-oo,ej,an)+oo
            Q=rot(rot(Q+np.array(e.get('tr',(0,0,0)),float),'y',yaw),'x',pit)
            tx=T(e['f'].get(n,e['t']));of=(int(abs(a[0]*3+a[1]*5+a[2]*7)))%16 if not e['f'].get('fijo') else 0
            col=tx[((t*lv).astype(int)+(0 if n!='up' else 0))%16,((s*lu).astype(int)+of)%16].copy()
            bor=np.minimum(np.minimum(s,1-s)*lu,np.minimum(t,1-t)*lv)*S/ss;gr=2.6 if min(lu,lv)>2.4 else 1.3
            M=np.array(nor,float)
            for ej,an,oo in e['r']:M=rot(M,ej,an)
            M=rot(M,'y',yaw);k=.80+.36*max(M[1],0)-.3*max(-M[1],0)+.19*M[2]-.10*M[0]
            k=k*np.where(bor<gr,1.2 if M[1]>.5 else .8,1)
            if e['f'].get('luz'):k=np.maximum(k,1.05)
            col[...,:3]=np.clip(col[...,:3]*np.asarray(k)[...,None]*np.array([1.05,1,.95]),0,255)
            X=(W/2+Q[...,0]*S).astype(int);Y=(H*.75-Q[...,1]*S).astype(int);D=-Q[...,2];ok=(X>=0)&(X<W)&(Y>=0)&(Y<H)&(col[...,3]>40)
            X,Y,D,c=X[ok],Y[ok],D[ok],col[ok];i=np.argsort(-D);X,Y,D,c=X[i],Y[i],D[i],c[i];m=D<Z[Y,X]-1e-6
            Z[Y[m],X[m]]=D[m];C[Y[m],X[m]]=c[m]
    I=Image.fromarray(C);I=I.crop(I.getbbox())
    return I.resize((I.width//ss,I.height//ss),Image.BOX)
CRE='#f4e6c2:6';TIN='#a8814f:5'
def yunque():
    an='anvil*1.0,1.03,1.2';L=[caja(-6,0,-5,6,3.5,5,an),caja(-4.5,3.5,-3.5,4.5,5,3.5,an),caja(-3,5,-2.3,3,9,2.3,an),caja(-9,9,-4.5,7,14,4.5,an,up='anvil*1.35,1.4,1.6'),caja(-12,10.6,-3,-9,13.6,3,an,up='anvil*1.35,1.4,1.6')]
    m=[caja(-1,-7,-1,1,10,1,'stripped_spruce_log*1.25,1.15,1'),caja(-1.3,-8,-1.3,1.3,-6,1.3,'red_wool'),caja(-5.5,8,-2.8,5.5,13,2.8,'iron_block*.86,.88,.95'),caja(-6.3,7.5,-3.2,-4.6,13.5,3.2,'iron_block*.7,.72,.8'),caja(4.6,7.5,-3.2,6.3,13.5,3.2,'iron_block*.7,.72,.8')]
    giro(m,'z',52);
    mueve(m,10.5,12.5,1)
    ch=[caja(x,y,z,x+1.3,y+1.3,z+1.3,'gold_block*1.1,1.05,.9',luz=1) for x,y,z in((-5,17,4),(-8,15.6,3),(3.6,15.2,5),(-2.5,19.5,4))]
    return render(L+m+ch,8,20,26)
def mueve(L,x,y,z):
    """traslada después de los giros"""
    for e in L:
        e['tr']=(x,y,z)
    return L

def lobo(libro=True):
    P='light_gray_wool*.62,.62,.72';PC='light_gray_wool*.92,.92,1';PO='gray_wool*.95,.95,1.15';L=[
    caja(-6.5,0,-4,6.5,11,4,P,up=PO),caja(-6.5,8.6,3.6,6.5,11.2,4.5,PO),                       # cabeza y frente
    caja(-1.2,5,4,1.2,11.3,4.9,PO),
    caja(-8.3,-.5,-2.5,-6.2,7.5,2.6,PC),caja(6.2,-.5,-2.5,8.3,7.5,2.6,PC),caja(-7.5,-2.2,-1.5,-5,1,3.4,PC),caja(5,-2.2,-1.5,7.5,1,3.4,PC),  # melenas
    caja(-3.2,1,4,3.2,5.6,10.5,PC,up=P),caja(-1.7,3.9,10.2,1.7,6,11.4,'#26202a:5'),            # hocico y nariz
    caja(-2.8,-2.6,3.8,2.8,-1,9.4,PC),caja(-2.4,-1.1,4,2.4,1.1,9,'#7c1c26:6'),caja(-1.3,-1,5,1.3,-.3,9.8,'#e0646c:6')]
    for x in(-2.9,-1,.3,2.0):L.append(caja(x,-.5,9.6,x+.9,1.1,10.45,'#fff8e6:3'))              # colmillos
    for x in(-2.6,1.7):L.append(caja(x,-1.1,8.6,x+.9,.5,9.35,'#fff8e6:3'))
    for s in(-1,1):
        q=lambda a,b:(min(s*a,s*b),max(s*a,s*b))
        x0,x1=q(1.7,5);L.append(caja(x0,5.9,3.9,x1,7.9,4.5,'#ffcf3a:6',luz=1));x0,x1=q(2.3,3.3);L.append(caja(x0,5.9,4.3,x1,7.6,4.75,'#2a1418:3'))
        x0,x1=q(1.2,5.8);c=[caja(x0,7.4,3.9,x1,8.9,5.3,PO)];giro(c,'z',s*16,(s*3.4,8,4));L+=c
        x0,x1=q(2.6,6.6);L+=giro([caja(x0,10.6,-1.6,x1,14.5,1,PO),caja(x0+.7,10.8,.9,x1-.7,13.9,1.25,'#c8707a:7'),caja(min(s*3.6,s*6),14.5,-1.3,max(s*3.6,s*6),16.4,.7,PO)],'z',-s*9,(s*4,11,0))
    if not libro:return render(L,9,10,19)
    for e in L:e['tr']=(0,6.2,.5)                          # el jefe sale del libro de su cuento
    hojas=[]
    for s,x,y,z,a in((-1,-9.5,8.5,1,28),(1,9.8,10,0,-24),(1,10.5,4.8,3,12)):hojas+=giro([caja(x-1.7,y,z,x+1.7,y+4,z+.35,CRE),caja(x-1.1,y+2.5,z+.3,x+1.1,y+3,z+.45,TIN),caja(x-1.1,y+1.2,z+.3,x+1.1,y+1.7,z+.45,TIN)],'z',a,(x,y+2,z))
    return render(_libro('red_wool*.95,.85,.85')+L+hojas,7.7,19,17)
def _libro(c):
    L=[]
    for s in(-1,1):
        q=lambda a,b:(min(s*a,s*b),max(s*a,s*b));x0,x1=q(0,11.4);g=[caja(x0,0,-7.2,x1,1,7.2,c)]
        for i,(an,y) in enumerate(((10.8,1),(10.5,1.7),(10.1,2.4))):x0,x1=q(0,an);g.append(caja(x0,y,-6.6,x1,y+.72,6.6,'#e8d5a6:7' if i%2 else CRE,up=CRE))
        for k in range(5):x0,x1=q(4.2,9);g.append(caja(x0,3.1,-4.8+k*2.3,x1 if k%2 else x1-.0,3.2,-4+k*2.3,TIN))
        for x,z in((10.2,6.2),(10.2,-7.4)):x0,x1=q(x-1,x+1.5);g.append(caja(x0,-.2,z,x1,1.3,z+1.4,'gold_block'))
        giro(g,'z',s*9);L+=g
    return L+[caja(-1,-.7,-7.3,1,.6,7.3,c)]
def caperuza():
    R_='red_wool*1.12,1,1';RO='red_wool*.82,.8,.85';L=_libro('blue_wool*1.15,1.2,1.25')
    f=[caja(-6.2,2.4,-4.2,6.2,4.6,4.2,R_),caja(-5.4,4.6,-3.7,5.4,7,3.7,R_),caja(-4.5,7,-3.2,4.5,9.2,3.2,R_),caja(-1.2,2.5,3.8,1.2,8.6,4.35,'white_wool'),caja(-5.6,2.5,3.9,-5,6.5,4.4,RO),caja(5,2.5,3.9,5.6,6.5,4.4,RO),
       caja(-4.6,9.2,-4,4.6,17,3.1,R_),caja(-3.7,17,-3.6,3.7,18.5,2.9,R_),caja(-2.3,18.5,-3.8,2.3,19.7,1,R_),caja(-1.2,19.3,-5,1.2,20.6,-1.6,R_),
       caja(-3.5,9.8,3,3.5,16.4,3.6,'#f6cba2:4'),                                            # cara
       caja(-4.6,9.2,3,-3.4,17,4.2,RO),caja(3.4,9.2,3,4.6,17,4.2,RO),caja(-4.4,16.2,3,4.4,17.7,4.2,RO),
       caja(-3.4,14.7,3.5,3.4,16.3,4,'#7c4822:8'),caja(-3.4,11.6,3.5,-2.5,15,3.95,'#7c4822:8'),caja(2.5,11.6,3.5,3.4,15,3.95,'#7c4822:8'),
       caja(-2,12.3,3.5,-.9,14.2,3.75,'#2c1a1a:2'),caja(.9,12.3,3.5,2,14.2,3.75,'#2c1a1a:2'),caja(-2.5,11.3,3.5,-1.6,12,3.7,'#ee9c8a:3'),caja(1.6,11.3,3.5,2.5,12,3.7,'#ee9c8a:3'),caja(-.7,10.9,3.5,.7,11.4,3.7,'#b4544c:2'),
       caja(-1.2,8.2,3.1,1.2,10,4.6,'gold_block')]
    c=[caja(6,3.6,1.4,10.2,6.4,5,'barrel_side*1.25,1.15,1'),caja(5.7,6.2,1.1,10.5,7,5.3,'white_wool'),caja(6.2,7,2.8,6.9,9.8,3.5,'stripped_spruce_log'),caja(9.3,7,2.8,10,9.8,3.5,'stripped_spruce_log'),caja(6.2,9.4,2.8,10,10.1,3.5,'stripped_spruce_log')]
    return render(L+f+c,8.1,22,10)
def papel(x,y,w,h,z,a=0):
    g=[caja(x,y,z,x+w,y+h,z+.35,CRE)];k=y+h-2
    while k>y+.6:g.append(caja(x+.8,k,z+.3,x+w-.8,k+.55,z+.45,TIN));k-=1.3
    g.append(caja(x+w/2-.6,y+h-1,z+.3,x+w/2+.6,y+h+.2,z+1.3,'red_concrete*1.3,1.2,1.2'));return giro(g,'z',a,(x+w/2,y+h,z))
def tablon():
    D='dark_oak_planks*1.3,1.25,1.2';L=[caja(-9,0,-1.2,-6.8,17,1,'spruce_log'),caja(6.8,0,-1.2,9,17,1,'spruce_log'),caja(-10,-.6,-2,-5.8,1.2,1.8,'cobblestone'),caja(5.8,-.6,-2,10,1.2,1.8,'cobblestone'),
    caja(-10,5,-.7,10,16,.9,'oak_planks'),caja(-10.8,4,-1,10.8,5.4,1.7,D),caja(-10.8,15.4,-1,10.8,16.8,1.7,D),caja(-10.8,5.2,-1,-9.4,15.6,1.7,D),caja(9.4,5.2,-1,10.8,15.6,1.7,D)]
    L+=papel(-8.6,7.4,5,7,.9,4)+papel(-2.6,6.2,5.4,8.3,.9,-3)+papel(3.9,8.6,4.8,5.9,.9,5)
    for s in(-1,1):
        for i,(y,z0,z1) in enumerate(((0,-4,4.2),(1.1,-3.5,3.7))):
            q=(0,13-i*1.2);L+=giro([caja(min(s*q[0],s*q[1]),16.9+y+3.6,z0,max(s*q[0],s*q[1]),18+y+3.6,z1,'bricks*1.15,.95,.9' if i else D)],'z',-s*19,(0,20.5+y,0))
    return render(L,8.2,14,20)
def puesto():
    O='oak_planks';D='dark_oak_planks*1.3,1.25,1.2';L=[caja(-10,0,-4,10,6,5,O),caja(-10.6,5.6,-4.5,10.6,7,5.7,'spruce_planks*1.25,1.2,1.15'),caja(-10.4,0,-4.3,10.4,1.1,5.5,D)]
    for x in(-10.2,8.8):L+=[caja(x,0,4.1,x+1.5,6,5.5,D),caja(x,6.5,3.6,x+1.4,14.5,5,'stripped_oak_log'),caja(x,6.5,-4,x+1.4,17.3,-2.6,'stripped_oak_log')]
    for k,(x,t,u) in enumerate(((-7.8,'melon_side','melon_top'),(-2.5,'pumpkin_side','pumpkin_top'),(2.9,'hay_block_side','hay_block_top'))):L.append(caja(x,7,-1.2,x+4.6,11,3.4,t,up=u))
    L+=[caja(-7,10.9,0,-5.6,11.6,1.4,'#4e7a2a:6'),caja(-.9,10.9,.5,.4,12.2,1.7,'#5e8a34:6')]
    for i in range(7):
        x=-11.2+i*3.2;t='red_wool*1.1,1,1' if i%2==0 else 'white_wool';L+=giro([caja(x,18.6,-5,x+3.2,19.6,8,t)],'x',21,(0,19,-5));L+=[caja(x+.0,12.2,6.9,x+3.2,14.6,7.6,t),caja(x+.7,11.4,6.9,x+2.5,12.3,7.6,t)]
    return render(L,8,17,24)
def megafono():
    G='gold_block*1.04,1,.95';N='gold_block*.9,.72,.5';L=[caja(-12.5,-1.8,-1.8,-10,1.8,1.8,'dark_oak_planks*1.3,1.25,1.2'),caja(-10,-2.6,-2.6,-8.6,2.6,2.6,N)]
    for x0,x1,r in((-8.6,-4.6,2.2),(-4.6,-2.4,2.9),(-2.4,-.4,3.8),(-.4,1.4,4.8),(1.4,3,5.9),(3,4.4,7.1)):L.append(caja(x0,-r,-r,x1,r,r,G))
    q=8.4;L+=[caja(4.4,-q,-q,6.4,q,-q+1.7,N),caja(4.4,-q,q-1.7,6.4,q,q,N),caja(4.4,-q,-q+1.7,6.4,-q+1.7,q-1.7,N),caja(4.4,q-1.7,-q+1.7,6.4,q,q-1.7,N),caja(4.5,-7,-7,4.9,7,7,'#6a3c12:7'),caja(4.6,-2,-2,6,2,2,'#4a260c:5'),
        caja(-7,-9.5,-1.4,-4.4,-2,1.4,'stripped_spruce_log'),caja(-7.4,-10.6,-1.8,-4,-9,1.8,'red_wool')]
    giro(L,'z',16)
    for a,l in((-30,4.4),(0,5.6),(30,4.4)):L+=giro([caja(11,-.9,-.9,11+l,.9,.9,'quartz_bricks',luz=1)],'z',a+16,(-1,0,0))
    return render(L,7.4,12,-24)
TODO=dict(jefe=lobo,mision=tablon,mercado=puesto,cambio=yunque,aviso=megafono)
if __name__=='__main__':
    O=Image.new('RGB',(900,640),(112,150,214))
    for i,(k,f) in enumerate(TODO.items()):
        I=borde(f(),3,OSC);print(k,I.size);O.paste(I,(i%3*300+150-I.width//2,i//3*320+160-I.height//2),I)
    O.save('/tmp/m.png')
