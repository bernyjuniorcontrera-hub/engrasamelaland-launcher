"""Anuncio en pantalla: un libro de cuentos cae, pasa páginas de colores frenándose (como una ruleta) y se queda en la noticia."""
from PIL import Image,ImageDraw
import math,subprocess,os,shutil
W,H,Z=480,270,3
A=Image.open('/tmp/ref/mc/assets/minecraft/textures/font/ascii.png').convert('RGBA')
IT='/home/claude/artefactos/mod-artefactos/src/main/resources/assets/artefactos/textures/item/';CO='/home/claude/coins/mod-engrasacoins/src/main/resources/assets/engrasacoins/textures/item/'
def it(p):
    I=Image.open(p).convert('RGBA');return I.crop((0,I.height-I.width if 'brasa.png' in p and I.height>I.width else 0,I.width,I.height if I.height>I.width and 'brasa.png' in p else I.width))
V='/tmp/ref/mc/assets/minecraft/textures/item/'
# tipo de noticia: color, icono, nombre
T=[((222,70,52),it(IT+'espada_brasas.png'),'JEFE'),((240,170,40),it(V+'gold_ingot.png'),'MERCADO'),((70,170,84),it(V+'compass_16.png') if os.path.exists(V+'compass_16.png') else it(V+'map.png'),'MISION'),((70,130,220),it(V+'writable_book.png'),'AVISO'),((160,84,210),it(CO+'corazon_brasa.png'),'CAMBIO')]
def an(c):
    if c==' ':return 4
    i=ord(c);b=A.crop((i%16*8,i//16*8,i%16*8+8,i//16*8+8)).getchannel('A').getbbox();return (b[2] if b else 3)+1
largo=lambda t,k=1:sum(an(c) for c in t)*k
def txt(I,t,x,y,c,k=1,s=None):
    for o,q in (((k,s),) if s else ())+((0,c),):
        X=x+o
        for ch in t:
            i=ord(ch);m=A.crop((i%16*8,i//16*8,i%16*8+8,i//16*8+8)).getchannel('A').resize((8*k,8*k),0)
            if ch!=' ':I.paste(Image.new('RGBA',m.size,q+(255,)),(int(X),int(y+o)),m)
            X+=an(ch)*k
PW,PH=84,108
CU,CU2,CU3=(96,48,22),(64,30,14),(140,76,34);OR,OC,OS=(236,166,50),(255,226,134),(160,96,24)
P1,P2,P3=(246,226,182),(230,202,150),(204,168,112);TI=(78,42,20)
def pagina(t,lado,texto=None,n=99):
    """media hoja abierta (lado 0 izq, 1 der)"""
    c,ic,nom=T[t];I=Image.new('RGBA',(PW,PH),P1+(255,));d=ImageDraw.Draw(I)
    for k in range(10):
        x=PW-1-k if lado==0 else k;d.line((x,0,x,PH),fill=tuple(int(a+(b-a)*(1-k/10)) for a,b in zip(P1,P3)))
    d.rectangle((5,5,PW-6,PH-6),outline=c);d.rectangle((7,7,PW-8,PH-8),outline=P2)
    for x in(4,PW-7):
        for y in(4,PH-7):d.rectangle((x,y,x+2,y+2),fill=c)
    if lado==0:
        J=ic.resize((48,48),0) if ic.width in(16,24) else ic.resize((48,48),0);I.alpha_composite(J,((PW-48)//2,16))
        w=largo(nom);d.rectangle((PW//2-w//2-6,76,PW//2+w//2+5,90),fill=c);txt(I,nom,PW//2-w//2,79,(255,250,232))
    elif texto:
        y=18;q=n
        for l,cc in texto:
            l2=l[:max(0,int(q))];q-=len(l);txt(I,l2,(PW-largo(l))//2,y,cc);y+=11
    else:
        for i in range(7):d.rectangle((16,20+i*10,PW-17-(i*13%22),21+i*10),fill=P3)
    return I
def libro(izq,der,hoja=None,ang=0):
    """libro abierto; hoja=(frente,dorso) pasando, ang 0..1 de derecha a izquierda"""
    w=PW*2+16;I=Image.new('RGBA',(w,PH+22),(0,0,0,0));d=ImageDraw.Draw(I);y0=8
    d.rectangle((1,y0-4,w-2,y0+PH+5),fill=CU2);d.rectangle((2,y0-3,w-3,y0+PH+3),fill=CU);d.rectangle((2,y0-3,w-3,y0-3),fill=CU3)
    for x in(1,w-8):
        for y in(y0-4,y0+PH-1):d.rectangle((x,y,x+6,y+6),fill=OR);d.rectangle((x,y,x+6,y),fill=OC);d.rectangle((x+2,y+2,x+4,y+4),fill=OC);d.rectangle((x,y+6,x+6,y+6),fill=OS)
    d.rectangle((6,y0+PH,w-7,y0+PH+1),fill=P3);d.rectangle((6,y0+PH+2,w-7,y0+PH+2),fill=P2)
    m=w//2;I.alpha_composite(izq,(m-PW,y0));I.alpha_composite(der,(m,y0))
    if hoja:
        k=math.cos(ang*math.pi);f=hoja[0] if k>0 else hoja[1];hw=max(1,int(abs(k)*PW));g=f.resize((hw,PH),0);sh=int(60*(1-abs(k)))
        o=Image.new('RGBA',g.size,(60,30,10,sh));g.alpha_composite(o);lev=int(7*math.sin(ang*math.pi))
        G=Image.new('RGBA',(hw,PH+lev),(0,0,0,0))
        for x in range(hw):
            e=(x if k>0 else hw-1-x)/max(1,hw-1);G.alpha_composite(g.crop((x,0,x+1,PH)),(x,int(lev*(1-e))))
        I.alpha_composite(G,(m if k>0 else m-hw,y0-lev))
    d.line((m,y0,m,y0+PH-1),fill=P3)
    return I
def cinta(I,x,y,c,l=20):
    d=ImageDraw.Draw(I);o=tuple(int(v*.62) for v in c);d.rectangle((x,y,x+8,y+l),fill=c);d.rectangle((x+7,y,x+8,y+l),fill=o)
    for i in range(5):d.line((x+4-i,y+l+5-i if False else y+l+i*0,x+4-i,y+l+i),fill=c);d.line((x+4+i,y+l,x+4+i,y+l+i),fill=o)
def cerrado():
    w=PW+10;I=Image.new('RGBA',(w,PH+22),(0,0,0,0));d=ImageDraw.Draw(I);y0=8
    d.rectangle((0,y0-4,w-1,y0+PH+5),fill=CU2);d.rectangle((1,y0-3,w-3,y0+PH+2),fill=CU);d.rectangle((1,y0-3,7,y0+PH+2),fill=(78,38,18));d.rectangle((1,y0-3,w-3,y0-3),fill=CU3);d.rectangle((3,y0+PH+3,w-2,y0+PH+4),fill=P2)
    d.rectangle((14,y0+5,w-10,y0+PH-6),outline=OR)
    for x in(12,w-14):
        for y in(y0+3,y0+PH-10):d.rectangle((x,y,x+6,y+6),fill=OR);d.rectangle((x+2,y+2,x+4,y+4),fill=OC)
    L=Image.open('/home/claude/pack/modpack/overrides/config/fancymenu/assets/engrasamelaland/cuentos/titulo.png').convert('RGBA');L=L.crop(L.getchannel('A').point(lambda a:255*(a>40)).getbbox());L=L.resize((62,int(62*L.height/L.width)),Image.LANCZOS);I.alpha_composite(L,(17,y0+PH//2-L.height//2-2));return I
B=Image.open('/tmp/log/1-entrada.png').convert('RGB')
def fondo():return Image.open(F).convert('RGBA').resize((W*Z,H*Z),Image.LANCZOS)
F='/home/claude/boceto/anuncio/fondo.png'
GANA=4;NOT=[('La Espada',TI),('de brasas',TI),('ahora pide',TI),('',TI),('4 lingotes',(160,84,210)),('de hierro de',TI),('brasas',TI)]
TIT='NUEVO CAMBIO'
fps=20;caida=12;abre=8
# giros: cada hoja tarda más que la anterior
D=[2]*9+[3]*4+[4]*2+[6,9];S=[];t=0
for i,q in enumerate(D):S.append((t,q));t+=q
GIRO=t
orden=[(GANA-(len(D)-1-i))%5 for i in range(len(D))]
pl={k:(pagina(k,0),pagina(k,1)) for k in range(5)};C=cerrado();FN=fondo();N=pagina(GANA,1,NOT)
def cuadro(f):
    L=Image.new('RGBA',(W,H),(0,0,0,0));cy=70;y=cy
    fin=caida+abre+GIRO;tt=f-fin;salida=f-(fin+74)
    if f<caida:
        u=f/caida;y=int(-130+(cy+130)*(1-(1-u)**3)) if u<1 else cy;L.alpha_composite(C,((W-C.width)//2,max(0,y)) ) if y>=0 else L.alpha_composite(C.crop((0,-y,C.width,C.height)),((W-C.width)//2,0));R=None
    elif f<caida+abre:
        u=(f-caida)/abre;R=libro(*pl[(orden[0]-1)%5]);k=int(R.width*(.5+.5*u));q=R.crop((R.width-k,0,R.width,R.height));X=(W-k)//2;L.alpha_composite(q,(X,cy));c=T[(orden[0]-1)%5][0]
    elif tt<0:
        g=f-caida-abre;i=max(j for j,(s,_) in enumerate(S) if s<=g);s,q=S[i];a=(g-s+1)/q;a=min(a,.999) if i<len(D)-1 else min(a,.999);ant=(orden[i]-1)%5
        R=libro(pl[ant][0],pl[orden[i]][1] if i<len(D)-1 else N0,(pl[ant][1],pl[orden[i]][0]),a);L.alpha_composite(R,((W-R.width)//2,cy));cinta(L,W//2-4,cy-4,T[orden[i] if a>.5 else ant][0],14)
    else:
        R=libro(pl[GANA][0],pagina(GANA,1,NOT,tt*1.6));b=[-3,-5,-4,-2,0][min(4,tt)];yy=cy+b
        if salida>0:yy=cy-int(260*(salida/12)**2)
        if yy>-R.height:
            q=R.crop((0,max(0,-yy),R.width,R.height));L.alpha_composite(q,((W-R.width)//2,max(0,yy)))
            if yy>6:cinta(L,W//2-4,yy-4,T[GANA][0],14)
        if tt>=3 and salida<=0:
            k=2;w=largo(TIT,k);yT=cy-24-(0 if tt>6 else (6-tt)*2);txt(L,TIT,(W-w)//2,yT,OC,k,(70,34,12))
        # chispas de papel doradas al parar
        if tt<16:
            d=ImageDraw.Draw(L)
            for i in range(22):
                an_=i*2.399;r=70+tt*5*(1-tt/40);x=W/2+math.cos(an_)*r*1.35;yy2=cy+62+math.sin(an_)*r*.75+tt*tt*.12
                if tt<12 or i%2:d.rectangle((x,yy2,x+1+(i%3==0),yy2+1),fill=(OC if i%3 else T[GANA][0])+(255,))
    S_=FN.copy();S_.alpha_composite(L.resize((W*Z,H*Z),0));return S_.convert('RGB')
N0=pagina(GANA,1,NOT,0)
if __name__=='__main__':
    TOT=caida+abre+GIRO+74+14;shutil.rmtree('c',ignore_errors=True);os.makedirs('c')
    for f in range(TOT):cuadro(f).save(f'c/{f:03}.png')
    subprocess.run('ffmpeg -y -loglevel error -framerate 20 -i c/%03d.png -c:v libx264 -pix_fmt yuv420p -crf 16 anuncio_libro.mp4',shell=True,check=True)
    e=[cuadro(k).resize((960,540)) for k in(8,caida+abre+15,caida+abre+GIRO-5,caida+abre+GIRO+60)];M=Image.new('RGB',(1930,1090),(24,16,12));[M.paste(x,((i%2)*970,(i//2)*550)) for i,x in enumerate(e)];M.save('pasos.png');print(TOT/20,'s')
