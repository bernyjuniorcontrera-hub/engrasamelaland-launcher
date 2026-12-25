package com.bejota.engrasanimaciones;

import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.server.ServerStartedEvent;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

/** Prueba automática en un servidor de verdad: lee las animaciones del jar, las muestrea y prueba los comandos. */
final class Prueba {
    private Prueba() {}

    static void activar() {
        NeoForge.EVENT_BUS.addListener((ServerStartedEvent e) -> {
            boolean bien = true;
            try {
                Biblioteca b = new Biblioteca();
                var in = Prueba.class.getResourceAsStream("/assets/engrasanimaciones/animaciones/player.animation.json");
                int n = b.leer("player", new InputStreamReader(in, StandardCharsets.UTF_8));
                EngrasaAnimaciones.LOG.info("PRUEBA animaciones reconocidas: {}", n);
                if (n < 7) bien = false;
                for (String papel : new String[]{Biblioteca.QUIETO, Biblioteca.ANDAR, Biblioteca.CORRER, Biblioteca.SENTADO, Biblioteca.AGACHADO, Biblioteca.AGACHADO_ANDAR, Biblioteca.SALTO}) {
                    Animacion a = b.buscar("player", papel);
                    if (a == null) { bien = false; EngrasaAnimaciones.LOG.error("PRUEBA falta {}", papel); continue; }
                    for (float t : new float[]{0f, 0.13f, a.largo * 0.5f, a.largo * 0.99f, a.largo * 3.3f}) {
                        Map<String, float[]> pose = new HashMap<>();
                        a.muestrear(t, 1f, pose);
                        float[] pi = pose.get("rightleg");
                        for (float[] v : pose.values()) for (float f : v) if (Float.isNaN(f)) bien = false;
                        if (t == 0.13f) EngrasaAnimaciones.LOG.info("PRUEBA {} ({}s, bucle {}): {} huesos, pierna der. rot x {}",
                                papel, a.largo, a.bucle, pose.size(), pi == null ? "-" : pi[0]);
                    }
                }
                // nombres de huesos de otros modelos
                String[][] casos = {{"RightArm", "rightarm"}, {"bipedLeftLeg", "leftleg"}, {"right_leg", "rightleg"}, {"Head", "head"}, {"armLeft", "leftarm"}, {"Body", "body"}, {"hat", null}, {"right_lower_leg", "rightshin"}, {"LeftForearm", "leftforearm"}, {"right_lower_arm", "rightforearm"}, {"leftKnee", "leftshin"}};
                for (String[] c : casos) {
                    String r = Animacion.hueso(c[0]);
                    if (c[1] == null ? r != null : !c[1].equals(r)) { bien = false; EngrasaAnimaciones.LOG.error("PRUEBA hueso {} -> {}", c[0], r); }
                }
                // nombres de animaciones al estilo de los tutoriales
                String[][] papeles = {{"animation.player.idle", "quieto"}, {"animation.model.walk", "andar"}, {"sprint", "correr"}, {"animation.player.sitting", "sentado"}, {"animation.player.sneak", "agachado"}, {"crouch_walk", "agachado_andar"}, {"animation.player.jump", "salto"}, {"animation.chair.sit", "sentado"}};
                for (String[] c : papeles) if (!c[1].equals(Biblioteca.papel(c[0]))) { bien = false; EngrasaAnimaciones.LOG.error("PRUEBA papel {}", c[0]); }
                var d = e.getServer().getCommands().getDispatcher();
                for (String cmd : new String[]{"animacionengrasa si @a", "animacionengrasa no @a", "animacionengrasa si @a player"}) {
                    var res = d.parse(cmd, e.getServer().createCommandSourceStack());
                    boolean ok = !res.getReader().canRead() && res.getExceptions().isEmpty() && res.getContext().getCommand() != null;
                    EngrasaAnimaciones.LOG.info("PRUEBA comando '{}': {}", cmd, ok ? "bien" : "MAL");
                    if (!ok) bien = false;
                }
            } catch (Exception ex) {
                bien = false;
                EngrasaAnimaciones.LOG.error("PRUEBA fallo", ex);
            }
            EngrasaAnimaciones.LOG.info(bien ? "PRUEBA ANIMACIONES OK" : "PRUEBA ANIMACIONES MAL");
            e.getServer().halt(false);
        });
    }
}
