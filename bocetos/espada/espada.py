import numpy as np
from PIL import Image,ImageDraw,ImageFont
A='/tmp/art/mod-artefactos/src/main/resources/assets/artefactos/textures/item/'
N=24
H=dict(o=(66,72,78),b=(238,242,242),l=(198,205,208),m=(154,162,167),d=(110,118,124))      # hierro del escudo
W=dict(o=(72,38,20),l=(184,116,62),m=(146,86,44),d=(104,58,30))
F=dict(y=(255,226,110),o=(255,150,40),r=(226,84,20),R=(150,46,14))
im=np.zeros((N,N,4),'uint8')
def p(x,y,c):
    if 0<=x<N and 0<=y<N: im[y,x]=c+(255,)
# hoja: x+y dice el lado (20 arriba-izquierda, 26 abajo-derecha), x-y lo largo
T={20:'d',21:'b',22:'l',23:'l',24:'m',25:'d',26:'o'}
for y in range(N):
    for x in range(N):
        b,a=x+y,x-y
        if -4<=a<=22 and b in T:
            q=abs(b-23);w=(23-a)/1.6
            if q<=min(3,w):p(x,y,H['o' if b>23 and q+1>w else 'd' if b<23 and q+1>w else T[b]])
# brillos sueltos en el filo claro
for x,y in((13,8),(17,4),(18,3)):p(x,y,(255,255,255))
# grietas de brasa: del centro hacia abajo, mas vivas junto a la guarda
for x,y,c in((10,13,'y'),(11,12,'y'),(11,13,'o'),(12,12,'o'),(12,11,'y'),(13,11,'r'),(13,10,'o'),(14,9,'o'),(14,10,'r'),(15,8,'o'),(15,9,'R'),(16,7,'r'),(17,7,'R'),(17,6,'r'),(18,5,'R')):p(x,y,F[c])
# empuñadura de cuero
for x,y,c in((5,17,'l'),(6,17,'m'),(5,18,'m'),(4,18,'l'),(6,18,'d'),(4,19,'m'),(3,19,'l'),(5,19,'d'),(3,20,'d'),(2,20,'m'),(4,20,'o'),(3,21,'o'),(6,19,'o'),(5,20,'o')):p(x,y,W[c])
for x,y,c in((4,17,'o'),(3,18,'o'),(2,19,'o')):p(x,y,W[c])
# pomo
for x,y,c in((0,21,'d'),(1,20,'d'),(1,21,'b'),(2,21,'l'),(0,22,'l'),(1,22,'m'),(2,22,'d'),(1,23,'o'),(2,23,'o'),(3,22,'o'),(0,23,'d')):p(x,y,H[c])
# guarda: dos brazos de hierro con la punta doblada hacia la hoja
for x,y,c in((3,10,'d'),(4,9,'d'),(5,9,'o'),(4,10,'b'),(5,10,'l'),(3,11,'l'),(4,11,'l'),(5,11,'m'),(6,11,'d'),(4,12,'d'),(5,12,'l'),(6,12,'m'),(5,13,'d'),(6,13,'l'),(3,12,'o'),(4,13,'o'),(7,12,'d'),
   (10,17,'m'),(11,17,'d'),(10,18,'d'),(11,18,'m'),(12,18,'d'),(11,19,'d'),(12,19,'l'),(13,18,'o'),(13,19,'m'),(14,18,'d'),(14,19,'d'),(12,20,'o'),(13,20,'o'),(11,20,'o'),(10,19,'o'),(14,20,'o'),(11,16,'o')):p(x,y,H[c])
# boton redondo con la brasa, como el del escudo
B=[".dld.","dbryd","lryom","dyord",".dmo."]
B=[".dlld.","dbrrmd","lroyro","lryorm","dmrrdo",".domo."]
for j,f in enumerate(B):
    for i,c in enumerate(f):
        if c in'ry' or (c=='o' and 1<i<4 and 1<j<4):p(5+i,12+j,F[c])
        elif c!='.':p(5+i,12+j,H[c])
Image.fromarray(im).save('espada_nueva.png')
S=Image.new('RGBA',(1500,640),(44,26,16,255));d=ImageDraw.Draw(S);f=ImageFont.truetype('/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf',26)
def c(I,x,y,L,t=None):
    d.rectangle((x,y,x+L,y+L),fill=(30,14,7,255),outline=(150,80,20,255),width=4);k=(L-16)//max(I.size);J=I.resize((I.width*k,I.height*k),0);S.alpha_composite(J,(x+(L-J.width)//2,y+(L-J.height)//2))
    if t:d.text((x+L//2,y+L+24),t,font=f,fill=(255,240,206),anchor='mm')
o=lambda n:Image.open(A+n+'.png').convert('RGBA')
n=Image.fromarray(im)
c(o('espada_brasas'),20,20,410,'Ahora');c(n,450,20,500,'Propuesta')
for q,z in enumerate(('escudo_brasas','guantelete_tizon','botas_chispa','capa_ceniza')):c(o(z),980+250*(q%2),20+260*(q//2),240)
d.text((1225,550),'El resto del juego de artefactos',font=f,fill=(255,240,206),anchor='mm')
S.convert('RGB').save('boceto_espada.png')
