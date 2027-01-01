import sys,os,shutil,subprocess
sys.path.insert(0,'/home/claude/boceto/espada')
import calor
from PIL import Image,ImageDraw,ImageFont
B='/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf';f=ImageFont.truetype(B,46);g=ImageFont.truetype(B,30)
N=('Fría','Tibia','Al rojo','Ígnea');D=('10','11','12.5','14');CO=((200,210,216),(255,190,110),(255,130,50),(255,226,110))
shutil.rmtree('/tmp/cue',True);os.makedirs('/tmp/cue');n=0;G=[];FPS=20
def cuadro(h,sub,fr):
    i=min(3,h//4);I=calor.espada(3,(fr//2)%4) if i==3 else calor.espada(i)
    S=Image.new('RGBA',(1080,1300),(58,28,13,255));d=ImageDraw.Draw(S);d.rectangle((0,0,1079,1299),outline=(236,166,50,255),width=6)
    d.rectangle((140,40,939,839),fill=(30,14,7,255),outline=(108,60,26,255),width=6)
    k=768//I.width;o=(10 if sub<2 else 0);S.alpha_composite(I.resize((I.width*k,)*2,0),(156+o,56-o))
    d.text((540,900),N[i],font=f,fill=CO[i]+(255,),anchor='mm');d.text((540,958),f'Daño: {D[i]}',font=g,fill=(255,240,206,255),anchor='mm')
    for j in range(12):
        x=93+75*j;d.rectangle((x,1005,x+62,1035),fill=(CO[min(3,(j+1)//4)] if j<h else (30,14,7))+(255,),outline=(108,60,26,255),width=3)
    d.text((540,1068),f'Golpes: {h}',font=g,fill=(255,240,206,255),anchor='mm')
    for j in range(4):
        x=240+155*j;d.rectangle((x,1110,x+135,1245),fill=(30,14,7,255),outline=((255,226,134) if j==i else (108,60,26))+(255,),width=6 if j==i else 4)
        J=calor.espada(3,(fr//2)%4) if j==3 else calor.espada(j);q=112//J.width;J=J.resize((J.width*q,)*2,0);S.alpha_composite(J,(x+(136-J.width)//2,1110+(136-J.width)//2))
    return S.convert('RGB')
sec=[(0,24)]+[(h,24 if h in(4,8) else 9) for h in range(1,12)]+[(12,60)]+[(h,6) for h in range(11,0,-1)]
for h,l in sec:
    for s in range(l):
        I=cuadro(h,s if h and n<sum(x[1] for x in sec[:13]) else 9,n);I.save(f'/tmp/cue/{n:03d}.png');G.append(I);n+=1
subprocess.run(f'ffmpeg -y -loglevel error -stream_loop 1 -framerate {FPS} -i /tmp/cue/%03d.png -c:v libx264 -crf 15 -pix_fmt yuv420p -movflags +faststart espada_cambiando.mp4',shell=True,check=True)
q=[x.resize((720,867),0).quantize(200,dither=0) for x in G[::2]];q[0].save('espada_cambiando.gif',save_all=True,append_images=q[1:],duration=100,loop=0)
W=Image.new('RGB',(2160,650))
for a,h in enumerate((0,5,9,12)):W.paste(cuadro(h,9,a).resize((540,650)),(540*a,0))
W.save('/tmp/e.png')
