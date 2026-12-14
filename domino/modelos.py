import json, os
m='rp/assets/engrasamelaland/models/item/domino'; os.makedirs(m,exist_ok=True)
disp={"gui":{"rotation":[90,0,0],"translation":[0,0,0],"scale":[1.5,1.5,1.5]},
      "ground":{"rotation":[0,0,0],"translation":[0,2,0],"scale":[0.6,0.6,0.6]},
      "firstperson_righthand":{"rotation":[60,0,0],"translation":[0,3,-2],"scale":[0.8,0.8,0.8]},
      "thirdperson_righthand":{"rotation":[60,0,0],"translation":[0,2,1],"scale":[0.5,0.5,0.5]},
      "fixed":{"rotation":[90,0,0],"scale":[1,1,1]}}
def model(top,bottom):
    f=lambda t,uv:{"texture":t,"uv":uv}
    return {"textures":{"top":top,"lado":"engrasamelaland:item/domino/lado","fondo":bottom,"particle":"engrasamelaland:item/domino/lado"},
      "elements":[{"from":[6,0,4],"to":[10,1.5,12],"faces":{
        "up":f("#top",[0,0,16,16]),"down":f("#fondo",[0,0,16,16]),
        "north":f("#lado",[0,0,4,1.5]),"south":f("#lado",[0,0,4,1.5]),
        "east":f("#lado",[0,0,8,1.5]),"west":f("#lado",[0,0,8,1.5])}}],
      "display":disp}
ov=[]
for a in range(7):
    for b in range(a,7):
        json.dump(model(f"engrasamelaland:item/domino/{a}_{b}","engrasamelaland:item/domino/espalda"),open(f'{m}/{a}_{b}.json','w'))
        ov.append((1000+a*10+b,f"engrasamelaland:item/domino/{a}_{b}"))
json.dump(model("engrasamelaland:item/domino/espalda","engrasamelaland:item/domino/espalda"),open(f'{m}/espalda.json','w'))
ov.append((1999,"engrasamelaland:item/domino/espalda"))
ov.sort()
p='rp/assets/minecraft/models/item'; os.makedirs(p,exist_ok=True)
json.dump({"parent":"minecraft:item/generated","textures":{"layer0":"minecraft:item/paper"},
  "overrides":[{"predicate":{"custom_model_data":c},"model":mm} for c,mm in ov]},open(f'{p}/paper.json','w'),indent=1)
