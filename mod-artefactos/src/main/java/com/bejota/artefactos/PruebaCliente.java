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
    private static int t = -1, espera = 0, aterrizo = -1;
    private static boolean volando = false;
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
            // --- capa ---
            case 230 -> {
                double x = p.getX(), y = p.getY(), z = p.getZ();
                srv.execute(() -> { ServerPlayer s = sp(mc); s.teleportTo(ox, oy + 26, oz - 8); });
                p.setYRot(0); p.setXRot(15);
                mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
            }
            case 236 -> mc.options.keyJump.setDown(true);
            case 255 -> { foto(mc, "07_capa_planeando"); Artefactos.LOG.info("PRUEBA C capa vy={}", String.format("%.3f", p.getDeltaMovement().y)); }
            case 262 -> mc.options.setCameraType(CameraType.FIRST_PERSON);
            case 266 -> foto(mc, "08_capa_vista");
            case 330 -> { mc.options.keyJump.setDown(false); Artefactos.LOG.info("PRUEBA C capa en suelo={} vida={}", p.onGround(), p.getHealth()); }
            // --- guantelete ---
            case 340 -> {
                srv.execute(() -> {
                    ServerPlayer s = sp(mc);
                    s.teleportTo(ox, oy, oz);
                    var c1 = cerdo(s, ox, oy, oz + 2.2); c1.setYRot(180);
                    cerdo(s, ox + 1.6, oy, oz + 3.0);
                    cerdo(s, ox - 1.6, oy, oz + 3.0);
                });
                p.setYRot(0); p.setXRot(25); p.getInventory().selected = 4;
                mc.options.setCameraType(CameraType.FIRST_PERSON);
            }
            case 350, 368, 386 -> {
                var obj = mc.level.getEntitiesOfClass(Pig.class, p.getBoundingBox().inflate(3)).stream().min((a, b) -> Double.compare(a.distanceToSqr(p), b.distanceToSqr(p)));
                if (obj.isPresent()) { mc.gameMode.attack(p, obj.get()); p.swing(InteractionHand.MAIN_HAND); Artefactos.LOG.info("PRUEBA C golpe al cerdo, combo en pantalla {}", ClienteArte.combo); }
                else Artefactos.LOG.info("PRUEBA C no hay cerdo cerca");
            }
            case 372 -> foto(mc, "09_guante_combo");
            case 388 -> foto(mc, "10_guante_estallido");
            case 392 -> { mc.options.setCameraType(CameraType.THIRD_PERSON_BACK); }
            case 394 -> foto(mc, "11_guante_estallido_fuera");
            // --- escudo: bloquea 3 golpes de verdad (se calienta) y al bajarlo suelta el anillo ---
            case 420 -> {
                srv.execute(() -> {
                    ServerPlayer s = sp(mc);
                    s.teleportTo(ox, oy, oz + 10);
                    EscudoBrasas.poner(s.getInventory().getItem(0), 0);
                    atacante = cerdo(s, ox, oy, oz + 8.4);
                    cerdo(s, ox + 2, oy, oz + 9);
                    cerdo(s, ox - 2, oy, oz + 11);
                    cerdo(s, ox + 1, oy, oz + 12.5);
                });
                p.setYRot(180); p.setXRot(5); p.getInventory().selected = 0;
                mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
            }
            case 426 -> mc.options.keyUse.setDown(true);
            case 436, 446, 456 -> srv.execute(() -> {
                ServerPlayer s = sp(mc);
                boolean ok = s.hurt(s.serverLevel().damageSources().mobAttack(atacante), 2f);
                Artefactos.LOG.info("PRUEBA C golpe al escudo (daño recibido {}), bloqueando {}, calor {}", ok, s.isBlocking(), EscudoBrasas.calor(s.getUseItem()));
            });
            case 450 -> foto(mc, "12_escudo_tibio");
            case 460 -> foto(mc, "13_escudo_rojo");
            case 464 -> mc.options.keyUse.setDown(false);
            case 467 -> foto(mc, "14_escudo_anillo");
            case 472 -> foto(mc, "15_escudo_anillo_2");
            case 478 -> { mc.options.setCameraType(CameraType.FIRST_PERSON); p.setXRot(10); }
            case 484 -> foto(mc, "16_escudo_mano");
            // --- primeros planos de los accesorios puestos (el render va lento: dejar tiempo entre cambios) ---
            case 488 -> mc.getSingleplayerServer().execute(() -> {
                ServerPlayer s = sp(mc);
                s.serverLevel().getEntities(s, s.getBoundingBox().inflate(40), e -> e instanceof Pig).forEach(e -> e.discard());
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
            case 600 -> { mc.options.fov().set(70); Artefactos.LOG.info("PRUEBA C FIN"); mc.stop(); }
            default -> {}
        }
        if (volando && t > 95) {
            if (p.onGround() && aterrizo < 0) { aterrizo = t; Artefactos.LOG.info("PRUEBA C aterrizó en t={} a {} bloques del despegue, vida {}", t, String.format("%.1f", Math.sqrt(p.distanceToSqr(ox, oy, oz))), p.getHealth()); }
            if (aterrizo > 0 && t == aterrizo + 2) { foto(mc, "06b_botas_onda"); volando = false; }
            if (t > 220) volando = false;
        }
    }
}
