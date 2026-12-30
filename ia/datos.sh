#!/bin/bash
# Junta texturas de items 16x16 de Minecraft base y de mods de estilo vanilla
set -u
mkdir -p crudo && cd crudo
bajar(){ # repo rama etiqueta
  if [ "$2" = "-" ]; then B=""; else B="-b $2"; fi
  git clone -q --depth 1 --filter=blob:none --sparse $B "https://github.com/$1.git" "$3" 2>/dev/null || { echo "falló $1"; return; }
  (cd "$3" && git sparse-checkout set --no-cone '**/textures/item/**' >/dev/null 2>&1)
  echo "$3: $(find "$3" -path '*textures/item*' -name '*.png' | wc -l) png"
}
bajar InventivetalentDev/minecraft-assets 1.21.1 vanilla
bajar vectorwing/FarmersDelight 1.21 fd
bajar MehVahdJukaar/Supplementaries 1.21.1 sup
bajar VazkiiMods/Quark master quark
bajar MehVahdJukaar/amendments 1.21 amend
bajar team-abnormals/neapolitan - neapolitan
bajar team-abnormals/abnormals-delight - abdelight
bajar team-abnormals/environmental - environmental
bajar team-abnormals/autumnity - autumnity
bajar team-abnormals/upgrade-aquatic - aquatic
bajar Brnbrd/Delightful - delightful
bajar AlexModGuy/AlexsMobs - alexsmobs
bajar ochotonida/artifacts - artifacts
bajar team-abnormals/caverns-and-chasms - caverns
bajar team-abnormals/atmospheric - atmospheric
bajar team-abnormals/endergetic - endergetic
bajar team-abnormals/buzzier-bees - buzzier
bajar team-abnormals/savage-and-ravage - savage
