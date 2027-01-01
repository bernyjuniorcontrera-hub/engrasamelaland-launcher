import numpy as np
from PIL import Image,ImageDraw,ImageFont
N=24
H=dict(o=(66,72,78),b=(238,242,242),l=(198,205,208),m=(154,162,167),d=(110,118,124))
W=dict(o=(122,62,8),l=(255,240,130),m=(255,196,40),d=(206,122,14))                       # mango de vara de blaze
BR=[dict(y=(150,74,44),o=(112,54,38),r=(92,46,38),R=(104,84,82)),   # fria: grietas apagadas
    dict(y=(255,214,100),o=(255,146,38),r=(226,84,20),R=(160,60,26)),
    dict(y=(255,240,160),o=(255,196,70),r=(255,140,36),R=(240,96,24)),
    dict(y=(255,252,214),o=(255,232,130),r=(255,206,84),R=(255,176,54))]
RO={'b':(255,196,120),'l':(250,138,58),'m':(226,92,34),'d':(178,56,24),'o':(112,32,20)}      # hierro al rojo
IG={'b':(255,226,120),'l':(255,190,66),'m':(255,146,36),'d':(232,86,20),'o':(158,40,16)}      # igneo
mez=lambda a,b,k:tuple(int(p+(q-p)*k) for p,q in zip(a,b))
def espada(f,cu=0):
    im=np.zeros((N,N,4),'uint8');B=BR[f]
    def p(x,y,c):
        if 0<=x<N and 0<=y<N:im[y,x]=tuple(c)+(255,)
    T={20:'d',21:'b',22:'l',23:'l',24:'m',25:'d',26:'o'}
    def col(k,a):                                   # a: 0 junto a la guarda, 1 en la punta
        if f<2:return H[k]
        if f==2:return mez(RO[k],H[k],max(0,min(1,(a-.28)/.62)))
        return IG[k]
    for y in range(N):
        for x in range(N):
            b,a=x+y,x-y
            if -4<=a<=22 and b in T:
                q=abs(b-23);w=(23-a)/1.6
                if q<=min(3,w):
                    k='o' if b>23 and q+1>w else 'd' if b<23 and q+1>w else T[b];p(x,y,col(k,(a+4)/26))
    if f<2:
        for x,y in((13,8),(17,4),(18,3)):p(x,y,(255,255,255))
    G=[(10,13,'y'),(11,12,'y'),(11,13,'o'),(12,12,'o'),(12,11,'y'),(13,11,'r'),(13,10,'o'),(14,9,'o'),(14,10,'r'),(15,8,'o'),(15,9,'R'),(16,7,'r'),(17,7,'R'),(17,6,'r'),(18,5,'R')]
    if f>=2:G+=[(16,8,'R'),(18,6,'R'),(19,4,'r')]
    for x,y,c in G:p(x,y,B[c])
    if f==3:                                        # nucleo casi blanco y lenguas de fuego que cambian en cada cuadro
        for i in range(12):
            x,y=10+i,13-i
            if (i+cu)%4!=0:p(x,y,(255,250,206) if (i+cu)%2 else (255,236,150))
        L=[[(12,7),(12,6),(16,3),(17,2),(20,6),(15,11)],[(13,6),(13,5),(12,7),(18,1),(17,2),(18,8),(19,7)],[(14,5),(11,8),(11,7),(19,0),(18,1),(16,10)],[(10,9),(10,8),(15,4),(15,3),(20,0),(21,4),(14,12)]][cu]
        for i,(x,y) in enumerate(L):
            if not im[y,x,3] or x+y<=20 or x+y>=26:p(x,y,[(255,150,40),(255,206,84),(232,86,20)][i%3])
    esp=lambda x,y:(23-y,23-x)
    cal=lambda c,d:mez(H[c],RO[c],[0,0,.45,.8][f]*d)
    # mango: igual a los dos lados del eje
    for t in range(4):
        x,y=5-t,18+t;p(x,y,W['l' if t%2==0 else 'm']);p(x,y-1,W['m' if t%2==0 else 'd']);p(x+1,y,W['d' if t%2==0 else 'm']);p(x-1,y-1,W['o']) if t<3 else None;p(x+1,y+1,W['o']) if t<3 else None
    for x,y,c in((0,21,'d'),(1,21,'b'),(2,21,'l'),(0,22,'l'),(1,22,'l'),(2,22,'m'),(0,23,'d'),(1,23,'o'),(2,23,'o'),(3,22,'o'),(1,20,'d')):p(x,y,H[c])
    # guarda: un brazo y su reflejo exacto en la diagonal, mas oscuro por estar en la sombra
    A=[(3,9,'d'),(4,9,'b'),(5,9,'d'),(3,10,'b'),(4,10,'l'),(5,10,'l'),(6,10,'d'),(3,11,'d'),(4,11,'l'),(5,11,'l'),(6,11,'l'),(7,11,'d'),(4,12,'d'),(5,12,'l'),(6,12,'m'),(7,12,'m'),(5,13,'d')]
    S={'b':'l','l':'m','m':'d','d':'o'}
    for x,y,c in A:
        p(x,y,cal(c,1));X,Y=esp(x,y);p(X,Y,cal(S[c],1))
    R=[".dlld.","dbrrmd","lroyrm","lryord","dmrrdo",".ddoo."]
    for j,q in enumerate(R):
        for i,c in enumerate(q):
            if c=='.':continue
            if c in'ry' or (c=='o' and 1<i<4 and 1<j<4):p(5+i,13+j,B[{'r':'r','o':'o','y':'y'}[c]])
            else:p(5+i,13+j,cal(c,.8))
    return Image.fromarray(im)
if __name__=='__main__':
    for f in range(3):espada(f).save(f'espada_{f}.png')
    t=Image.new('RGBA',(N,N*4));[t.paste(espada(3,c),(0,N*c)) for c in range(4)];t.save('espada_3.png')
    f=ImageFont.truetype('/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf',26);S=Image.new('RGBA',(1660,500),(44,26,16,255));d=ImageDraw.Draw(S)
    for i,n in enumerate(('Fría','Tibia','Al rojo','Ígnea')):
        x=20+410*i;d.rectangle((x,20,x+390,410),fill=(30,14,7,255),outline=(150,80,20,255),width=4);J=espada(i).resize((360,360),0);S.alpha_composite(J,(x+15,35));d.text((x+195,450),n,font=f,fill=(255,240,206),anchor='mm')
    S.convert('RGB').save('boceto_calor.png')
