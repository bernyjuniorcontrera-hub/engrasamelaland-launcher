import subprocess
C='/home/claude/coins/mod-engrasacoins/src/main/resources/assets/engrasacoins/sounds/cuentos/'
D=8.7;N=3;f=[];n=0;ins=''
cr='afade=t=in:d=0.4,afade=t=out:st=2.4:d=0.8,volume=0.42'
for j in range(N):
    for a,d,fl in((C+'hoguera_activar.ogg',.85,'afade=t=in:d=0.04,volume=0.8'),(C+f'hoguera_crepitar_{1+j%4}.ogg',1.2,cr),(C+f'hoguera_crepitar_{1+(j+1)%4}.ogg',3.3,cr),(C+f'hoguera_crepitar_{1+(j+2)%4}.ogg',5.2,cr),(C+'hoguera_activar.ogg',2.65,'atempo=1.2,afade=t=in:d=0.15,volume=0.4'),(C+'hoguera_activar.ogg',6.6,'atempo=0.85,afade=t=in:d=0.25,volume=0.4')):
        ins+=f' -i {a}';ms=int((j*D+d)*1000);f.append(f'[{n+1}:a]aformat=channel_layouts=stereo:sample_rates=44100,{fl},adelay={ms}|{ms}[a{n}]');n+=1
g=';'.join(f)+';'+''.join(f'[a{i}]' for i in range(n))+f'amix=inputs={n}:normalize=0,alimiter=limit=0.9,apad=whole_dur={N*D}[o]'
subprocess.run(f'ffmpeg -y -loglevel error -i mudo.mp4{ins} -filter_complex "{g}" -map 0:v -map "[o]" -c:v copy -c:a aac -b:a 160k -t {N*D} anuncio_hoguera.mp4',shell=True,check=True)
