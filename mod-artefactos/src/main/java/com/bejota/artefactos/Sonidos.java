package com.bejota.artefactos;

import net.minecraft.core.registries.Registries;
import net.minecraft.sounds.SoundEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Sonidos de los artefactos (descargados de Pixabay; ver sounds/CREDITOS.txt). */
public final class Sonidos {
    private Sonidos() {}

    public static final DeferredRegister<SoundEvent> SONIDOS = DeferredRegister.create(Registries.SOUND_EVENT, Artefactos.MODID);

    private static DeferredHolder<SoundEvent, SoundEvent> r(String n) { return SONIDOS.register(n, () -> SoundEvent.createVariableRangeEvent(Artefactos.id(n))); }

    public static final DeferredHolder<SoundEvent, SoundEvent>
            BOTAS_SALTO = r("botas_salto"), BOTAS_DOBLE = r("botas_doble"), BOTAS_ATERRIZA = r("botas_aterriza"),
            CAPA_ABRIR = r("capa_abrir"),
            GUANTE_GOLPE = r("guante_golpe"), CAJA_EMPUJE = r("caja_empuje"),
            ESCUDO_EMBESTIDA = r("escudo_embestida"), ESCUDO_GOLPE = r("escudo_golpe"),
            ESPADA_CORTE = r("espada_corte"), ESPADA_ESPECIAL = r("espada_especial");
}
