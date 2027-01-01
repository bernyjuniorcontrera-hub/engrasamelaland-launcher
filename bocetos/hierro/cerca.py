from pulso import *
import subprocess,shutil
A={n:fases(TODO[n]) for n in('mena_hierro_brasas','mena_profunda_hierro_brasas','corazon_brasa')}
st,dp=[Image.open(V+f'block/{b}.png').convert('RGBA') for b in('stone','deepslate')]
f=ImageFont.truetype('/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf',30);shutil.rmtree('/tmp/cua',True);os.makedirs('/tmp/cua');G=[]
def pared(b,m):
    W=Image.new('RGBA',(48,48))
    for y in range(3):
        for x in range(3):W.paste(m if (x,y) in((1,1),(2,1),(1,2)) else b,(x*16,y*16))
    return W.resize((480,480),0)
for s in range(48):
    t=min(1.999,2*(.5-.5*np.cos(2*np.pi*s/48)));a,b,c=[Image.blend(F[int(t)],F[int(t)+1],t-int(t)) for F in A.values()]
    S=Image.new('RGBA',(1080,1200),(58,28,13,255));d=ImageDraw.Draw(S);d.rectangle((0,0,1079,1199),outline=(236,166,50,255),width=6)
    S.paste(pared(st,a),(40,40));S.paste(pared(dp,b),(560,40))
    d.rectangle((300,610,779,1089),fill=(30,14,7,255),outline=(108,60,26,255),width=6);h=c.resize((448,448),0);S.alpha_composite(h,(316,626))
    for x,y,e in((280,560,'Mena en piedra'),(800,560,'Mena en pizarra'),(540,1130,'Corazón de brasa')):d.text((x,y),e,font=f,fill=(255,240,206),anchor='mm')
    S=S.convert('RGB');S.save(f'/tmp/cua/{s:02d}.png');G.append(S)
q=[g.quantize(160,dither=0) for g in G[::2]];q[0].save('menas_y_corazon.gif',save_all=True,append_images=q[1:],duration=100,loop=0)
subprocess.run('ffmpeg -y -loglevel error -stream_loop 4 -framerate 20 -i /tmp/cua/%02d.png -c:v libx264 -crf 14 -pix_fmt yuv420p -movflags +faststart menas_y_corazon.mp4',shell=True,check=True)
W=Image.new('RGB',(1620,600));[W.paste(G[i].resize((540,600)),(540*k,0)) for k,i in enumerate((0,12,24))];W.save('/tmp/c.png')
