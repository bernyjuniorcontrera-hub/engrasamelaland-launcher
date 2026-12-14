$title @a[scores={dom_silla=1..4}] title {"text":"$(texto)","font":"engrasamelaland:anuncio"}
$title @a[tag=dom_tester] title {"text":"$(texto)","font":"engrasamelaland:anuncio"}
execute as @a[scores={dom_silla=1..4}] at @s run playsound minecraft:ui.toast.challenge_complete master @s ~ ~ ~ 1 1
