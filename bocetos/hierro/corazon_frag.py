from pulso import *
import shutil
C.update(g=(88,88,88),h=(63,63,63),i=(44,44,45),j=(50,40,38),l=(35,29,27),v=(255,83,0),w=(255,137,0),z=(255,189,0))
FR=['................', '................', '................', '......jj........', '.....jgghj......', '....jgghhvl.....', '....jghwhl......', '....jhhzwhv.....', '....jhvhhhwv....', '.....jhhvhl.....', '......jhhwv.....', '.......jhil.....', '........ll......', '................', '................', '................']
FR=dib(FR);TODO['fragmento_corazon']=FR
if __name__=='__main__':
    F=fases(FR);tira(F).save('final/fragmento_corazon.png');K=fases(TODO['corazon_brasa'])
    f=ImageFont.truetype('/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf',28);G=[]
    for s in range(24):
        t=min(1.999,2*(.5-.5*np.cos(2*np.pi*s/24)));p,k=[Image.blend(X[int(t)],X[int(t)+1],t-int(t)) for X in(F,K)]
        S=Image.new('RGBA',(1000,520),(58,28,13,255));d=ImageDraw.Draw(S);d.rectangle((0,0,999,519),outline=(236,166,50,255),width=6)
        def c(x,y,L,I,n):
            d.rectangle((x,y,x+L,y+L),fill=(30,14,7,255),outline=(108,60,26,255),width=5);J=I.resize((16*n,)*2,0);S.alpha_composite(J,(x+(L-16*n)//2+1,y+(L-16*n)//2+1))
        for i in range(4):c(50+205*(i%2),40+205*(i//2),200,p,11)
        d.rectangle((500,236,545,254),fill=(236,166,50,255));d.polygon([(545,215),(580,245),(545,275)],fill=(255,226,134,255));c(625,85,320,k,19)
        d.text((252,480),'4 fragmentos del corazón',font=f,fill=(255,240,206),anchor='mm');d.text((785,440),'Corazón de brasa',font=f,fill=(255,240,206),anchor='mm');G.append(S.convert('RGB'))
    q=[g.quantize(160,dither=0) for g in G];q[0].save('fragmentos_corazon.gif',save_all=True,append_images=q[1:],duration=100,loop=0);G[12].save('/tmp/f.png')
