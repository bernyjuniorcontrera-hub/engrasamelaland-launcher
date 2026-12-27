"""Voz del narrador de los cuentos con Google (gTTS: la voz de Google Translate), en español latino.
Se ejecuta en la nube antes de compilar y deja los .ogg en assets/engrasacoins/sounds/narrador/."""
import os, subprocess, sys, tempfile
from gtts import gTTS

LINEAS = {
    "npc1": "Guerrero, ¿has oído hablar de la Cripta de los Olvidados? Toma este libro.",
    "npc2": "Siéntate en un tronco junto a la hoguera y ábrelo. Los que estén sentados viajarán contigo dentro del cuento.",
    "npc_ya": "Ya te di el cuento de hoy. Vuelve mañana, guerrero.",
    "linea1": "Hace mucho tiempo, enterraron a un rey...",
    "linea2": "Dicen que nunca quiso morir.",
    "linea3": "Sus soldados de hueso aún vigilan la cripta.",
    "linea4": "Cierras los ojos...",
    "despertar": "...y despertaste junto a la hoguera.",
}

salida = sys.argv[1]
os.makedirs(salida, exist_ok=True)
for clave, texto in LINEAS.items():
    with tempfile.NamedTemporaryFile(suffix=".mp3", delete=False) as f:
        mp3 = f.name
    gTTS(texto, lang="es", tld="com.mx").save(mp3)
    # un poco más grave, sin prisa y con un eco suave, como contado junto al fuego
    filtro = "asetrate=24000*0.9,aresample=44100,atempo=1.02,aecho=0.8:0.6:45:0.18,apad=pad_dur=0.2"
    subprocess.run(["ffmpeg", "-loglevel", "error", "-y", "-i", mp3, "-af", filtro, "-ac", "1", "-ar", "44100",
                    "-c:a", "libvorbis", "-q:a", "5", os.path.join(salida, clave + ".ogg")], check=True)
    os.remove(mp3)
    print("voz", clave, "ok")
