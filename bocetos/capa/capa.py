"""Capa de ceniza rehecha desde el item: capucha con borde claro, broche dorado, dos mitades abiertas y borde quemado con brasas."""
from r3d import *
B=np.array(((178,167,165),(160,149,147),(145,132,131),(127,115,115),(110,99,99)),float)   # del item, claro a sombra
OS=np.array(((82,73,74),(69,62,64),(60,54,57),(40,36,39)),float);LUZ=(206,198,194);BR=((255,122,0),(250,82,0),(228,134,34))
def tela(w,h,sem=0,borde=None,quema=True,oscura=False,pliegue=3):
    """Paño con pliegues verticales que se abren hacia abajo; el borde de abajo roto, quemado y con brasas."""
    r=np.random.default_rng(sem);t=np.zeros((h,w,4));t[...,3]=255
    f=r.integers(0,pliegue)
    for x in range(w):
        p=((x+f)%pliegue)
        for y in range(h):
            if oscura:c=OS[1 if p else 2]
            else:
                n=[0,1,2,1,3][p%5] if pliegue>3 else [0,1,2][p]
                if y<h*.25:n=max(0,n-1) if y<2 else n
                if y>h*.62:n+=1
                if r.random()<.12:n+=1
                c=B[min(n,4)]
            t[y,x,:3]=c
    if quema:
        c=r.integers(0,3,w)
        for x in range(w):
            a=h-1-c[x];t[a+1:,x,3]=0;t[a,x,:3]=OS[3];
            if a>=1 and not oscura:t[a-1,x,:3]=OS[r.integers(0,2)]
            if not oscura and r.random()<.3:
                t[a,x,:3]=BR[r.integers(0,2)];t[a,x,3]=254
                if r.random()<.5:t[a-1,x,:3]=BR[2];t[a-1,x,3]=254
    if borde:                                   # orilla clara de la abertura
        x=0 if borde=='i' else w-1
        for y in range(h):
            if t[y,x,3]==255 and y<h-4:t[y,x,:3]=LUZ if y<h*.4 else B[0]
    return t
def liso(w,h,c,sem=0):
    r=np.random.default_rng(sem);t=np.zeros((h,w,4));t[...,3]=255;t[...,:3]=c;t[...,:3]+=(r.integers(0,3,(h,w))*-7)[...,None];return t
def paño(tl,tr,br,bl,t,dentro=True):
    """La tela por fuera y el forro oscuro por dentro (un pelo más atrás)."""
    c=np.array((tl,tr,br,bl),float);n=np.cross(c[1]-c[0],c[3]-c[0]);n/=np.linalg.norm(n);q=t.copy()
    q[...,:3]=OS[1];q[:,::3,:3]=OS[2];q[...,3]=(t[...,3]>0)*255
    return [(c,t)]+([(c+n*.12,q)] if dentro else [])
def capucha(cab=np.eye(3)):
    """Capucha con la forma de la cabeza del jugador: un solo cubo un poco mayor, con la tela y los pliegues de la capa."""
    H=["##########","###0000###","##000000##","#00000000#","#00000000#","#00000000#","#00000000#","#00000000#","##000000##","##########"]
    f=tela(10,10,2,quema=False,pliegue=5)
    for y,l in enumerate(H):
        for x,c in enumerate(l):
            if c=='0':f[y,x,3]=0
    for y in range(10):                          # borde claro alrededor de la cara, como en el item
        for x in range(10):
            if f[y,x,3] and any(0<=x+a<10 and 0<=y+b<10 and f[y+b,x+a,3]==0 for a,b in((1,0),(-1,0),(0,1),(0,-1))):f[y,x,:3]=LUZ if y<4 or x<2 else B[0]
    a=tela(10,10,7,quema=False,pliegue=5);a[...,:3]=np.minimum(a[...,:3]*1.05,255)
    Q=caja(-4,-8,-4,8,8,8,dict(f=f,r=tela(10,10,3,quema=False,pliegue=5),l=tela(10,10,4,quema=False,pliegue=5),b=tela(10,10,5,quema=False,pliegue=5),a=a),.8)
    n=liso(10,10,OS[2],8);Q+=caja(-4,-8,-4,8,8,8,dict(r=n,l=n,b=n,a=liso(10,10,OS[3],8)),.64)      # forro
    return mover(Q,cab)
def capa(brazos=(0,0),abrir=0,vuelo=0,ondea=0,plan=None,cab=0):
    Q=capucha(rx(cab));g=abrir/np.radians(80) if plan is None else plan
    # cuello y broche
    c=liso(10,2,OS[1]);Q+=caja(-4.7,-.7,-2.9,9.4,1.6,5.9,dict(f=c,b=liso(10,2,B[2]),r=liso(6,2,B[2]),l=liso(6,2,B[2]),a=liso(10,6,B[1])))
    or_=np.array([[(255,196,60),(255,170,40),(196,126,20)],[(190,120,60),(170,98,30),(130,76,20)]],float);or_=np.dstack([or_,np.full((2,3),255.)])
    Q+=caja(-1.7,1.1,-4.3,3.4,2.4,1.4,dict(f=or_,r=or_[:,:1],l=or_[:,2:],a=or_[:1],d=or_[1:]))
    # mitades de delante, costados y espalda: el aire las levanta (vuelo 0..1) y tiemblan con "ondea"
    sn,cs=np.sin,np.cos;th=1.75*vuelo+ondea*.05;tf=1.0*vuelo-ondea*.05
    ze,ye=3+20.5*sn(th+.09),.2+20.5*cs(th+.09)
    for s in(-1,1):
        t=tela(5,18,11 if s<0 else 12,'d' if s<0 else 'i',pliegue=5)
        a,b=(s*5,.4,-2.8),(s*.7,.6,-2.95);yf,zf=.4+17.3*cs(tf*.8),-3.7-14*sn(tf*.8)*.6
        d,e=(s*(6+3*g+7*vuelo),yf,zf+.6*g),(s*(1.9+4*g+6*vuelo),yf+.5,zf-.4)
        Q+=paño(a,b,e,d,t) if s<0 else paño(b,a,d,e,t)
        t=tela(7,18,21,pliegue=5);A,B_=(s*5,.4,3),(s*5,.4,-2.8);D,E=(s*(6.8+2*vuelo),ye-2*(1-vuelo),ze),(s*(6+7*vuelo),yf,zf)
        if g<.25 and vuelo<.3:Q+=paño(A,B_,E,D,t) if s<0 else paño(B_,A,D,E,t)
    t=tela(12,21,33,pliegue=5)
    if g<=.02:
        n=4                                      # la espalda en tramos, para que ondee
        for i in range(n):
            p=lambda q,l:(l*(5+1.8*q+2*vuelo*q),.2+20.5*q*cs((th+.09)*(.55+.45*q)),3+20.5*q*sn((th+.09)*(.55+.45*q))+ondea*sn(q*5)*.8)
            k0,k1=i*21//n,(i+1)*21//n;q0,q1=k0/21,k1/21;Q+=paño(p(q0,1),p(q0,-1),p(q1,-1),p(q1,1),t[k0:k1])
    # la tela sobre cada brazo (se mueve con él) 
    for s,x in((-1,brazos[0]),(1,brazos[1])):
        i,o=(-3.9,-8.7) if s<0 else (3.9,8.7);o2=s*10;K=[];y0,y1=-.6,10
        F=tela(5,11,41+s,pliegue=5);L=tela(6,11,44+s,pliegue=5)
        P=lambda x_,y,z_:(x_,y,z_)
        if s<0:
            K+=paño(P(o,y0,-2.7),P(i,y0,-2.7),P(i,y1,-3.4),P(o2,y1,-3.4),F)+paño(P(o,y0,2.7),P(o,y0,-2.7),P(o2,y1,-3.4),P(o2,y1,3.4),L)+paño(P(i,y0,2.7),P(o,y0,2.7),P(o2,y1,3.4),P(i,y1,3.4),F[:,::-1])
        else:
            K+=paño(P(i,y0,-2.7),P(o,y0,-2.7),P(o2,y1,-3.4),P(i,y1,-3.4),F)+paño(P(o,y0,-2.7),P(o,y0,2.7),P(o2,y1,3.4),P(o2,y1,-3.4),L)+paño(P(o,y0,2.7),P(i,y0,2.7),P(i,y1,3.4),P(o2,y1,3.4),F[:,::-1])
        K+=[(np.array(((min(i,o),y0,2.7),(max(i,o),y0,2.7),(max(i,o),y0,-2.7),(min(i,o),y0,-2.7))),liso(5,5,B[0],9))]
        R=brazo(s,x,abrir);Q+=mover(K,R,(s*5,2,0))
        if g>.02:                                # planeando: la espalda se estira hasta la muñeca
            w=np.array([[s*9,10.5,2.6]]);w=((w-np.array([s*5,2,0]))@R.T+np.array([s*5,2,0]))[0];m=min(1,g*1.6);w=w*m+np.array([s*5,.2,3])*(1-m)
            t=tela(16,20,50+s,pliegue=5);c1,c2,c3,c4=(0,.2,3.1),(w[0],w[1],w[2]+.6),(s*(6.8+6.2*g),20-ondea*.4,4.4+ondea*1.2),(0,21,4+ondea*.5)
            Q+=paño(c2,c1,c4,c3,t) if s>0 else paño(c1,c2,c3,c4,t)
    return Q
if __name__=='__main__':
    import sys
    V=[dibujar(steve('steve.png')+capa(),y,p) for y,p in((0,0),(-32,12),(180,0),(148,12))]
    V+=[dibujar(steve('steve.png',(.6,-.6),0,.5)+capa((.6,-.6),0,.5),-60,8),dibujar(steve('steve.png',(0,0),1.4)+capa((0,0),1.4),180,0,W=560,k=13,cy=8),dibujar(steve('steve.png',(0,0),1.4)+capa((0,0),1.4),-20,-15,W=620,k=13,cy=8)]
    S=Image.new('RGB',(sum(v.width for v in V[:4])+50,1260),(58,28,13));x=10
    for v in V[:4]:S.paste(v,(x,10));x+=v.width+10
    x=10
    for v in V[4:]:S.paste(v,(x,635));x+=v.width+10
    S.save('/tmp/capa.png')
