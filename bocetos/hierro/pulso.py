"""La brasa que se apaga y se prende. Cada textura son 3 cuadros (apagada, tibia, encendida); el juego funde uno con otro."""
import sys,numpy as np
from PIL import Image,ImageDraw,ImageFont
sys.path.insert(0,'/home/claude/boceto/hierro');sys.path.insert(0,'/home/claude/boceto/espada')
import os;os.chdir('/home/claude/boceto/hierro')
from hierro import *
import calor
COR='/home/claude/coins/mod-engrasacoins/src/main/resources/assets/engrasacoins/textures/item/corazon_brasa.png'
def fases(I):
    a=np.array(I.convert('RGBA'));r=a[...,:3].astype(float);w=(r[...,0]>r[...,2]+60)&(a[...,3]>0);o=[]
    L=(r[...,0]*.3+r[...,1]*.6+r[...,2]*.1)/255
    frio=np.stack([58+70*L,40+30*L,42+14*L],-1);viva=np.clip(r*1.06+np.array((8,14,10)),0,255)
    for k in(0,.55,1):
        b=a.copy();q=frio*(1-k)+(viva if k==1 else r)*k;b[...,:3][w]=q[w];o.append(Image.fromarray(b))
    return o
def tira(F):
    n=F[0].width;t=Image.new('RGBA',(n,n*len(F)));[t.paste(f,(0,n*i)) for i,f in enumerate(F)];return t
TODO={'mena_hierro_brasas':P[0][1],'mena_profunda_hierro_brasas':P[1][1],'hierro_brasas_crudo':P[2][1],'lingote_hierro_brasas':P[3][1],'corazon_brasa':Image.open(COR).convert('RGBA').crop((0,0,16,16)) if Image.open(COR).width==16 else Image.open(COR).convert('RGBA')}
if __name__=='__main__':
    os.makedirs('final',exist_ok=True)
    A={n:fases(I) for n,I in TODO.items()}
    for n,F in A.items():tira(F).save(f'final/{n}.png')
    f=ImageFont.truetype('/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf',22);G=[]
    mezcla=lambda F,t:Image.blend(F[int(t)],F[min(2,int(t)+1)],t-int(t))
    V2='/tmp/ref/mc/assets/minecraft/textures/item/';M='/home/claude/coins/mod-engrasacoins/src/main/resources/assets/engrasacoins/textures/item/';op=lambda q:Image.open(q).convert('RGBA')
    esp=[calor.espada(i) for i in range(4)]
    for s in range(24):
        t=2*(.5-.5*np.cos(2*np.pi*s/24));X={n:mezcla(F,min(1.999,t)) for n,F in A.items()}
        S=Image.new('RGBA',(1200,800),(58,28,13,255));d=ImageDraw.Draw(S);d.rectangle((0,0,1199,799),outline=(236,166,50,255),width=5)
        def c(x,y,L,I):
            d.rectangle((x,y,x+L,y+L),fill=(30,14,7,255),outline=(108,60,26,255),width=4);k=(L-8)//I.width;J=I.resize((I.width*k,)*2,0);S.alpha_composite(J,(x+(L-J.width)//2+1,y+(L-J.width)//2+1))
        for i,(n,e) in enumerate(zip(X,('Mena','Mena profunda','Crudo','Lingote','Corazón'))):c(28+232*i,28,216,X[n]);d.text((136+232*i,268),e,font=f,fill=(255,240,206),anchor='mm')
        h=X['lingote_hierro_brasas'];fr=op(M+'fragmento_brasa.png');R=[h,X['corazon_brasa'],h,fr,op(V2+'netherite_sword.png'),fr,h,op(V2+'blaze_rod.png'),h]
        for i,I in enumerate(R):c(28+136*(i%3),340+136*(i//3),132,I)
        d.rectangle((455,533,500,547),fill=(236,166,50,255));d.polygon([(500,515),(530,540),(500,565)],fill=(255,226,134,255))
        c(550,384,300,esp[0]);d.text((700,715),'Fría',font=f,fill=(255,240,206),anchor='mm')
        for i in(1,2,3):c(880+(i-1)%2*150,384+(i-1)//2*158,144,calor.espada(3,s//2%4) if i==3 else esp[i])
        d.text((1030,715),'Tibia, al rojo, ígnea',font=f,fill=(255,240,206),anchor='mm');G.append(S.convert('RGB'))
    G[12].save('boceto_brasa_pulso.png');G[0].save('boceto_brasa_apagada.png')
    q=[g.quantize(200,dither=0) for g in G];q[0].save('hierro_brasas_animado.gif',save_all=True,append_images=q[1:],duration=100,loop=0)
