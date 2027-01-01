from PIL import Image,ImageDraw
import glob
R='/tmp/ref/mc/assets/minecraft/textures/';C='/home/claude/coins/mod-engrasacoins/src/main/resources/assets/engrasacoins/textures/font/'
A=Image.open(R+'font/ascii.png').convert('RGBA');o=lambda p:Image.open(p).convert('RGBA')
W,H=480,270;Z=4
def ancho(c):
    if c==' ':return 4
    i=ord(c);g=A.crop((i%16*8,i//16*8,i%16*8+8,i//16*8+8));b=g.getchannel('A').getbbox();return (b[2] if b else 3)+1
def largo(t):return sum(ancho(c) for c in t)
S=Image.new('RGBA',(W*Z,H*Z))
fo=sorted(glob.glob('/home/claude/pack/modpack/overrides/config/fancymenu/panoramas/villa_engrasa/*/panorama_0.png')+glob.glob('/home/claude/pack/modpack/overrides/config/fancymenu/panoramas/villa_engrasa/**/*0.*',recursive=True))
print(fo[:2]);F=o(fo[0]);k=W*Z/F.width;F=F.resize((W*Z,int(F.height*k)));S.paste(F.crop((0,(F.height-H*Z)//2,W*Z,(F.height-H*Z)//2+H*Z)),(0,0))
P=Image.new('RGBA',S.size);d=ImageDraw.Draw(P)
def caja(x,y,w,h,c):d.rectangle((x*Z,y*Z,(x+w)*Z-1,(y+h)*Z-1),fill=c)
def txt(t,x,y,c):
    for s,q in((1,tuple(v//4 for v in c)),(0,c)):
        X=x+s
        for ch in t:
            i=ord(ch)
            if ch!=' ':
                m=A.crop((i%16*8,i//16*8,i%16*8+8,i//16*8+8)).getchannel('A').resize((8*Z,8*Z),0);T.paste(Image.new('RGBA',m.size,q+(255,)),(X*Z,(y+s)*Z),m)
            X+=ancho(ch)
def pon(I,x,y,w,h,f=0):I=I.resize((int(w*Z),int(h*Z)),f);T.alpha_composite(I,(int(x*Z),int(y*Z)))
N=[('admin','BejotaMC',5),('admin','Dindo_rc',5),('creador','Creador1',5),('creador','Creador2',5),('creador','Creador3',4),('miembro','Miembro1',5),('miembro','Miembro2',3),('miembro','Miembro3',5)]
E={n:o(C+n+'.png') for n in('admin','creador','miembro')};ew={n:round(I.width*9/I.height) for n,I in E.items()}
cw=max(ew[r]+1+4+largo(n) for r,n,_ in N)+9+13;cols=2;fil=(len(N)+1)//2;pw=max(cols*cw+5,190);px=(W-pw)//2;py=14
lh=52;hh=lh+8;yl=py+hh;hp=fil*10;ph=hh+hp+34
OR=(236,166,50);CR=(255,240,206);OC=(255,226,134)
caja(px-6,py-4,pw+12,ph+8,(43,20,9,214))
for a in((px-6,py-4,pw+12,1),(px-6,py+ph+3,pw+12,1),(px-6,py-4,1,ph+8),(px+pw+5,py-4,1,ph+8)):caja(*a,OR+(255,))
for x in(px-7,px+pw+4):
    for y in(py-5,py+ph+2):caja(x,y,3,3,OC+(255,))
def linea(y):
    m=W//2;caja(m-80,y,70,1,OR+(255,));caja(m+10,y,70,1,OR+(255,))
    for i in range(3):caja(m-i,y-2+i,i*2+1,1,OC+(255,));caja(m-i,y+2-i,i*2+1,1,OC+(255,))
linea(yl-4)
for i in range(len(N)):
    x=px+(pw-(cols*cw+5))//2+(i//fil)*(cw+5);y=yl+3+(i%fil)*10;caja(x,y,cw,9,(92,50,20,232))
linea(yl+3+hp+5)
S.alpha_composite(P);T=S
L=o('/home/claude/pack/modpack/overrides/config/fancymenu/assets/engrasamelaland/cuentos/titulo.png');pon(L,(W-L.width*lh/L.height)/2,py-1,L.width*lh/L.height,lh,Image.LANCZOS)
for i,(r,n,p) in enumerate(N):
    x=px+(pw-(cols*cw+5))//2+(i//fil)*(cw+5);y=yl+3+(i%fil)*10
    col=[(214,170,120),(120,80,50),(236,190,150)][i%3];dd=ImageDraw.Draw(T);dd.rectangle((x*Z,y*Z,(x+8)*Z-1,(y+8)*Z-1),fill=col);dd.rectangle((x*Z,y*Z,(x+8)*Z-1,(y+2)*Z-1),fill=(50,32,22))
    for ex in(1,5):dd.rectangle(((x+ex)*Z,(y+4)*Z,(x+ex+2)*Z-1,(y+5)*Z-1),fill=(245,245,245));dd.rectangle(((x+ex+(ex==1))*Z,(y+4)*Z,(x+ex+1+(ex==1))*Z-1,(y+5)*Z-1),fill=(40,40,60))
    pon(E[r],x+9,y,ew[r],9);txt(n,x+9+ew[r]+5,y,(255,255,255));pon(o(R+'gui/sprites/icon/ping_5.png'),x+cw-11,y,10,8)
y=yl+3+hp+12;ce=lambda L,y:[txt(t,int(X),y,c) for t,X,c in (lambda s:[(t,(W-sum(largo(q) for q,_ in L))/2+sum(largo(q) for q,_ in L[:i]),c) for i,(t,c) in enumerate(L)])(0)]
ce([('8',OC),(' de ',CR),('20',OC),(' en el server',CR)],y);ce([('8:30 PM',CR),('   -   ',OR),('Ping ',CR),('42',OC)],y+10)
S.convert('RGB').save('tab_boceto.png')
