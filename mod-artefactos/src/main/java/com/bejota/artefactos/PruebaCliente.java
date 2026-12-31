package com.bejota.artefactos;

import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import top.theillusivec4.curios.api.CuriosApi;

/** Prueba con el juego de verdad (-Dartefactos.pruebacliente=true): usa los 4 artefactos y saca capturas. */
@EventBusSubscriber(modid = Artefactos.MODID, value = Dist.CLIENT)
public final class PruebaCliente {
    private PruebaCliente() {}
    private static int t = -1, espera = 0, aterrizo = -1, golpeEn = -1;
    private static double yAntes, zAntes;
    static boolean volando = false;
    private static Pig atacante;
    private static double ox, oy, oz;

    private static void foto(Minecraft mc, String n) {
        Screenshot.grab(mc.gameDirectory, n + ".png", mc.getMainRenderTarget(), c -> {});
        Artefactos.LOG.info("PRUEBA C captura {} (pos {} {} {})", n, String.format("%.1f", mc.player.getX()), String.format("%.1f", mc.player.getY()), String.format("%.1f", mc.player.getZ()));
    }

    private static ServerPlayer sp(Minecraft mc) { return mc.getSingleplayerServer().getPlayerList().getPlayer(mc.player.getUUID()); }

    private static Pig cerdo(ServerPlayer s, double x, double y, double z) {
        Pig c = EntityType.PIG.create(s.serverLevel());
        c.moveTo(x, y, z, 180, 0);
        c.setNoAi(true);
        c.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH).setBaseValue(60);
        c.setHealth(60);
        s.serverLevel().addFreshEntity(c);
        return c;
    }

    @SubscribeEvent
    public static void tick(ClientTickEvent.Post e) {
        if (!Boolean.getBoolean("artefactos.pruebacliente")) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null || mc.getSingleplayerServer() == null) {
            espera++;
            if (mc.screen != null && espera % 40 == 0)
                for (var w : mc.screen.children())
                    if (w instanceof net.minecraft.client.gui.components.Button b) {
                        String m = b.getMessage().getString().toLowerCase();
                        if (!m.contains("cancel") && !m.contains("back") && (m.contains("proceed") || m.contains("continue") || m.contains("yes") || m.contains("ok"))) { b.onPress(); break; }
                    }
            return;
        }
        t++;
        var srv = mc.getSingleplayerServer();
        var p = mc.player;
        switch (t) {
            case 1 -> {
                if (mc.screen != null) mc.setScreen(null);
                srv.execute(() -> {
                    ServerPlayer s = sp(mc);
                    var n = s.serverLevel();
                    n.setDayTime(6000);
                    n.getGameRules().getRule(GameRules.RULE_DAYLIGHT).set(false, srv);
                    n.getGameRules().getRule(GameRules.RULE_DOMOBSPAWNING).set(false, srv);
                    n.setWeatherParameters(6000, 0, false, false);
                    int bx = s.getBlockX(), by = s.getBlockY(), bz = s.getBlockZ();
                    for (int x = -14; x <= 14; x++) for (int z = -14; z <= 24; z++) {
                        n.setBlockAndUpdate(new BlockPos(bx + x, by - 1, bz + z), (x + z) % 7 == 0 ? Blocks.MOSS_BLOCK.defaultBlockState() : Blocks.GRASS_BLOCK.defaultBlockState());
                        for (int y = 0; y < 30; y++) n.setBlockAndUpdate(new BlockPos(bx + x, by + y, bz + z), Blocks.AIR.defaultBlockState());
                    }
                    s.teleportTo(bx + 0.5, by, bz + 0.5);
                    s.setYRot(0); s.setXRot(10);
                    s.getInventory().clearContent();
                    s.getInventory().setItem(0, new ItemStack(Artefactos.ESCUDO.get()));
                    s.getInventory().setItem(1, new ItemStack(Artefactos.BOTAS.get()));
                    s.getInventory().setItem(2, new ItemStack(Artefactos.CAPA.get()));
                    s.getInventory().setItem(3, new ItemStack(Artefactos.GUANTE.get()));
                    ItemStack tibio = new ItemStack(Artefactos.ESCUDO.get()); EscudoBrasas.poner(tibio, 1);
                    ItemStack rojo = new ItemStack(Artefactos.ESCUDO.get()); EscudoBrasas.poner(rojo, 3);
                    s.getInventory().setItem(5, tibio);
                    s.getInventory().setItem(6, rojo);
                    CuriosApi.getCuriosInventory(s).ifPresent(h -> {
                        h.getStacksHandler("feet").ifPresent(x -> x.getStacks().setStackInSlot(0, new ItemStack(Artefactos.BOTAS.get())));
                        h.getStacksHandler("back").ifPresent(x -> x.getStacks().setStackInSlot(0, new ItemStack(Artefactos.CAPA.get())));
                        h.getStacksHandler("hands").ifPresent(x -> x.getStacks().setStackInSlot(0, new ItemStack(Artefactos.GUANTE.get())));
                        Artefactos.LOG.info("PRUEBA C huecos de curios: {}", h.getCurios().keySet());
                    });
                    cerdo(s, bx + 2.5, by, bz + 1.5);
                    cerdo(s, bx - 1.5, by, bz + 2.5);
                    cerdo(s, bx + 0.5, by, bz - 2.0);
                    ox = bx + 0.5; oy = by; oz = bz + 0.5;
                });
                mc.options.setCameraType(CameraType.FIRST_PERSON);
            }
            case 16 -> { p.getInventory().selected = 4; p.setYRot(0); p.setXRot(10); mc.options.setCameraType(CameraType.THIRD_PERSON_BACK); }
            case 19 -> foto(mc, "00a_capa_espalda");
            case 23 -> mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
            case 30 -> foto(mc, "00b_frente");
            case 31 -> mc.options.setCameraType(CameraType.FIRST_PERSON);
            case 34 -> foto(mc, "00c_guante_mano");
            case 35 -> { p.getInventory().selected = 0; }
            case 38 -> foto(mc, "00d_escudo_mano");
            case 39 -> p.getInventory().selected = 4;
            case 40 -> {
                Artefactos.LOG.info("PRUEBA C lleva botas={} capa={} guante={}", Artefactos.lleva(p, Artefactos.BOTAS.get()), Artefactos.lleva(p, Artefactos.CAPA.get()), Artefactos.lleva(p, Artefactos.GUANTE.get()));
                mc.setScreen(new InventoryScreen(p));
            }
            case 50 -> foto(mc, "01_inventario");
            case 55 -> mc.setScreen(null);
            case 57 -> foto(mc, "02_barra");
            // --- botas ---
            case 58 -> { p.setYRot(0); p.setXRot(-55); }
            case 60 -> mc.options.keyShift.setDown(true);
            case 70 -> foto(mc, "03_botas_cargando");
            case 84 -> foto(mc, "04_botas_cargado");
            case 86 -> { mc.options.keyShift.setDown(false); mc.options.setCameraType(CameraType.THIRD_PERSON_BACK); volando = true; }
            case 93 -> foto(mc, "05_botas_vuelo");
            case 99 -> foto(mc, "06_botas_vuelo_alto");
            case 101 -> { p.setXRot(60); srv.execute(() -> srv.getCommands().performPrefixedCommand(srv.createCommandSourceStack(), "tick rate 4")); }
            // --- botas: doble salto ---
            case 150 -> { p.setXRot(10); mc.options.setCameraType(CameraType.THIRD_PERSON_BACK); mc.options.keyJump.setDown(true); }
            case 152 -> mc.options.keyJump.setDown(false);
            case 156 -> { mc.options.keyJump.setDown(true); yAntes = p.getY(); }
            case 158 -> { foto(mc, "06c_doble_salto"); mc.options.keyJump.setDown(false); }
            case 166 -> Artefactos.LOG.info("PRUEBA C doble salto: subió {} desde el segundo salto", String.format("%.2f", p.getY() - yAntes));
            // --- capa ---
            case 230 -> {
                double x = p.getX(), y = p.getY(), z = p.getZ();
                srv.execute(() -> { ServerPlayer s = sp(mc); s.teleportTo(ox, oy + 26, oz - 8); });
                p.setYRot(0); p.setXRot(15);
                mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
            }
            case 247 -> { mc.options.keyJump.setDown(true); Artefactos.LOG.info("PRUEBA C capa: caída {} vy {}", String.format("%.1f", p.fallDistance), String.format("%.2f", p.getDeltaMovement().y)); }
            case 250 -> { mc.options.keyJump.setDown(false); srv.execute(() -> srv.getCommands().performPrefixedCommand(srv.createCommandSourceStack(), "tick rate 6")); }
            case 258 -> { foto(mc, "07_capa_planeando"); Artefactos.LOG.info("PRUEBA C capa vy={} vel={}", String.format("%.3f", p.getDeltaMovement().y), String.format("%.2f", p.getDeltaMovement().horizontalDistance())); }
            case 260 -> mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
            case 264 -> foto(mc, "07b_capa_frente");
            case 266 -> { mc.options.setCameraType(CameraType.THIRD_PERSON_BACK); p.setXRot(45); }
            case 270 -> foto(mc, "07c_capa_arriba");
            case 272 -> { p.setXRot(15); srv.execute(() -> srv.getCommands().performPrefixedCommand(srv.createCommandSourceStack(), "tick rate 20")); mc.options.setCameraType(CameraType.FIRST_PERSON); }
            case 276 -> foto(mc, "08_capa_vista");
            case 330 -> { mc.options.keyJump.setDown(false); Artefactos.LOG.info("PRUEBA C capa en suelo={} vida={}", p.onGround(), p.getHealth()); }
            // --- guantelete: puñetazo cargado (empuja la caja pesada y lanza un cerdo) ---
            case 340 -> {
                srv.execute(() -> {
                    ServerPlayer s = sp(mc);
                    s.teleportTo(ox, oy, oz);
                    s.serverLevel().setBlockAndUpdate(BlockPos.containing(ox, oy, oz + 2), Artefactos.CAJA.get().defaultBlockState());
                });
                p.setYRot(0); p.setXRot(20); p.getInventory().selected = 4;
                mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
            }
            case 346 -> mc.options.keyUse.setDown(true);
            case 356 -> foto(mc, "09_puno_cargando");
            case 362 -> mc.options.keyUse.setDown(false);
            case 366 -> { foto(mc, "09b_puno_caja"); Artefactos.LOG.info("PRUEBA C caja: en z+2 {} , en z+5 {}", mc.level.getBlockState(BlockPos.containing(ox, oy, oz + 2)).getBlock(), mc.level.getBlockState(BlockPos.containing(ox, oy, oz + 5)).getBlock()); }
            case 370 -> { srv.execute(() -> { ServerPlayer s = sp(mc); s.serverLevel().setBlockAndUpdate(BlockPos.containing(ox, oy, oz + 5), net.minecraft.world.level.block.Blocks.AIR.defaultBlockState()); cerdo(s, ox, oy, oz + 2); }); p.setXRot(15); }
            case 376 -> mc.options.keyUse.setDown(true);
            case 392 -> mc.options.keyUse.setDown(false);
            case 394 -> foto(mc, "10_puno_cerdo");
            case 398 -> foto(mc, "10b_puno_cerdo_vuela");
            // --- escudo: embestida corriendo ---
            case 420 -> {
                srv.execute(() -> {
                    ServerPlayer s = sp(mc);
                    s.teleportTo(ox, oy, oz + 10);
                    s.setHealth(20);
                    atacante = cerdo(s, ox, oy, oz + 5.5);
                    for (int dx = -1; dx <= 1; dx++) for (int dy = 0; dy <= 2; dy++)
                        s.serverLevel().setBlockAndUpdate(net.minecraft.core.BlockPos.containing(ox + dx, oy + dy, oz + 3), Artefactos.ROCA.get().defaultBlockState());
                    cerdo(s, ox + 0.6, oy, oz + 4.0);
                    cerdo(s, ox - 2.5, oy, oz + 6);
                });
                p.setYRot(180); p.setXRot(15); p.getInventory().selected = 0;
                mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
            }
            case 426 -> { mc.options.keyUp.setDown(true); mc.options.keySprint.setDown(true); }
            case 432 -> { zAntes = p.getZ(); Artefactos.LOG.info("PRUEBA C corriendo={}", p.isSprinting()); mc.options.keyUse.setDown(true); }
            case 434 -> foto(mc, "12_embestida");
            case 437 -> foto(mc, "13_embestida_golpe");
            case 444 -> { Artefactos.LOG.info("PRUEBA C embestida: avanzó {} bloques", String.format("%.2f", zAntes - p.getZ())); mc.options.keyUp.setDown(false); mc.options.keySprint.setDown(false); }
            case 452 -> { foto(mc, "14_embestida_despues"); Artefactos.LOG.info("PRUEBA C roca agrietada que queda: {}", mc.level.getBlockState(net.minecraft.core.BlockPos.containing(ox, oy + 1, oz + 3)).getBlock()); }
            case 456 -> mc.options.keyUse.setDown(false);
            case 478 -> { mc.options.setCameraType(CameraType.FIRST_PERSON); p.setXRot(10); }
            case 484 -> foto(mc, "16_escudo_mano");
            // --- primeros planos de los accesorios puestos (el render va lento: dejar tiempo entre cambios) ---
            case 488 -> mc.getSingleplayerServer().execute(() -> {
                ServerPlayer s = sp(mc);
                s.serverLevel().getEntities(s, s.getBoundingBox().inflate(40), x -> x instanceof Pig).forEach(x -> x.discard());
                s.clearFire(); s.stopUsingItem();
                s.teleportTo(s.getX() + 25, s.getY() + 1, s.getZ());
            });
            case 492 -> { p.stopUsingItem(); p.swingTime = 0; p.attackAnim = 0; p.oAttackAnim = 0; p.getInventory().selected = 4; p.setYRot(0); p.setXRot(5); mc.options.fov().set(30); mc.options.setCameraType(CameraType.THIRD_PERSON_BACK); }
            case 515 -> foto(mc, "00e_espalda_cerca");
            case 517 -> mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
            case 540 -> foto(mc, "00f_frente_cerca");
            case 542 -> p.setXRot(-35);
            case 565 -> foto(mc, "00g_pies_cerca");
            case 567 -> p.setXRot(40);
            case 590 -> foto(mc, "00h_desde_arriba");
            // --- la pista de puzzles vista desde arriba ---
            case 600 -> { mc.options.fov().set(70); mc.options.setCameraType(CameraType.FIRST_PERSON);
                srv.execute(() -> { ServerPlayer s = sp(mc); BlockPos o = BlockPos.containing(ox, oy - 1, oz + 40); Pista.construir(s.serverLevel(), o);
                    s.setGameMode(net.minecraft.world.level.GameType.CREATIVE); s.getAbilities().flying = true; s.onUpdateAbilities();
                    s.teleportTo(ox + 20, oy + 30, oz + 40 - 28); }); }
            case 604 -> { p.setYRot(-30); p.setXRot(40); }
            case 630 -> foto(mc, "20_pista_puzzles");
            case 632 -> { srv.execute(() -> sp(mc).teleportTo(ox + 70, oy + 25, oz + 40 - 22)); p.setYRot(-10); p.setXRot(45); }
            case 655 -> foto(mc, "21_pista_capa");
            case 660 -> { Artefactos.LOG.info("PRUEBA C FIN"); mc.stop(); }
            default -> {}
        }
        if (volando && t > 95) {
            if (p.onGround() && aterrizo < 0) { aterrizo = t; Artefactos.LOG.info("PRUEBA C aterrizó en t={} a {} bloques del despegue, vida {}", t, String.format("%.1f", Math.sqrt(p.distanceToSqr(ox, oy, oz))), p.getHealth()); }
            if (AnillosSuelo.ultimoGolpe > 0 && golpeEn < 0) { golpeEn = t; Artefactos.LOG.info("PRUEBA C llegó la onda en t={}", t); }
            if (golpeEn > 0 && t == golpeEn + 1) foto(mc, "06b_botas_onda");
            if (golpeEn > 0 && t == golpeEn + 4) foto(mc, "06b2_botas_onda");
            if (golpeEn > 0 && t == golpeEn + 8) { foto(mc, "06b3_botas_onda"); volando = false; }
            if (golpeEn > 0 && t == golpeEn + 10) srv.execute(() -> srv.getCommands().performPrefixedCommand(srv.createCommandSourceStack(), "tick rate 20"));
            if (t > 240) { volando = false; srv.execute(() -> srv.getCommands().performPrefixedCommand(srv.createCommandSourceStack(), "tick rate 20")); }
        }
    }
}
