from anuncio import *
CX=W//2;c=T[GANA][0]
def sale(f,a):return int(240*(max(0,f-a)/10)**2)
def libro_f(f):
    L=Image.new('RGBA',(W,H),(0,0,0,0));cy=70
    if f<10:
        y=int(-130+(cy+130)*(1-(1-f/10)**3));L.alpha_composite(C.crop((0,max(0,-y),C.width,C.height)),((W-C.width)//2,max(0,y)))
    else:
        u=min(1,(f-10)/9);tt=f-19;R=libro(pagina(GANA,0),pagina(GANA,1,NOT,max(0,tt)*1.8))
        y=cy-sale(f,100)
        if u<1:
            k=int(R.width*(.5+.5*u));m=R.width//2;e=math.cos((1-u)*math.pi/2)   # la tapa gira hacia la izquierda
            d=R.crop((m,0,R.width,R.height));i=R.crop((0,0,m,R.height)).resize((max(1,int(m*e)),R.height),0);x=CX-m//2+int(m/2*u);L.alpha_composite(d,(x,y));L.alpha_composite(i,(x-i.width,y))
        elif y>-R.height:
            L.alpha_composite(R.crop((0,max(0,-y),R.width,R.height)),((W-R.width)//2,max(0,y)))
            if y>6:cinta(L,CX-4,y-4,c,14)
        if tt>=0 and f<=100:txt(L,TIT,CX-largo(TIT,2)//2,cy-24-max(0,5-tt)*2,OC,2,(70,34,12))
    return L
TX=['La Espada de brasas ahora pide','4 lingotes de hierro de brasas']
def perg_f(f):
    L=Image.new('RGBA',(W,H),(0,0,0,0));PWi,PHi,y=236,62,52-sale(f,100)
    if f<8:y=int(-70+(52+70)*(1-(1-f/8)**3))
    u=0 if f<8 else min(1,(f-8)/12);u=1-(1-u)**3;w=int(10+(PWi-10)*u)
    P=Image.new('RGBA',(PWi,PHi),P1+(255,));d=ImageDraw.Draw(P)
    d.rectangle((0,0,PWi,1),fill=P3);d.rectangle((0,PHi-2,PWi,PHi),fill=P3);d.rectangle((0,2,PWi,3),fill=P2);d.rectangle((0,PHi-4,PWi,PHi-3),fill=P2)
    d.line((10,7,PWi-11,7),fill=c);d.line((10,PHi-8,PWi-11,PHi-8),fill=c)
    P.alpha_composite(T[GANA][1].resize((32,32),0),(12,15));tt=f-16;q=max(0,tt*1.8)
    txt(P,TIT,52+(172-largo(TIT,1))//2,13,c);d.line((92,24,184,24),fill=P3)
    for i,l in enumerate(TX):txt(P,l[:int(max(0,q-i*len(TX[0])))],52+(172-largo(l))//2,30+i*11,TI)
    Q=P.crop(((PWi-w)//2,0,(PWi-w)//2+w,PHi))
    def pon(I,x,yy):
        if yy>-I.height:L.alpha_composite(I.crop((0,max(0,-yy),I.width,I.height)),(x,max(0,yy)))
    pon(Q,CX-w//2,y)
    V=Image.new('RGBA',(10,PHi+14),(0,0,0,0));d=ImageDraw.Draw(V);d.rectangle((1,5,8,PHi+8),fill=CU2);d.rectangle((2,5,7,PHi+8),fill=CU);d.rectangle((3,5,4,PHi+8),fill=CU3)
    for a in(0,PHi+8):d.rectangle((0,a,9,a+5),fill=OS);d.rectangle((1,a,8,a+4),fill=OR);d.rectangle((2,a+1,4,a+2),fill=OC)
    pon(V,CX-w//2-7,y-7);pon(V,CX+w//2-3,y-7);return L
for n,g in(('libro_directo',libro_f),('pergamino',perg_f)):
    shutil.rmtree('c',ignore_errors=True);os.makedirs('c')
    for f in range(112):
        S_=FN.copy();S_.alpha_composite(g(f).resize((W*Z,H*Z),0));S_.convert('RGB').save(f'c/{f:03}.png')
        if f==70:S_.convert('RGB').resize((960,540)).save(f'/tmp/{n}.png')
        if f==13:S_.convert('RGB').resize((960,540)).save(f'/tmp/{n}_a.png')
    subprocess.run(f'ffmpeg -y -loglevel error -framerate 20 -i c/%03d.png -c:v libx264 -pix_fmt yuv420p -crf 16 {n}.mp4',shell=True,check=True)
shutil.rmtree('c')
subprocess.run('convert \( /tmp/libro_directo_a.png /tmp/libro_directo.png +append \) \( /tmp/pergamino_a.png /tmp/pergamino.png +append \) -append opciones.png',shell=True,check=True)
