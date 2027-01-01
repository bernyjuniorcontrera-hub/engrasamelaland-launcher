"""Símbolo y color de cada tipo de anuncio de CUENTOS"""
from anim import *
import anim
def mapa(t,pal,esp=True):
    f=[l for l in t.strip('\n').split('\n')];w=len(f[0]);I=Image.new('RGBA',(w*(2 if esp else 1),len(f)),(0,0,0,0))
    for y,l in enumerate(f):
        assert len(l)==w,(y,l)
        for x,c in enumerate(l):
            if c!='.':
                I.putpixel((x,y),pal[c]+(255,))
                if esp:I.putpixel((2*w-1-x,y),pal[c]+(255,))
    return I
LOBO=mapa('''
..o........
.oDo.......
.oDDo......
.oDrDo.....
.oDrDDooooo
.oDDDGGGGGG
.oDGGGGGLGG
oDDGGGGGLLG
oDGooGGGGLG
oDGeyooGGLL
oDGGeyyoGLL
ooDGGeeGGLW
.oDDGGGGLWW
..oDDGGLWWW
..ooDDGLWnN
...ooDLWWnn
....oDLWWWn
....oDLLoWW
.....oLoooo
.....oofrrR
......oorrR
.......oLLL
........ooo
''',dict(o=(40,36,48),D=(70,66,82),G=(104,100,118),L=(146,142,156),W=(206,202,208),r=(150,36,40),R=(206,70,66),y=(255,214,64),e=(214,120,30),n=(34,26,34),N=(92,80,92),f=(255,250,236)))
PER=mapa('''
.oooooooooooooooo...
oTTTTTTTTTTTTTTTTo..
oTSSSSSSSSSSSSSSTSo.
.oooPPPPPPPPPPPPooo.
...oPPPPPPPPPPPQo...
...oPPPPggggPPPQo...
...oPPPPgYYGPPPQo...
...oPPPPgYYGPPPQo...
...oPPPPgYYGPPPQo...
...oPPPPgYGGPPPQo...
...oPPPPPGGPPPPQo...
...oPPPPPPPPPPPQo...
...oPPPPggggPPPQo...
...oPPPPgYYGPPPQo...
...oPPPPgGGGPPPQo...
...oPPPPPPPPPPPQo...
.oooPPPPPPPPPPPQooo.
oTTTTTTTTTTTTTTTTTTo
oTSSSSSSSSSSSSSSSSTo
.oooooooooooooooooo.
''',dict(o=(96,58,30),T=(250,228,172),S=(206,160,98),P=(244,218,158),Q=(214,174,112),g=(20,104,50),Y=(84,214,96),G=(36,148,66)),False)
def cambio(it):
    """el item que cambió, rodeado por dos flechas que dan la vuelta"""
    n=it.width+16;I=Image.new('RGBA',(n,n),(0,0,0,0));c=(n-1)/2;R=n/2-3.2;q=I.load()
    for y in range(n):
        for x in range(n):
            a=math.degrees(math.atan2(y-c,x-c))%180;r=math.hypot(x-c,y-c)
            if abs(r-R)<1.7 and 18<a<128:q[x,y]=(255,226,120,255) if r<R else (232,160,44,255)
    for s in(0,180):                                     # puntas
        a=math.radians(128+s);px,py=c+R*math.cos(a),c+R*math.sin(a);tx,ty=-math.sin(a),math.cos(a);nx,ny=math.cos(a),math.sin(a)
        for y in range(n):
            for x in range(n):
                u=(x-px)*tx+(y-py)*ty;v=(x-px)*nx+(y-py)*ny
                if -1<=u<=5.5 and abs(v)<=5.2*(1-u/6.2):q[x,y]=(255,226,120,255) if v<0 else (232,160,44,255)
    I.alpha_composite(it,(8,8));return I
U='/home/claude/boceto/hud/t/';V='/tmp/ref/mc/assets/minecraft/textures/item/';IT='/home/claude/coins/mod-engrasacoins/src/main/resources/assets/engrasacoins/textures/item/'
AR='/home/claude/artefactos/mod-artefactos/src/main/resources/assets/artefactos/textures/item/espada_brasas.png'
def ab(p):
    I=Image.open(p).convert('RGBA');I=I.crop((0,0,I.width,I.width));return I.crop(I.getbbox()) if 'espada' not in p else I
anim.RM.update(jefe=[(58,4,10),(158,16,26),(212,34,36),(246,88,70),(255,206,186)],cuento=[(10,26,84),(30,78,190),(56,128,236),(122,190,255),(222,242,255)],mision=[(6,50,26),(24,122,54),(54,176,76),(136,226,112),(232,255,206)],mercado=[(92,54,4),(214,146,14),(248,192,36),(255,226,98),(255,250,206)],cambio=RAMPA['cambio'],aviso=[(14,62,74),(62,150,166),(122,206,214),(190,240,240),(246,255,255)])
SIM=dict(jefe=LOBO,cuento=ab(IT+'libro_volcan.png'),mision=PER,mercado=ab(U+'gold_coin.png'),cambio=cambio(ab(AR)),aviso=ab(V+'bell.png'))
NOM=dict(jefe='JEFE DEL SÁBADO',cuento='CUENTO NUEVO',mision='MISIÓN',mercado='MERCADO Y BANCO',cambio='CAMBIO',aviso='AVISO DEL SERVER')
def item(t):
    i=t[4];k=max(3,round((218 if t[0]=='cambio' else 172)/max(i.size)));return borde(i.resize((i.width*k,i.height*k),0),5,(44,20,12))
anim.item=item
if __name__=='__main__':
    print({k:v.size for k,v in SIM.items()})
    O=Image.new('RGB',(3*480,2*560),(24,12,6))
    for i,k in enumerate(SIM):
        F=Image.open('/home/claude/boceto/hoguera/fondo.png').convert('RGBA') if 0 else L2.FN.convert('RGBA');F.alpha_composite(cuadro((k,0,0,0,SIM[k]),4.2+i*.13))
        C=F.crop((CX-236,160,CX+236,672));T=Image.new('RGBA',(160,14),(0,0,0,0));n=NOM[k];L2.tx(T,n,80-L2.lg(n)//2,4,anim.RM[k][3],1,(40,20,10));T=T.resize((480,42),0)
        x,y=i%3*480,i//3*560;O.paste(C.convert('RGB'),(x+4,y+4));O.paste(T,(x,y+514),T)
    O.save('simbolos.png')
