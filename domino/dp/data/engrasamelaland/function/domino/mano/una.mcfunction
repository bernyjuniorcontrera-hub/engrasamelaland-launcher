$scoreboard players set #sn dom $(s)
$execute if score #modo dom matches 1 if score #sn dom matches 2 run return run function engrasamelaland:domino/pozo/pos_2_$(i) {a:$(a),b:$(b)}
$execute if score #modo dom matches 1 if score #sn dom matches 4 run return run function engrasamelaland:domino/pozo/pos_4_$(i) {a:$(a),b:$(b)}
$function engrasamelaland:domino/mano/pos_$(s)_$(i) {a:$(a),b:$(b),s:$(s)}
