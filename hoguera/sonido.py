"""Mezcla: prende -> cambia el color -> suena el tipo -> el item se quema (con sonido) -> se vuelve a quemar al salir"""
import subprocess,os
from anim import T_ENC,T_SON,T_IT,T_SAL,DUR
C='/home/claude/coins/mod-engrasacoins/src/main/resources/assets/engrasacoins/sounds/';K='/tmp/cand/'
nor='loudnorm=I={}:TP=-2:LRA=7,aresample=44100'
def hace(n,partes,lufs,dur):
    """un sonido final por tipo: partes=(archivo,inicio,filtro)"""
    ins='';f=[]
    for i,(a,d,fl) in enumerate(partes):ins+=f' -i "{a}"';ms=int(d*1000);f.append(f'[{i}:a]aformat=channel_layouts=mono:sample_rates=44100,{fl},adelay={ms}[p{i}]')
    g=';'.join(f)+';'+''.join(f'[p{i}]' for i in range(len(partes)))+f'amix=inputs={len(partes)}:normalize=0,apad=whole_dur={dur},atrim=0:{dur},afade=t=out:st={dur-.35}:d=0.35[m]'
    subprocess.run(f'ffmpeg -y -loglevel error{ins} -filter_complex "{g}" -map "[m]" /tmp/_m.wav',shell=True,check=True)
    import re
    v=subprocess.run('ffmpeg -i /tmp/_m.wav -af volumedetect -f null -',shell=True,capture_output=True,text=True).stderr;mx=float(re.search(r'max_volume: ([-\d.]+)',v)[1])
    subprocess.run(f'ffmpeg -y -loglevel error -i /tmp/_m.wav -af "volume={lufs-mx}dB" -c:a libvorbis -q:a 5 sonidos/{n}.ogg',shell=True,check=True)
hace('cambio',[(K+'metal-hammer-hit-1.wav',0,'volume=0.8'),(K+'metal-hammer-hit-1.wav',.42,'asetrate=44100*1.06,aresample=44100,volume=1'),(K+'Anvil_Hit1_v2_Sum.wav',.42,'volume=9')],-5,1.7)
hace('jefe',[(K+'Flipping_Pages_3.wav',0,'highpass=f=350,volume=2.6,atrim=0:0.8,afade=t=out:st=0.5:d=0.3'),(K+'Growl_1.wav',.45,'highpass=f=70,afade=t=in:d=0.12,volume=1.3')],-4,3)
hace('cuento',[(K+'Flipping_Pages_3.wav',0,'highpass=f=350,volume=2.2,atrim=0:1.3,afade=t=out:st=1:d=0.3'),(K+'BellTree_Stroke1_v1_Sum.wav',.45,'volume=14')],-6,2.8)
hace('mision',[(K+'paper_04.wav',0,'volume=1.6'),(K+'wood_hammer_01.wav',.55,'volume=0.7'),(K+'wood_hammer_01.wav',.82,'asetrate=44100*1.05,aresample=44100,volume=0.9')],-5,1.4)
hace('mercado',[(K+'bell_02.wav',0,'volume=0.45'),(C+'oro_d.ogg',.3,'volume=1')],-6,1.9)
hace('aviso',[(K+'brass-fanfare-stinger.wav',0,'atrim=0.36:3.2,asetpts=PTS-STARTPTS')],-7,2.8)
fu=K+'fire_loop.wav'
hace('quema_entra',[(fu,0,'atrim=0:1.4,highpass=f=140,afade=t=in:d=0.12,afade=t=out:st=0.55:d=0.8'),(C+'cuentos/hoguera_activar.ogg',0,'atempo=1.2,afade=t=in:d=0.1,volume=0.35')],-7,1.5)
hace('quema_sale',[(fu,0,'atrim=0.4:2.5,asetpts=PTS-STARTPTS,asetrate=44100*.88,aresample=44100,highpass=f=120,afade=t=in:d=0.3,afade=t=out:st=1:d=1.2'),(C+'cuentos/hoguera_crepitar_2.ogg',.1,'afade=t=in:d=0.3,volume=0.35')],-7,2.3)
if __name__=='__main__':
    cr='afade=t=in:d=0.4,afade=t=out:st=2.4:d=0.8,volume=0.34';f=[];ins='';n=0
    for j,k in enumerate(('jefe','cambio','mision','mercado','aviso')):
        q=C+'cuentos/hoguera_crepitar_{}.ogg'
        for a,d,fl in((C+'cuentos/hoguera_activar.ogg',T_ENC-.05,'afade=t=in:d=0.04,volume=0.7'),(q.format(1+j%4),1.3,cr),(q.format(1+(j+1)%4),3.9,cr),(f'sonidos/{k}.ogg',T_SON,'volume='+str(dict(cambio=1.7,jefe=.6,cuento=2.1,mision=1.5,mercado=2,aviso=.75)[k])),('sonidos/quema_entra.ogg',T_IT+.05,'volume=0.42'),('sonidos/quema_sale.ogg',T_SAL-.05,'volume=0.65')):
            ins+=f' -i {a}';ms=int((j*DUR+d)*1000);f.append(f'[{n+1}:a]aformat=channel_layouts=stereo:sample_rates=44100,{fl},adelay={ms}|{ms}[a{n}]');n+=1
    D=5*DUR;g=';'.join(f)+';'+''.join(f'[a{i}]' for i in range(n))+f'amix=inputs={n}:normalize=0,alimiter=limit=0.9,apad=whole_dur={D}[o]'
    subprocess.run(f'ffmpeg -y -loglevel error -i mudo.mp4{ins} -filter_complex "{g}" -map 0:v -map "[o]" -c:v copy -c:a aac -b:a 160k -t {D} anuncio_hoguera.mp4',shell=True,check=True)
