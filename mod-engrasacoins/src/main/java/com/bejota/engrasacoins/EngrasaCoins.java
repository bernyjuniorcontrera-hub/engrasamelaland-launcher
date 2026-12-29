package com.bejota.engrasacoins;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;

/**
 * Engrasacoins: contador de monedas en pantalla para la bolsa de Treasure2
 * el sonido del oro (mod Sounds) para las monedas y la bolsa, y el banco (mostrador para depositar y retirar).
 */
@Mod(EngrasaCoins.MODID)
public class EngrasaCoins {
    public static final String MODID = "engrasacoins";

    public EngrasaCoins(IEventBus modBus, ModContainer container) {
        container.registerConfig(ModConfig.Type.CLIENT, Config.SPEC);
        Registro.registrar(modBus);
        ObjetosDiarios.registrar(modBus);
        Sonidos.registrar(modBus);
        Particulas.registrar(modBus);
        modBus.addListener(Red::registrar);
    }
}
