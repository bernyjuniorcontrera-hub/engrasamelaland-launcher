package com.bejota.pincel;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import com.bejota.pincel.nucleo.GeneradorCasas;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.storage.LevelResource;

/**
 * Sitios de los NPC: cada edificio del pincel deja apuntado dónde va su NPC (banquero, tabernero, herrero...).
 * Se guardan en el mundo, en engrasamelaland/npcs.json, para que el mod de NPC del server solo tenga que leerlos.
 */
public final class Npcs {
    private Npcs() {}

    /** Los sitios de una casa (se calculan otra vez con su plano: salen igual siempre). */
    public static List<GeneradorCasas.Npc> de(DatosObras.Casa c) {
        return GeneradorCasas.generar(c.plano()).npcs;
    }

    public static void escribir(ServerLevel level) {
        try {
            StringBuilder sb = new StringBuilder();
            sb.append("{\n  \"dimension\": \"").append(level.dimension().location()).append("\",\n  \"npcs\": [\n");
            boolean primero = true;
            for (Map.Entry<Integer, DatosObras.Casa> e : DatosObras.de(level).casas.entrySet()) {
                DatosObras.Casa c = e.getValue();
                int n = 0;
                for (GeneradorCasas.Npc npc : de(c)) {
                    if (!primero) sb.append(",\n");
                    primero = false;
                    sb.append("    {\"id\": \"").append(npc.oficio()).append('_').append(e.getKey()).append(n > 0 ? "_" + n : "").append("\", ")
                            .append("\"oficio\": \"").append(npc.oficio()).append("\", ")
                            .append("\"edificio\": \"").append(c.tipo.name().toLowerCase()).append("\", ")
                            .append("\"casa\": ").append(e.getKey()).append(", ")
                            .append("\"x\": ").append(npc.x()).append(", \"y\": ").append(npc.y()).append(", \"z\": ").append(npc.z()).append(", ")
                            .append("\"mira\": \"").append(GeneradorCasas.DIR[Math.floorMod(npc.mira(), 4)]).append("\"}");
                    n++;
                }
            }
            // NPC de los pueblos de plantillas (solo los de obras que siguen puestas)
            DatosObras dd = DatosObras.de(level);
            for (Map.Entry<Integer, java.util.List<String>> e : dd.npcsPueblo.entrySet()) {
                if (!dd.caminos.containsKey(e.getKey())) continue;
                int n = 0;
                for (String linea : e.getValue()) {
                    String[] q = linea.split(";");
                    if (!primero) sb.append(",\n");
                    primero = false;
                    sb.append("    {\"id\": \"").append(q[0]).append("_p").append(e.getKey()).append('_').append(n++).append("\", ")
                            .append("\"oficio\": \"").append(q[0]).append("\", \"edificio\": \"").append(q[1]).append("\", ")
                            .append("\"casa\": ").append(e.getKey()).append(", ")
                            .append("\"x\": ").append(q[2]).append(", \"y\": ").append(q[3]).append(", \"z\": ").append(q[4]).append(", ")
                            .append("\"mira\": \"").append(q[5]).append("\"}");
                }
            }
            sb.append("\n  ]\n}\n");
            Path dir = level.getServer().getWorldPath(LevelResource.ROOT).resolve("engrasamelaland");
            Files.createDirectories(dir);
            Files.writeString(dir.resolve("npcs.json"), sb.toString(), StandardCharsets.UTF_8);
            // zonas de las aldeas: el mod Engrasacoins avisa "Entrando a la aldea" al cruzar el borde
            DatosObras d = DatosObras.de(level);
            StringBuilder al = new StringBuilder("{\n  \"aldeas\": [\n");
            boolean pr = true;
            for (Map.Entry<Integer, int[]> e : d.aldeas.entrySet()) {
                if (!d.caminos.containsKey(e.getKey())) continue; // deshecha o borrada
                int[] z = e.getValue();
                if (!pr) al.append(",\n");
                pr = false;
                al.append("    {\"id\": ").append(e.getKey()).append(", \"nombre\": \"Villa Engrasa\", \"dimension\": \"").append(level.dimension().location())
                        .append("\", \"x\": ").append(z[0]).append(", \"z\": ").append(z[1]).append(", \"radio\": ").append(z[2]);
                int[] fu = d.fuentes.get(e.getKey());
                if (fu != null) al.append(", \"fuente\": [").append(fu[0]).append(", ").append(fu[1]).append(", ").append(fu[2]).append("]");
                al.append("}");
            }
            al.append("\n  ]\n}\n");
            Files.writeString(dir.resolve("aldeas.json"), al.toString(), StandardCharsets.UTF_8);
        } catch (IOException ex) {
            org.slf4j.LoggerFactory.getLogger("pincelmedieval").warn("No se pudo guardar npcs.json", ex);
        }
    }

    /** Para el cliente: todos los sitios a partir de las casas que manda el servidor. */
    public static List<GeneradorCasas.Npc> deCliente() {
        List<GeneradorCasas.Npc> out = new ArrayList<>();
        for (Paquetes.CasaInfo c : PlanosCliente.casas().values()) {
            GeneradorCasas.Tejado t = GeneradorCasas.Tejado.values()[Math.floorMod(c.tejado(), GeneradorCasas.Tejado.values().length)];
            GeneradorCasas.TipoEdificio te = GeneradorCasas.TipoEdificio.values()[Math.floorMod(c.edificio(), GeneradorCasas.TipoEdificio.values().length)];
            out.addAll(GeneradorCasas.generar(com.bejota.pincel.nucleo.Casillas.plano(c.casillas(), c.base(), c.puerta(), c.semilla(), t, te)).npcs);
        }
        return out;
    }
}
