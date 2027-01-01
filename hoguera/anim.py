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
T_ENC,T_COL,T_SON,T_IT,T_SAL,T_FIN=.9,2.3,2.85,3.35,7.3,8.7   # prende, color, sonido del tipo, sale el item, se quema
T_AP=T_SAL+1.1                                       # el fuego se apaga cuando ya casi se quemó el dibujo
TQ=1.15;TS=1.5;DUR=9.4
_rc={}
def ruido(t,w,h,sem):
    if (t[0],sem) not in _rc:
        g=np.random.RandomState(sem);n=sum(np.array(Image.fromarray(g.rand(k,k).astype('float32')).resize((w,h),Image.BICUBIC))*p for k,p in((4,.5),(8,.3)))+g.rand(h,w)*.2
        _rc[t[0],sem]=(n-n.min())/(n.max()-n.min())
    return _rc[t[0],sem]
def quema(K,t,s,ram):
    """el dibujo aparece quemándose de abajo hacia arriba y se va igual, píxel a píxel, soltando brasas"""
    i=t[4];F_=i.width>60
    if F_:                                                                # icono 3D: se quema en cuadritos de 6 px
        k=6;w,h=-(-i.width//k),-(-i.height//k);g_=Image.new('RGBA',(w*k,h*k));g_.paste(i,((w*k-i.width)//2,(h*k-i.height)//2));i=g_;A=np.array(i).astype(float);vis=(A[...,3]>90).reshape(h,k,w,k).any((1,3))
    else:
      w,h=i.size;k=max(3,round((t[5] if len(t)>5 and isinstance(t[5],int) else 176)/max(w*.8,h)));A=np.array(i).astype(float);vis=A[...,3]>90
    sube=(h-1-np.arange(h))[:,None]/h*np.ones((1,w))                       # 0 abajo, 1 arriba
    tb=sube*.62+ruido(t,w,h,5)*.38;ts=sube*.55+ruido(t,w,h,9)*.45
    e=(s-T_IT)/TQ*1.35-tb;q=(s-T_SAL)/TS*1.3-ts                           # >0: ya ardió
    e0,q0,v0=e,q,vis
    if F_:e,q=(np.repeat(np.repeat(z_,k,0),k,1) for z_ in(e,q));vis=A[...,3]>90
    hay=vis&(e>0)&(q<0);C=A[...,:3].copy();R=[np.array(c,float) for c in ram]
    def tinte(m,c,f):C[m]=C[m]*(1-f)+c*f
    tinte(e<.50,R[2],.35);tinte(e<.34,R[2],.75);tinte(e<.20,R[3],1);tinte(e<.09,R[4],1)      # recién salido: al rojo vivo y se enfría
    tinte(q>-.42,np.array((40,22,16.)),.35);tinte(q>-.28,np.array((34,18,14.)),.78);tinte(q>-.15,R[1],1);tinte(q>-.09,R[3],1);tinte(q>-.04,R[4],1)   # se chamusca y prende
    P=np.zeros(A.shape,'uint8');P[...,:3]=np.clip(C,0,255);P[...,3]=hay*255
    y=SU-(196+h*k//2 if F_ else 292)+4*math.sin(s*2.6);J=Image.fromarray(P).resize((w*k,h*k),0);e,q,vis=e0,q0,v0;r=5
    x0,y0=int(CX-w*k/2),int(y-h*k/2)
    m=Image.new('L',(w*k+80,h*k+80));m.paste(J.getchannel('A'),(40,40))
    D=m.filter(ImageFilter.MaxFilter(7 if F_ else 11)).filter(ImageFilter.GaussianBlur(1)).point(lambda v:min(255,int(v*1.5)));G=m
    for _ in range(4):G=G.filter(ImageFilter.MaxFilter(7))
    for c,mm,f in((ram[4],G.filter(ImageFilter.GaussianBlur(5)),.95),(mez([ram[2]],[OSC],min(1,max(0,(s-T_IT)/TQ-.45)*2.2)*(1-min(1,max(0,(s-T_SAL)/TS-.1)*3)))[0],D,1)):
        I=Image.new('RGBA',m.size,tuple(c)+(0,));I.putalpha(mm.point(lambda v:int(v*f)));K.alpha_composite(I,(x0-40,y0-40))
    K.alpha_composite(J,(x0,y0))
    # brasas que se desprenden de cada píxel en el momento en que arde
    d=ImageDraw.Draw(K);g=ruido(t,w,h,21);az=np.random.RandomState(3).rand(h,w)
    for yy,xx in zip(*np.nonzero(vis&(az<min(1,190/max(1,vis.sum()))))):
        for v,T,mx in((e[yy,xx]/1.35*TQ,.45,.45),(q[yy,xx]/1.3*TS,.95,1)):
            if 0<v<T and az[yy,xx]<mx*.5*min(1,190/max(1,vis.sum()))/.5:
                u=v/T;z=k*(.95-.7*u);X=x0+xx*k+k/2+14*math.sin(u*6+xx)*u+(g[yy,xx]-.5)*60*u;Y=y0+yy*k+k/2-150*u*(.6+g[yy,xx])
                d.rectangle((X-z/2,Y-z/2,X+z/2,Y+z/2),fill=tuple(ram[4] if u<.2 else ram[3] if u<.5 else ram[2] if u<.8 else ram[1]))
def cuadro(t,s):
    K=Image.new('RGBA',(W,H),(0,0,0,0));r=RM[t[0]]
    # la base: cae y se asienta; al final se hunde y se va
    p=resorte(s/.45*.8) if s<1 else 1;al=min(1,s/.12)
    if s>T_AP+.35:al=max(0,1-(s-T_AP-.35)/.35)
    sy=(.55+.45*p);sx=(1.12-.12*p)
    am=0
    if s>T_ENC:
        u=s-T_ENC;am=resorte(u*1.9)*1.0+.28*math.exp(-((u-.28)/.2)**2)+.16*math.exp(-((s-T_SON)/.16)**2)
    if s>T_AP:am*=max(0,1-((s-T_AP)/.5)**1.6)
    ram=mez(NAT,r,ease((s-T_COL)/.6))
    def pon(I,cx,by,a=1):
        if a<1:I=I.copy();I.putalpha(I.getchannel('A').point(lambda v:int(v*a)))
        K.alpha_composite(I,(int(cx-I.width/2),int(by-I.height)))
    def b(I):pon(esc(I,sx,sy),CX,SU,al)
    b(BT)
    if am>.04:pon(fuego(262,375,s,min(am,1.13),ram),CX,SU-82)
    b(BM)
    if am>.04:pon(fuego(165,84,s*1.15+3,min(am,1.1),ram),CX,SU-52)
    b(BP)
    if s>T_IT:quema(K,t,s,ram)
    # brasas que suben
    d=ImageDraw.Draw(K);R_=random.Random(8)
    for i in range(44):
        n0=T_ENC+.1+R_.random()*6.4;v=R_.uniform(150,300);x0=R_.uniform(-170,170);vi=R_.uniform(.7,1.3);g=R_.choice((5,6,8));k=(s-n0)/vi
        if i<14:n0=T_ENC+R_.random()*.15;k=(s-n0)/vi;v*=1.5
        if 0<k<1:
            x=CX+x0*(1+.5*k)+14*math.sin(k*9+i);y=SU-170-v*k*1.1;q=g*(1-k*.6);d.rectangle((x-q/2-1,y-q/2-1,x+q/2+1,y+q/2+1),fill=ram[1]);d.rectangle((x-q/2,y-q/2,x+q/2,y+q/2),fill=ram[3] if k<.6 else ram[2])
    return K
MSG=dict(cambio='Ahora la Espada de brasas se craftea con 4 lingotes de hierro de brasas, uno en cada esquina.',jefe='Ahora el Lobo ronda el bosque. Despierta hoy a las 8:00 PM en la hoguera de Villa Engrasa.',cuento='Ahora puedes entrar al cuento de Caperucita Roja. Busca su libro y siéntate en la hoguera.',mision='Ahora el herrero tiene un encargo nuevo. Paga 3 monedas de plata.',mercado='Ahora el pan cuesta la mitad en el mercado, solo hasta la noche.',aviso='El server se reinicia en 5 minutos. Guarda tus cosas en un cofre.')
TIT=dict(cambio='Cambio:',jefe='Jefe del sábado:',cuento='Cuento nuevo:',mision='Misión nueva:',mercado='Mercado:',aviso='Aviso:')
_ico={}
def icono(k):
    """mini hoguera delante del mensaje, con el fuego del color del tipo"""
    if k not in _ico:
        r=RM[k];I=Image.new('RGBA',(9,9));m=['....a....','...ab....','...abba..','..abccba.','..abcdcba','..abcdcb.','.wabccbaw','swwwwwwws','.ss.s.ss.']
        q=dict(a=r[1],b=r[2],c=r[3],d=r[4],w=(122,78,42),s=(150,146,140))
        for y,l in enumerate(m):
            for x,c in enumerate(l[:9]):
                if c!='.':I.putpixel((x,y),tuple(q[c])+(255,))
        _ico[k]=I
    return _ico[k]
def chat(t,s):
    """como en DEDsafio: bloque de varias lineas, todo del color del tipo, con una linea vacia arriba y otra abajo"""
    L=Image.new('RGBA',(480,270),(0,0,0,0));u=s-T_IT-.75
    if u<=0:return L.resize((W,H),0)
    an=158;li=['']                                     # titulo / linea vacia / explicacion con sangria en las lineas que siguen
    for p in MSG[t[0]].split():
        n=(li[-1]+' '+p).strip()
        if L2.lg(n)>an-(0 if len(li)==1 else 4):li.append(p)
        else:li[-1]=n
    al=9;h=al*(len(li)+2)+3;y=224-h;a=min(1,u/.12);B=Image.new('RGBA',L.size);ImageDraw.Draw(B).rectangle((0,y,an+6,y+h-1),fill=(0,0,0,int(128*a)));L.alpha_composite(B)
    L.alpha_composite(icono(t[0]),(3,y+1));r=RM[t[0]];c=r[2] if t[0] in('jefe','mercado','mision') else r[3];cl=tuple(int(p+(q-p)*.35) for p,q in zip(r[3],(255,255,235)));cl=tuple(int(p+(q-p)*.5) for p,q in zip(cl,r[4]))
    for dx in(0,1):L2.tx(L,TIT[t[0]],15+dx,y+2,c,1,tuple(int(v*.25) for v in c) if dx==0 else None)
    for i,l in enumerate(li):L2.tx(L,l,3 if i==0 else 7,y+2+al*(i+2),cl,1,tuple(int(v*.25) for v in cl))
    return L.resize((W,H),0)
def full(t,s):
    F=L2.FN.copy().convert('RGBA');F.alpha_composite(cuadro(t,s));F.alpha_composite(chat(t,s));return F.convert('RGB')
if __name__=='__main__':
    import simbolos,modelos as M3;ti=[(k_,0,0,0,M3.TODO[k_]()) for k_ in('cambio','jefe','cuento','mision','mercado','aviso')]
    RM.update(sys.modules['anim'].RM);pass
    if sys.argv[1:]==['chat']:
        O=Image.new('RGB',(1440,1215))
        for i,t in enumerate(ti):O.paste(full(t,5.6).resize((720,405),Image.LANCZOS),(i%2*720,i//2*405))
        O.save('/tmp/h.png');sys.exit()
    if sys.argv[1:]==['seis']:
        O=Image.new('RGB',(1440,1120),(24,12,6))
        for i,(k_,f_) in enumerate(M3.TODO.items()):
            F=L2.FN.convert('RGBA');F.alpha_composite(cuadro((k_,0,0,0,f_()),4.6+i*.13));O.paste(F.crop((CX-236,140,CX+236,652)).convert('RGB'),(i%3*480+4,i//3*560+4))
            T=Image.new('RGBA',(160,14));n=simbolos.NOM[k_];L2.tx(T,n,80-L2.lg(n)//2,4,RM[k_][3],1,(40,20,10));T=T.resize((480,42),0);O.paste(T,(i%3*480,i//3*560+514),T)
        O.save('iconos_3d.png');sys.exit()
    if len(sys.argv)>1:
        O=Image.new('RGB',(480*4,512*3));ss=[T_IT+.12,T_IT+.35,T_IT+.6,T_IT+.85,T_IT+1.2,5,T_SAL+.3,T_SAL+.5,T_SAL+.7,T_SAL+.9,T_SAL+1.05,T_AP+.5]
        for i,s in enumerate(ss):O.paste(full(ti[i//4 if 0 else 0 if i<12 else 1],s).crop((CX-240,140,CX+240,652)),(i%4*480,i//4*512))
        O.save('/tmp/h.png');sys.exit()
    from multiprocessing import Pool
    shutil.rmtree('/tmp/c',ignore_errors=True);os.makedirs('/tmp/c');FPS=30;N=int(DUR*FPS)
    global tarea
    def tarea(a):
        i,t,s=a;full(t,s).save(f'/tmp/c/{i:04}.png',compress_level=1)
    with Pool(2) as p:p.map(tarea,[(j*N+f,t,f/FPS) for j,t in enumerate(ti) for f in range(N)])
    subprocess.run('ffmpeg -y -loglevel error -framerate 30 -i /tmp/c/%04d.png -c:v libx264 -pix_fmt yuv420p -crf 17 mudo.mp4',shell=True,check=True);shutil.rmtree('/tmp/c')
