# Monedero virtual de Engrasacoins. El saldo se guarda en cobres (1 plata = 9, 1 oro = 81).
scoreboard objectives add engrasa_saldo dummy
scoreboard objectives add engrasa_tmp dummy
scoreboard objectives add engrasa_pausa dummy
scoreboard objectives add engrasa_o dummy
scoreboard objectives add engrasa_p dummy
scoreboard objectives add engrasa_c dummy
scoreboard objectives add engrasa_uso minecraft.used:minecraft.carrot_on_a_stick
scoreboard objectives add engrasa_sacar trigger
scoreboard objectives add engrasa_monedero trigger
scoreboard players set #9 engrasa_tmp 9
scoreboard players set #81 engrasa_tmp 81
schedule function engrasa:monedero/ciclo 5t replace
