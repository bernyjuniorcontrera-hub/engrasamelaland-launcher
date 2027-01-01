"""Dibujante 3D pequeño: cuadros con textura (1 texel = 1 cuadrito), coordenadas del modelo de Minecraft."""
import numpy as np
from PIL import Image
def rx(a):c,s=np.cos(a),np.sin(a);return np.array([[1,0,0],[0,c,-s],[0,s,c]])
def ry(a):c,s=np.cos(a),np.sin(a);return np.array([[c,0,s],[0,1,0],[-s,0,c]])
def rz(a):c,s=np.cos(a),np.sin(a);return np.array([[c,-s,0],[s,c,0],[0,0,1]])
def caja(x,y,z,w,h,d,t,inf=0):
    """t: dict cara->textura (HxWx4). Caras: f(rente) b(espalda) r(lado derecho,-x) l(+x) a(rriba) d(ebajo)."""
    X0,Y0,Z0,X1,Y1,Z1=x-inf,y-inf,z-inf,x+w+inf,y+h+inf,z+d+inf
    C=dict(f=[(X0,Y0,Z0),(X1,Y0,Z0),(X1,Y1,Z0),(X0,Y1,Z0)],b=[(X1,Y0,Z1),(X0,Y0,Z1),(X0,Y1,Z1),(X1,Y1,Z1)],r=[(X0,Y0,Z1),(X0,Y0,Z0),(X0,Y1,Z0),(X0,Y1,Z1)],l=[(X1,Y0,Z0),(X1,Y0,Z1),(X1,Y1,Z1),(X1,Y1,Z0)],a=[(X0,Y0,Z1),(X1,Y0,Z1),(X1,Y0,Z0),(X0,Y0,Z0)],d=[(X0,Y1,Z0),(X1,Y1,Z0),(X1,Y1,Z1),(X0,Y1,Z1)])
    return [(np.array(C[k],float),v) for k,v in t.items() if v is not None]
def mover(Q,R,p=(0,0,0)):
    p=np.array(p,float);return [((c-p)@R.T+p,t) for c,t in Q]
def dibujar(Q,yaw,pitch,W=420,H=620,k=15,cy=9,fondo=(30,14,7)):
    S=2;W*=S;H*=S;k*=S;Z=np.full((H,W),1e9);I=np.zeros((H,W,3));I[:]=fondo
    M=rx(np.radians(pitch))@ry(np.radians(yaw));luz=np.array([-.35,-.75,-.55]);luz/=np.linalg.norm(luz)
    R=[]
    for c,t in Q:                                # por filas: así los trapecios no se quiebran en diagonal
        h=t.shape[0];L=lambda v:(c[0]+(c[3]-c[0])*v,c[1]+(c[2]-c[1])*v)
        for y in range(h):
            (a,b),(e,g)=L(y/h),L((y+1)/h);R.append((np.array((a,b,g,e)),t[y:y+1]))
    for c,t in R:
        P=(c-np.array([0,cy,0]))@M.T
        n=np.cross(P[1]-P[0],P[3]-P[0]);n/=np.linalg.norm(n)+1e-9
        if n[2]>0:n=-n
        f=.62+.38*max(0,abs(n@luz) if n@luz<0 else n@luz);h,w=t.shape[:2]
        sx=P[:,0]*k+W/2;sy=P[:,1]*k+H/2
        for a,b,cc,ua in(((0,1,2),((0,0),(1,0),(1,1)),0,0),((0,2,3),((0,0),(1,1),(0,1)),0,0)):
            i,j,l=a;x0,x1=int(max(0,min(sx[[i,j,l]]))),int(min(W-1,max(sx[[i,j,l]])))+1;y0,y1=int(max(0,min(sy[[i,j,l]]))),int(min(H-1,max(sy[[i,j,l]])))+1
            if x1<=x0 or y1<=y0:continue
            yy,xx=np.mgrid[y0:y1,x0:x1]+.5;D=(sy[j]-sy[l])*(sx[i]-sx[l])+(sx[l]-sx[j])*(sy[i]-sy[l])
            if abs(D)<1e-6:continue
            A=((sy[j]-sy[l])*(xx-sx[l])+(sx[l]-sx[j])*(yy-sy[l]))/D;B=((sy[l]-sy[i])*(xx-sx[l])+(sx[i]-sx[l])*(yy-sy[l]))/D;G=1-A-B
            m=(A>=-1e-6)&(B>=-1e-6)&(G>=-1e-6);u=A*b[0][0]+B*b[1][0]+G*b[2][0];v=A*b[0][1]+B*b[1][1]+G*b[2][1];z=A*P[i,2]+B*P[j,2]+G*P[l,2]
            T=t[np.clip((v*h).astype(int),0,h-1),np.clip((u*w).astype(int),0,w-1)]
            m&=(T[...,3]>10)&(z<Z[y0:y1,x0:x1]);e=np.where(T[...,3:4]==254,1,f)   # alfa 254 = brilla
            I[y0:y1,x0:x1][m]=(T[...,:3]*e)[m];Z[y0:y1,x0:x1][m]=z[m]
    return Image.fromarray(np.clip(I,0,255).astype('uint8')).resize((W//S,H//S),Image.LANCZOS)
def steve(ruta,brazos=(0,0),abrir=0,piernas=0,cab=0):
    s=np.array(Image.open(ruta).convert('RGBA')).astype(float)
    def uv(u,v,w,h,d):
        g=lambda x,y,a,b:s[y:y+b,x:x+a];return dict(a=g(u+d,v,w,d),d=g(u+d+w,v,w,d),r=g(u,v+d,d,h),f=g(u+d,v+d,w,h),l=g(u+d+w,v+d,d,h),b=g(u+2*d+w,v+d,w,h))
    Q=mover(caja(-4,-8,-4,8,8,8,uv(0,0,8,8,8)),rx(cab))+caja(-4,0,-2,8,12,4,uv(16,16,8,12,4))
    Q+=mover(caja(-8,0,-2,4,12,4,uv(40,16,4,12,4)),brazo(-1,brazos[0],abrir),(-5,2,0))+mover(caja(4,0,-2,4,12,4,uv(32,48,4,12,4)),brazo(1,brazos[1],abrir),(5,2,0))
    return Q+mover(caja(-4,12,-2,4,12,4,uv(0,16,4,12,4)),rx(piernas),(-2,12,0))+mover(caja(0,12,-2,4,12,4,uv(16,48,4,12,4)),rx(-piernas),(2,12,0))
def brazo(l,x,ab):return rz(-l*ab)@rx(x)
