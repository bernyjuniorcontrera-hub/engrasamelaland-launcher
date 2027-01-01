from capa import *
from PIL import ImageDraw,ImageFont
import subprocess,shutil,os
from multiprocessing import Pool
f=ImageFont.truetype('/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf',28);T='steve.png';FPS=20;N=100
su=lambda x:(lambda x:x*x*(3-2*x))(min(1,max(0,x)))
def cuadro(n):
    s=n/FPS;g=su((s-1.6)/.35)-su((s-4.6)/.35);v=1-g;o=np.sin(s*2*np.pi*(2.4 if g<.5 else 1.6))
    ab=np.radians(80)*g+np.radians(38+4*o)*v;inc=np.radians(65)*g;pi=.12*o*v
    Q=mover(steve(T,(0,0),ab,pi,-inc*.85)+capa((0,0),ab if g>.02 else np.radians(38+4*o),.8*v,o,plan=g,cab=-inc*.85),rx(inc),(0,10,0))
    S=Image.new('RGB',(1090,720),(120,167,255));im=[]
    for i,(y,p) in enumerate(((-35,10),(145,14))):
        A=Image.new('RGB',(520,600),(120,167,255));d=ImageDraw.Draw(A);r=np.random.default_rng(3+i)
        for j in range(5):                         # nubes que suben: rápido al caer, lento al planear
            w=int(r.integers(90,190));x=int(r.integers(-40,430));d0=640*(min(s,1.6)*1.5+max(0,min(s,4.6)-1.6)*.3125+max(0,s-4.6)*1.5)
            yy=int((r.integers(0,760)-d0)%760)-80;d.rectangle((x,yy,x+w,yy+26),fill=(236,243,255));d.rectangle((x+20,yy-18,x+w-30,yy),fill=(236,243,255))
        I=dibujar(Q,y,p,W=520,H=600,k=12.5,cy=8,fondo=np.array(A.resize((1040,1200),0)));S.paste(I,(20+530*i,20))
    d=ImageDraw.Draw(S);d.rectangle((0,620,1089,719),fill=(58,28,13));d.rectangle((0,0,1089,719),outline=(236,166,50),width=6);d.rectangle((540,20,549,620),fill=(58,28,13))
    d.text((545,668),'Cayendo, capa cerrada' if g<.5 else 'Planeando, capa abierta',font=f,fill=(255,240,206),anchor='mm');return S
if __name__=='__main__':
    shutil.rmtree('/tmp/cai',True);os.makedirs('/tmp/cai')
    with Pool() as P:G=P.map(cuadro,range(N))
    for i,x in enumerate(G):x.save(f'/tmp/cai/{i:03d}.png')
    subprocess.run('ffmpeg -y -loglevel error -stream_loop 2 -framerate 20 -i /tmp/cai/%03d.png -c:v libx264 -crf 17 -pix_fmt yuv420p -movflags +faststart capa_caida.mp4',shell=True,check=True)
    q=[x.resize((818,540)).quantize(128,dither=0) for x in G[::2]];q[0].save('capa_caida.gif',save_all=True,append_images=q[1:],duration=100,loop=0)
    W=Image.new('RGB',(2180,1440));[W.paste(G[k],(1090*(i%2),720*(i//2))) for i,k in enumerate((8,34,37,60))];W.save('/tmp/ca.png')
