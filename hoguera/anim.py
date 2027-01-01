from hoguera import *
import letrero2 as L2
W,H=1440,810;CX=W//2;SU=640                       # SU = suelo de la hoguera
S_=10
BT,BM,BP=(borde(base(S_,20,0,q),3,OSC) for q in(None,'medio','piedras'))
NAT=[(74,18,8),(206,58,18),(244,112,26),(255,182,58),(255,240,170)]
RM=dict(RAMPA)
mez=lambda A,B,k:[tuple(int(p+(q-p)*k) for p,q in zip(a,b)) for a,b in zip(A,B)]
def esc(I,sx,sy):return I.resize((max(1,int(I.width*sx)),max(1,int(I.height*sy))),Image.LANCZOS)
def item(t):
    i=t[4];k=11 if i.width<=16 else 8;I=i.resize((i.width*k,i.height*k),0);b=borde(I,5,(44,20,12));return b
ease=lambda u:1-(1-max(0,min(1,u)))**3
def resorte(u):                                      # entra, se pasa un poco y se asienta
    if u<=0:return 0
    return 1-math.exp(-6*u)*math.cos(9*u)
T_ENC,T_IT,T_SAL,T_FIN=.9,2.9,6.1,6.9
def cuadro(t,s):
    K=Image.new('RGBA',(W,H),(0,0,0,0));r=RM[t[0]]
    # la base: cae y se asienta; al final se hunde y se va
    p=resorte(s/.45*.8) if s<1 else 1;al=min(1,s/.12)
    if s>T_SAL+.35:al=max(0,1-(s-T_SAL-.35)/.35)
    sy=(.55+.45*p);sx=(1.12-.12*p)
    am=0
    if s>T_ENC:
        u=s-T_ENC;am=resorte(u*1.9)*1.0+.28*math.exp(-((u-.28)/.2)**2)+.16*math.exp(-((s-T_IT)/.16)**2)
    if s>T_SAL:am*=max(0,1-((s-T_SAL)/.5)**1.6)
    ram=mez(NAT,r,ease((s-T_IT+.45)/.6))
    def pon(I,cx,by,a=1):
        if a<1:I=I.copy();I.putalpha(I.getchannel('A').point(lambda v:int(v*a)))
        K.alpha_composite(I,(int(cx-I.width/2),int(by-I.height)))
    def b(I):pon(esc(I,sx,sy),CX,SU,al)
    b(BT)
    if am>.04:pon(fuego(262,375,s,min(am,1.13),ram),CX,SU-82)
    b(BM)
    if am>.04:pon(fuego(165,84,s*1.15+3,min(am,1.1),ram),CX,SU-52)
    b(BP)
    # el dibujo sale del fuego y flota en el centro de las llamas
    if s>T_IT:
        u=s-T_IT;z=resorte(u*1.5);I=item(t);y=SU-292+130*(1-ease(u/.5))+4*math.sin(s*2.6)
        a=1
        if s>T_SAL:v=(s-T_SAL)/.4;z*=max(.01,1-v**2);y+=120*v**2;a=max(0,1-v**3)
        if z>.03:
            J=esc(I,z,z);halo=Image.new('RGBA',(J.width+80,J.height+80),ram[4]+(0,));m=Image.new('L',halo.size);m.paste(J.getchannel('A'),(40,40))
            for _ in range(4):m=m.filter(ImageFilter.MaxFilter(7))
            halo.putalpha(m.filter(ImageFilter.GaussianBlur(5)).point(lambda v:int(v*.95*a)))
            pon(halo,CX,y+halo.height/2);pon(J,CX,y+J.height/2,a)
    # brasas que suben
    d=ImageDraw.Draw(K);R_=random.Random(8)
    for i in range(44):
        n0=T_ENC+.1+R_.random()*5.3;v=R_.uniform(150,300);x0=R_.uniform(-170,170);vi=R_.uniform(.7,1.3);g=R_.choice((5,6,8));k=(s-n0)/vi
        if i<14:n0=T_ENC+R_.random()*.15;k=(s-n0)/vi;v*=1.5
        if 0<k<1:
            x=CX+x0*(1+.5*k)+14*math.sin(k*9+i);y=SU-170-v*k*1.1;q=g*(1-k*.6);d.rectangle((x-q/2-1,y-q/2-1,x+q/2+1,y+q/2+1),fill=ram[1]);d.rectangle((x-q/2,y-q/2,x+q/2,y+q/2),fill=ram[3] if k<.6 else ram[2])
    return K
def chat(t,s):
    L=Image.new('RGBA',(480,270),(0,0,0,0))
    if s>T_IT+.35:L2.chat(L,t,99)
    return L.resize((W,H),0)
def full(t,s):
    F=L2.FN.copy().convert('RGBA');F.alpha_composite(cuadro(t,s));F.alpha_composite(chat(t,s));return F.convert('RGB')
if __name__=='__main__':
    ti=[L2.TIPOS[0],L2.TIPOS[1]]
    if len(sys.argv)>1:
        ss=(.6,1.2,2.3,2.7,3.2);O=Image.new('RGB',(720*2,405*3))
        for i,s in enumerate(ss):O.paste(full(ti[0],s).resize((720,405)),(i%2*720,i//2*405))
        O.paste(full(ti[1],4.6).resize((720,405)),(720,810));O.save('/tmp/h.png');sys.exit()
    from multiprocessing import Pool
    shutil.rmtree('/tmp/c',ignore_errors=True);os.makedirs('/tmp/c');FPS=30;N=int(7.4*FPS)
    global tarea
    def tarea(a):
        i,t,s=a;full(t,s).save(f'/tmp/c/{i:03}.png',compress_level=1)
    with Pool(2) as p:p.map(tarea,[(j*N+f,t,f/FPS) for j,t in enumerate(ti) for f in range(N)])
    subprocess.run('ffmpeg -y -loglevel error -framerate 30 -i /tmp/c/%03d.png -c:v libx264 -pix_fmt yuv420p -crf 17 mudo.mp4',shell=True,check=True);shutil.rmtree('/tmp/c')
