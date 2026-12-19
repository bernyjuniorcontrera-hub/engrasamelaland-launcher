scoreboard players add @s engrasa_saldo 0
execute if score @s engrasa_saldo matches ..0 run return run tellraw @s {"text":"Tu monedero está vacío.","color":"gray"}
scoreboard players operation #a engrasa_tmp = @s engrasa_saldo
scoreboard players set @s engrasa_saldo 0
function engrasa:monedero/entregar
scoreboard players set @s engrasa_pausa 1200
tellraw @s {"text":"Sacaste todas tus monedas. El monedero no guardará monedas solo durante 1 minuto.","color":"gray"}
