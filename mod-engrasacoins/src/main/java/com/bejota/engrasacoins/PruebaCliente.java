package com.bejota.engrasacoins;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;

/** Prueba en la nube con el juego de verdad (-Dengrasacoins.pruebacliente=true): la hoguera de los cuentos, con capturas. */
@EventBusSubscriber(modid = EngrasaCoins.MODID, value = Dist.CLIENT)
public final class PruebaCliente {
    private PruebaCliente() {}

    private static final Logger LOG = LoggerFactory.getLogger(EngrasaCoins.MODID);
    private static int t = -1, espera = 0;
    private static ArmorStand camara;
    private static BlockPos fuego;

    @SubscribeEvent
    public static void tick(ClientTickEvent.Post e) {
        if (!Boolean.getBoolean("engrasacoins.pruebacliente")) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null || mc.getSingleplayerServer() == null) {
            // pantallas de aviso antes de entrar (p. ej. mundo con dimensiones de datapack): pulsar seguir
            espera++;
            if (mc.screen != null && espera % 40 == 0) {
                LOG.info("PRUEBA C pantalla antes de entrar: {} \"{}\"", mc.screen.getClass().getName(), mc.screen.getTitle().getString());
                for (var w : mc.screen.children()) {
                    if (w instanceof net.minecraft.client.gui.components.Button b) {
                        String m = b.getMessage().getString().toLowerCase();
                        LOG.info("PRUEBA C   botón: {}", m);
                        if (!m.contains("backup") && !m.contains("cancel") && !m.contains("back") && (m.contains("proceed") || m.contains("load") || m.contains("continue") || m.contains("yes") || m.contains("ok") || m.contains("i understand") || m.contains("know what"))) {
                            b.onPress();
                            break;
                        }
                    }
                }
            }
            return;
        }
        t++;
        var srv = mc.getSingleplayerServer();
        var id = mc.player.getUUID();
        if (t == 1) {
            if (mc.screen != null) mc.setScreen(null);
            srv.execute(() -> {
                ServerPlayer sp = srv.getPlayerList().getPlayer(id);
                var n = sp.serverLevel();
                n.setDayTime(13200);
                n.getGameRules().getRule(GameRules.RULE_DAYLIGHT).set(false, srv);
                n.getGameRules().getRule(GameRules.RULE_DOMOBSPAWNING).set(false, srv);
                n.setWeatherParameters(6000, 0, false, false);
                int bx = sp.getBlockX(), bz = sp.getBlockZ(); origenX = bx; origenZ = bz;
                for (int x = -20; x <= 20; x++) for (int z = -20; z <= 20; z++) {
                    n.setBlockAndUpdate(new BlockPos(bx + x, 199, bz + z), Blocks.DIRT.defaultBlockState());
                    n.setBlockAndUpdate(new BlockPos(bx + x, 200, bz + z), Blocks.GRASS_BLOCK.defaultBlockState());
                }
                sp.teleportTo(bx + 0.5, 201, bz + 0.5);
                sp.setYRot(0);
                sp.connection.teleport(bx + 0.5, 201, bz + 0.5, 0f, 0f);
            });
        }
        if (t == 20) srv.execute(() -> {   // como admin (en un mundo sin trucos el jugador no puede usar el comando)
            ServerPlayer sp = srv.getPlayerList().getPlayer(id);
            srv.getCommands().performPrefixedCommand(sp.createCommandSourceStack().withPermission(4), "cuento prueba");
        });
        if (t == 26) {
            fuego = BlockPos.containing(mc.player.position()).relative(Direction.SOUTH, 5);
            LOG.info("PRUEBA C hoguera en {}: {}", fuego, mc.level.getBlockState(fuego));
            // acercarse al narrador
            Villager v = narrador(mc);
            if (v != null) srv.execute(() -> {
                ServerPlayer sp = srv.getPlayerList().getPlayer(id);
                Vec3 a = v.position().add(-1.6, 0, 0);
                float yaw = (float) Math.toDegrees(Math.atan2(-(v.getX() - a.x), v.getZ() - a.z));
                sp.connection.teleport(a.x, a.y, a.z, yaw, 8f);
            });
        }
        if (t == 34) {
            Villager v = narrador(mc);
            LOG.info("PRUEBA C narrador: {}", v != null);
            if (v != null) mc.gameMode.interact(mc.player, v, InteractionHand.MAIN_HAND);
        }
        foto(t, 44, "cuento-1-narrador");
        if (t == 46) {
            boolean libro = mc.player.getMainHandItem().is(Registro.LIBRO.get());
            LOG.info("PRUEBA C libro en la mano: {} ({})", libro, mc.player.getMainHandItem());
            camara = new ArmorStand(EntityType.ARMOR_STAND, mc.level);
            camara.setInvisible(true);
            mc.options.hideGui = true;
        }
        if (camara != null && t < 340) {
            mirar(new Vec3(fuego.getX() + 4.5, fuego.getY() + 2.4, fuego.getZ() + 4.0), Vec3.atCenterOf(fuego).add(0, -0.1, 0));
            if (t == 48) mc.setCameraEntity(camara);
        }
        foto(t, 56, "cuento-2-hoguera");
        if (t == 58) {   // al lado del tronco norte
            BlockPos tronco = fuego.relative(Direction.NORTH, 2);
            srv.execute(() -> srv.getPlayerList().getPlayer(id).connection.teleport(tronco.getX() + 0.5, tronco.getY(), tronco.getZ() - 0.8, 180f, 30f));
        }
        if (t == 64) {
            BlockPos tronco = fuego.relative(Direction.NORTH, 2);
            mc.gameMode.useItemOn(mc.player, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(tronco).add(0, 0.5, 0), Direction.UP, tronco, false));
        }
        if (t == 74) LOG.info("PRUEBA C sentado: {}", mc.player.getVehicle() instanceof Asiento);
        foto(t, 76, "cuento-3-sentado");
        if (t == 80) {
            mc.setCameraEntity(mc.player);
            mc.options.hideGui = false;
            net.minecraft.client.KeyMapping.set(mc.options.keyUse.getKey(), true);   // el libro se abre en la mano
        }
        foto(t, 83, "cuento-4a-libro-abriendo");
        foto(t, 86, "cuento-4b-libro-abriendo");
        foto(t, 89, "cuento-4c-libro-abriendo");
        foto(t, 92, "cuento-4d-libro-abriendo");
        foto(t, 95, "cuento-4e-libro-abriendo");
        if (t == 99) net.minecraft.client.KeyMapping.set(mc.options.keyUse.getKey(), false);
        if (t == 100) LOG.info("PRUEBA C pantalla del libro: {}", mc.screen == null ? "ninguna" : mc.screen.getClass().getSimpleName());
        foto(t, 102, "cuento-5-libro-final");
        if (t == 106) {   // la cámara del ritual la pone el mod (vista del modo construcción)
            if (mc.screen instanceof ClienteCuentos.Libro l) l.pulsarAccion();
            camara = null;
            mc.options.hideGui = false;
        }
        if (t == 150) LOG.info("PRUEBA C cámara del ritual: {}", ClienteCuentos.conCamara());
        if (t >= 110 && t <= 430 && (t % 6 == 0 || (t >= 270 && t <= 330 && t % 2 == 0) || (t >= 350 && t <= 420 && t % 2 == 0))) foto(t, t, String.format("rit-%03d", t));
        if (t == 300) LOG.info("PRUEBA C mano oculta sentado: {}", mc.player.getVehicle() instanceof Asiento);
        
        if (t == 400) LOG.info("PRUEBA C en la dimensión del cuento: {}; primera persona: {}; libro gastado: {}", mc.level.dimension() == Cuentos.DIM, mc.options.getCameraType() == CameraType.FIRST_PERSON && mc.getCameraEntity() == mc.player, !mc.player.getInventory().contains(new net.minecraft.world.item.ItemStack(Registro.LIBRO.get())));
        if (t == 404) {   // morir dentro del cuento: reaparece en la hoguera del inicio, no fuera
            srv.execute(() -> { ServerPlayer sp = srv.getPlayerList().getPlayer(id); if (sp != null) sp.kill(); });
        }
        if (t == 408 && mc.player.isDeadOrDying()) mc.player.respawn();
        if (t == 420) LOG.info("PRUEBA C reaparece dentro del cuento: {}; tiene la brasa: {}", mc.level.dimension() == Cuentos.DIM, mc.player.getInventory().contains(st -> st.is(Registro.BRASA.get())));
        foto(t, 418, "cuento-7d-reaparece");
        foto(t, 425, "cuento-7-dimension");
        if (t == 426) srv.execute(() -> { ServerPlayer sp = srv.getPlayerList().getPlayer(id); if (sp != null) sp.connection.teleport(0.5, 65, 5.5, 180f, 14f); });   // de lejos, mirando la hoguera entre la niebla
        foto(t, 427, "cuento-7e-niebla");
        if (t == 427) mc.player.setXRot(-30f);   // mirar arriba: estrellas y auroras
        foto(t, 428, "cuento-7f-cielo");
        if (t == 428) mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
        foto(t, 432, "cuento-7b-dimension-fuera");
        if (t == 429) {   // delante del atril, mirándolo, en primera persona
            mc.options.setCameraType(CameraType.FIRST_PERSON);
            srv.execute(() -> srv.getPlayerList().getPlayer(id).connection.teleport(3.5, 65, -0.6, 180f, 38f));
        }
        foto(t, 433, "cuento-7c-atril-marcador");
        if (t == 434) {
            BlockPos atril = new BlockPos(3, 65, -3);   // la última hoja está en el atril
            mc.gameMode.useItemOn(mc.player, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(atril).add(0, 0.4, 0), Direction.UP, atril, false));
        }
        if (t == 437) { LOG.info("PRUEBA C última hoja del atril: {}", mc.player.getInventory().contains(st -> st.is(Registro.HOJA.get()))); mc.player.setXRot(-70f); }   // mira al cielo para usar la brasa
        if (t == 436) {   // salir antes con la Brasa del regreso: seleccionarla y mantener pulsado
            int h = -1;
            for (int i = 0; i < 9; i++) if (mc.player.getInventory().getItem(i).is(Registro.BRASA.get())) h = i;
            LOG.info("PRUEBA C brasa del regreso en la barra: {}", h);
            if (h >= 0) { mc.player.getInventory().selected = h; mc.player.connection.send(new net.minecraft.network.protocol.game.ServerboundSetCarriedItemPacket(h)); }
        }
        if (t == 438) net.minecraft.client.KeyMapping.set(mc.options.keyUse.getKey(), true);
        foto(t, 456, "cuento-8-brasa");
        if (t == 486) net.minecraft.client.KeyMapping.set(mc.options.keyUse.getKey(), false);
        if (t == 495) LOG.info("PRUEBA C cámara al salir: {}", ClienteCuentos.conCamara());
        if (t >= 438 && t <= 605 && t % 2 == 0) foto(t, t, String.format("vue-%03d", t));
        if (t == 590) LOG.info("PRUEBA C de vuelta: dimensión {}, sentado {}, primera persona {}", mc.level.dimension().location(), mc.player.getVehicle() instanceof Asiento, mc.options.getCameraType() == CameraType.FIRST_PERSON && mc.getCameraEntity() == mc.player);
        if (t == 611) {
            camara = new ArmorStand(EntityType.ARMOR_STAND, mc.level);
            camara.setInvisible(true);
            mc.options.hideGui = true;
            mc.setCameraEntity(camara);
        }
        if (t >= 611 && t < 633 && camara != null) mirar(new Vec3(fuego.getX() + 4.5, fuego.getY() + 2.4, fuego.getZ() + 4.0), Vec3.atCenterOf(fuego));
        foto(t, 625, "cuento-10-vuelta");
        // ---------- el monedero en el juego y comprar con él ----------
        if (t == 633) {
            mc.setCameraEntity(mc.player); camara = null; mc.options.hideGui = false;
            srv.execute(() -> {
                ServerPlayer sp = srv.getPlayerList().getPlayer(id);
                sp.stopRiding();
                var bolsa = net.minecraft.core.registries.BuiltInRegistries.ITEM.get(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("treasure2", "pouch"));
                sp.getInventory().setItem(1, new net.minecraft.world.item.ItemStack(bolsa));
                Bolsa.meter(sp, 0, 20);
                Bolsa.meter(sp, 1, 3);
            });
        }
        if (t == 639) { mc.player.getInventory().selected = 1; mc.player.connection.send(new net.minecraft.network.protocol.game.ServerboundSetCarriedItemPacket(1)); }
        if (t == 643) mc.gameMode.useItem(mc.player, InteractionHand.MAIN_HAND);
        if (t == 649) LOG.info("PRUEBA C pantalla del monedero: {}", mc.screen == null ? "ninguna" : mc.screen.getClass().getSimpleName());
        foto(t, 651, "monedero-1-pantalla");
        if (t == 653) mc.player.closeContainer();
        if (t == 655) srv.execute(() -> {
            ServerPlayer sp = srv.getPlayerList().getPlayer(id);
            Villager v = EntityType.VILLAGER.create(sp.serverLevel());
            Vec3 a = sp.position().add(sp.getLookAngle().multiply(1.6, 0, 1.6));
            v.moveTo(a.x, sp.getY(), a.z, sp.getYRot() + 180f, 0f);
            v.setNoAi(true);
            v.setVillagerData(v.getVillagerData().setProfession(net.minecraft.world.entity.npc.VillagerProfession.FARMER).setLevel(1));
            v.getOffers().add(new net.minecraft.world.item.trading.MerchantOffer(new net.minecraft.world.item.trading.ItemCost(Monedas.item(0), 3),
                    new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.BREAD), 10, 1, 0f));
            v.addTag("prueba_comercio");
            sp.serverLevel().addFreshEntity(v);
        });
        if (t == 661) {
            for (var en : mc.level.entitiesForRendering()) if (en instanceof Villager v && !v.hasCustomName()) { mc.gameMode.interact(mc.player, v, InteractionHand.MAIN_HAND); break; }
        }
        if (t == 669) {
            int cobre = 0;
            for (int i = 0; i < mc.player.getInventory().getContainerSize(); i++) if (Monedas.tipo(mc.player.getInventory().getItem(i)) == 0) cobre += mc.player.getInventory().getItem(i).getCount();
            LOG.info("PRUEBA C comercio: pantalla {}, cobre sacado a la mano para pagar {}", mc.screen == null ? "ninguna" : mc.screen.getClass().getSimpleName(), cobre);
        }
        foto(t, 671, "monedero-2-comercio");
        if (t == 675) mc.player.closeContainer();
        if (t == 685) srv.execute(() -> {
            ServerPlayer sp = srv.getPlayerList().getPlayer(id);
            int sueltas = 0;
            for (int i = 0; i < sp.getInventory().getContainerSize(); i++) if (Monedas.tipo(sp.getInventory().getItem(i)) == 0) sueltas += sp.getInventory().getItem(i).getCount();
            LOG.info("PRUEBA C al cerrar el comercio: cobre en el monedero {}, sueltas {}", Bolsa.llevadas(sp, 0), sueltas);
        });
        if (t == 698) srv.execute(() -> {   // los items propios en la barra, para verlos a tamaño real
            ServerPlayer sp = srv.getPlayerList().getPlayer(id);
            sp.getInventory().setItem(2, new net.minecraft.world.item.ItemStack(Registro.LIBRO.get()));
            sp.getInventory().setItem(3, new net.minecraft.world.item.ItemStack(Registro.BRASA.get()));
            sp.getInventory().setItem(4, new net.minecraft.world.item.ItemStack(Registro.HOGUERA_ITEM.get()));
            sp.getInventory().setItem(5, new net.minecraft.world.item.ItemStack(Registro.HOJA.get()));
        });
        if (t == 702) { mc.player.getInventory().selected = 3; mc.player.connection.send(new net.minecraft.network.protocol.game.ServerboundSetCarriedItemPacket(3)); }
        foto(t, 708, "items-barra");
        if (t == 712) srv.execute(() -> {   // el HUD entero con valores de juego normal
            ServerPlayer sp = srv.getPlayerList().getPlayer(id);
            sp.setHealth(13f);
            sp.setAbsorptionAmount(4f);
            sp.getFoodData().setFoodLevel(14);
            sp.getFoodData().setSaturation(3f);
            sp.setExperienceLevels(12);
            sp.giveExperiencePoints(40);
            sp.getInventory().selected = 3;
        });
        if (t == 716) { HudMonedas.mostrar(); HudEngrasa.mostrarUnRato(); mc.options.setCameraType(CameraType.FIRST_PERSON); mc.player.setXRot(10f); }
        foto(t, 720, "hud-completo");
        if (t == 722) srv.execute(() -> srv.getPlayerList().getPlayer(id).addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.POISON, 200, 0)));
        if (t == 724) HudMonedas.mostrar();
        foto(t, 727, "hud-veneno");
        // objetos del día a día
        if (t == 734) srv.execute(() -> {
            ServerPlayer sp = srv.getPlayerList().getPlayer(id);
            sp.removeAllEffects();
            sp.setHealth(sp.getMaxHealth());
            // el amuleto salva de la muerte
            sp.getInventory().setItem(8, new net.minecraft.world.item.ItemStack(ObjetosDiarios.AMULETO.get()));
            sp.hurt(sp.damageSources().genericKill(), 1000f);
            LOG.info("PRUEBA C amuleto: vivo {}, vida {}, amuleto gastado {}, sitio {} (libre {})", sp.isAlive(), sp.getHealth(), !sp.getInventory().contains(st -> st.is(ObjetosDiarios.AMULETO.get())), sp.blockPosition(), !sp.isInWall());
            // corazón de brasa
            float antes = sp.getMaxHealth();
            sp.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, new net.minecraft.world.item.ItemStack(ObjetosDiarios.CORAZON.get(), 4));
            for (int i = 0; i < 4; i++) ObjetosDiarios.CORAZON.get().use(sp.level(), sp, net.minecraft.world.InteractionHand.MAIN_HAND);
            LOG.info("PRUEBA C corazones de brasa: vida máxima {} -> {} (máximo +6), sobran {}", antes, sp.getMaxHealth(), sp.getMainHandItem().getCount());
            // un plato de la posada
            var plato = new net.minecraft.world.item.ItemStack(ObjetosDiarios.SOPA_VIAJERO.get());
            sp.getFoodData().setFoodLevel(10);
            plato.finishUsingItem(sp.level(), sp);
            LOG.info("PRUEBA C sopa del viajero: efecto {}, escalón {}", sp.hasEffect(ObjetosDiarios.PASO_LIGERO), sp.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.STEP_HEIGHT));
            // fragmentos en los cofres de mazmorra (y no en los de aldea)
            int enMazmorra = 0, enAldea = 0;
            for (String tabla : new String[]{"chests/simple_dungeon", "chests/village/village_weaponsmith"}) {
                var lt = srv.reloadableRegistries().getLootTable(net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.LOOT_TABLE, net.minecraft.resources.ResourceLocation.withDefaultNamespace(tabla)));
                for (int i = 0; i < 200; i++) {
                    var params = new net.minecraft.world.level.storage.loot.LootParams.Builder(sp.serverLevel()).withParameter(net.minecraft.world.level.storage.loot.parameters.LootContextParams.ORIGIN, sp.position()).create(net.minecraft.world.level.storage.loot.parameters.LootContextParamSets.CHEST);
                    for (var st : lt.getRandomItems(params)) if (st.is(ObjetosDiarios.FRAGMENTO.get())) { if (tabla.contains("village")) enAldea++; else enMazmorra++; }
                }
            }
            LOG.info("PRUEBA C fragmentos en 200 cofres: mazmorra {}, aldea {}", enMazmorra, enAldea);
            for (int i = 0; i < ObjetosDiarios.todos().size(); i++) if (i < 9) sp.getInventory().setItem(i, new net.minecraft.world.item.ItemStack(ObjetosDiarios.todos().get(i).get()));
        });
        if (t == 776) { mc.player.getInventory().selected = 0; mc.player.setXRot(20f); }
        foto(t, 782, "objetos-diarios");
        if (t == 784) LOG.info("PRUEBA C tras el amuleto sigue vivo: {}", mc.player.isAlive());
        if (t == 786) srv.execute(() -> {   // en el inventario: arriba items de Minecraft, debajo los nuestros que se les parecen
            ServerPlayer sp = srv.getPlayerList().getPlayer(id);
            net.minecraft.world.item.Item[] mc1 = {net.minecraft.world.item.Items.MUSHROOM_STEW, net.minecraft.world.item.Items.BEETROOT_SOUP, net.minecraft.world.item.Items.COOKED_COD,
                    net.minecraft.world.item.Items.RABBIT_STEW, net.minecraft.world.item.Items.SUSPICIOUS_STEW, net.minecraft.world.item.Items.BREAD,
                    net.minecraft.world.item.Items.EMERALD, net.minecraft.world.item.Items.ENDER_PEARL, net.minecraft.world.item.Items.HEART_OF_THE_SEA,
                    net.minecraft.world.item.Items.AMETHYST_SHARD, net.minecraft.world.item.Items.GOAT_HORN, net.minecraft.world.item.Items.PAPER};
            net.minecraft.world.item.Item[] nuestros = {ObjetosDiarios.SOPA_VIAJERO.get(), ObjetosDiarios.CALDO_HOGUERA.get(), ObjetosDiarios.PESCADO_AHUMADO.get(),
                    ObjetosDiarios.ESTOFADO_LENADOR.get(), ObjetosDiarios.GUISO_MINERO.get(), ObjetosDiarios.BOCADILLO_CONSTRUCTOR.get(),
                    ObjetosDiarios.AMULETO.get(), Registro.BRASA.get(), ObjetosDiarios.CORAZON.get(), ObjetosDiarios.FRAGMENTO.get(), ObjetosDiarios.SILBATO.get(), Registro.HOJA.get()};
            for (int i = 0; i < 27; i++) sp.getInventory().setItem(9 + i, net.minecraft.world.item.ItemStack.EMPTY);
            for (int i = 0; i < 12; i++) {
                int fila = i < 9 ? 0 : 2, col = i < 9 ? i : i - 9;
                sp.getInventory().setItem(9 + fila * 9 + col, new net.minecraft.world.item.ItemStack(mc1[i]));
                sp.getInventory().setItem(9 + (fila + 1) * 9 + col, new net.minecraft.world.item.ItemStack(nuestros[i]));
            }
        });
        if (t == 788) mc.setScreen(new net.minecraft.client.gui.screens.inventory.InventoryScreen(mc.player));
        foto(t, 792, "gui-inventario");
        if (t == 794) mc.setScreen(new PantallaBanco(new MenuBanco(0, mc.player.getInventory()), mc.player.getInventory(), net.minecraft.network.chat.Component.literal("Banco")));
        foto(t, 800, "gui-banco");
        if (t == 802) mc.setScreen(null);
        if (t == 798) srv.execute(() -> {   // la plaza de la hoguera terminada, aparte, para verla
            ServerPlayer sp = srv.getPlayerList().getPlayer(id);
            var ow = srv.overworld();
            if (sp.level() != ow) sp.teleportTo(ow, origenX + 0.5, 202, origenZ + 0.5, 0, 0);
            plaza = new BlockPos(origenX + 70, 200, origenZ);
            PlazaHoguera.construir(ow, plaza);
            ow.setDayTime(18000);
            sp.connection.teleport(plaza.getX() + 9.5, 201, plaza.getZ() + 9.5, 135f, 20f);
        });
        if (t == 812) {
            camara = new ArmorStand(EntityType.ARMOR_STAND, mc.level); camara.setInvisible(true);
            mc.options.hideGui = true; mc.setCameraEntity(camara);
        }
        if (camara != null && t >= 812 && t < 836) mirar(Vec3.atCenterOf(plaza).add(6.5, 4.5, 6.5), Vec3.atCenterOf(plaza).add(0, 0.6, 0));
        foto(t, 822, "plaza-hoguera-1-noche");
        if (camara != null && t >= 824 && t < 836) mirar(Vec3.atCenterOf(plaza).add(0.5, 2.3, 5.2), Vec3.atCenterOf(plaza).add(0, 1.2, 0));
        foto(t, 830, "plaza-hoguera-2-cerca");
        if (t == 826) srv.execute(() -> { ServerPlayer sp = srv.getPlayerList().getPlayer(id); sp.connection.teleport(plaza.getX() + 0.5, 201.2, plaza.getZ() - 2.5, 0f, 10f); Cuentos.sentar(sp, plaza.above().relative(Direction.NORTH, 3)); });
        if (t == 832) srv.execute(() -> srv.overworld().setDayTime(18000));
        if (camara != null && t >= 832 && t < 846) mirar(Vec3.atCenterOf(plaza).add(-7, 6, 8), Vec3.atCenterOf(plaza).add(0, 0.5, 0));
        foto(t, 842, "plaza-hoguera-3-lejos");
        if (t == 848) { LOG.info("PRUEBA C fin"); mc.stop(); }
    }

    static int origenX, origenZ; static BlockPos plaza;

    private static Villager narrador(Minecraft mc) {
        for (var en : mc.level.entitiesForRendering()) if (en instanceof Villager v && v.hasCustomName() && v.getCustomName().getString().startsWith("Tizón")) return v;
        return null;
    }

    private static void mirar(Vec3 desde, Vec3 hacia) {
        camara.setPos(desde.x, desde.y, desde.z);
        camara.xo = desde.x; camara.yo = desde.y; camara.zo = desde.z; camara.xOld = desde.x; camara.yOld = desde.y; camara.zOld = desde.z;
        Vec3 d = hacia.subtract(desde);
        float yaw = (float) Math.toDegrees(Math.atan2(-d.x, d.z));
        float pitch = (float) -Math.toDegrees(Math.atan2(d.y, Math.sqrt(d.x * d.x + d.z * d.z)));
        camara.setYRot(yaw); camara.yRotO = yaw; camara.setYHeadRot(yaw); camara.yHeadRotO = yaw;
        camara.setXRot(pitch); camara.xRotO = pitch;
    }

    private static void foto(int t, int cuando, String nombre) {
        if (t != cuando) return;
        Minecraft mc = Minecraft.getInstance();
        Screenshot.grab(mc.gameDirectory, nombre + ".png", mc.getMainRenderTarget(), c -> {});
    }
}
