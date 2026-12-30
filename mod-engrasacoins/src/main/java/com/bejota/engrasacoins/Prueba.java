package com.bejota.engrasacoins;

import java.nio.file.Files;
import java.nio.file.Path;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.server.ServerStartedEvent;

/** Prueba automática (-Dengrasacoins.prueba=true): arranca, coloca NPC de un npcs.json de ejemplo, lee aldeas.json y se apaga. */
@EventBusSubscriber(modid = EngrasaCoins.MODID)
public final class Prueba {
    private Prueba() {}

    private static final Logger LOG = LoggerFactory.getLogger(EngrasaCoins.MODID);

    /** Dinero físico: bolsa, límite, sin /pagar, cambio solo en el banco, pérdida al morir y ladrones. */
    private static boolean pruebaBolsa(MinecraftServer s, ServerLevel level, BlockPos pos) {
        var item = net.minecraft.core.registries.BuiltInRegistries.ITEM;
        var bolsaItem = item.get(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("treasure2", "pouch"));
        boolean hay = bolsaItem != net.minecraft.world.item.Items.AIR && Monedas.item(0) != net.minecraft.world.item.Items.AIR;
        LOG.info("PRUEBA C treasure2 cargado (bolsa y monedas): {}", hay);
        if (!hay) return false;
        var p = net.neoforged.neoforge.common.util.FakePlayerFactory.get(level, new com.mojang.authlib.GameProfile(java.util.UUID.randomUUID(), "PruebaBolsa"));
        p.moveTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5);
        p.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
        var inv = p.getInventory();
        boolean ok = true;
        // 1. sin bolsa no se pueden llevar monedas
        inv.add(new net.minecraft.world.item.ItemStack(Monedas.item(0), 5));
        Bolsa.guardarSueltas(p);
        int sueltas = 0;
        for (int i = 0; i < inv.getContainerSize(); i++) if (Monedas.tipo(inv.getItem(i)) >= 0) sueltas++;
        LOG.info("PRUEBA C sin bolsa: monedas sueltas que quedan {} (debe ser 0), espacio {}", sueltas, Bolsa.espacio(p, 0));
        if (sueltas != 0 || Bolsa.espacio(p, 0) != 0) ok = false;
        // 2. con bolsa: el límite de 64 de cada tipo
        inv.setItem(9, new net.minecraft.world.item.ItemStack(bolsaItem));   // la bolsa en el inventario, fuera de la barra
        int metidas = Bolsa.meter(p, 0, 70);
        inv.setItem(21, new net.minecraft.world.item.ItemStack(Monedas.item(1), 10));
        Bolsa.guardarSueltas(p);
        LOG.info("PRUEBA C con bolsa: metidas {} de 70 cobre (límite 64), llevadas cobre {} plata {}, espacio cobre {}", metidas, Bolsa.llevadas(p, 0), Bolsa.llevadas(p, 1), Bolsa.espacio(p, 0));
        if (metidas != 64 || Bolsa.llevadas(p, 0) != 64 || Bolsa.llevadas(p, 1) != 10 || Bolsa.espacio(p, 0) != 0) ok = false;
        // 2b. en la barra rápida se pueden tener en la mano; en el resto del inventario pasan a la bolsa
        Bolsa.sacarDeBolsas(p, 0, 20);   // 44 en la bolsa
        inv.setItem(0, new net.minecraft.world.item.ItemStack(Monedas.item(0), 12));
        inv.setItem(20, new net.minecraft.world.item.ItemStack(Monedas.item(0), 3));
        Bolsa.guardarSueltas(p);
        int mano = inv.getItem(0).getCount(), resto = inv.getItem(20).getCount();
        LOG.info("PRUEBA C mano: en la barra {} (deben quedar 12), en el inventario {} (debe ser 0), bolsa {} (47), espacio {} (5)", mano, resto, Bolsa.llevadas(p, 0), Bolsa.espacio(p, 0));
        if (mano != 12 || resto != 0 || Bolsa.llevadas(p, 0) != 47 || Bolsa.espacio(p, 0) != 5) ok = false;
        inv.setItem(1, new net.minecraft.world.item.ItemStack(Monedas.item(0), 10));   // 47 + 22 = 69: sobran 5
        Bolsa.guardarSueltas(p);
        int total = Bolsa.llevadas(p, 0) + Bolsa.enMano(p, 0);
        LOG.info("PRUEBA C límite con la mano: total {} (máx 64)", total);
        if (total != 64) ok = false;
        Bolsa.guardarSueltas(p, true);   // al cerrar el comercio vuelven todas a la bolsa
        Bolsa.sacarDeBolsas(p, 0, 64);
        Bolsa.meter(p, 0, 64);
        // 3. sin /pagar
        boolean sinPagar = s.getCommands().getDispatcher().getRoot().getChild("pagar") == null;
        LOG.info("PRUEBA C /pagar quitado: {}", sinPagar);
        if (!sinPagar) ok = false;
        // 4. banco: depositar, cambiar dentro de la cuenta, retirar solo lo que cabe en la bolsa
        MenuBanco m = new MenuBanco(1, inv, p, null);
        m.clickMenuButton(p, 0 * 10 + MenuBanco.DEPOSITAR);
        Cuenta c = p.getData(Registro.CUENTA);
        m.clickMenuButton(p, MenuBanco.SUBIR + 1);   // 9 cobre -> 1 plata
        Cuenta c2 = p.getData(Registro.CUENTA);
        m.clickMenuButton(p, MenuBanco.BAJAR + 2);   // sin oro: no hace nada
        Cuenta c3 = p.getData(Registro.CUENTA);
        LOG.info("PRUEBA C banco: depositado cobre {} (bolsa {}), tras cambiar cobre {} plata {}, cambio sin oro igual {}", c.cobre(), Bolsa.llevadas(p, 0), c2.cobre(), c2.plata(), c3.equals(c2));
        if (c.cobre() != 64 || Bolsa.llevadas(p, 0) != 0 || c2.cobre() != 55 || c2.plata() != 1 || !c3.equals(c2)) ok = false;
        m.clickMenuButton(p, 0 * 10 + MenuBanco.RETIRAR_64);
        m.clickMenuButton(p, 0 * 10 + MenuBanco.RETIRAR_64);
        LOG.info("PRUEBA C retirar: cobre en la bolsa {} (máx 64), en el banco {}", Bolsa.llevadas(p, 0), p.getData(Registro.CUENTA).cobre());
        if (Bolsa.llevadas(p, 0) != 55 || p.getData(Registro.CUENTA).cobre() != 0) ok = false;
        // 5. al morir se pierde la cuarta parte de lo que llevas (55 cobre -> 14, 10 plata -> 3)
        int perdidas = Bolsa.perderAlMorir(p);
        LOG.info("PRUEBA C morir: perdidas {} (deben ser 17), quedan cobre {} plata {}; banco intacto plata {}", perdidas, Bolsa.llevadas(p, 0), Bolsa.llevadas(p, 1), p.getData(Registro.CUENTA).plata());
        if (perdidas != 17 || Bolsa.llevadas(p, 0) != 41 || Bolsa.llevadas(p, 1) != 7 || p.getData(Registro.CUENTA).plata() != 1) ok = false;
        // 6. un saqueador roba y al matarlo suelta lo robado
        var v = net.minecraft.world.entity.EntityType.VINDICATOR.create(level);
        v.moveTo(pos.getX() + 2.5, pos.getY(), pos.getZ() + 0.5);
        level.addFreshEntity(v);
        Bolsa.probRoboPrueba = 1f;
        int robadas = Bolsa.robar(p, v);
        Bolsa.probRoboPrueba = -1f;
        java.util.function.IntSupplier cobreSuelo = () -> level.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, new AABB(pos).inflate(6), it -> Monedas.tipo(it.getItem()) == 0).stream().mapToInt(it -> it.getItem().getCount()).sum();
        int antes = cobreSuelo.getAsInt();
        Bolsa.soltarRobado(v);
        int soltadas = cobreSuelo.getAsInt() - antes;
        LOG.info("PRUEBA C ladrón: robó {} cobre, quedan {}, al morir soltó {} (había {} en el suelo antes)", robadas, Bolsa.llevadas(p, 0), soltadas, antes);
        if (robadas < 1 || Bolsa.llevadas(p, 0) != 41 - robadas || soltadas < robadas) ok = false;
        v.discard();
        // 7. Monedero: nombre, y una bolsa vieja de 9 huecos se ordena en 3 (uno por moneda, máx 64)
        var nombre = new net.minecraft.world.item.ItemStack(bolsaItem).get(net.minecraft.core.component.DataComponents.ITEM_NAME);
        String clave = nombre != null && nombre.getContents() instanceof net.minecraft.network.chat.contents.TranslatableContents tc ? tc.getKey() : String.valueOf(nombre);
        var p2 = net.neoforged.neoforge.common.util.FakePlayerFactory.get(level, new com.mojang.authlib.GameProfile(java.util.UUID.randomUUID(), "PruebaMonedero"));
        var vieja = new net.minecraft.world.item.ItemStack(bolsaItem);
        var lista = net.minecraft.core.NonNullList.withSize(9, net.minecraft.world.item.ItemStack.EMPTY);
        lista.set(5, new net.minecraft.world.item.ItemStack(Monedas.item(0), 50));
        lista.set(6, new net.minecraft.world.item.ItemStack(Monedas.item(0), 20));
        lista.set(7, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.DIAMOND, 2));
        Bolsa.guardarLista(vieja, lista);
        p2.getInventory().selected = 0;
        p2.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, vieja);
        MenuMonedero mm = new MenuMonedero(2, p2.getInventory(), net.minecraft.world.InteractionHand.MAIN_HAND);
        var nuevo = Bolsa.contenidoCompleto(p2.getMainHandItem());
        int fuera = 0, diamantes = 0;
        for (int i = 1; i < p2.getInventory().getContainerSize(); i++) { var it = p2.getInventory().getItem(i); if (Monedas.tipo(it) == 0) fuera += it.getCount(); if (it.is(net.minecraft.world.item.Items.DIAMOND)) diamantes += it.getCount(); }
        boolean mOk = "item.engrasacoins.monedero".equals(clave) && mm.monedas().getItem(0).getCount() == 64 && nuevo.get(0).getCount() == 64 && nuevo.get(5).isEmpty() && fuera == 6 && diamantes == 2;
        LOG.info("PRUEBA C monedero: nombre {}, hueco de cobre {}, guardado {}, sobrantes fuera {}, diamantes devueltos {}", clave, mm.monedas().getItem(0).getCount(), nuevo.get(0).getCount(), fuera, diamantes);
        if (!mOk) ok = false;
        LOG.info("PRUEBA C bolsa {}", ok ? "bien" : "MAL");
        return ok;
    }

    @SubscribeEvent
    public static void alArrancar(ServerStartedEvent e) {
        if (!Boolean.getBoolean("engrasacoins.prueba")) return;
        MinecraftServer s = e.getServer();
        boolean ok = true;
        try {
            ServerLevel level = s.overworld();
            BlockPos sp = level.getSharedSpawnPos();
            int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, sp.getX(), sp.getZ());
            Path dir = Servidor.carpeta(s);
            Files.createDirectories(dir);
            Files.writeString(dir.resolve("npcs.json"), "{\"dimension\":\"minecraft:overworld\",\"npcs\":["
                    + "{\"id\":\"banquero_1\",\"oficio\":\"banquero\",\"x\":" + sp.getX() + ",\"y\":" + y + ",\"z\":" + sp.getZ() + ",\"mira\":\"south\"},"
                    + "{\"id\":\"tabernero_2\",\"oficio\":\"tabernero\",\"x\":" + (sp.getX() + 3) + ",\"y\":" + y + ",\"z\":" + sp.getZ() + ",\"mira\":\"east\"}]}");
            Files.writeString(dir.resolve("aldeas.json"), "{\"aldeas\":[{\"id\":1,\"nombre\":\"la aldea\",\"dimension\":\"minecraft:overworld\",\"x\":" + sp.getX() + ",\"z\":" + sp.getZ() + ",\"radio\":60}]}");
            s.getCommands().performPrefixedCommand(s.createCommandSourceStack(), "npcs colocar");
            s.getCommands().performPrefixedCommand(s.createCommandSourceStack(), "npcs colocar"); // la segunda vez reemplaza, no duplica
            long n = level.getEntitiesOfClass(Villager.class, new AABB(sp).inflate(8), v -> v.getTags().contains("engrasa_npc")).size();
            Villager b = level.getEntitiesOfClass(Villager.class, new AABB(sp).inflate(8), v -> v.getTags().contains("engrasa_npc_banquero_1")).stream().findFirst().orElse(null);
            LOG.info("PRUEBA npcs en el mundo: {} (deben ser 2); ofertas del banquero: {}", n, b == null ? -1 : b.getOffers().size());
            if (n != 2 || b == null || b.getOffers().size() != 0) ok = false;   // el banquero ya no cambia monedas
            boolean snd = net.minecraft.core.registries.BuiltInRegistries.SOUND_EVENT.containsKey(Sonidos.ORO.get(5).getId()) && s.getCommands().getDispatcher().getRoot().getChild("sonidomoneda") != null;
            boolean esm = Sonidos.esMoneda(new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.GOLD_INGOT));
            LOG.info("PRUEBA sonido de moneda registrado: {}; lingote no cuenta como moneda: {}", snd, !esm);
            if (!snd || esm) ok = false;
            // cadena de cuentos: cada cuento da un artefacto y el siguiente tiene su puzzle de ejemplo
            ServerLevel dimCuento = e.getServer().getLevel(Cuentos.DIM);
            for (CatalogoCuentos.Cuento cu : CatalogoCuentos.TODOS) {
                String puzzle = "";
                if (dimCuento != null) {
                    Cuentos.plataforma(dimCuento, cu);
                    puzzle = "roca(0,65,-10)=" + dimCuento.getBlockState(new BlockPos(0, 65, -10)).getBlock()
                            + " pared(0,71,-12)=" + dimCuento.getBlockState(new BlockPos(0, 71, -12)).getBlock()
                            + " lava(0,61,-9)=" + dimCuento.getBlockState(new BlockPos(0, 61, -9)).getBlock();
                }
                LOG.info("PRUEBA cadena: {} da {} y pide {} | {}", cu.id(), CatalogoCuentos.premio(cu.id()), CatalogoCuentos.necesita(cu.id()), puzzle);
            }
            // cofres de la aldea: se llenan, no se renuevan dos veces el mismo día, sí al día siguiente, y fuera de la aldea no
            Servidor.leerAldeas(s);
            BlockPos c1 = new BlockPos(sp.getX() + 6, y + 3, sp.getZ() + 6), c2 = new BlockPos(sp.getX() + 120, y + 3, sp.getZ());
            level.setBlockAndUpdate(c1, net.minecraft.world.level.block.Blocks.CHEST.defaultBlockState());
            level.setBlockAndUpdate(c2, net.minecraft.world.level.block.Blocks.BARREL.defaultBlockState());
            CofresAldea.monedaPrueba = net.minecraft.world.item.Items.EMERALD;
            CofresAldea.probPrueba = 1f;
            boolean r1 = CofresAldea.renovar(level, c1, null);
            var cofre = (net.minecraft.world.level.block.entity.ChestBlockEntity) level.getBlockEntity(c1);
            int llenos = 0, esmeraldas = 0;
            for (int i = 0; i < cofre.getContainerSize(); i++) { var it = cofre.getItem(i); if (!it.isEmpty()) { llenos++; if (it.is(net.minecraft.world.item.Items.EMERALD)) esmeraldas += it.getCount(); } }
            boolean r2 = CofresAldea.renovar(level, c1, null);
            CofresAldea.Datos.de(level).dias.replaceAll((k, v) -> "2000-01-01");
            boolean r3 = CofresAldea.renovar(level, c1, null);
            boolean r4 = CofresAldea.renovar(level, c2, null);
            LOG.info("PRUEBA cofres: renovado {} con {} huecos llenos y {} monedas de prueba; mismo día {}; día siguiente {}; fuera de la aldea {}", r1, llenos, esmeraldas, r2, r3, r4);
            if (!r1 || llenos < 2 || esmeraldas < 1 || r2 || !r3 || r4) ok = false;
            boolean dim = s.getLevel(Cuentos.DIM) != null;
            LOG.info("PRUEBA dimensión del cuento cargada: {}", dim);
            if (!dim) ok = false;
            ok &= pruebaBolsa(s, level, sp.above(y - sp.getY() + 1));
        } catch (Throwable ex) {
            ok = false;
            LOG.error("PRUEBA ENGRASACOINS FALLO", ex);
        }
        PruebaGrupo.empezar(s, ok);   // sigue con el cuento en grupo; esa prueba apaga el server al acabar
    }
}
