from PIL import Image,ImageDraw,ImageFont
import sys;sys.path.insert(0,'/home/claude/boceto/espada');import calor
M='/home/claude/coins/mod-engrasacoins/src/main/resources/assets/engrasacoins/textures/item/';A='/home/claude/artefactos/mod-artefactos/src/main/resources/assets/artefactos/textures/'
B='/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf';f=ImageFont.truetype(B,19);g=ImageFont.truetype(B,30)
def o(p,u=False):
    I=Image.open(p).convert('RGBA');w=I.width;y=I.height-w if u else 0;return I.crop((0,y,w,y+w))
m=lambda n:o(M+n+'.png');a=lambda n:o(A+'item/'+n+'.png');h=lambda n:o('final/'+n+'.png',1)
G=[('Artefactos',[('Espada de\nbrasas',calor.espada(0)),('Escudo de\nbrasas',a('escudo_brasas')),('Guantelete\ndel tizón',a('guantelete_tizon')),('Botas del\nsalto',a('botas_chispa')),('Capa de\nceniza',a('capa_ceniza'))]),
('Cuentos',[('El soldadito\nde plomo',m('libro_cuentos')),('Hansel y\nGretel',m('libro_bosque')),('Pulgarcito',m('libro_barco')),('Caperucita\nRoja',m('libro_volcan')),('Última hoja',m('ultima_hoja'))]),
('Hoguera',[('Brasa del\nregreso',m('brasa_regreso')),('Amuleto',m('amuleto_hoguera')),('Silbato del\ngrupo',m('silbato_grupo')),('Fragmento\nde brasa',m('fragmento_brasa')),('Corazón de\nbrasa',h('corazon_brasa'))]),
('Comida de la posada',[('Sopa del\nviajero',m('sopa_viajero')),('Caldo de\nla hoguera',m('caldo_hoguera')),('Pescado\nahumado',m('pescado_ahumado')),('Estofado del\nleñador',m('estofado_lenador')),('Guiso del\nminero',m('guiso_minero')),('Bocadillo del\nconstructor',m('bocadillo_constructor'))]),
('Nuevos (aún en boceto)',[('Mena en\npiedra',h('mena_hierro_brasas')),('Mena en\npizarra',h('mena_profunda_hierro_brasas')),('Pepita',h('pepita_hierro_brasas')),('Lingote',h('lingote_hierro_brasas'))])]
S=Image.new('RGBA',(1080,1400),(58,28,13,255));d=ImageDraw.Draw(S);d.rectangle((0,0,1079,1399),outline=(236,166,50,255),width=6)
for r,(t,L) in enumerate(G):
    y=25+273*r;d.text((35,y),t,font=g,fill=(255,226,134,255))
    for i,(n,I) in enumerate(L):
        x=35+171*i;d.rectangle((x,y+44,x+150,y+194),fill=(30,14,7,255),outline=(108,60,26,255),width=4);k=136//I.width;J=I.resize((I.width*k,)*2,0);S.alpha_composite(J,(x+(151-J.width)//2,y+44+(151-J.width)//2));d.multiline_text((x+75,y+222),n,font=f,fill=(255,240,206,255),anchor='mm',align='center')
S.convert('RGB').save('items_hasta_ahora.png')
