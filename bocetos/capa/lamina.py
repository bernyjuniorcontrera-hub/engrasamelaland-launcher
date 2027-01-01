from capa import *
from PIL import ImageDraw,ImageFont
f=ImageFont.truetype('/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf',26);T='steve.png'
it=Image.open('/home/claude/artefactos/mod-artefactos/src/main/resources/assets/artefactos/textures/item/capa_ceniza.png').convert('RGBA')
S=Image.new('RGB',(1290,1590),(58,28,13));d=ImageDraw.Draw(S);d.rectangle((0,0,1289,1589),outline=(236,166,50),width=6)
def pon(v,x,y,e):
    d.rectangle((x-4,y-4,x+v.width+3,y+v.height+3),fill=(108,60,26));S.paste(v,(x,y));d.text((x+v.width/2,y+v.height+24),e,font=f,fill=(255,240,206),anchor='mm')
A=Image.new('RGBA',(400,560),(30,14,7,255));I=it.resize((390,390),0);A.alpha_composite(I,(5,85));pon(A.convert('RGB'),30,30,'El item')
q=dict(W=400,H=560,k=14.8,cy=6.6)
pon(dibujar(steve(T)+capa(),0,0,**q),445,30,'De frente');pon(dibujar(steve(T)+capa(),-32,12,**q),860,30,'De lado')
q['H']=440;q['k']=11.8;q['cy']=6.6
pon(dibujar(steve(T)+capa(),180,0,**q),30,650,'Por detrás');pon(dibujar(steve(T)+capa(),148,14,**q),445,650,'Por detrás, de lado');pon(dibujar(steve(T,(.6,-.6),0,.5)+capa((.6,-.6),0,.12),-60,8,**q),860,650,'Caminando')
q=dict(W=605,H=370,k=10,cy=6.6)
pon(dibujar(steve(T,(0,0),1.4)+capa((0,0),1.4),180,0,**q),30,1150,'Planeando, por detrás');pon(dibujar(steve(T,(0,0),1.4)+capa((0,0),1.4),-20,-15,**q),655,1150,'Planeando, de frente')
S.save('capa_nueva.png')
