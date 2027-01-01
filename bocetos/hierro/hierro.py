from PIL import Image,ImageDraw,ImageFont
V='/tmp/ref/mc/assets/minecraft/textures/'
C=dict(b=(232,238,240),s=(190,199,205),m=(142,152,161),d=(96,105,115),k=(62,69,79),y=(255,220,112),o=(255,150,40),r=(214,78,24),R=(140,44,20))
MENA=["................",
"..........dmd...",
"...dm....dsom...",
"..dsorm...mrk...",
"..msyos....k....",
"...morsk........",
"....kk.....dm...",
"..........dsorm.",
".dm.......msyok.",
"dsrm.......mork.",
".mok...dm...kk..",
"..k...dsorm.....",
"......msyosk....",
".......kmrk..dm.",
".........k...mrk",
"................"]
CRUDO=["................",
"......kddk......",
"....kdssbsdk....",
"...kdsbbsssmk...",
"..kdsbsrosssmk..",
"..dssmryyosmmk..",
".kmsmroyorrmmdk.",
".kmmmkroRkmsmdk.",
".kdmmdkRkdsbsmk.",
"..kdmmmkksbsrmk.",
"..kddmmmdmsroyk.",
"...kddmmddmrork.",
"....kkddkkdmRk..",
"......kk..kkk...",
"................",
"................"]
LING=["................",
"................",
"..........dd....",
".......dddsmd...",
"....dddsssrsmd..",
".dddssssroysssd.",
"dbsssssryorssbmk",
"dsbbssroyrsbbmmk",
"dmssbbbrobbmdmmk",
"dmmssmbbbmmddmkk",
".dmmsmbmmdrddkk.",
".kdmmsbmdrodkk..",
"..kdmmsmddkk....",
"...kkdmkkk......",
".....kk.........",
"................"]
def dib(P,base=None):
    I=Image.open(V+base).convert('RGBA') if base else Image.new('RGBA',(16,16));
    for y,f in enumerate(P):
        for x,c in enumerate(f):
            if c in C:I.putpixel((x,y),C[c]+(255,))
    return I
P=[('Mena',dib(MENA,'block/stone.png')),('Mena profunda',dib(MENA,'block/deepslate.png')),('Crudo',dib(CRUDO)),('Lingote',dib(LING))]
for n,I in zip(('mena','mena_profunda','crudo','lingote'),P):I[1].save(n+'.png')
if __name__=='__main__':
    f=ImageFont.truetype('/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf',28);S=Image.new('RGBA',(1500,1010),(58,28,13,255));d=ImageDraw.Draw(S)
    d.rectangle((0,0,1499,1009),outline=(236,166,50,255),width=6)
    def c(x,y,L,I=None):
        d.rectangle((x,y,x+L,y+L),fill=(30,14,7,255),outline=(108,60,26,255),width=5)
        if I:k=(L-10)//I.width;J=I.resize((I.width*k,)*2,0);S.alpha_composite(J,(x+(L-J.width)//2+1,y+(L-J.width)//2+1))
    for i,(n,I) in enumerate(P):c(40+360*i,40,335,I);d.text((207+360*i,405),n,font=f,fill=(255,240,206),anchor='mm')
    M='/home/claude/coins/mod-engrasacoins/src/main/resources/assets/engrasacoins/textures/item/';o=lambda q:Image.open(q).convert('RGBA');h=P[3][1]
    G=[h,o(M+'corazon_brasa.png'),h,o(M+'fragmento_brasa.png'),o(V+'item/netherite_sword.png'),o(M+'fragmento_brasa.png'),h,o(V+'item/blaze_rod.png'),h]
    for i,I in enumerate(G):c(250+160*(i%3),470+160*(i//3),155,I)
    d.rectangle((790,695,870,715),fill=(236,166,50,255));d.polygon([(870,665),(920,705),(870,745)],fill=(255,226,134,255));c(980,580,250,o('/home/claude/boceto/espada/espada_0.png'));d.text((1105,870),'Espada de brasas',font=f,fill=(255,240,206),anchor='mm')
    S.convert('RGB').save('boceto_hierro.png')
