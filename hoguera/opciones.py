from simbolos import *
def L(w=26,h=26):
    I=Image.new('RGBA',(w,h),(0,0,0,0));return I,ImageDraw.Draw(I)
def R4(d,x0,y0,x1,y1,c,b=None,cl=None,os=None):
    if b:d.rectangle((x0,y0,x1,y1),fill=b);x0+=1;y0+=1;x1-=1;y1-=1
    d.rectangle((x0,y0,x1,y1),fill=c)
    if cl:d.line((x0,y0,x1,y0),fill=cl);d.line((x0,y0,x0,y1),fill=cl)
    if os:d.line((x0,y1,x1,y1),fill=os);d.line((x1,y0,x1,y1),fill=os)
MB,MO,MC,MS=(78,44,20),(150,96,48),(190,130,72),(112,68,32)        # madera
rec=lambda I:I.crop(I.getbbox())
# ---------- libro abierto
def libro():
    I,d=L(28,28)
    for s in(0,1):
        m=(lambda x:27-x) if s else (lambda x:x)
        for x in range(1,14):
            y=17+(0 if x>10 else 0)+(1 if x in(12,13) else 0)-(1 if 4<x<10 else 0);d.line((m(x),y,m(x),y+7),fill=(250,236,196) if x<12 else (222,196,146))
            d.point((m(x),y+7),fill=(206,170,112));d.line((m(x),y+8,m(x),y+9),fill=(50,104,196) if not x<2 else (34,70,140));d.point((m(x),y+10),fill=(26,52,112))
        for y in(19,21,23):
            d.line((m(4),y,m(9),y),fill=(206,176,126))
    d.line((13,18,13,26),fill=(170,128,78));d.line((14,18,14,26),fill=(190,150,96));return I,d
def castillo():
    I,d=libro();P,S,O_=(214,206,214),(168,158,176),(96,86,108)
    for x0,x1,y in((6,9,8),(18,21,8),(11,16,4)):
        R4(d,x0,y,x1,18,P,O_);d.line((x1-1,y+1,x1-1,17),fill=S)
        c=(x0+x1)/2
        for k in range(5 if x1-x0>4 else 4):d.line((c-k*.8,y-4+k,c+k*.8,y-4+k),fill=(224,70,64) if k<9 else 0)
    R4(d,8,13,19,19,P,O_);d.rectangle((12,14,15,19),fill=(84,50,26));d.point((13,8),fill=(255,214,90));d.point((14,8),fill=(255,214,90))
    return I
def caperuza():
    I,d=libro();A,B,C=(212,42,46),(150,22,34),(246,104,92)
    f=['....oooo....','...oCCAAo...','..oCCAAAAo..','..oCAnnABo..','.oCAnnnnABo.','.oCAynnyABo.','.oCAnnnnABo.','.oCAAnnAABo.','..oCAAAABo..','.oCAGGGABBo.','oCCAAAAAABBo','oCAAAAAAABBo','oCAAABAAABBo','.oAAABAAABo.']
    q=dict(o=(86,10,22),A=A,B=B,C=C,n=(40,14,20),y=(255,222,110),G=(255,206,80))
    for y,l in enumerate(f):
        for x,c in enumerate(l):
            if c!='.':I.putpixel((8+x,4+y),q[c]+(255,))
    return I
def magia():
    I,d=libro()
    for x,y,r,c in((14,7,4,(255,220,96)),(6,11,2,(255,240,170)),(21,12,2,(255,240,170)),(20,3,1,(255,240,170)),(7,4,1,(255,240,170))):
        for k in range(-r,r+1):
            w=0 if abs(k)>r/2 else int(r/2-abs(k)+.5);d.line((x-w,y+k,x+w,y+k),fill=c);d.line((x+k,y-w,x+k,y+w),fill=c)
        d.point((x,y),fill=(255,255,240))
    for y in range(13,18):d.line((14-(y-12)//2,y,14+(y-12)//2,y),fill=(255,246,200))
    return I
# ---------- mision
def excl():
    I,d=L(12,26);O_=(120,72,10)
    for y in range(0,17):w=5-(y*3)//17;d.line((6-w-.5,y,5+w,y),fill=O_)
    for y in range(1,16):w=4-(y*3)//17;d.line((6-w,y,5+w,y),fill=(250,190,40));d.line((6-w,y,6-w+1,y),fill=(255,240,160));d.point((5+w,y),fill=(214,138,24))
    d.rectangle((2,18,9,25),fill=O_);d.rectangle((3,19,8,24),fill=(250,190,40));d.rectangle((3,19,5,20),fill=(255,240,160));d.line((8,19,8,24),fill=(214,138,24));return I
def tablon():
    I,d=L(28,26)
    for x in(4,21):R4(d,x,3,x+3,25,MS,MB,MO)
    d.polygon([(0,5),(13,0),(14,0),(27,5),(27,7),(0,7)],fill=MB);d.polygon([(2,5),(13,1),(14,1),(25,5)],fill=(176,66,48))
    R4(d,1,7,26,20,MO,MB,MC,MS);d.line((2,13,25,13),fill=MS)
    for x,y,w,h,c in((4,9,6,8,(250,236,196)),(12,8,6,7,(244,220,160)),(19,10,5,7,(250,236,196)),(12,16,6,3,(228,204,150))):
        d.rectangle((x,y,x+w-1,y+h-1),fill=c);d.point((x+w//2,y),fill=(214,50,46))
        for k in range(y+2,y+h-1,2):d.line((x+1,k,x+w-2,k),fill=(170,130,84))
    return I
def mapaX():
    I,d=L(27,23);O_=(104,66,30)
    for k,x in enumerate((0,9,18)):
        o=1 if k%2 else 0
        d.polygon([(x,1+o*2),(x+8,3-o*2),(x+8,22-o*2),(x,20+o*2)],fill=(244,222,164) if not o else (222,190,128),outline=O_)
    d.line((2,6,5,8),fill=(108,168,92));d.rectangle((3,5,6,8),fill=(120,180,100));d.rectangle((11,14,14,17),fill=(112,168,190))
    for x,y in((4,16),(7,14),(10,11),(13,9),(16,10)):d.rectangle((x,y,x+1,y),fill=(140,80,40))
    for k in range(6):
        for o in(0,1):d.point((18+k+o,7+k),fill=(216,40,40));d.point((18+k+o,12-k),fill=(216,40,40))
    return I
# ---------- mercado
g,s,b=(ab(U+n+'_coin.png') for n in('gold','silver','copper'))
def puesto():
    I,d=L(30,28)
    for x in(3,24):R4(d,x,8,x+2,27,MO,MB)
    R4(d,1,18,28,27,MO,MB,MC,MS);d.line((2,22,27,22),fill=MS)
    for i in range(7):
        c=(222,62,54) if i%2==0 else (252,240,214);e=(164,34,38) if i%2==0 else (214,190,150)
        x=1+i*4;d.polygon([(x+(3-i)*.5+.5,1),(x+3+(3-i)*.5,1),(x+3,8),(x,8)],fill=c);d.rectangle((x,8,x+3,10),fill=e);d.rectangle((x+1,11,x+2,11),fill=e)
    d.line((3,0,26,0),fill=(110,24,28))
    for x,c,l in((7,(224,52,46),(255,140,120)),(11,(244,170,40),(255,230,130)),(15,(112,186,66),(190,236,130)),(19,(224,52,46),(255,140,120))):d.rectangle((x,14,x+3,17),fill=c);d.point((x+1,15),fill=l)
    return I
def saco():
    I,d=L(28,28);O_,A,B,C=(84,48,20),(190,132,70),(142,90,42),(226,176,108)
    d.ellipse((3,10,24,27),fill=O_);d.ellipse((4,11,23,26),fill=A);d.ellipse((12,13,23,26),fill=B);d.ellipse((5,11,20,25),fill=A);d.ellipse((7,13,11,18),fill=C)
    d.polygon([(8,11),(19,11),(22,5),(5,5)],fill=O_);d.polygon([(9,10),(18,10),(20,6),(7,6)],fill=A);d.rectangle((8,10,19,11),fill=(222,62,54))
    for x,y in((6,1),(11,0),(16,1)):d.ellipse((x,y,x+6,y+6),fill=(132,78,10));d.ellipse((x+1,y+1,x+5,y+5),fill=(250,196,44));d.point((x+2,y+2),fill=(255,246,180))
    for x in(9,13):d.line((x+2,15,x+2,15),fill=A)
    for y,l in enumerate(('####','#...','###.','#...','####')):
        for x,c in enumerate(l):
            if c=='#':d.point((12+x,16+y),fill=(255,206,70))
    return I
def monedas():
    I=Image.new('RGBA',(30,27),(0,0,0,0))
    I.alpha_composite(b,(0,12));I.alpha_composite(s,(15,12));I.alpha_composite(g,(7,0));return I
# ---------- cambio
BL='/tmp/ref/mc/assets/minecraft/textures/block/'
def cubo(t,f,l):
    T,F,S=(np.array(Image.open(BL+n+'.png').convert('RGB')).astype(float) for n in(t,f,l));I=Image.new('RGBA',(33,37),(0,0,0,0))
    for y in range(37):
        for x in range(33):
            dx=x-16;u=(dx+2*y)/2;v=(2*y-dx)/2
            if 0<=u<16 and 0<=v<16:c=T[int(v),int(u)]
            elif x<16 and 0<=(w:=y-8-x/2)<20:c=S[min(15,int(w*.8)),min(15,x)]*.82
            elif 16<=x<32 and 0<=(w:=y-16+(x-16)/2)<20:c=F[min(15,int(w*.8)),x-16]*.62
            else:continue
            I.putpixel((x,y),tuple(int(q) for q in c)+(255,))
    return I
def yunque():
    I,d=L(30,28);O_,A,B,C=(40,42,52),(108,112,126),(76,80,94),(168,174,188)
    d.polygon([(1,14),(24,14),(24,19),(17,20),(17,23),(21,24),(21,27),(6,27),(6,24),(10,23),(10,20),(5,19)],fill=O_)
    d.polygon([(3,15),(23,15),(23,18),(16,19),(16,24),(20,25),(20,26),(7,26),(7,25),(11,24),(11,19),(6,18)],fill=A);d.line((3,15,23,15),fill=C);d.line((15,19,15,25),fill=B);d.line((7,26,20,26),fill=B)
    for k in range(13):d.rectangle((16+k,11-k//1+2,17+k,12-k+2),fill=MO if k%3 else MC)   # mango
    H=Image.new('RGBA',(13,8),(0,0,0,0));R4(ImageDraw.Draw(H),0,0,12,7,(176,182,196),(56,58,70),(226,230,238),(120,126,142));H=H.rotate(45,0,expand=True);I.alpha_composite(H,(7,-0))
    for x,y in((6,11),(4,8),(20,12)):d.rectangle((x,y,x+1,y+1),fill=(255,206,80))
    return I
def mesa():
    return cubo('crafting_table_top','crafting_table_front','crafting_table_side')
def antes():
    e=ab(AR);q=e.width;w=Image.open(V+'iron_sword.png').convert('RGBA') if os.path.exists(V+'iron_sword.png') else e
    a=e.copy();p=np.array(a);p[...,:3]=(p[...,:3].mean(-1,keepdims=True)*.55).astype('uint8');a=Image.fromarray(p).resize((16,16),0);h=Image.open(AR.replace('.png','_3.png')).convert('RGBA');h=h.crop((0,0,h.width,h.width)).resize((24,24),0)
    I,d=L(50,26);I.alpha_composite(a,(0,8));I.alpha_composite(h,(26,0));R4(d,16,14,20,17,(255,214,90),None)
    for k in range(5):d.line((21+k,11+k,21+k,20-k),fill=(255,214,90))
    return I
# ---------- aviso
def megafono():
    I,d=L(30,26);O_=(96,56,8)
    d.polygon([(3,9),(8,8),(19,1),(19,20),(8,14),(3,13)],fill=O_);d.polygon([(4,10),(9,9),(18,3),(18,18),(9,13),(4,12)],fill=(248,194,52));d.polygon([(4,11),(9,11),(18,12),(18,18),(9,13),(4,12)],fill=(216,146,30));d.line((9,9,17,3),fill=(255,240,160))
    d.ellipse((17,0,21,21),fill=O_);d.ellipse((18,2,20,19),fill=(150,92,16));R4(d,7,14,10,21,MO,MB)
    for a,b_ in(((24,5),(28,2)),((24,10),(29,10)),((24,15),(28,18))):d.line((a,b_),fill=(255,255,255),width=2)
    return I
def letrero():
    I,d=L(28,28);R4(d,12,16,15,27,MS,MB,MO);R4(d,0,2,27,17,MO,MB,MC,MS);d.line((2,9,25,9),fill=MS)
    for x,y in((2,4),(25,4),(2,15),(25,15)):d.point((x,y),fill=(230,230,230))
    d.rectangle((12,4,15,11),fill=(255,244,206));d.rectangle((12,13,15,15),fill=(255,244,206));return I
def campana():
    I,d=L(32,28);O_,A,B,C=(108,62,8),(248,194,52),(210,138,26),(255,240,160)
    d.rectangle((14,1,17,4),fill=O_)
    d.polygon([(11,6),(13,4),(18,4),(20,6),(22,16),(25,21),(6,21),(9,16)],fill=O_);d.polygon([(12,7),(14,5),(17,5),(19,7),(21,17),(23,20),(8,20),(10,17)],fill=A);d.polygon([(17,5),(19,7),(21,17),(23,20),(18,20)],fill=B);d.line((13,7,11,17),fill=C,width=2);d.line((8,20,23,20),fill=C);d.ellipse((13,21,18,25),fill=O_);d.rectangle((14,22,17,23),fill=B)
    for m in(lambda x:x,lambda x:31-x):
        d.line((m(6),6,m(4),10),fill='white');d.line((m(4),10,m(4),14),fill='white');d.line((m(3),3,m(0),9),fill='white');d.line((m(0),9,m(0),15),fill='white')
    return I.rotate(0)
OP=[('cuento','CUENTO NUEVO',(castillo,caperuza,magia)),('mision','MISIÓN',(excl,tablon,mapaX)),('mercado','MERCADO',(puesto,saco,monedas)),('cambio','CAMBIO',(yunque,mesa,antes)),('aviso','AVISO',(megafono,letrero,campana))]
if __name__=='__main__':
    CW,CH_=400,262;O=Image.new('RGB',(150+CW*3,CH_*5),(24,12,6))
    for j,(k,n,fs) in enumerate(OP):
        r=anim.RM[k];T=Image.new('RGBA',(75,40),(0,0,0,0))
        for i,p in enumerate(n.split()):L2.tx(T,p,37-L2.lg(p)//2,14+i*11-(5 if ' ' in n else 0),r[3],1,(40,20,10))
        T=T.resize((150,80),0);O.paste(T,(0,j*CH_+90),T)
        for i,f in enumerate(fs):
            C=Image.new('RGBA',(CW-8,CH_-8),(112,150,214,255));F=fuego(250,190,1.3+i*.7+j,1,r);C.alpha_composite(F.crop((0,0,F.width,F.height)).crop((max(0,(F.width-C.width)//2),0,max(0,(F.width-C.width)//2)+C.width,F.height)),(0,C.height-F.height+20) if C.height>=F.height-20 else (0,0)) if F.height-20<=C.height else C.alpha_composite(F.crop(((F.width-C.width)//2,F.height-20-C.height,(F.width+C.width)//2,F.height-20)))
            S=f();S=S.crop(S.getbbox());z=max(2,round(min(176/S.height,300/S.width)));S=borde(S.resize((S.width*z,S.height*z),0),5,(44,20,12))
            m=Image.new('L',C.size);m.paste(S.getchannel('A'),((C.width-S.width)//2,(C.height-S.height)//2+8))
            G=m.filter(ImageFilter.MaxFilter(15)).filter(ImageFilter.GaussianBlur(6));K=Image.new('RGBA',C.size,r[4]+(0,));K.putalpha(G.point(lambda v:int(v*.9)));C.alpha_composite(K);C.alpha_composite(S,((C.width-S.width)//2,(C.height-S.height)//2+8))
            N=Image.new('RGBA',(12,12),(24,12,6,230));L2.txt(N,str(i+1),3,2,(255,255,255),1,(60,60,60));C.alpha_composite(N.resize((48,48),0),(0,0))
            O.paste(C.convert('RGB'),(150+i*CW+4,j*CH_+4))
    O.save('opciones.png')
