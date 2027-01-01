from PIL import Image,ImageDraw,ImageFont
T='/assets/engrasamelaland/textures/font/tab_logo.png'
o=Image.open('/tmp/rp/o'+T).convert('RGBA');n=Image.open('/tmp/rp/n'+T).convert('RGBA')
ob=o.getchannel('A').point(lambda a:255*(a>40)).getbbox();nb=n.getchannel('A').point(lambda a:255*(a>40)).getbbox()
print('viejo',o.size,ob,'ancho juego',o.width*30/o.height,'visible',(ob[2]-ob[0])*30/o.height,(ob[3]-ob[1])*30/o.height)
print('nuevo',n.size,nb,'visible',(nb[2]-nb[0])*52/n.height,(nb[3]-nb[1])*52/n.height)
S=Image.open('/home/claude/boceto/tab/tab_en_el_juego.png').convert('RGBA');Z=4
# logo nuevo recortado, mismo alto total que el viejo
L=n.crop(nb);vh=(ob[3]-ob[1])*30/o.height;vw=(ob[2]-ob[0])*30/o.height
h=vh;w=L.width*h/L.height
print('cuentos queda',w,h)
B=S.copy();
q=B.load()
for y in range(470):
  a,b=q[590,y],q[1330,y]
  for x in range(595,1326):
    t=(x-595)/731;q[x,y]=tuple(round(a[i]+(b[i]-a[i])*t) for i in range(3))+(255,)
d=Image.new('RGBA',S.size);D=ImageDraw.Draw(d)
pw=max(int(w)+16,118);x0=(480-pw)//2;y0=7
ph=int(h)+8+6+11+6+21
def r(x,y,a,b,c):D.rectangle((x*Z,y*Z,(x+a)*Z-1,(y+b)*Z-1),fill=c)
OR=(236,166,50,255);OC=(255,226,134,255)
r(x0,y0,pw,ph,(43,20,9,214));
for a in((x0,y0,pw,1),(x0,y0+ph-1,pw,1),(x0,y0,1,ph),(x0+pw-1,y0,1,ph)):r(*a,OR)
for x in(x0-1,x0+pw-2):
  for y in(y0-1,y0+ph-2):r(x,y,3,3,OC)
def linea(y):
  q=(pw-16)//2-10;m=240
  r(m-10-q,y,q,1,OR);r(m+10,y,q,1,OR)
  for i in range(3):
    k=2-i
    r(m-k,y-i,2*k+1,1,OC);r(m-k,y+i,2*k+1,1,OC)
yl=y0+4+int(h)+5;linea(yl);linea(yl+17)
r(240-49,yl+4,98,9,(92,50,20,232))
B.alpha_composite(d)
B.alpha_composite(L.resize((int(w*Z),int(h*Z)),Image.LANCZOS),(int((240-w/2)*Z),(y0+4)*Z))
# fila y textos tal como salen en el juego
def quita(c):
  # texto: pixeles claros sobre panel
  c=c.copy();p=c.load()
  for y in range(c.height):
    for x in range(c.width):
      R,G,Bb,_=p[x,y]
      if R<110 and G<90:p[x,y]=(0,0,0,0)
  return c
B.alpha_composite(S.crop((766,294,1158,330)),(960-194,(yl+4)*Z-2))
B.alpha_composite(quita(S.crop((740,370,1180,440))),(740,(yl+21)*Z))
B.convert('RGB').save('/home/claude/boceto/tab/tab_tamano.png')
A=S.crop((440,0,1480,540));C=B.crop((440,0,1480,540))
X=Image.new('RGB',(1040,1180),(24,16,12));f=ImageFont.truetype('/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf',30);e=ImageDraw.Draw(X)
e.text((20,10),'AHORA (logo de 52)',font=f,fill=(255,240,206));X.paste(A.convert('RGB'),(0,50))
e.text((20,600),'CON EL TAMAÑO ANTERIOR (logo de 30)',font=f,fill=(255,226,134));X.paste(C.convert('RGB'),(0,640));X.save('/home/claude/boceto/tab/tab_comparado.png')
