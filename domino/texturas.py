from PIL import Image, ImageDraw
import os
out='rp/assets/engrasamelaland/textures/item/domino'; os.makedirs(out,exist_ok=True)
CREAM=(246,242,230,255); EDGE=(214,206,184,255); PIP=(26,26,26,255); LINE=(150,142,120,255)
P={0:[],1:[(.5,.5)],2:[(.27,.27),(.73,.73)],3:[(.27,.27),(.5,.5),(.73,.73)],4:[(.27,.27),(.73,.27),(.27,.73),(.73,.73)],5:[(.27,.27),(.73,.27),(.5,.5),(.27,.73),(.73,.73)],6:[(.27,.22),(.73,.22),(.27,.5),(.73,.5),(.27,.78),(.73,.78)]}
W,H=32,64
def half(d,y0,n):
    for (x,y) in P[n]:
        cx=x*W; cy=y0+y*32; r=2.6
        d.ellipse([cx-r,cy-r,cx+r-1,cy+r-1],fill=PIP)
for a in range(7):
    for b in range(a,7):
        im=Image.new('RGBA',(W,H),CREAM); d=ImageDraw.Draw(im)
        d.rectangle([0,0,W-1,H-1],outline=EDGE)
        d.line([4,31,W-5,31],fill=LINE); d.line([4,32,W-5,32],fill=LINE)
        half(d,0,a); half(d,32,b)
        im.save(f'{out}/{a}_{b}.png')
im=Image.new('RGBA',(16,16),CREAM); ImageDraw.Draw(im).rectangle([0,0,15,15],outline=EDGE); im.save(f'{out}/lado.png')
im=Image.new('RGBA',(W,H),(236,229,208,255)); d=ImageDraw.Draw(im); d.rectangle([0,0,W-1,H-1],outline=EDGE); d.ellipse([12,28,19,35],fill=(200,190,165,255)); im.save(f'{out}/espalda.png')
