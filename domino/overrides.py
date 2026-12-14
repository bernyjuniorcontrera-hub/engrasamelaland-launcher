# ===== mano sobre la mesa + animación de barajar (override) =====
import math as _m
W,L,H,P=0.11,0.22,0.04,0.021
NS='engrasamelaland:domino'
F['load']=F['load'].rstrip('\n')+'\n'+'\n'.join([
 'scoreboard objectives add dom_a dummy','scoreboard objectives add dom_b dummy','scoreboard objectives add dom_s dummy'])+'\n'
f('limpiar_mano',
 'clear @a *[custom_data~{dom:{}}]',
 'kill @e[tag=dom_ficha]','kill @e[tag=dom_fm]','kill @e[tag=dom_fv]','kill @e[tag=dom_blank]',
 f'{S} set #sel dom 0',
 'execute as @e[tag=dom_mesa,limit=1] at @s run tp @e[tag=dom_punta] ~ ~-50 ~')
f('nueva_mano',
 'function engrasamelaland:domino/limpiar_mano',
 'data modify storage engrasamelaland:dom mazo set value '+json.dumps(deck).replace('"a"','a').replace('"b"','b').replace('"c"','c'),
 'data modify storage engrasamelaland:dom reparto set value []',
 f'{S} set #k dom 0',
 'function engrasamelaland:domino/repartir_bucle',
 f'{S} set #estado dom 4',
 'execute as @e[tag=dom_mesa,limit=1] at @s run function engrasamelaland:domino/barajar/a')
f('nueva_mano_fin',
 f'{S} set #fichas dom 0', f'{S} set #pases dom 0', f'{S} set #sel dom 0',
 f'execute if score #primera dom matches 1 run {S} operation #turno dom = #seis dom',
 f'execute if score #primera dom matches 0 run {S} operation #turno dom = #lider dom',
 f'{S} set #estado dom 2',
 'bossbar set engrasamelaland:dom visible true',
 'bossbar set engrasamelaland:dom players @a[tag=dom_tester]',
 'execute if score #prueba dom matches 0 run bossbar set engrasamelaland:dom players @a[scores={dom_silla=1..4}]',
 'function engrasamelaland:domino/mostrar_turno',
 'tellraw @a[scores={dom_silla=1..4}] {"text":"Toca una de tus fichas para tomarla y luego toca dónde va.","color":"yellow"}',
 'execute if score #primera dom matches 1 run tellraw @a[scores={dom_silla=1..4}] {"text":"Primera mano: sale el doble seis, en el centro del tapete.","color":"yellow"}')
f('sacar2',
 '$data modify storage engrasamelaland:dom f set from storage engrasamelaland:dom mazo[$(i)]',
 '$data remove storage engrasamelaland:dom mazo[$(i)]',
 f'{S} operation #s dom = #k dom', f'{S} operation #s dom %= #4 dom', f'{S} add #s dom 1',
 f'{S} operation #i dom = #k dom', f'{S} operation #i dom /= #4 dom',
 'execute store result storage engrasamelaland:dom f.s int 1 run scoreboard players get #s dom',
 'execute store result storage engrasamelaland:dom f.i int 1 run scoreboard players get #i dom',
 f'execute if data storage engrasamelaland:dom f{{a:6,b:6}} run {S} operation #seis dom = #s dom',
 'data modify storage engrasamelaland:dom reparto append from storage engrasamelaland:dom f')
for n in ('dar','dar_prueba'): F.pop(n,None)
# --- posiciones en la repisa
SEATS={1:(0,1),2:(1,0),3:(0,-1),4:(-1,0)}  # vector hacia afuera
YAW={1:180,2:90,3:0,4:-90}
def rack(n,i,r,sp=0.14):
    ux,uz=SEATS[n]; lx,lz=-uz,ux; o=(i-3)*sp
    return (ux*r+lx*o, uz*r+lz*o)
TOP=0.90
# --- barajar
fl=lambda v:'['+','.join(f'{x:.4f}f' for x in v)+']'
blank=lambda k:f'summon block_display ~ ~{TOP+0.005:.3f} ~ {{Tags:["dom","dom_blank","bk{k}"],teleport_duration:8,block_state:{{Name:"minecraft:white_concrete"}},transformation:{{left_rotation:[0f,0f,0f,1f],right_rotation:[0f,0f,0f,1f],translation:{fl([-W/2,0,-L/2])},scale:{fl([W,H,L])}}}}}'
f('barajar/a',*[blank(k) for k in range(28)],
 'function engrasamelaland:domino/barajar/mezclar',
 'schedule function engrasamelaland:domino/barajar/b 8t','schedule function engrasamelaland:domino/barajar/c 18t',
 'schedule function engrasamelaland:domino/barajar/d 28t','schedule function engrasamelaland:domino/barajar/e 40t',
 'schedule function engrasamelaland:domino/barajar/f 52t')
for x in 'bcd': f(f'barajar/{x}','execute as @e[tag=dom_mesa,limit=1] at @s run function engrasamelaland:domino/barajar/mezclar')
f('barajar/mezclar',
 'execute as @e[tag=dom_blank] run function engrasamelaland:domino/barajar/mover',
 'playsound minecraft:block.stone.hit master @a ~ ~1 ~ 0.8 1.7','playsound minecraft:block.bone_block.hit master @a ~ ~1 ~ 0.8 1.3')
f('barajar/mover',
 'execute store result storage engrasamelaland:dom bj.x double 0.001 run random value -600..600',
 'execute store result storage engrasamelaland:dom bj.z double 0.001 run random value -600..600',
 'execute store result storage engrasamelaland:dom bj.r float 1 run random value 0..359',
 'function engrasamelaland:domino/barajar/mover2 with storage engrasamelaland:dom bj')
f('barajar/mover2',f'$execute at @e[tag=dom_mesa,limit=1] run tp @s ~$(x) ~{TOP+0.005:.3f} ~$(z) $(r) 0')
# e: cada ficha tapada va a la repisa de su silla (orden de reparto k: silla k%4+1, puesto k//4)
f('barajar/e',*[l for k in range(28) for (n,i) in [(k%4+1,k//4)] for (x,z) in [rack(n,i,0.97,0.125)] for l in [
   f'execute as @e[tag=dom_mesa,limit=1] at @s run tp @e[tag=bk{k}] ~{x:.3f} ~{TOP+0.005:.3f} ~{z:.3f} {YAW[n]} 0']],
 'execute as @e[tag=dom_mesa,limit=1] at @s run playsound minecraft:block.stone.hit master @a ~ ~1 ~ 0.8 1.4')
f('barajar/f',
 'kill @e[tag=dom_blank]',
 'function engrasamelaland:domino/mano/bucle',
 'execute as @e[tag=dom_mesa,limit=1] at @s run playsound minecraft:block.wood.place master @a ~ ~1 ~ 1 1.2',
 'function engrasamelaland:domino/nueva_mano_fin')
f('mano/bucle',
 'execute unless data storage engrasamelaland:dom reparto[0] run return 0',
 'function engrasamelaland:domino/mano/una with storage engrasamelaland:dom reparto[0]',
 'data remove storage engrasamelaland:dom reparto[0]',
 'function engrasamelaland:domino/mano/bucle')
f('mano/una','$function engrasamelaland:domino/mano/pos_$(s)_$(i) {a:$(a),b:$(b),s:$(s)}')
for n in range(1,5):
    for i in range(7):
        xs,zs=rack(n,i,0.945,0.125)
        f(f'mano/pos_{n}_{i}',
          f'$execute as @e[tag=dom_mesa,limit=1] at @s positioned ~{xs:.3f} ~{TOP+0.108:.4f} ~{zs:.3f} run function engrasamelaland:domino/fichap/$(a)_$(b) {{yaw:{YAW[n]},pitch:-78,s:$(s),iy:-0.108,ih:0.22,iw:0.12}}')
PIPS={0:[],1:[(0,0)],2:[(-1,-1),(1,1)],3:[(-1,-1),(0,0),(1,1)],4:[(-1,-1),(1,-1),(-1,1),(1,1)],5:[(-1,-1),(1,-1),(0,0),(-1,1),(1,1)],6:[(-1,-1),(-1,0),(-1,1),(1,-1),(1,0),(1,1)]}
dd=W*0.3
def part(tag,block,t,sc):
    return '$summon block_display ~ ~ ~ {Tags:["dom","dom_fv","'+tag+'"],teleport_duration:3,Rotation:[$(yaw)f,$(pitch)f],block_state:{Name:"minecraft:'+block+'"},transformation:{left_rotation:[0f,0f,0f,1f],right_rotation:[0f,0f,0f,1f],translation:'+fl(t)+',scale:'+fl(sc)+'}}'
for a in range(7):
    for b in range(a,7):
        tg=f'ta{a}b{b}'
        ls=[part(tg,'white_concrete',[-W/2,0,-L/2],[W,H,L]), part(tg,'black_concrete',[-W*0.4,H,-0.003],[W*0.8,0.003,0.006])]
        for v,zc in ((a,-L/4),(b,L/4)):
            for (px,pz) in PIPS[v]: ls.append(part(tg,'black_concrete',[px*dd-P/2,H,zc+pz*dd-P/2],[P,0.003,P]))
        ls+=[f'$summon interaction ~ ~$(iy) ~ {{Tags:["dom","dom_i","dom_fm","{tg}","dom_new"],width:$(iw)f,height:$(ih)f}}',
             f'$scoreboard players set @e[tag=dom_new] dom_s $(s)',
             f'scoreboard players set @e[tag=dom_new] dom_a {a}', f'scoreboard players set @e[tag=dom_new] dom_b {b}',
             'tag @e[tag=dom_new] remove dom_new']
        f(f'fichap/{a}_{b}',*ls)
# --- tomar una ficha
F['click']=F['click'].replace('tag @s remove dom_yo','execute if entity @e[tag=dom_hit,tag=dom_fm] run function engrasamelaland:domino/tomar\ntag @s remove dom_yo')
f('tomar',
 'execute unless score #estado dom matches 2 run return 0',
 f'{S} operation #ha dom = @e[tag=dom_hit,tag=dom_fm,limit=1] dom_a',
 f'{S} operation #hb dom = @e[tag=dom_hit,tag=dom_fm,limit=1] dom_b',
 f'{S} operation #hs dom = @e[tag=dom_hit,tag=dom_fm,limit=1] dom_s',
 'execute unless entity @s[tag=dom_tester] unless score @s dom_silla = #hs dom run return run tellraw @s {"text":"Esa ficha no es tuya.","color":"gray"}',
 'execute unless score #hs dom = #turno dom run return run tellraw @s {"text":"Todavía no es tu turno.","color":"gray"}',
 # misma ficha: soltarla
 f'execute if score #sel dom matches 1 if score #sa dom = #ha dom if score #sb dom = #hb dom run return run function {NS}/soltar',
 f'execute if score #sel dom matches 1 run function {NS}/soltar',
 f'{S} operation #sa dom = #ha dom', f'{S} operation #sb dom = #hb dom', f'{S} operation #ss dom = #hs dom', f'{S} set #sel dom 1',
 'execute store result storage engrasamelaland:dom sl.a int 1 run scoreboard players get #sa dom',
 'execute store result storage engrasamelaland:dom sl.b int 1 run scoreboard players get #sb dom',
 f'function {NS}/mover_sel {{dy:0.12}}',
 'playsound minecraft:block.stone.hit master @s ~ ~ ~ 0.6 1.8')
f('soltar',
 'execute store result storage engrasamelaland:dom sl.a int 1 run scoreboard players get #sa dom',
 'execute store result storage engrasamelaland:dom sl.b int 1 run scoreboard players get #sb dom',
 f'function {NS}/mover_sel {{dy:-0.12}}', f'{S} set #sel dom 0')
f('mover_sel',
 '$data modify storage engrasamelaland:dom sl.dy set value $(dy)',
 f'function {NS}/mover_sel2 with storage engrasamelaland:dom sl')
f('mover_sel2','$execute as @e[tag=ta$(a)b$(b)] at @s run tp @s ~ ~$(dy) ~')
f('jugar',
 'execute unless score #estado dom matches 2 run return 0',
 'execute unless score #sel dom matches 1 run return run tellraw @s {"text":"Primero toca una de tus fichas para tomarla.","color":"gray"}',
 f'{S} operation #a dom = #sa dom', f'{S} operation #b dom = #sb dom', f'{S} operation #fs dom = #ss dom',
 'execute unless entity @s[tag=dom_tester] unless score @s dom_silla = #fs dom run return run tellraw @s {"text":"Esa ficha no es tuya.","color":"gray"}',
 'execute unless score #fs dom = #turno dom run return run tellraw @s {"text":"Todavía no es tu turno.","color":"gray"}',
 '$function engrasamelaland:domino/jugar_$(lado)')
F['poner']=F['poner'].replace('item replace entity @s weapon.mainhand with air\n',f'{S} set #sel dom 0\n')
F['poner2']=F['poner2'].rstrip('\n')+'\n$kill @e[tag=ta$(a)b$(b)]\n'
# conteos sin inventario
for side in 'rl':
    F[f'jugar_{side}']=F[f'jugar_{side}'].replace('execute store result score #mias dom run clear @s *[custom_data~{dom:{}}] 0\nexecute if score #prueba dom matches 1 run function engrasamelaland:domino/contar_silla\n','function engrasamelaland:domino/contar_silla\n')
F.pop('contar_silla_n2',None)
f('contar_silla_n', f'{S} set #cnt dom 0', f'execute as @e[type=interaction,tag=dom_fm] if score @s dom_s = #ns dom run {S} add #cnt dom 1')
f('puede', f'{S} set #pu dom 0', f'execute as @e[type=interaction,tag=dom_fm] if score @s dom_s = #ns dom run function {NS}/puede2', f'return run {S} get #pu dom')
f('puede2',*[f'execute if score @s dom_{k} = #{v} dom run {S} set #pu dom 1' for k in 'ab' for v in 'LR'])
F.pop('pips_silla2',None)
f('pips_silla', f'{S} set #sum dom 0', f'execute as @e[type=interaction,tag=dom_fm] if score @s dom_s = #ns dom run function {NS}/pips_f')
f('pips_f', f'{S} operation #sum dom += @s dom_a', f'{S} operation #sum dom += @s dom_b')
# ===== clic izquierdo coloca, shift+clic derecho borra, admin manipula todo =====
os.makedirs('dp/data/engrasamelaland/predicate',exist_ok=True)
json.dump({"condition":"minecraft:entity_properties","entity":"this","predicate":{"flags":{"is_sneaking":True}}},open('dp/data/engrasamelaland/predicate/agachado.json','w'))
f('toque',
 'tag @s add dom_hit',
 f'execute on target run function {NS}/click_der',
 'execute if entity @s run data remove entity @s interaction',
 'execute if entity @s run tag @s remove dom_hit')
f('click_der',
 f'execute if entity @s[gamemode=creative] if predicate engrasamelaland:agachado run return run function {NS}/mesa/borrar',
 f'function {NS}/click')
f('golpe',
 'tag @s add dom_hit',
 f'execute on attacker run function {NS}/click_izq',
 'execute if entity @s run data remove entity @s attack',
 'execute if entity @s run tag @s remove dom_hit')
f('click_izq',
 'tag @s add dom_yo',
 f'execute if entity @e[tag=dom_hit,tag=pR] run function {NS}/jugar {{lado:"r"}}',
 f'execute if entity @e[tag=dom_hit,tag=pL] run function {NS}/jugar {{lado:"l"}}',
 f'execute if entity @e[tag=dom_hit,tag=dom_centro] if score #estado dom matches 2 if score #fichas dom matches 0 run function {NS}/jugar {{lado:"c"}}',
 'tag @s remove dom_yo')
F['tomar']=F['tomar'].replace(
 'execute unless entity @s[tag=dom_tester] unless score @s dom_silla = #hs dom run return run',
 'execute unless entity @s[tag=dom_tester] unless entity @s[tag=dom_admin] unless score @s dom_silla = #hs dom run return run').replace(
 'execute unless score #hs dom = #turno dom run return run',
 'execute unless entity @s[tag=dom_admin] unless score #hs dom = #turno dom run return run')
F['jugar']=F['jugar'].replace(
 'execute unless entity @s[tag=dom_tester] unless score @s dom_silla = #fs dom run return run',
 'execute unless entity @s[tag=dom_tester] unless entity @s[tag=dom_admin] unless score @s dom_silla = #fs dom run return run').replace(
 'execute unless score #fs dom = #turno dom run return run',
 f'execute if entity @s[tag=dom_admin] run {S} operation #turno dom = #fs dom\nexecute unless score #fs dom = #turno dom run return run')
F['nueva_mano_fin']=F['nueva_mano_fin'].replace('Toca una de tus fichas para tomarla y luego toca dónde va.','Clic derecho en tu ficha para tomarla y clic izquierdo donde va.')
F['tomar']=F['tomar']  # noop
# admin puede cambiar de silla durante la partida
F['sentar']=F['sentar'].replace('$execute if score #estado dom matches 2 if score @s dom_silla','$execute unless entity @s[tag=dom_admin] if score #estado dom matches 2 if score @s dom_silla').replace(
 'execute if score #estado dom matches 2 unless score @s dom_silla','execute unless entity @s[tag=dom_admin] if score #estado dom matches 2 unless score @s dom_silla')
# salida rotativa: 1ra mano sale el doble seis; luego sale el de la derecha del que salió la mano anterior
F['nueva_mano_fin']=F['nueva_mano_fin'].replace(
 f'execute if score #primera dom matches 1 run {S} operation #turno dom = #seis dom\nexecute if score #primera dom matches 0 run {S} operation #turno dom = #lider dom\n',
 f'execute if score #primera dom matches 1 run {S} operation #salidor dom = #seis dom\n'
 f'execute if score #primera dom matches 0 run {S} add #salidor dom 1\n'
 f'execute if score #salidor dom matches 5.. run {S} set #salidor dom 1\n'
 f'{S} operation #turno dom = #salidor dom\n'
 f'execute if score #primera dom matches 0 run function {NS}/aviso_salida\n')
f('aviso_salida',
 'execute store result storage engrasamelaland:dom t.n int 1 run scoreboard players get #salidor dom',
 f'function {NS}/aviso_salida2 with storage engrasamelaland:dom t')
f('aviso_salida2','$tellraw @a[scores={dom_silla=1..4}] [{"text":"Sale la silla $(n) ","color":"yellow"},{"selector":"@a[scores={dom_silla=$(n)}]","color":"white"},{"text":" (a la derecha del que salió antes). Puede salir con cualquier ficha.","color":"yellow"}]')
# ===== colocación ordenada de la cadena (estilo mesa real) =====
# d: 0=este(+x) 1=sur(+z) 2=oeste(-x) 3=norte(-z). Cursor = punta abierta (mm).
# Lado R sale al este y dobla al norte, luego al oeste; lado L sale al oeste y dobla al sur, luego al este.
LIM=780
f('vec', f'{S} set #dx dom 0', f'{S} set #dz dom 0',
  f'execute if score #d dom matches 0 run {S} set #dx dom 1', f'execute if score #d dom matches 1 run {S} set #dz dom 1',
  f'execute if score #d dom matches 2 run {S} set #dx dom -1', f'execute if score #d dom matches 3 run {S} set #dz dom -1')
f('avanzar_gen',
  f'{S} set #len dom 226', f'execute if score #dbl dom matches 1 run {S} set #len dom 116',
  f'function {NS}/vec',
  f'{S} operation #fx dom = #len dom', f'{S} operation #fx dom *= #dx dom', f'{S} operation #fx dom += #cx dom',
  f'{S} operation #fz dom = #len dom', f'{S} operation #fz dom *= #dz dom', f'{S} operation #fz dom += #cz dom',
  f'{S} set #giro dom 0',
  f'execute if score #dbl dom matches 0 if score #fx dom matches {LIM}.. run {S} set #giro dom 1',
  f'execute if score #dbl dom matches 0 if score #fx dom matches ..-{LIM} run {S} set #giro dom 1',
  f'execute if score #dbl dom matches 0 if score #fz dom matches {LIM}.. run {S} set #giro dom 1',
  f'execute if score #dbl dom matches 0 if score #fz dom matches ..-{LIM} run {S} set #giro dom 1',
  f'execute if score #giro dom matches 0 run function {NS}/av_recto',
  f'execute if score #giro dom matches 1 run function {NS}/av_vuelta',
  f'execute if score #d dom matches 0 run {S} set #yaw dom 270', f'execute if score #d dom matches 1 run {S} set #yaw dom 0',
  f'execute if score #d dom matches 2 run {S} set #yaw dom 90', f'execute if score #d dom matches 3 run {S} set #yaw dom 180',
  f'execute if score #ok dom matches 2 run {S} add #yaw dom 180',
  f'execute if score #dbl dom matches 1 run {S} add #yaw dom 90')
f('av_recto',
  f'{S} operation #h dom = #len dom', f'{S} operation #h dom /= #2 dom',
  f'{S} operation #x dom = #h dom', f'{S} operation #x dom *= #dx dom', f'{S} operation #x dom += #cx dom',
  f'{S} operation #z dom = #h dom', f'{S} operation #z dom *= #dz dom', f'{S} operation #z dom += #cz dom',
  f'{S} operation #cx dom = #fx dom', f'{S} operation #cz dom = #fz dom')
f('av_vuelta',
  # esquina: la ficha se pone de lado al final de la anterior y la cadena sigue en la nueva dirección
  f'{S} set #k58 dom 58', f'{S} set #k55 dom 55', f'{S} set #k113 dom 113',
  f'{S} operation #x dom = #dx dom', f'{S} operation #x dom *= #k58 dom', f'{S} operation #x dom += #cx dom',
  f'{S} operation #z dom = #dz dom', f'{S} operation #z dom *= #k58 dom', f'{S} operation #z dom += #cz dom',
  f'{S} add #d dom 3', f'execute if score #d dom matches 4.. run {S} remove #d dom 4',
  f'function {NS}/vec',
  f'{S} operation #t dom = #dx dom', f'{S} operation #t dom *= #k55 dom', f'{S} operation #x dom += #t dom',
  f'{S} operation #t dom = #dz dom', f'{S} operation #t dom *= #k55 dom', f'{S} operation #z dom += #t dom',
  f'{S} operation #cx dom = #dx dom', f'{S} operation #cx dom *= #k113 dom', f'{S} operation #cx dom += #x dom',
  f'{S} operation #cz dom = #dz dom', f'{S} operation #cz dom *= #k113 dom', f'{S} operation #cz dom += #z dom')
for side in 'RL':
    f(f'avanzar_{side.lower()}',
      f'{S} operation #d dom = #d{side} dom', f'{S} operation #cx dom = #cx{side} dom', f'{S} operation #cz dom = #cz{side} dom',
      f'function {NS}/avanzar_gen',
      f'{S} operation #d{side} dom = #d dom', f'{S} operation #cx{side} dom = #cx dom', f'{S} operation #cz{side} dom = #cz dom')
    F.pop(f'girar_{side.lower()}',None)
f('mover_puntas', *[l for side in 'RL' for l in [
   f'{S} operation #d dom = #d{side} dom', f'function {NS}/vec', f'{S} set #k60 dom 60',
   f'{S} operation #px dom = #dx dom', f'{S} operation #px dom *= #k60 dom', f'{S} operation #px dom += #cx{side} dom',
   f'{S} operation #pz dom = #dz dom', f'{S} operation #pz dom *= #k60 dom', f'{S} operation #pz dom += #cz{side} dom',
   'execute store result storage engrasamelaland:dom q.x double 0.001 run scoreboard players get #px dom',
   'execute store result storage engrasamelaland:dom q.z double 0.001 run scoreboard players get #pz dom',
   f'data modify storage engrasamelaland:dom q.t set value "p{side}"',
   f'execute as @e[tag=dom_mesa,limit=1] at @s run function {NS}/mover_punta with storage engrasamelaland:dom q']])
jc=F['jugar_c']
a=jc.index('scoreboard players set #hl dom 116'); b=jc.index('scoreboard players set #primera dom 0')
F['jugar_c']=jc[:a]+'\n'.join([
  f'{S} set #ext dom 113', f'execute if score #dbl dom matches 1 run {S} set #ext dom 58',
  f'{S} operation #cxR dom = #ext dom', f'{S} set #czR dom 0', f'{S} set #dR dom 0',
  f'{S} set #cxL dom 0', f'{S} operation #cxL dom -= #ext dom', f'{S} set #czL dom 0', f'{S} set #dL dom 2'])+'\n'+jc[b:]
# ===== equipos con nombres =====
def eq(a,b,color):
    return '{"text":"","color":"'+color+'","extra":[{"selector":"@a[scores={dom_silla='+str(a)+'}]"},{"text":" y "},{"selector":"@a[scores={dom_silla='+str(b)+'}]"}]}'
f('equipos',
 'scoreboard players display name Sillas_1-3 dom_pts '+eq(1,3,'aqua'),
 'scoreboard players display name Sillas_2-4 dom_pts '+eq(2,4,'gold'),
 'tellraw @a[scores={dom_silla=1..4}] {"text":"— Equipos —","color":"yellow"}',
 'tellraw @a[scores={dom_silla=1..4}] [{"text":"Sillas 1 y 3: ","color":"gray"},'+eq(1,3,'aqua')+']',
 'tellraw @a[scores={dom_silla=1..4}] [{"text":"Sillas 2 y 4: ","color":"gray"},'+eq(2,4,'gold')+']')
F['empezar']=F['empezar'].replace('scoreboard objectives setdisplay sidebar dom_pts','scoreboard objectives setdisplay sidebar dom_pts\nfunction engrasamelaland:domino/equipos')
# ===================== MODO 1 VS 1 (cargando del pozo) =====================
F['load']=F['load'].rstrip('\n')+'\nexecute unless score #modo dom matches 0.. run scoreboard players set #modo dom 0\n'
f('modo/1v1',
 'execute if score #estado dom matches 2.. run return run tellraw @s {"text":"Termina la partida antes de cambiar de modo.","color":"gray"}',
 f'{S} set #modo dom 1',
 'tellraw @a {"text":"Dominó en modo 1 vs 1: se juega en las sillas 1 y 3, 7 fichas cada uno y 14 en el pozo. Si no llevas, cargas del pozo.","color":"yellow"}')
f('modo/parejas',
 'execute if score #estado dom matches 2.. run return run tellraw @s {"text":"Termina la partida antes de cambiar de modo.","color":"gray"}',
 f'{S} set #modo dom 0',
 'tellraw @a {"text":"Dominó en modo parejas (2 vs 2).","color":"yellow"}')
# sillas: en 1v1 solo 1 y 3
F['sentar']='$scoreboard players set #sn dom $(n)\n'+\
 'execute if score #modo dom matches 1 if score #sn dom matches 2 run return run tellraw @s {"text":"En 1 vs 1 se juega en las sillas 1 y 3.","color":"gray"}\n'+\
 'execute if score #modo dom matches 1 if score #sn dom matches 4 run return run tellraw @s {"text":"En 1 vs 1 se juega en las sillas 1 y 3.","color":"gray"}\n'+F['sentar']
# empezar 1v1
F['empezar']='execute if score #modo dom matches 1 run return run function engrasamelaland:domino/empezar_1v1\n'+F['empezar']
f('empezar_1v1',
 f'{S} set #n dom 0',
 f'execute if entity @a[scores={{dom_silla=1}}] run {S} add #n dom 1', f'execute if entity @a[scores={{dom_silla=3}}] run {S} add #n dom 1',
 'execute if score #n dom matches ..1 unless entity @s[tag=dom_admin] run return run tellraw @s {"text":"En 1 vs 1 hacen falta jugadores en las sillas 1 y 3.","color":"gray"}',
 f'{S} set #prueba dom 0',
 f'execute if score #n dom matches ..1 run {S} set #prueba dom 1',
 'execute if score #prueba dom matches 1 run tag @s add dom_tester',
 'scoreboard players set Sillas_1-3 dom_pts 0','scoreboard players set Sillas_2-4 dom_pts 0',
 'scoreboard objectives setdisplay sidebar dom_pts',
 'scoreboard players display name Sillas_1-3 dom_pts {"text":"","color":"aqua","extra":[{"text":"Silla 1 "},{"selector":"@a[scores={dom_silla=1}]"}]}',
 'scoreboard players display name Sillas_2-4 dom_pts {"text":"","color":"gold","extra":[{"text":"Silla 3 "},{"selector":"@a[scores={dom_silla=3}]"}]}',
 'tellraw @a[scores={dom_silla=1..4}] [{"text":"1 vs 1: ","color":"yellow"},{"selector":"@a[scores={dom_silla=1}]","color":"aqua"},{"text":" contra ","color":"gray"},{"selector":"@a[scores={dom_silla=3}]","color":"gold"}]',
 f'{S} set #primera dom 1',
 f'function {NS}/nueva_mano')
# reparto: en 1v1 las manos de las sillas 2 y 4 van al pozo, tapadas
f('mano/una',
 '$scoreboard players set #sn dom $(s)',
 f'$execute if score #modo dom matches 1 if score #sn dom matches 2 run return run function {NS}/pozo/pos_2_$(i) {{a:$(a),b:$(b)}}',
 f'$execute if score #modo dom matches 1 if score #sn dom matches 4 run return run function {NS}/pozo/pos_4_$(i) {{a:$(a),b:$(b)}}',
 f'$function {NS}/mano/pos_$(s)_$(i) {{a:$(a),b:$(b),s:$(s)}}')
for n in (2,4):
    for i in range(7):
        x,z=rack(n,i,0.98,0.24)
        f(f'pozo/pos_{n}_{i}',f'$execute as @e[tag=dom_mesa,limit=1] at @s positioned ~{x:.3f} ~{TOP+0.003:.4f} ~{z:.3f} run function {NS}/pozo/ficha {{a:$(a),b:$(b),yaw:{YAW[n]+90}}}')
f('pozo/ficha',
 '$summon block_display ~ ~ ~ {Tags:["dom","dom_fv","ta$(a)b$(b)"],Rotation:[$(yaw)f,0f],block_state:{Name:"minecraft:white_concrete"},transformation:{left_rotation:[0f,0f,0f,1f],right_rotation:[0f,0f,0f,1f],translation:'+fl([-W/2,0,-L/2])+',scale:'+fl([W,H,L])+'}}',
 '$summon interaction ~ ~ ~ {Tags:["dom","dom_i","dom_fm","dom_pozo","ta$(a)b$(b)","dom_new"],width:0.2f,height:0.06f}',
 'scoreboard players set @e[tag=dom_new] dom_s 0',
 '$scoreboard players set @e[tag=dom_new] dom_a $(a)','$scoreboard players set @e[tag=dom_new] dom_b $(b)',
 'tag @e[tag=dom_new] remove dom_new')
# clic en el pozo = cargar
F['click']=F['click'].replace('execute if entity @e[tag=dom_hit,tag=dom_fm] run function engrasamelaland:domino/tomar',
 'execute if entity @e[tag=dom_hit,tag=dom_fm,tag=!dom_pozo] run function engrasamelaland:domino/tomar\nexecute if entity @e[tag=dom_hit,tag=dom_pozo] run function engrasamelaland:domino/cargar')
f('cargar',
 'execute unless score #estado dom matches 2 run return 0',
 'execute unless score #modo dom matches 1 run return 0',
 'execute unless entity @s[tag=dom_admin] unless entity @s[tag=dom_tester] unless score @s dom_silla = #turno dom run return run tellraw @s {"text":"Todavía no es tu turno.","color":"gray"}',
 f'{S} operation #ns dom = #turno dom',
 f'execute store result score #pu dom run function {NS}/puede',
 'execute if score #pu dom matches 1 run return run tellraw @s {"text":"Tienes con qué jugar: no puedes cargar.","color":"gray"}',
 f'execute if score #sel dom matches 1 run function {NS}/soltar',
 'execute store result storage engrasamelaland:dom cg.a int 1 run scoreboard players get @e[tag=dom_hit,tag=dom_pozo,limit=1] dom_a',
 'execute store result storage engrasamelaland:dom cg.b int 1 run scoreboard players get @e[tag=dom_hit,tag=dom_pozo,limit=1] dom_b',
 'execute store result storage engrasamelaland:dom cg.s int 1 run scoreboard players get #turno dom',
 f'function {NS}/cargar2 with storage engrasamelaland:dom cg',
 f'{S} operation #rs dom = #turno dom', f'function {NS}/reordenar',
 'execute as @e[tag=dom_mesa,limit=1] at @s run playsound minecraft:block.stone.hit master @a ~ ~1 ~ 0.8 1.5',
 'execute store result storage engrasamelaland:dom t.n int 1 run scoreboard players get #turno dom',
 f'function {NS}/aviso_carga with storage engrasamelaland:dom t',
 f'execute store result score #pu dom run function {NS}/puede',
 'execute if score #pu dom matches 1 run return run tellraw @a[scores={dom_silla=1..4}] {"text":"Ya lleva: puede jugar.","color":"yellow"}',
 'execute store result score #pozo dom if entity @e[type=interaction,tag=dom_pozo]',
 f'execute if score #pozo dom matches 0 run function {NS}/pasar_1v1')
f('cargar2','$kill @e[tag=ta$(a)b$(b)]',f'$function {NS}/mano/pos_$(s)_0 {{a:$(a),b:$(b),s:$(s)}}')
f('aviso_carga','$tellraw @a[scores={dom_silla=1..4}] [{"text":"Silla $(n) ","color":"gray"},{"selector":"@a[scores={dom_silla=$(n)}]","color":"gray"},{"text":" cargó una ficha del pozo.","color":"gray"}]')
# turnos 1v1: 1 <-> 3
F['siguiente']='execute if score #modo dom matches 1 run return run function engrasamelaland:domino/siguiente_1v1\n'+F['siguiente']
f('siguiente_1v1',
 f'{S} add #turno dom 2', f'execute if score #turno dom matches 5.. run {S} remove #turno dom 4',
 f'{S} operation #ns dom = #turno dom',
 f'execute store result score #pu dom run function {NS}/puede',
 f'execute if score #pu dom matches 1 run return run function {NS}/mostrar_turno',
 'execute store result score #pozo dom if entity @e[type=interaction,tag=dom_pozo]',
 f'execute if score #pozo dom matches 1.. run function {NS}/mostrar_turno',
 'execute if score #pozo dom matches 1.. store result storage engrasamelaland:dom t.n int 1 run scoreboard players get #turno dom',
 f'execute if score #pozo dom matches 1.. run return run function {NS}/aviso_cargar with storage engrasamelaland:dom t',
 f'function {NS}/pasar_1v1')
f('aviso_cargar','$tellraw @a[scores={dom_silla=1..4}] [{"text":"Silla $(n) ","color":"yellow"},{"selector":"@a[scores={dom_silla=$(n)}]","color":"white"},{"text":" no lleva: carga del pozo (clic derecho en las fichas tapadas).","color":"yellow"}]')
f('pasar_1v1',
 f'{S} add #pases dom 1',
 'execute store result storage engrasamelaland:dom t.n int 1 run scoreboard players get #turno dom',
 f'function {NS}/aviso_pase with storage engrasamelaland:dom t',
 f'execute if score #pases dom matches 2.. run return run function {NS}/tranque',
 f'function {NS}/siguiente_1v1')
# reordenar la mano de la silla #rs (centrada en la repisa)
f('reordenar',
 f'{S} set #c dom 0',
 f'execute as @e[type=interaction,tag=dom_fm,tag=!dom_pozo] if score @s dom_s = #rs dom run {S} add #c dom 1',
 f'{S} set #j dom 0',
 f'execute as @e[type=interaction,tag=dom_fm,tag=!dom_pozo] if score @s dom_s = #rs dom run function {NS}/reord1')
f('reord1',
 f'{S} set #k250 dom 250', f'{S} set #k125 dom 125',
 f'{S} operation #off dom = #j dom', f'{S} operation #off dom *= #k250 dom',
 f'{S} operation #t dom = #c dom', f'{S} remove #t dom 1', f'{S} operation #t dom *= #k125 dom', f'{S} operation #off dom -= #t dom',
 f'{S} operation #moff dom = #off dom', f'{S} operation #moff dom *= #-1 dom',
 f'execute if score #rs dom matches 1 run {S} operation #x dom = #moff dom', f'execute if score #rs dom matches 1 run {S} set #z dom 1890', f'execute if score #rs dom matches 1 run {S} set #yw dom 180',
 f'execute if score #rs dom matches 2 run {S} set #x dom 1890', f'execute if score #rs dom matches 2 run {S} operation #z dom = #off dom', f'execute if score #rs dom matches 2 run {S} set #yw dom 90',
 f'execute if score #rs dom matches 3 run {S} operation #x dom = #off dom', f'execute if score #rs dom matches 3 run {S} set #z dom -1890', f'execute if score #rs dom matches 3 run {S} set #yw dom 0',
 f'execute if score #rs dom matches 4 run {S} set #x dom -1890', f'execute if score #rs dom matches 4 run {S} operation #z dom = #moff dom', f'execute if score #rs dom matches 4 run {S} set #yw dom -90',
 'execute store result storage engrasamelaland:dom ro.x double 0.0005 run scoreboard players get #x dom',
 'execute store result storage engrasamelaland:dom ro.z double 0.0005 run scoreboard players get #z dom',
 'execute store result storage engrasamelaland:dom ro.yaw float 1 run scoreboard players get #yw dom',
 'execute store result storage engrasamelaland:dom ro.a int 1 run scoreboard players get @s dom_a',
 'execute store result storage engrasamelaland:dom ro.b int 1 run scoreboard players get @s dom_b',
 f'function {NS}/reord2 with storage engrasamelaland:dom ro',
 f'{S} add #j dom 1')
f('reord2',
 '$execute as @e[tag=dom_mesa,limit=1] at @s run tp @e[type=block_display,tag=ta$(a)b$(b)] ~$(x) ~1.008 ~$(z) $(yaw) -78',
 '$execute as @e[tag=dom_mesa,limit=1] at @s run tp @e[type=interaction,tag=ta$(a)b$(b)] ~$(x) ~0.9 ~$(z)')
# después de poner, cerrar el hueco en la mano
F['poner']=F['poner'].rstrip('\n')+f'\n{S} operation #rs dom = #fs dom\nfunction {NS}/reordenar\n'
# salida en 1v1
F['nueva_mano_fin']=F['nueva_mano_fin'].replace(f'{S} operation #turno dom = #salidor dom',
 f'execute if score #modo dom matches 1 run function {NS}/salida_1v1\n{S} operation #turno dom = #salidor dom')
f('salida_1v1',
 # manos siguientes: alterna (ya sumó 1, suma otro)
 f'execute if score #primera dom matches 0 run {S} add #salidor dom 1',
 f'execute if score #salidor dom matches 5.. run {S} remove #salidor dom 4',
 f'execute if score #salidor dom matches 2 run {S} set #salidor dom 3',
 f'execute if score #salidor dom matches 4 run {S} set #salidor dom 1',
 # primera mano: doble seis si alguien lo tiene; si quedó en el pozo sale la silla 1 con cualquiera
 f'execute if score #primera dom matches 1 if score #seis dom matches 2 run tellraw @a[scores={{dom_silla=1..4}}] {{"text":"El doble seis quedó en el pozo: sale la silla 1 con cualquier ficha.","color":"yellow"}}',
 f'execute if score #primera dom matches 1 if score #seis dom matches 4 run tellraw @a[scores={{dom_silla=1..4}}] {{"text":"El doble seis quedó en el pozo: sale la silla 1 con cualquier ficha.","color":"yellow"}}',
 f'execute if score #primera dom matches 1 if score #seis dom matches 2 run {S} set #salidor dom 1',
 f'execute if score #primera dom matches 1 if score #seis dom matches 4 run {S} set #salidor dom 1',
 f'execute if score #primera dom matches 1 if score #salidor dom matches 1 unless score #seis dom matches 1 run {S} set #primera dom 0')
# puntos 1v1: silla 1 vs silla 3
F['pips_todos']=F['pips_todos'].rstrip('\n')+'\n'+'\n'.join([
 f'execute if score #modo dom matches 1 run {S} operation #pA dom = #p1 dom', f'execute if score #modo dom matches 1 run {S} operation #pB dom = #p3 dom'])+'\n'
F['domino_gana']=F['domino_gana'].replace(f'execute if score #turno dom matches 3 run {S} operation Sillas_1-3 dom_pts += #tot dom',
 f'execute if score #modo dom matches 0 if score #turno dom matches 3 run {S} operation Sillas_1-3 dom_pts += #tot dom\nexecute if score #modo dom matches 1 if score #turno dom matches 3 run {S} operation Sillas_2-4 dom_pts += #tot dom')
F['resultado_tranque']='$execute if score #modo dom matches 1 run return run tellraw @a[scores={dom_silla=1..4}] {"text":"Tranque. Silla 1 tiene $(a), silla 3 tiene $(b). Gana el que tenga menos y se lleva $(p). Si empatan, nadie suma.","color":"yellow"}\n'+F['resultado_tranque']
F['fin_mano']=F['fin_mano'].replace('execute if score Sillas_1-3 dom_pts >= #meta dom run return run function engrasamelaland:domino/ganan {p:"A",s:"1 y 3"}',
 'execute if score #modo dom matches 1 if score Sillas_1-3 dom_pts >= #meta dom run return run function engrasamelaland:domino/ganan1 {n:1}\nexecute if score #modo dom matches 1 if score Sillas_2-4 dom_pts >= #meta dom run return run function engrasamelaland:domino/ganan1 {n:3}\nexecute if score Sillas_1-3 dom_pts >= #meta dom run return run function engrasamelaland:domino/ganan {p:"A",s:"1 y 3"}')
f('ganan1',
 '$title @a[scores={dom_silla=1..4}] subtitle [{"text":"Gana ","color":"white"},{"selector":"@a[scores={dom_silla=$(n)}]"},{"text":" (silla $(n))"}]',
 f'function {NS}/anuncio {{texto:"¡PARTIDA!"}}',
 f'{S} set #estado dom 1', f'{S} set #primera dom 1',
 'bossbar set engrasamelaland:dom name {"text":"Partida terminada: toquen el tapete para otra","color":"yellow"}')
F['resultado']=F['resultado'].replace(' se pegó: +$(p) puntos para su pareja.',' se pegó: +$(p) puntos.')
# ===== nombres reales en el marcador (resolver el selector con set_name) =====
def nombre_fn(fname, holder, comp):
    f(fname,
      'summon item_display ~ ~-3 ~ {Tags:["dom_tmpn"]}',
      'item replace entity @e[type=item_display,tag=dom_tmpn,limit=1] contents with minecraft:paper',
      'item modify entity @e[type=item_display,tag=dom_tmpn,limit=1] contents {"function":"minecraft:set_name","entity":"this","target":"custom_name","name":'+comp+'}',
      'data modify storage engrasamelaland:dom nm.n set from entity @e[type=item_display,tag=dom_tmpn,limit=1] item.components."minecraft:custom_name"',
      f'data modify storage engrasamelaland:dom nm.h set value "{holder}"',
      'kill @e[type=item_display,tag=dom_tmpn]',
      f'function {NS}/nombre_dn with storage engrasamelaland:dom nm')
f('nombre_dn','$scoreboard players display name $(h) dom_pts $(n)')
nombre_fn('nombre/a','Sillas_1-3',eq(1,3,'aqua'))
nombre_fn('nombre/b','Sillas_2-4',eq(2,4,'gold'))
nombre_fn('nombre/j1','Sillas_1-3','{"text":"","color":"aqua","extra":[{"selector":"@a[scores={dom_silla=1}]"}]}')
nombre_fn('nombre/j3','Sillas_2-4','{"text":"","color":"gold","extra":[{"selector":"@a[scores={dom_silla=3}]"}]}')
F['equipos']='\n'.join(l for l in F['equipos'].split('\n') if 'display name' not in l)
F['equipos']=f'function {NS}/nombre/a\nfunction {NS}/nombre/b\n'+F['equipos']
F['empezar_1v1']='\n'.join(l for l in F['empezar_1v1'].split('\n') if 'display name' not in l).replace(
 'scoreboard objectives setdisplay sidebar dom_pts',f'scoreboard objectives setdisplay sidebar dom_pts\nfunction {NS}/nombre/j1\nfunction {NS}/nombre/j3')
# ===== sale el que ganó la mano, con la ficha que quiera =====
nm=F['nueva_mano_fin']
nm=nm.replace(f'execute if score #primera dom matches 0 run {S} add #salidor dom 1\nexecute if score #salidor dom matches 5.. run {S} set #salidor dom 1\n',
              f'execute if score #primera dom matches 0 run {S} operation #salidor dom = #lider dom\n')
F['nueva_mano_fin']=nm
F['salida_1v1']='\n'.join(l for l in F['salida_1v1'].split('\n') if 'if score #primera dom matches 0' not in l and 'matches 5..' not in l)+'\n'
F['aviso_salida2']='$tellraw @a[scores={dom_silla=1..4}] [{"text":"Sale la silla $(n) ","color":"yellow"},{"selector":"@a[scores={dom_silla=$(n)}]","color":"white"},{"text":" porque ganó la mano. Puede salir con la ficha que quiera.","color":"yellow"}]\n'
tr=F['tranque']
tr='\n'.join(l for l in tr.split('\n') if '#lider' not in l)
tr=tr.replace('function engrasamelaland:domino/fin_mano',f'function {NS}/lider_tranque\nfunction {NS}/fin_mano')
F['tranque']=tr
f('lider_tranque',
 # empate: sale el mismo que salió esta mano
 f'{S} operation #lider dom = #salidor dom',
 f'execute if score #modo dom matches 1 if score #p1 dom < #p3 dom run {S} set #lider dom 1',
 f'execute if score #modo dom matches 1 if score #p3 dom < #p1 dom run {S} set #lider dom 3',
 f'execute if score #modo dom matches 0 if score #pA dom < #pB dom if score #p1 dom <= #p3 dom run {S} set #lider dom 1',
 f'execute if score #modo dom matches 0 if score #pA dom < #pB dom if score #p3 dom < #p1 dom run {S} set #lider dom 3',
 f'execute if score #modo dom matches 0 if score #pB dom < #pA dom if score #p2 dom <= #p4 dom run {S} set #lider dom 2',
 f'execute if score #modo dom matches 0 if score #pB dom < #pA dom if score #p4 dom < #p2 dom run {S} set #lider dom 4')
# ===================== MENÚ ESTILO UNIVERSOCRAFT (barril junto a la mesa) =====================
import json as _j
def tx(t,color='white',bold=False,italic=False):
    d={"text":t,"color":color,"italic":italic}
    if bold: d["bold"]=True
    return _j.dumps(d,ensure_ascii=False)
def item(slot,iid,name,lore,tag,extra=''):
    lo=','.join("'"+l.replace("'","\\'")+"'" for l in lore)
    return ('{Slot:%db,id:"minecraft:%s",count:1,components:{"minecraft:item_name":\'%s\',"minecraft:lore":[%s],'
            '"minecraft:custom_data":{dm:1b,acc:"%s"}%s}}')%(slot,iid,name.replace("'","\\'"),lo,tag,extra)
PANE=lambda s: '{Slot:%db,id:"minecraft:gray_stained_glass_pane",count:1,components:{"minecraft:item_name":\'{"text":" "}\',"minecraft:hide_tooltip":{},"minecraft:custom_data":{dm:1b,acc:"nada"}}}'%s
G=tx('» ','dark_gray')
def l(t,c='gray'): return tx(t,c)
SLOTS={
 4:item(4,'book',tx('Dominó Dominicano','gold',True),[l('Mesa de dominó del evento.'),l('Configura la partida aquí abajo.'),'{"text":""}',l('Clic derecho en silla: sentarse','white'),l('Clic derecho en ficha: tomarla','white'),l('Clic izquierdo en la punta: ponerla','white')],'info'),
 10:item(10,'player_head',tx('Parejas (2 vs 2)','aqua',True),[l('Sillas 1 y 3 contra 2 y 4.'),l('7 fichas cada uno, sin pozo.'),'{"text":""}',tx('» Clic para elegir','yellow')],'parejas'),
 11:item(11,'iron_sword',tx('1 vs 1','aqua',True),[l('Sillas 1 y 3, cara a cara.'),l('14 fichas en el pozo: si no llevas, cargas.'),'{"text":""}',tx('» Clic para elegir','yellow')],'1v1',',"minecraft:attribute_modifiers":{modifiers:[],show_in_tooltip:false}'),
 13:item(13,'gold_ingot',tx('Puntos para ganar','gold',True),[l('Meta actual: 200'),'{"text":""}',tx('» Clic para cambiar (100 · 120 · 150 · 200)','yellow')],'meta'),
 15:item(15,'emerald',tx('Empezar partida','green',True),[l('Siéntense primero en las sillas.'),'{"text":""}',tx('» Clic para barajar y repartir','yellow')],'empezar'),
 16:item(16,'command_block',tx('Modo prueba (admin)','light_purple',True),[l('Juega solo y mueve las fichas de todos.'),l('Solo en creativo.'),'{"text":""}',tx('» Clic para activar / desactivar','yellow')],'admin'),
 22:item(22,'barrier',tx('Quitar mesa','white',True),[l('Borra la mesa, las sillas y la partida.'),l('Solo en creativo.'),'{"text":""}',tx('» Clic para quitarla','yellow')],'quitar'),
}
ACC=[4,10,11,13,15,16,22]
items=[SLOTS[s] if s in SLOTS else PANE(s) for s in range(27)]
NOMBRE_MENU=tx('Dominó','gold',True)
f('menu/llenar',
 'data modify block ~ ~ ~ Items set value ['+','.join(items)+']',
 'execute if score #modo dom matches 0 run data modify block ~ ~ ~ Items[{Slot:10b}].components."minecraft:enchantment_glint_override" set value 1b',
 'execute if score #modo dom matches 1 run data modify block ~ ~ ~ Items[{Slot:11b}].components."minecraft:enchantment_glint_override" set value 1b',
 'execute if score #modo dom matches 0 run data modify block ~ ~ ~ Items[{Slot:10b}].components."minecraft:lore"[2] set value \'{"text":"✔ Seleccionado","color":"green","italic":false}\'',
 'execute if score #modo dom matches 1 run data modify block ~ ~ ~ Items[{Slot:11b}].components."minecraft:lore"[2] set value \'{"text":"✔ Seleccionado","color":"green","italic":false}\'',
 'execute store result storage engrasamelaland:dom mn.m int 1 run scoreboard players get #meta dom',
 f'function {NS}/menu/llenar_meta with storage engrasamelaland:dom mn',
 'execute if score #estado dom matches 2.. run data modify block ~ ~ ~ Items[{Slot:15b}].components."minecraft:lore"[0] set value \'{"text":"Hay una partida en curso.","color":"gray","italic":false}\'')
f('menu/llenar_meta','$data modify block ~ ~ ~ Items[{Slot:13b}].components."minecraft:lore"[0] set value \'{"text":"Meta actual: $(m) puntos","color":"white","italic":false}\'')
f('menu/poner',
 'setblock ~ ~ ~ barrel[facing=up]{CustomName:\''+NOMBRE_MENU+'\'}',
 f'function {NS}/menu/llenar')
F['mesa/armar']=F['mesa/armar'].rstrip('\n')+'\n'+'\n'.join([
 'summon marker ~2 ~ ~2 {Tags:["dom","dom_menu"]}',
 f'execute positioned ~2 ~ ~2 run function {NS}/menu/poner'])+'\n'
F['mesa/quitar']=F['mesa/quitar'].replace('kill @e[tag=dom]','execute as @e[type=marker,tag=dom_menu] at @s if block ~ ~ ~ barrel run setblock ~ ~ ~ air\nkill @e[type=item,nbt={Item:{components:{"minecraft:custom_data":{dm:1b}}}}]\nkill @e[tag=dom]')
F['tick']=F['tick'].rstrip('\n')+f'\nexecute as @e[type=marker,tag=dom_menu] at @s run function {NS}/menu/tick\n'
f('menu/tick',
 # si rompieron el barril, reponerlo
 f'execute unless block ~ ~ ~ barrel run kill @e[type=item,distance=..3,nbt={{Item:{{components:{{"minecraft:custom_data":{{dm:1b}}}}}}}}]',
 'execute unless block ~ ~ ~ barrel run kill @e[type=item,distance=..3,nbt={Item:{id:"minecraft:barrel"}}]',
 f'execute unless block ~ ~ ~ barrel run return run function {NS}/menu/poner',
 # ¿sacaron algún botón?
 *[f'execute unless data block ~ ~ ~ Items[{{Slot:{s}b,components:{{"minecraft:custom_data":{{dm:1b}}}}}}] run return run function {NS}/menu/accion {{s:{s}}}' for s in ACC],
 # un relleno o algo raro: rellenar
 'execute store result score #mi dom run data get block ~ ~ ~ Items',
 f'execute unless score #mi dom matches 27 run function {NS}/menu/limpiar',
 f'execute unless score #mi dom matches 27 run function {NS}/menu/llenar')
f('menu/limpiar',
 'clear @a[distance=..8] *[custom_data~{dm:1b}]',
 'kill @e[type=item,distance=..8,nbt={Item:{components:{"minecraft:custom_data":{dm:1b}}}}]')
f('menu/accion',
 # quién lo sacó: el jugador cercano que tiene un botón en el cursor o el inventario
 'tag @a remove dom_actor',
 'execute as @a[distance=..8] if items entity @s player.cursor *[custom_data~{dm:1b}] run tag @s add dom_actor',
 'execute as @a[distance=..8] if items entity @s container.* *[custom_data~{dm:1b}] run tag @s add dom_actor',
 f'function {NS}/menu/limpiar',
 '$scoreboard players set #ms dom $(s)',
 f'execute if score #ms dom matches 10 as @a[tag=dom_actor,limit=1] run function {NS}/modo/parejas',
 f'execute if score #ms dom matches 11 as @a[tag=dom_actor,limit=1] run function {NS}/modo/1v1',
 f'execute if score #ms dom matches 13 as @a[tag=dom_actor,limit=1] run function {NS}/menu/meta',
 f'execute if score #ms dom matches 15 as @a[tag=dom_actor,limit=1] run function {NS}/menu/empezar',
 f'execute if score #ms dom matches 16 as @a[tag=dom_actor,limit=1] run function {NS}/menu/admin',
 f'execute if score #ms dom matches 22 as @a[tag=dom_actor,limit=1] run return run function {NS}/menu/quitar',
 'execute as @a[tag=dom_actor] at @s run playsound minecraft:ui.button.click master @s ~ ~ ~ 0.6 1.2',
 'tag @a remove dom_actor',
 f'function {NS}/menu/llenar')
f('menu/meta',
 'execute if score #estado dom matches 2.. run return run tellraw @s {"text":"No puedes cambiar la meta en medio de la partida.","color":"gray"}',
 f'execute if score #meta dom matches 200.. run return run function {NS}/meta {{puntos:100}}',
 f'execute if score #meta dom matches 150.. run return run function {NS}/meta {{puntos:200}}',
 f'execute if score #meta dom matches 120.. run return run function {NS}/meta {{puntos:150}}',
 f'function {NS}/meta {{puntos:120}}')
f('menu/empezar',
 'execute if score #estado dom matches 2 run return run tellraw @s {"text":"Ya hay una partida en curso.","color":"gray"}',
 'execute if score #estado dom matches 4 run return 0',
 f'function {NS}/centro')
f('menu/admin',
 'execute unless entity @s[gamemode=creative] run return run tellraw @s {"text":"El modo prueba es solo en creativo.","color":"gray"}',
 'execute if entity @s[tag=dom_admin] run return run function engrasamelaland:domino/menu/admin_off',
 f'function {NS}/admin')
f('menu/admin_off','tag @s remove dom_admin','tag @s remove dom_tester','tellraw @s {"text":"Modo prueba desactivado.","color":"aqua"}')
f('menu/quitar',
 'execute unless entity @s[gamemode=creative] run return run tellraw @s {"text":"Quitar la mesa es solo en creativo.","color":"gray"}',
 'tag @a remove dom_actor',
 f'function {NS}/mesa/borrar')
# ===== pase de salida: 30 puntos al contrario =====
F['aviso_pase']=F['aviso_pase'].rstrip('\n')+'\n$scoreboard players set #pn dom $(n)\n'+f'execute if score #fichas dom matches 1 run function {NS}/pase_salida\n'
f('pase_salida',
 f'execute if score #modo dom matches 0 if score #pn dom matches 1 run {S} add Sillas_2-4 dom_pts 30',
 f'execute if score #modo dom matches 0 if score #pn dom matches 3 run {S} add Sillas_2-4 dom_pts 30',
 f'execute if score #modo dom matches 0 if score #pn dom matches 2 run {S} add Sillas_1-3 dom_pts 30',
 f'execute if score #modo dom matches 0 if score #pn dom matches 4 run {S} add Sillas_1-3 dom_pts 30',
 f'execute if score #modo dom matches 1 if score #pn dom matches 1 run {S} add Sillas_2-4 dom_pts 30',
 f'execute if score #modo dom matches 1 if score #pn dom matches 3 run {S} add Sillas_1-3 dom_pts 30',
 'tellraw @a[scores={dom_silla=1..4}] {"text":"¡Pase de salida! +30 puntos para el contrario.","color":"gold","bold":true}',
 f'execute as @e[tag=dom_mesa,limit=1] at @s run playsound minecraft:entity.player.levelup master @a ~ ~1 ~ 0.7 1.4')
# ===================== limpiar interfaz al quitar la mesa =====================
F['mesa/quitar']=F['mesa/quitar'].rstrip('\n')+'\n'+'\n'.join([
 'bossbar set engrasamelaland:dom players',
 'scoreboard objectives setdisplay sidebar',
 *[f'schedule clear {NS}/barajar/{x}' for x in 'bcdef'],
 'tag @a remove dom_tester',
 f'{S} set #sel dom 0'])+'\n'
for x in 'bcdef':
    F[f'barajar/{x}']='execute unless score #estado dom matches 4 run return 0\n'+F[f'barajar/{x}']
# al terminar la mano / partida, esconder la flecha
F['fin_mano']='kill @e[tag=dom_flecha_t]\n'+F['fin_mano']
# ===================== flecha que apunta al jugador del turno =====================
SEATPOS={1:(0,1.7),2:(1.7,0),3:(0,-1.7),4:(-1.7,0)}
f('flecha/crear',
 'kill @e[tag=dom_flecha_t]',
 'execute as @e[tag=dom_mesa,limit=1] at @s run summon item_display ~ ~2.3 ~ {Tags:["dom","dom_flecha_t"],billboard:"vertical",teleport_duration:6,item:{id:"minecraft:spectral_arrow",count:1},transformation:{left_rotation:[0f,0f,-0.9239f,0.3827f],right_rotation:[0f,0f,0f,1f],translation:[0f,0f,0f],scale:[0.9f,0.9f,0.9f]},glow_color_override:16777215,brightness:{sky:15,block:15}}')
f('flecha/mover',
 'execute unless entity @e[tag=dom_flecha_t] run function engrasamelaland:domino/flecha/crear',
 *[f'execute if score #turno dom matches {n} as @e[tag=dom_mesa,limit=1] at @s run tp @e[tag=dom_flecha_t] ~{x} ~2.35 ~{z}' for n,(x,z) in SEATPOS.items()])
f('flecha/rebote',
 f'{S} add #bob dom 1',
 f'execute if score #bob dom matches 20 run data merge entity @e[tag=dom_flecha_t,limit=1] {{start_interpolation:0,interpolation_duration:20,transformation:{{translation:[0f,0.18f,0f]}}}}',
 f'execute if score #bob dom matches 40.. run data merge entity @e[tag=dom_flecha_t,limit=1] {{start_interpolation:0,interpolation_duration:20,transformation:{{translation:[0f,0f,0f]}}}}',
 f'execute if score #bob dom matches 40.. run {S} set #bob dom 0')
# ===================== contador de jugada =====================
TT=600  # 30 s
F['mostrar_turno']=F['mostrar_turno'].rstrip('\n')+'\n'+'\n'.join([
 f'{S} set #timer dom {TT}',
 f'bossbar set engrasamelaland:dom max {TT}',
 'bossbar set engrasamelaland:dom color yellow',
 f'function {NS}/flecha/mover'])+'\n'
F['tick']=F['tick'].rstrip('\n')+'\n'+f'execute if score #estado dom matches 2 run function {NS}/reloj\n'
f('reloj',
 f'{S} remove #timer dom 1',
 'execute store result bossbar engrasamelaland:dom value run scoreboard players get #timer dom',
 'execute if score #timer dom matches 200 run bossbar set engrasamelaland:dom color white',
 'execute if score #timer dom matches 200 as @e[tag=dom_mesa,limit=1] at @s run playsound minecraft:block.note_block.hat master @a ~ ~1 ~ 0.8 0.8',
 'execute if score #timer dom matches 100 as @e[tag=dom_mesa,limit=1] at @s run playsound minecraft:block.note_block.hat master @a ~ ~1 ~ 0.8 0.8',
 'execute if score #timer dom matches 40 as @e[tag=dom_mesa,limit=1] at @s run playsound minecraft:block.note_block.hat master @a ~ ~1 ~ 0.8 0.8',
 f'function {NS}/flecha/rebote',
 f'execute if score #timer dom matches ..0 run function {NS}/auto/jugar')
# --- cargar: separar el núcleo (sin chequeo de jugador) para poder usarlo en automático
cg=F['cargar'].split('\n')
i=[k for k,x in enumerate(cg) if 'function engrasamelaland:domino/soltar' in x][0]
F['cargar']='\n'.join(cg[:i]+[f'function {NS}/cargar_core'])+'\n'
f('cargar_core',*cg[i:])
# --- jugada automática
f('auto/jugar',
 f'{S} set #timer dom {TT}',
 f'execute if score #sel dom matches 1 run function {NS}/soltar',
 'execute store result storage engrasamelaland:dom t.n int 1 run scoreboard players get #turno dom',
 f'function {NS}/auto/aviso with storage engrasamelaland:dom t',
 f'{S} operation #tturn dom = #turno dom',
 f'execute if score #modo dom matches 1 as @e[tag=dom_mesa,limit=1] run function {NS}/auto/cargar',
 'execute unless score #turno dom = #tturn dom run return 0',
 'execute unless score #estado dom matches 2 run return 0',
 f'{S} set #ap dom 0',
 f'execute as @e[type=interaction,tag=dom_fm,tag=!dom_pozo] if score @s dom_s = #turno dom run function {NS}/auto/elegir',
 'execute if score #ap dom matches 0 run return 0',
 f'{S} operation #a dom = #pa dom', f'{S} operation #b dom = #pb dom', f'{S} operation #fs dom = #turno dom',
 f'execute if score #ap dom matches 1 as @e[tag=dom_mesa,limit=1] run return run function {NS}/jugar_c',
 f'execute if score #ap dom matches 2 as @e[tag=dom_mesa,limit=1] run return run function {NS}/jugar_r',
 f'execute if score #ap dom matches 3 as @e[tag=dom_mesa,limit=1] run return run function {NS}/jugar_l')
f('auto/aviso','$tellraw @a[scores={dom_silla=1..4}] [{"text":"Se acabó el tiempo de la silla $(n) ","color":"gray"},{"selector":"@a[scores={dom_silla=$(n)}]","color":"gray"},{"text":": se juega sola.","color":"gray"}]')
f('auto/elegir',
 # ya se eligió una
 'execute unless score #ap dom matches 0 run return 0',
 f'execute if score #fichas dom matches 0 if score #primera dom matches 1 unless score @s dom_a matches 6 run return 0',
 f'execute if score #fichas dom matches 0 if score #primera dom matches 1 unless score @s dom_b matches 6 run return 0',
 f'execute if score #fichas dom matches 0 run {S} set #ap dom 1',
 f'execute if score #ap dom matches 0 if score #fichas dom matches 1.. if score @s dom_a = #R dom run {S} set #ap dom 2',
 f'execute if score #ap dom matches 0 if score #fichas dom matches 1.. if score @s dom_b = #R dom run {S} set #ap dom 2',
 f'execute if score #ap dom matches 0 if score #fichas dom matches 1.. if score @s dom_a = #L dom run {S} set #ap dom 3',
 f'execute if score #ap dom matches 0 if score #fichas dom matches 1.. if score @s dom_b = #L dom run {S} set #ap dom 3',
 f'execute unless score #ap dom matches 0 run {S} operation #pa dom = @s dom_a',
 f'execute unless score #ap dom matches 0 run {S} operation #pb dom = @s dom_b')
f('auto/cargar',
 f'{S} operation #ns dom = #turno dom',
 f'execute store result score #pu dom run function {NS}/puede',
 'execute if score #pu dom matches 1 run return 0',
 'execute store result score #pozo dom if entity @e[type=interaction,tag=dom_pozo]',
 'execute if score #pozo dom matches 0 run return 0',
 'tag @e[type=interaction,tag=dom_pozo,sort=random,limit=1] add dom_hit',
 f'function {NS}/cargar_core',
 'tag @e[tag=dom_hit] remove dom_hit',
 'execute unless score #turno dom = #tturn dom run return 0',
 f'function {NS}/auto/cargar')
# ===== flecha estilo marcador: triángulo amarillo con borde negro (▼), siempre mirando al jugador =====
p=0.05
def fila(block,w,row,z):
    W_=w*p; y=-row*p
    return ('summon block_display ~ ~ ~ {Tags:["dom","dom_flecha_t"],billboard:"vertical",teleport_duration:10,'
            'brightness:{sky:15,block:15},block_state:{Name:"minecraft:%s"},transformation:{left_rotation:[0f,0f,0f,1f],'
            'right_rotation:[0f,0f,0f,1f],translation:[%.4ff,%.4ff,%.4ff],scale:[%.4ff,%.4ff,0.02f]}}')%(block,-W_/2,y,z,W_,p)
partes=[fila('black_concrete',w,r,0.0) for r,w in enumerate([9,9,7,5,3,1])]+\
       [fila('yellow_concrete',w,r+1,0.015) for r,w in enumerate([7,5,3,1])]+\
       [fila('yellow_concrete',w,r+1,-0.015) for r,w in enumerate([7,5,3,1])]
f('flecha/crear','kill @e[tag=dom_flecha_t]',
  f'execute as @e[tag=dom_mesa,limit=1] at @s positioned ~ ~2.4 ~ run function {NS}/flecha/partes')
f('flecha/partes',*partes)
f('flecha/rebote',
 f'{S} add #bob dom 1',
 'execute if score #bob dom matches 10 as @e[tag=dom_flecha_t] at @s run tp @s ~ ~0.12 ~',
 'execute if score #bob dom matches 20.. as @e[tag=dom_flecha_t] at @s run tp @s ~ ~-0.12 ~',
 f'execute if score #bob dom matches 20.. run {S} set #bob dom 0')
F['flecha/mover']=F['flecha/mover'].replace('~2.35','~2.4')+f'{S} set #bob dom 0\n'
# ===== flecha 2D pequeña, acostada sobre el tapete, apuntando al jugador del turno =====
p2=0.025
def fila2(block,w,row,y):
    W_=w*p2
    return ('$summon block_display ~ ~ ~ {Tags:["dom","dom_flecha_t"],teleport_duration:6,Rotation:[$(yaw)f,0f],'
            'brightness:{sky:15,block:15},block_state:{Name:"minecraft:%s"},transformation:{left_rotation:[0f,0f,0f,1f],'
            'right_rotation:[0f,0f,0f,1f],translation:[%.4ff,%.4ff,%.4ff],scale:[%.4ff,0.003f,%.4ff]}}')%(block,-W_/2,y,row*p2-0.06,W_,p2)
f('flecha/partes',*([fila2('black_concrete',w,r,0.0) for r,w in enumerate([9,9,7,5,3,1])]+
                    [fila2('yellow_concrete',w,r+1,0.003) for r,w in enumerate([7,5,3,1])]))
YAWS={1:0,2:-90,3:180,4:90}
R2=0.66
POS2={1:(0,R2),2:(R2,0),3:(0,-R2),4:(-R2,0)}
f('flecha/crear','kill @e[tag=dom_flecha_t]',
  f'execute as @e[tag=dom_mesa,limit=1] at @s positioned ~ ~0.922 ~ run function {NS}/flecha/partes {{yaw:0}}')
f('flecha/mover',
  f'execute unless entity @e[tag=dom_flecha_t] run function {NS}/flecha/crear',
  *[f'execute if score #turno dom matches {n} as @e[tag=dom_mesa,limit=1] at @s run tp @e[tag=dom_flecha_t] ~{x} ~0.922 ~{z} {YAWS[n]} 0' for n,(x,z) in POS2.items()])
f('flecha/rebote','')
# ===== título de anuncio con la fuente normal (sin resource pack se veían cuadritos) =====
f('anuncio',
 'title @a[scores={dom_silla=1..4}] times 5 50 15',
 'title @a[tag=dom_tester] times 5 50 15',
 '$title @a[scores={dom_silla=1..4}] title {"text":"$(texto)","color":"gold","bold":true}',
 '$title @a[tag=dom_tester] title {"text":"$(texto)","color":"gold","bold":true}',
 'execute as @a[scores={dom_silla=1..4}] at @s run playsound minecraft:ui.toast.challenge_complete master @s ~ ~ ~ 1 1')
