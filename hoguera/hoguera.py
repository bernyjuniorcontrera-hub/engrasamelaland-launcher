"""Anuncio de CUENTOS: la hoguera de la aldea en gigante, sola en pantalla; las llamas toman el color del tipo y sale el dibujo."""
import sys,os,json,math,random,subprocess,shutil
import numpy as np
from PIL import Image,ImageDraw,ImageFilter,ImageChops
sys.path.insert(0,'/home/claude/boceto/anuncio');os.chdir('/home/claude/boceto/anuncio')
import pergamino3 as P3
os.chdir('/home/claude/boceto/hoguera')
M='/home/claude/coins/mod-engrasacoins/src/main/resources/assets/engrasacoins/';V='/tmp/ref/mc/assets/minecraft/textures/'
def tex(r,T):
    while r.startswith('#'):r=T[r[1:]]
    ns,p=r.split(':');I=Image.open((M if ns=='engrasacoins' else V[:-9])+('textures/' if 1 else '')+p+'.png').convert('RGBA');return np.array(I.crop((0,I.width*(3 if 'brasas' in p and I.height>I.width*4 else 0),I.width,I.width*(4 if 'brasas' in p and I.height>I.width*4 else 1)))).astype(float)
def base(S=12,pit=20,yaw=0,solo=None):
    m=json.load(open(M+'models/block/hoguera_base.json'));T=m['textures'];W,H=46*S,30*S
    Z=np.full((H,W),1e9);C=np.zeros((H,W,4));cp,sp=math.cos(math.radians(pit)),math.sin(math.radians(pit))
    LZ=dict(up=1.16,down=.5,north=.98,south=.98,east=.74,west=.74)
    for e in m['elements']:
        a,b=e['from'],e['to'];R=e.get('rotation')
        if max(a[1],b[1])>9 :continue          # sin los palos parados: dejan sitio al fuego
        tr=e['faces'].get('north',{}).get('texture','');zc=(a[2]+b[2])/2
        if solo=='piedras' and not(zc>5 and '#p' in tr):continue
        if solo=='medio' and not((zc>5 and '#p' in tr) or tr in('#corte','#brasas')):continue
        F={'north':([b[0],b[1],a[2]],[-1,0,0],[0,-1,0]),'south':([a[0],b[1],b[2]],[1,0,0],[0,-1,0]),'west':([a[0],b[1],a[2]],[0,0,1],[0,-1,0]),'east':([b[0],b[1],b[2]],[0,0,-1],[0,-1,0]),'up':([a[0],b[1],a[2]],[1,0,0],[0,0,1]),'down':([a[0],a[1],b[2]],[1,0,0],[0,0,-1])}
        dim=[b[i]-a[i] for i in range(3)]
        for n,f in e['faces'].items():
            o,u,v=(np.array(q,float) for q in F[n]);lu=abs(np.dot(u,dim));lv=abs(np.dot(v,dim))
            if lu*lv==0:continue
            nu,nv=int(lu*S*1.5)+2,int(lv*S*1.5)+2;s,t=np.meshgrid((np.arange(nu)+.5)/nu,(np.arange(nv)+.5)/nv)
            Q=o+s[...,None]*u*lu+t[...,None]*v*lv
            if R:
                O=np.array(R['origin'],float);q=Q-O;an=math.radians(R['angle']);c_,s_=math.cos(an),math.sin(an);ax=R['axis'];x,y,z=q[...,0],q[...,1],q[...,2]
                if ax=='y':q=np.stack([x*c_+z*s_,y,-x*s_+z*c_],-1)
                elif ax=='x':q=np.stack([x,y*c_-z*s_,y*s_+z*c_],-1)
                else:q=np.stack([x*c_-y*s_,x*s_+y*c_,z],-1)
                Q=q+O
            x,y,z=Q[...,0]-8,Q[...,1],Q[...,2]-8
            sx=(W/2+x*S).astype(int);sy=(H-11*S-(y*cp-z*sp)*S).astype(int);de=-(z*cp+y*sp)
            uv=f.get('uv',[0,0,16,16]);tx=tex(f['texture'],T);U=uv[0]+s*(uv[2]-uv[0]);Vv=uv[1]+t*(uv[3]-uv[1])
            if f.get('rotation') in(90,270):U,Vv=uv[0]+t*(uv[2]-uv[0]),uv[1]+s*(uv[3]-uv[1])
            col=tx[np.clip(Vv.astype(int),0,15)%tx.shape[0],np.clip(U.astype(int),0,15)%tx.shape[1]].copy()
            bor=np.minimum(np.minimum(s*lu,(1-s)*lu),np.minimum(t*lv,(1-t)*lv))*S          # canto claro y base oscura: acabado pintado
            k=LZ[n]*(1+.05*(y/6));g=np.where(bor<3,1.22 if n=='up' else .8,1.0);bra='brasas' in json.dumps(f) or 'brasas' in str(f['texture'])
            if bra:k=np.maximum(k,1.05)
            col[...,:3]=np.clip(col[...,:3]*(k*g)[...,None]*np.array([1.06,1.0,.93]),0,255)
            ok=(sx>=0)&(sx<W)&(sy>=0)&(sy<H)&(col[...,3]>40)
            sx,sy,de,col=sx[ok],sy[ok],de[ok],col[ok];or_=np.argsort(-de);sx,sy,de,col=sx[or_],sy[or_],de[or_],col[or_]
            me=de<Z[sy,sx]-1e-6;Z[sy[me],sx[me]]=de[me];C[sy[me],sx[me]]=col[me]
    return Image.fromarray(C.astype('uint8'))
def borde(I,r,c):
    a=Image.new('L',(I.width+4*r,I.height+4*r));a.paste(I.getchannel('A').point(lambda v:255 if v>90 else 0),(2*r,2*r));o=a
    for _ in range(r):o=o.filter(ImageFilter.MaxFilter(3))
    o=o.filter(ImageFilter.GaussianBlur(1)).point(lambda v:min(255,int(v*1.5)));J=Image.new('RGBA',a.size,c+(0,));J.putalpha(o);J.alpha_composite(I,(2*r,2*r));return J
OSC=(38,18,10)
RAMPA={'cambio':[(44,14,74),(112,40,190),(160,76,236),(208,138,255),(246,222,255)],'jefe':[(70,10,8),(196,34,22),(240,84,28),(255,158,54),(255,236,168)]}
R=random.Random(4)
# lenguas: x base, alto, ancho, inclinacion, fase
LEN=[(0,1.0,.40,.00,0),(-.22,.86,.30,-.10,1.3),(.22,.88,.30,.10,2.6),(-.42,.66,.25,-.18,3.9),(.42,.64,.25,.18,5.0),(-.10,.95,.24,-.02,.7),(.11,.93,.24,.03,4.4),(-.60,.42,.19,-.16,2.1),(.60,.40,.19,.16,.4)]
def fuego(w,h,t,am,ra,s=2):
    """llamas dibujadas por capas planas, como arte pintado; w,h en px, t segundos, am 0..1.3"""
    W,H=int(w*1.9),int(h*1.45);ca=[]
    for n,(ka,kh) in enumerate(((1,1),(.80,.84),(.58,.64),(.36,.44))):
        m=Image.new('L',(W*s,H*s));d=ImageDraw.Draw(m)
        for x,al,an,inc,fa in LEN:
            al2=al*h*kh*am*(1+.10*math.sin(t*7.5+fa*2)+.05*math.sin(t*13+fa));wd=an*w*ka*(.75+.25*min(1,am));L_,R_=[],[]
            for i in range(29):
                v=i/28;y=H-10-al2*v;sw=(math.sin(t*6.2+fa-v*4.2)*.075+math.sin(t*10.5+fa*1.7-v*7)*.03)*w*v**1.2
                cx=W/2+x*w*(ka*.35+.65)*(1-.35*v)+inc*w*v*.9*(1-v*.35)+sw
                e=wd*(math.sin(math.pi*min(1,.30+v*.70))**.9)*(1-v**2.6*.25);e*=(1-v)**.55 if v>.35 else .65**.55+(1-.65**.55)*0
                L_.append(((cx-e)*s,y*s));R_.append(((cx+e)*s,y*s))
            d.polygon(L_+R_[::-1],fill=255)
        d.ellipse(((W/2-w*.62*ka)*s,(H-10-h*.20*kh*am)*s,(W/2+w*.62*ka)*s,(H-10+h*.10)*s),fill=255)
        ca.append(m.filter(ImageFilter.GaussianBlur(s*2.2)).point(lambda v:255 if v>150 else max(0,(v-100)*5)).resize((W,H),Image.LANCZOS))
    I=Image.new('RGBA',(W,H),(0,0,0,0));o=ca[0]
    for _ in range(3):o=o.filter(ImageFilter.MaxFilter(3))
    for m,c in zip([o]+ca,ra):
        K=Image.new('RGBA',(W,H),c+(0,));K.putalpha(m);I.alpha_composite(K)
    # chispas de borde en el lado izquierdo (luz pintada)
    lz=ImageChops.subtract(ca[1],ImageChops.offset(ca[1],3,2));K=Image.new('RGBA',(W,H),ra[3]+(0,));K.putalpha(lz.point(lambda v:int(v*.55)));I.alpha_composite(K)
    return I
