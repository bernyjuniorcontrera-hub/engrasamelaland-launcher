from anuncio import *
import random
CX=W//2;PWi,PHi=168,86
mz=lambda a,b,k:tuple(int(p+(q-p)*k) for p,q in zip(a,b))
osc=lambda c,k:tuple(int(v*k) for v in c);cla=lambda c,k:mz(c,(255,255,240),k)
I2=Image.open(V+'writable_book.png').convert('RGBA')
mp=V+'compass_16.png'
IC=lambda p:Image.open(p).convert('RGBA')
TIPOS=[('cambio',(150,78,200),'CAMBIO NUEVO',['Espada de brasas','Ahora pide 4 lingotes'],IC(IT+'espada_brasas.png'),['La receta ahora lleva 4 lingotes de hierro','de brasas, uno en cada esquina.']),
('jefe',(196,56,44),'JEFE DEL SÁBADO',['El Lobo','Despierta hoy a las 8:00 PM'],IC(V+'totem_of_undying.png'),['Junten su grupo en la hoguera de Villa','Engrasa y lleven el libro del cuento.']),
('mision',(62,146,76),'MISIÓN NUEVA',['El herrero','Paga 3 monedas de plata'],IC(mp),['','']),
('mercado',(214,142,30),'MERCADO',['Pan a mitad de precio','Solo hasta la noche'],IC(V+'gold_ingot.png'),['','']),
('aviso',(58,112,196),'AVISO',['Reinicio del server','En 5 minutos'],I2,['',''])]
import unicodedata
ACE={'á':'a','é':'e','í':'i','ó':'o','ú':'u','ñ':'n','Á':'A','É':'E','Í':'I','Ó':'O','Ú':'U','Ñ':'N'}
def tx(I,t,x,y,c,k=1,s=None):
    b=''.join(ACE.get(q,q) for q in t);txt(I,b,x,y,c,k,s);X=x;d=ImageDraw.Draw(I)
    for q,r in zip(t,b):
        if q!=r:
            for o,cc in (((k,s),) if s else ())+((0,c),):
                u=-k if q.isupper() else 0
                if q in'ñÑ':d.rectangle((X+k+o,y+o+u,X+3*k-1+o,y+k-1+o+u),fill=cc)
                else:
                    if not q.isupper():pass
                    d.rectangle((X+2*k+o if q!='í' else X+k+o,y+o+u,X+(3*k if q!='í' else 2*k)-1+o,y+k-1+o+u),fill=cc)
        X+=an(r)*k
lg=lambda t,k=1:largo(''.join(ACE.get(q,q) for q in t),k)
def papel():
    R=random.Random(5);I=Image.new('RGBA',(PWi,PHi),(0,0,0,0));p=I.load()
    bo=[[0]*PWi,[0]*PWi]
    for b in bo:
        v=2
        for x in range(PWi):
            if R.random()<.3:v=max(0,min(4,v+R.choice((-1,1))))
            b[x]=v
        for _ in range(5):                                  # mordidas quemadas
            c=R.randrange(20,PWi-20);q=R.randrange(3,6)
            for x in range(c-q,c+q+1):b[x]=max(b[x],int(math.sqrt(q*q-(x-c)**2)*.9)+1)
    man=[(R.randrange(PWi),R.randrange(PHi),R.randrange(8,20)) for _ in range(9)]
    for x in range(PWi):
        for y in range(PHi):
            a=y-bo[0][x];b=PHi-1-y-bo[1][x];m=min(a,b)
            if m<0:continue
            c=P1;s=sum(1 for X,Y,r in man if (x-X)**2+((y-Y)*1.6)**2<r*r)
            c=mz(c,P2,min(1,s*.35));
            if R.random()<.07:c=mz(c,P2,.6)
            if R.random()<.02:c=mz(c,P3,.6)
            if m==0:c=(70,36,18)
            elif m==1:c=(140,86,42)
            elif m==2:c=(196,148,88)
            elif m<=4:c=mz(c,P3,.55)
            e=min(x,PWi-1-x)
            if e<14:c=mz(c,(150,104,58),(1-e/14)*.55)
            p[x,y]=c+(255,)
    return I,bo
PAP,BO=papel()
def rodillo(f):
    h=PHi+26;I=Image.new('RGBA',(18,h),(0,0,0,0));d=ImageDraw.Draw(I);o=(f//1)%4
    for x,cc in zip(range(5,13),((52,24,10),(92,46,20),(140,78,36),(166,98,48),(128,68,30),(98,48,22),(74,34,15),(46,20,8))):d.line((x,11,x,h-12),fill=cc)
    for y in range(13,h-12,7):                               # tallado en espiral que gira al desenrollarse
        for k in range(8):
            yy=y+(k//2+o*2)%7
            if 12<yy<h-13:d.point((5+k,yy),fill=(58,26,12))
    for s in(0,1):                                           # remates dorados con gema
        def r(a,y0,b,y1,cc):d.rectangle((a,y0 if not s else h-1-y1,b,y1 if not s else h-1-y0),fill=cc)
        r(7,0,10,1,OS);r(6,1,11,5,OR);r(7,1,8,3,OC);r(4,6,13,7,OS);r(3,8,14,11,OR);r(3,8,14,8,OC);r(3,11,14,11,OS);r(7,9,10,10,OC)
    return I
def flor(d,x,y,sx,sy,c):
    for a,b in((0,0),(1,0),(2,0),(3,0),(4,0),(5,0),(6,1),(7,1),(8,0),(0,1),(0,2),(0,3),(0,4),(1,5),(1,6),(0,7),(2,2),(3,2),(3,3),(2,3),(5,2),(2,5)):d.point((x+a*sx,y+b*sy),fill=c)
def hoja(t,q=999,pop=1,br=0):
    """sin letras: marco grande con el dibujo y el color del tipo, y adornos a los lados"""
    n,c,ti,li,ic,_=t;P=PAP.copy();d=ImageDraw.Draw(P);tin=mz(c,(70,36,18),.25)
    for x,y,sx,sy in((18,11,1,1),(PWi-19,11,-1,1),(18,PHi-12,1,-1),(PWi-19,PHi-12,-1,-1)):flor(d,x,y,sx,sy,tin)
    m=PHi//2
    for s in(-1,1):                                      # rombos y linea que apuntan al dibujo
        for k,(dx,r) in enumerate(((60,2),(52,4),(43,2))):
            X=PWi//2+s*dx
            for a in range(-r,r+1):
                w=r-abs(a);d.line((X-w,m+a,X+w,m+a),fill=c if k==1 else tin)
            if k==1:d.line((X-1,m-1,X,m-1),fill=cla(c,.5))
    s=58;x=(PWi-s)//2;y=(PHi-s)//2;d.rectangle((x+2,y+3,x+s+2,y+s+3),fill=(176,134,84));d.rectangle((x,y,x+s,y+s),fill=(64,30,14));d.rectangle((x+1,y+1,x+s-1,y+s-1),fill=OR);d.rectangle((x+1,y+1,x+s-1,y+1),fill=OC);d.rectangle((x+1,y+s-1,x+s-1,y+s-1),fill=OS);d.rectangle((x+3,y+3,x+s-3,y+s-3),fill=(64,30,14))
    for j in range(y+4,y+s-3):
        for i in range(x+4,x+s-3):
            r=math.hypot(i-x-s/2,j-y-s/2);ray=.18 if int((math.atan2(j-y-s/2,i-x-s/2)+br)*8/math.pi)%2 else 0
            k=max(0,1-r/36);P.putpixel((i,j),mz(osc(c,.45),cla(c,.25),round((k+ray*k)*5)/5)+(255,))
    for a in(x-2,x+s-4):
        for b in(y-2,y+s-4):d.rectangle((a,b,a+6,b+6),fill=OS);d.rectangle((a,b,a+5,b+5),fill=OR);d.rectangle((a+1,b+1,a+3,b+3),fill=OC)
    J=ic.resize((48,48),0);S=Image.new('RGBA',J.size,(0,0,0,0));S.putalpha(J.getchannel('A').point(lambda a:90 if a else 0))
    if pop!=1:z=max(1,int(48*pop));J=J.resize((z,z),0);S=S.resize((z,z),0)
    X,Y=x+(s-J.width)//2+1,y+(s-J.height)//2+1;P.alpha_composite(S,(X+1,Y+2));P.alpha_composite(J,(X,Y));return P
def cinta2(t,u=1,br=-1):
    """cinta del título con las puntas dobladas; u=cuánto se ha abierto"""
    c=t[1];w=lg(t[2],2)+26;I=Image.new('RGBA',(w+36,30),(0,0,0,0));d=ImageDraw.Draw(I);k=int(w/2*u);m=(w+36)//2
    if k<3:return I
    for s in(-1,1):
        for i in range(18):
            X=m+s*(k-6+i)
            corte=max(0,(i-11)) if i>11 else 0
            for y in range(7,26):
                if i>11 and abs(y-16)<(i-11)*1.3:continue
                d.point((X,y),fill=osc(c,.62 if 8<y<24 else .45))
        d.polygon([(m+s*k,23),(m+s*(k-6),23),(m+s*(k-6),27)] if 0 else [(m+s*(k-1),22),(m+s*(k-6),22),(m+s*(k-6),25)],fill=osc(c,.3))
    d.rectangle((m-k,2,m+k,22),fill=osc(c,.45));d.rectangle((m-k+1,3,m+k-1,21),fill=c);d.rectangle((m-k+1,3,m+k-1,4),fill=cla(c,.35));d.rectangle((m-k+1,20,m+k-1,21),fill=osc(c,.75))
    d.rectangle((m-k+1,6,m+k-1,6),fill=OR);d.rectangle((m-k+1,18,m+k-1,18),fill=OR)
    if u>=1:
        tx(I,t[2],m-lg(t[2],2)//2+1,5,(255,246,216),2,osc(c,.35))
        if br>=0:                                        # brillo que cruza una vez
            for y in range(3,22):
                for x in range(br-y//2,br-y//2+7):
                    if m-k<x<m+k:
                        q=I.getpixel((x,y));I.putpixel((x,y),mz(q[:3],(255,255,240),.45)+(255,))
    return I
def sello(c,e=1):
    I=Image.new('RGBA',(26,34),(0,0,0,0));d=ImageDraw.Draw(I)
    for s in(-1,1):
        for y in range(16,33):
            x=13+s*(3+(y-16)//4);d.line((x-2,y,x+2,y),fill=osc(c,.7 if s<0 else .55))
        d.point((13+s*7,32),fill=(0,0,0,0))
    for j in range(26):
        for i in range(26):
            a=math.atan2(j-12,i-12);r=math.hypot(j-12,i-12);R=10.4+.9*math.sin(a*7)
            if r<R:
                q=c if r<R-1.2 else osc(c,.5)
                if 6<r<7.2:q=osc(c,.66)
                if r<R-1.2 and i+j<17 and r>7.2:q=cla(c,.35)
                I.putpixel((i,j),q+(255,))
    for a,b in((0,-4),(0,-3),(-1,-2),(0,-2),(1,-2),(-2,-1),(-1,-1),(0,-1),(1,-1),(-2,0),(-1,0),(1,0),(2,0),(-3,1),(-2,1),(2,1),(-3,2),(-2,2),(0,2),(2,2),(-2,3),(-1,3),(0,3),(1,3),(2,3),(-1,4),(0,4),(1,4)):I.putpixel((12+a,12+b),cla(c,.55)+(255,))   # llama de la hoguera
    return I
def escena(t,f,Y=50,sal=10**6):
    L=Image.new('RGBA',(W,H),(0,0,0,0));y=Y
    if f<9:u=f/9;y=int(-PHi-30+(Y+PHi+30)*(1-(1-u)**3))
    elif f<13:y=Y+[3,4,2,1][int(f)-9]
    o=0 if f<10 else min(1,(f-10)/15);o=1-(1-o)**3
    if f>=sal:
        a=f-sal;o=max(0,1-(a/10)**2);y=Y-(int(150*((a-9)/8)**2) if a>9 else 0)
    w=max(2,int(PWi*o))
    def pon(I,x,yy):
        if -I.height<yy<H:L.alpha_composite(I.crop((0,max(0,-yy),I.width,I.height)),(int(x),max(0,yy)))
    d=ImageDraw.Draw(L)
    for s in(-1,1):                                         # cordones de los que cuelga
        x=CX+s*(w//2+2)
        for yy in range(0,max(0,y-12)):d.rectangle((x-1,yy,x,yy),fill=(150,98,40) if (yy//2)%2 else (206,150,70))
    q=(f-30)*1.6;pop=0 if f<22 else [.3,.7,1,1.2,1.1][int(f)-22] if f<27 else 1
    P=hoja(t,q,pop if pop else .05,f*.03);S=Image.new('RGBA',(w,PHi),(0,0,0,0))
    sh=Image.new('RGBA',(w,PHi),(20,10,4,70));Q=P.crop(((PWi-w)//2,0,(PWi-w)//2+w,PHi));sh.putalpha(Q.getchannel('A').point(lambda a:70 if a else 0));pon(sh,CX-w//2+2,y+3);pon(Q,CX-w//2,y)
    R=rodillo(int(w/3) if f<sal+12 else 0);pon(R,CX-w//2-10,y-13);pon(R.transpose(Image.FLIP_LEFT_RIGHT),CX+w//2-8,y-13)
    if f<sal:
        if f>=30:
            e=[-14,-6,2,0][min(3,int(f)-30)];pon(sello(t[1]),CX-12,y+PHi-15+e)
    # brasas en los bordes quemados
    R_=random.Random(3)
    for i in range(16):
        x=R_.randrange(-PWi//2+10,PWi//2-10);fa=(int(f/1.3)+i*7)%26
        if abs(x)<w//2-4 and 14<f<sal:
            b=BO[0][x+PWi//2];yy=y+b-int(fa*.9);dx=int(2*math.sin(fa*.4+i))
            if fa<18 and yy>0:d.point((CX+x+dx,yy),fill=((255,214,110) if fa<6 else (255,140,40) if fa<12 else (190,70,24))+(255,))
    return L
SAL,TOT,VEL=88,230,26/40
def chat(L,t,f):
    if f<SAL+6:return
    li=[('[CUENTOS] ',(255,226,134)),(t[2].capitalize()+' - '+t[3][0],cla(t[1],.35))];y=H-78
    B=Image.new('RGBA',(W,H),(0,0,0,0));ImageDraw.Draw(B).rectangle((0,y-1,232,y+28),fill=(0,0,0,120));L.alpha_composite(B);x=4
    for a,c in li:tx(L,a,x,y,c,1,osc(c,.25));x+=lg(a)
    for i,a in enumerate(t[5]):tx(L,a,4,y+10+i*9,(255,255,255),1,(62,62,62))
if __name__=='__main__':
    shutil.rmtree('c',ignore_errors=True);os.makedirs('c');n=0
    for t in(TIPOS[0],TIPOS[1]):
        for f in range(TOT):
            g=f*VEL;L=escena(t,g,40,SAL);chat(L,t,g);S_=FN.copy();S_.alpha_composite(L.resize((W*Z,H*Z),0));S_.convert('RGB').save(f'c/{n:03}.png');n+=1
    subprocess.run('ffmpeg -y -loglevel error -framerate 40 -i c/%03d.png -c:v libx264 -pix_fmt yuv420p -crf 15 solo_mudo.mp4',shell=True,check=True);shutil.copy('c/100.png','/tmp/q1.png');shutil.copy('c/400.png','/tmp/q2.png');shutil.copy('c/022.png','/tmp/q0.png');shutil.rmtree('c')
