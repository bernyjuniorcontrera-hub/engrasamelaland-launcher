package com.bejota.engrasacoins;

import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.brigadier.arguments.StringArgumentType;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.phys.AABB;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

/**
 * NPC de Easy NPC para Villa Engrasa: los presets van dentro de este mod (data/engrasacoins/easy_npc/preset/villager).
 *  /npc poner <nombre>   pone el NPC donde estás parado (usa el comando de importación de Easy NPC).
 *  /npc sitios           marca en el mundo dónde va cada NPC (letreros flotantes) y lo lista en el chat.
 *  /npc sitios quitar    quita los letreros.
 */
@EventBusSubscriber(modid = EngrasaCoins.MODID)
public final class NpcPresets {
    private NpcPresets() {}

    public static final List<String> PRESETS = List.of("engrasaman", "banquero", "herrero", "tabernero", "panadero", "granjero", "pastor",
            "cantero", "cura", "molinero", "jardinero", "guardia",
            "mision-guerrero", "mision-carnicero", "mision-minero", "mision-lenador", "mision-pescador", "mision-granjero", "mision-cazador");

    /** Qué preset va en cada sitio que deja apuntado el pincel (npcs.json). */
    private static final Map<String, String> POR_OFICIO = Map.of(
            "banquero", "banquero", "tabernero", "tabernero", "herrero", "herrero", "sacerdote", "cura",
            "comerciante", "panadero", "granjero", "granjero");

    private static final String MARCA = "engrasa_sitio_npc";

    @SubscribeEvent
    public static void comandos(RegisterCommandsEvent e) {
        e.getDispatcher().register(Commands.literal("npc").requires(s -> s.hasPermission(2))
                .then(Commands.literal("poner").then(Commands.argument("nombre", StringArgumentType.string())
                        .suggests((c, b) -> SharedSuggestionProvider.suggest(PRESETS, b))
                        .executes(c -> poner(c.getSource(), StringArgumentType.getString(c, "nombre")))))
                .then(Commands.literal("sitios").executes(c -> sitios(c.getSource(), true))
                        .then(Commands.literal("quitar").executes(c -> sitios(c.getSource(), false))))
                .then(Commands.literal("lista").executes(c -> {
                    c.getSource().sendSuccess(() -> Component.literal("NPC de Villa Engrasa: " + String.join(", ", PRESETS)
                            + ". Ponlos con /npc poner <nombre>."), false);
                    return 1;
                })));
    }

    private static int poner(CommandSourceStack src, String nombre) {
        if (!PRESETS.contains(nombre)) {
            src.sendFailure(Component.literal("No hay un NPC llamado " + nombre + ". Hay: " + String.join(", ", PRESETS)));
            return 0;
        }
        BlockPos p = BlockPos.containing(src.getPosition());
        if (nombre.equals("engrasaman")) { // la rana sabia es un mod aparte (GeckoLib), no un preset de Easy NPC
            src.getServer().getCommands().performPrefixedCommand(src.withPermission(4), "summon engrasaman:engrasaman " + p.getX() + " " + p.getY() + " " + p.getZ());
            return 1;
        }
        String cmd = "easy_npc preset import_new data engrasacoins:easy_npc/preset/villager/" + nombre + ".npc.snbt "
                + p.getX() + " " + p.getY() + " " + p.getZ();
        src.getServer().getCommands().performPrefixedCommand(src.withPermission(4), cmd);
        return 1;
    }

    private static int sitios(CommandSourceStack src, boolean poner) {
        MinecraftServer s = src.getServer();
        ServerLevel level = src.getLevel();
        // quitar los letreros que hubiera
        int quitados = 0;
        Path f = Servidor.carpeta(s).resolve("npcs.json");
        if (!Files.exists(f)) {
            src.sendFailure(Component.literal("No hay npcs.json en la carpeta del mundo (engrasamelaland/npcs.json). Genera la villa con el pincel."));
            return 0;
        }
        int n = 0;
        try (Reader r = Files.newBufferedReader(f, StandardCharsets.UTF_8)) {
            JsonObject raiz = JsonParser.parseReader(r).getAsJsonObject();
            if (poner) src.sendSuccess(() -> Component.literal("Dónde va cada NPC (clic para ir):").withStyle(ChatFormatting.GOLD), false);
            for (JsonElement el : raiz.getAsJsonArray("npcs")) {
                JsonObject o = el.getAsJsonObject();
                String oficio = o.get("oficio").getAsString();
                String edificio = o.has("edificio") ? o.get("edificio").getAsString() : "";
                int x = o.get("x").getAsInt(), y = o.get("y").getAsInt(), z = o.get("z").getAsInt();
                level.getChunk(x >> 4, z >> 4);
                for (Display.TextDisplay d : level.getEntitiesOfClass(Display.TextDisplay.class, new AABB(new BlockPos(x, y, z)).inflate(2, 4, 2),
                        d -> d.getTags().contains(MARCA))) { d.discard(); quitados++; }
                if (!poner) continue;
                String preset = POR_OFICIO.getOrDefault(oficio, oficio);
                Display.TextDisplay d = EntityType.TEXT_DISPLAY.create(level);
                if (d == null) continue;
                d.moveTo(x + 0.5, y + 2.3, z + 0.5);
                var tag = new net.minecraft.nbt.CompoundTag();
                d.saveWithoutId(tag);
                tag.putString("text", Component.Serializer.toJson(Component.literal("▼ " + preset + "\n/npc poner " + preset)
                        .withStyle(ChatFormatting.YELLOW), level.registryAccess()));
                tag.putString("billboard", "center");
                tag.putInt("background", 0x80000000);
                d.load(tag);
                d.addTag(MARCA);
                level.addFreshEntity(d);
                String tp = "/tp @s " + x + " " + y + " " + z;
                Component linea = Component.literal(" • " + preset + (edificio.isEmpty() ? "" : " (" + edificio + ")") + ": " + x + " " + y + " " + z)
                        .withStyle(st -> st.withColor(ChatFormatting.YELLOW).withClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, tp))
                                .withHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT, Component.literal("Ir allí"))));
                src.sendSuccess(() -> linea, false);
                n++;
            }
        } catch (Exception ex) {
            src.sendFailure(Component.literal("No se pudo leer npcs.json: " + ex.getMessage()));
            return 0;
        }
        int puestos = n, fuera = quitados;
        src.sendSuccess(() -> Component.literal(poner ? puestos + " sitios marcados. Los guardias van en las 4 puertas de la muralla. Quita los letreros con /npc sitios quitar."
                : "Letreros quitados: " + fuera), false);
        return 1;
    }
}
