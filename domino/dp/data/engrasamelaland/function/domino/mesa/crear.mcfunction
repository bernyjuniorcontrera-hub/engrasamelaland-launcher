# Uso: /function engrasamelaland:domino/mesa/crear  (párate donde va el centro de la mesa)
function engrasamelaland:domino/mesa/quitar
execute align xz positioned ~0.5 ~ ~0.5 run function engrasamelaland:domino/mesa/armar
tellraw @s {"text":"Mesa de dominó lista. Siéntense (clic en las sillas) y toquen el tapete para empezar.","color":"yellow"}
