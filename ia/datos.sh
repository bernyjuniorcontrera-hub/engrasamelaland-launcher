#!/bin/bash
# Junta texturas de items 16x16 de Minecraft base y de mods de estilo vanilla
set -u
mkdir -p crudo && cd crudo
bajar(){ # repo rama etiqueta
  git clone -q --depth 1 --filter=blob:none --sparse -b "$2" "https://github.com/$1.git" "$3" 2>/dev/null || { echo "falló $1"; return; }
  (cd "$3" && git sparse-checkout set --no-cone '**/textures/item/**' >/dev/null 2>&1)
  echo "$3: $(find "$3" -path '*textures/item*' -name '*.png' | wc -l) png"
}
bajar InventivetalentDev/minecraft-assets 1.21.1 vanilla
bajar vectorwing/FarmersDelight 1.21 fd
bajar MehVahdJukaar/Supplementaries 1.21 sup
bajar VazkiiMods/Quark master quark
bajar MehVahdJukaar/amendments 1.21 amend
bajar teamabnormals/neapolitan 1.20.x neapolitan
bajar teamabnormals/farmers-respite 1.20.x respite
