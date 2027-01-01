from hoguera import *
B=borde(base(),4,OSC);B.save('/tmp/b.png')
S=Image.new('RGB',(1500,640),(120,165,240))
for i,k in enumerate(('cambio','jefe')):
    F=fuego(300,330,.6+i,1,RAMPA[k]);x=380+740*i
    S.paste(F,(x-F.width//2,560-F.height-50),F);S.paste(B,(x-B.width//2,600-B.height),B)
S.save('/tmp/h.png')
