from pulso import *
import subprocess,shutil
PEP=['................', '................', '................', '................', '.......ddd......', '......dsbsd.....', '.....dsbbrmk....', '.....dbboymk....', '....dssryrmk....', '....dsmromk.....', '....kmmmkk......', '.....kkk........', '................', '................', '................', '................']
TODO['pepita_hierro_brasas']=dib(PEP)
if __name__=='__main__':
    A={n:fases(TODO[n]) for n in('mena_hierro_brasas','mena_profunda_hierro_brasas','pepita_hierro_brasas','lingote_hierro_brasas')};tira(A['pepita_hierro_brasas']).save('final/pepita_hierro_brasas.png')
    f=ImageFont.truetype('/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf',28);shutil.rmtree('/tmp/cua',True);os.makedirs('/tmp/cua');G=[]
    for s in range(48):
        t=min(1.999,2*(.5-.5*np.cos(2*np.pi*s/48)));a,b,p,l=[Image.blend(F[int(t)],F[int(t)+1],t-int(t)) for F in A.values()]
        S=Image.new('RGBA',(1080,1060),(58,28,13,255));d=ImageDraw.Draw(S);d.rectangle((0,0,1079,1059),outline=(236,166,50,255),width=6)
        def c(x,y,L,I,k):
            d.rectangle((x,y,x+L,y+L),fill=(30,14,7,255),outline=(108,60,26,255),width=5);J=I.resize((16*k,)*2,0);S.alpha_composite(J,(x+(L-16*k)//2+1,y+(L-16*k)//2+1))
        def fl(x,y):d.rectangle((x,y-9,x+45,y+9),fill=(236,166,50,255));d.polygon([(x+45,y-30),(x+80,y),(x+45,y+30)],fill=(255,226,134,255))
        T=lambda x,y,e:d.text((x,y),e,font=f,fill=(255,240,206),anchor='mm')
        c(60,50,270,a,16);c(350,50,270,b,16);fl(660,185);c(770,50,270,p,16);T(340,360,'Mena');T(905,360,'Pepita')
        for i in range(9):c(100+170*(i%3),430+170*(i//3),165,p,9)
        fl(645,682);c(750,532,290,l,17);T(350,985,'9 pepitas');T(895,865,'1 lingote')
        S=S.convert('RGB');S.save(f'/tmp/cua/{s:02d}.png');G.append(S)
    q=[g.quantize(160,dither=0) for g in G[::2]];q[0].save('pepitas.gif',save_all=True,append_images=q[1:],duration=100,loop=0);G[24].save('/tmp/p.png')
