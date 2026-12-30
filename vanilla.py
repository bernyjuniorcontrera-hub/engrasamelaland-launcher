# Saca algunos items de Minecraft 1.21.1 del jar del cliente (solo para comparar; no se guardan en el repo)
import json, urllib.request, zipfile, io
from PIL import Image, ImageDraw
m = json.load(urllib.request.urlopen("https://piston-meta.mojang.com/mc/game/version_manifest_v2.json"))
url = [v for v in m["versions"] if v["id"] == "1.21.1"][0]["url"]
cli = json.load(urllib.request.urlopen(url))["downloads"]["client"]["url"]
z = zipfile.ZipFile(io.BytesIO(urllib.request.urlopen(cli).read()))
nombres = ["bowl","mushroom_stew","rabbit_stew","beetroot_soup","suspicious_stew","cooked_cod","cooked_salmon","bread","paper","ender_pearl","fire_charge","heart_of_the_sea","amethyst_shard","echo_shard","goat_horn","totem_of_undying","emerald","nether_star","glow_berries","honey_bottle"]
S = 8; cell = 16*S + 10
o = Image.new("RGBA", (5*cell+10, ((len(nombres)+4)//5)*(cell+14)+10), (139,139,139,255)); d = ImageDraw.Draw(o)
for i, n in enumerate(nombres):
    im = Image.open(io.BytesIO(z.read(f"assets/minecraft/textures/item/{n}.png"))).convert("RGBA").crop((0,0,16,16))
    x, y = 10 + (i%5)*cell, 10 + (i//5)*(cell+14)
    o.alpha_composite(im.resize((16*S,16*S), Image.NEAREST), (x, y)); d.text((x, y+16*S+1), n, fill="black")
o.save("vanilla_items.png")
