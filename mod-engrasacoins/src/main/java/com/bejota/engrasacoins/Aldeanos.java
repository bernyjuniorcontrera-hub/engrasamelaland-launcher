package com.bejota.engrasacoins;

import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.npc.VillagerProfession;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.trading.ItemCost;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.item.trading.MerchantOffers;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

/**
 * Los NPC de la aldea: /npcs colocar pone un aldeano en cada sitio de engrasamelaland/npcs.json (lo escribe el pincel),
 * quieto, sin poder morir, con su nombre y mirando a su puesto. El banquero explica el banco (los cambios solo se hacen en el mostrador);
 * los demás saludan hasta que se les programe el comercio.
 */
@EventBusSubscriber(modid = EngrasaCoins.MODID)
public final class Aldeanos {
    private Aldeanos() {}

    private static final String MARCA = "engrasa_npc";

    @SubscribeEvent
    public static void comandos(RegisterCommandsEvent e) {
        e.getDispatcher().register(Commands.literal("npcs").requires(s -> s.hasPermission(2))
                .then(Commands.literal("colocar").executes(ctx -> colocar(ctx.getSource(), true)))
                .then(Commands.literal("quitar").executes(ctx -> colocar(ctx.getSource(), false))));
    }

    private static int colocar(CommandSourceStack src, boolean poner) {
        MinecraftServer s = src.getServer();
        Path f = Servidor.carpeta(s).resolve("npcs.json");
        if (!Files.exists(f)) {
            src.sendFailure(Component.literal("No hay npcs.json en la carpeta del mundo (engrasamelaland/npcs.json). Constrúyelo con el pincel."));
            return 0;
        }
        int n = 0, quitados = 0;
        try (Reader r = Files.newBufferedReader(f, StandardCharsets.UTF_8)) {
            JsonObject raiz = JsonParser.parseReader(r).getAsJsonObject();
            String dim = raiz.has("dimension") ? raiz.get("dimension").getAsString() : "minecraft:overworld";
            ServerLevel level = s.getLevel(ResourceKey.create(net.minecraft.core.registries.Registries.DIMENSION, ResourceLocation.parse(dim)));
            if (level == null) level = s.overworld();
            for (JsonElement el : raiz.getAsJsonArray("npcs")) {
                JsonObject o = el.getAsJsonObject();
                String id = o.get("id").getAsString(), oficio = o.get("oficio").getAsString();
                int x = o.get("x").getAsInt(), y = o.get("y").getAsInt(), z = o.get("z").getAsInt();
                String mira = o.has("mira") ? o.get("mira").getAsString() : "south";
                level.getChunk(x >> 4, z >> 4); // cargar el trozo
                // quitar el que hubiera de antes en ese sitio
                List<Villager> viejos = level.getEntitiesOfClass(Villager.class, new AABB(new BlockPos(x, y, z)).inflate(3), v -> v.getTags().contains(MARCA + "_" + id));
                for (Villager v : viejos) { v.discard(); quitados++; }
                if (!poner) continue;
                Villager v = EntityType.VILLAGER.create(level);
                if (v == null) continue;
                float yaw = switch (mira) { case "north" -> 180f; case "east" -> -90f; case "west" -> 90f; default -> 0f; };
                v.moveTo(x + 0.5, y, z + 0.5, yaw, 0f);
                v.setYHeadRot(yaw);
                v.setYBodyRot(yaw);
                v.setNoAi(true);
                v.setInvulnerable(true);
                v.setPersistenceRequired();
                v.addTag(MARCA);
                v.addTag(MARCA + "_" + id);
                v.addTag(MARCA + "_oficio_" + oficio);
                v.setVillagerData(v.getVillagerData().setProfession(profesion(oficio)).setLevel(profesion(oficio) == VillagerProfession.NONE ? 1 : 2));
                v.setCustomName(Component.literal(nombre(oficio)).withStyle(ChatFormatting.WHITE));
                v.setCustomNameVisible(true);
                MerchantOffers ofertas = new MerchantOffers();
                if (oficio.equals("banquero")) {   // el banquero cambia monedas: 9 de una por 1 de la siguiente y al revés
                    ofertas.add(oferta(0, 9, 1, 1));
                    ofertas.add(oferta(1, 1, 0, 9));
                    ofertas.add(oferta(1, 9, 2, 1));
                    ofertas.add(oferta(2, 1, 1, 9));
                }
                v.setOffers(ofertas);
                level.addFreshEntity(v);
                n++;
            }
        } catch (Exception ex) {
            src.sendFailure(Component.literal("No se pudo leer npcs.json: " + ex.getMessage()));
            return 0;
        }
        int puestos = n, fuera = quitados;
        src.sendSuccess(() -> Component.literal(poner ? "NPC colocados: " + puestos + (fuera > 0 ? " (se quitaron " + fuera + " viejos)" : "") : "NPC quitados: " + fuera), true);
        return poner ? n : quitados;
    }

    private static MerchantOffer oferta(int tipoDa, int cuantos, int tipoRecibe, int recibe) {
        return new MerchantOffer(new ItemCost(Monedas.item(tipoDa), cuantos), new ItemStack(Monedas.item(tipoRecibe), recibe), Integer.MAX_VALUE, 0, 0f);
    }

    private static VillagerProfession profesion(String oficio) {
        return switch (oficio) {
            case "banquero" -> VillagerProfession.LIBRARIAN;
            case "tabernero" -> VillagerProfession.BUTCHER;
            case "herrero" -> VillagerProfession.ARMORER;
            case "granjero" -> VillagerProfession.FARMER;
            case "guardia" -> VillagerProfession.WEAPONSMITH;
            case "sacerdote" -> VillagerProfession.CLERIC;
            case "comerciante" -> VillagerProfession.CARTOGRAPHER;
            default -> VillagerProfession.NONE;
        };
    }

    private static String nombre(String oficio) {
        return switch (oficio) {
            case "banquero" -> "Banquero";
            case "aldeano" -> "Aldeano";
            default -> Character.toUpperCase(oficio.charAt(0)) + oficio.substring(1);
        };
    }

    private static String saludo(String oficio, int q) {
        String[][] f = {
                {"banquero", "Guarda tus monedas en el mostrador: lo del banco nunca se pierde.", "¿Quieres cambiar monedas? Comercia conmigo."},
                {"tabernero", "¡Bienvenido! Pronto tendré algo bueno para ti.", "Siéntate donde quieras, la casa invita a la charla."},
                {"herrero", "El yunque está caliente. Vuelve pronto.", "Buen acero, buen viaje."},
                {"granjero", "Este año la cosecha viene buena.", "¿Has visto qué trigo más alto?"},
                {"guardia", "Todo tranquilo por aquí.", "Nadie entra a la aldea sin que yo lo vea."},
                {"sacerdote", "Que tengas un buen día.", "La campana suena al mediodía."},
                {"comerciante", "El mercado abre pronto.", "Tengo cosas nuevas en camino."},
                {"aldeano", "¡Hola, vecino!", "Bonito día en la aldea."}};
        for (String[] l : f) if (l[0].equals(oficio)) return l[1 + Math.floorMod(q, l.length - 1)];
        return "¡Hola!";
    }

    /** Los que no comercian todavía saludan en vez de negar con la cabeza. */
    @SubscribeEvent
    public static void alHablar(PlayerInteractEvent.EntityInteract e) {
        if (!(e.getTarget() instanceof Villager v) || !v.getTags().contains(MARCA)) return;
        if (!v.getOffers().isEmpty()) return; // el banquero comercia
        e.setCanceled(true);
        e.setCancellationResult(InteractionResult.SUCCESS);
        if (e.getLevel().isClientSide || e.getHand() != net.minecraft.world.InteractionHand.MAIN_HAND) return;
        String oficio = "aldeano";
        for (String t : v.getTags()) if (t.startsWith(MARCA + "_oficio_")) oficio = t.substring((MARCA + "_oficio_").length());
        e.getEntity().sendSystemMessage(Component.literal("<" + nombre(oficio) + "> ").withStyle(ChatFormatting.GRAY)
                .append(Component.literal(saludo(oficio, (int) (e.getLevel().getGameTime() / 40))).withStyle(ChatFormatting.WHITE)));
    }
}
