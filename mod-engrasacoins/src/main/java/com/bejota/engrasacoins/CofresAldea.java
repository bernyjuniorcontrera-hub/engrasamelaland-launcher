package com.bejota.engrasacoins;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.jetbrains.annotations.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.ChestType;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.storage.loot.BuiltInLootTables;
import net.minecraft.world.level.storage.loot.LootTable;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

/**
 * Cofres y barriles de la aldea con botín que se renueva cada día (día de verdad, hora de República Dominicana):
 * el primero que abre un cofre ese día lo encuentra lleno otra vez. El botín sale de las tablas de cofres de aldea de
 * Minecraft, así que también trae lo que los mods del pack añaden a esos cofres; y hay una pequeña probabilidad de que
 * aparezcan monedas de cobre (Engrasacoins). Lo que haya dentro se reemplaza al renovarse.
 * Un OP en creativo no lo dispara (para poder seguir construyendo y llenar cofres a mano).
 */
@EventBusSubscriber(modid = EngrasaCoins.MODID)
public final class CofresAldea {
    private CofresAldea() {}

    /** Probabilidad de que un cofre renovado traiga monedas de cobre, y cuántas como mucho. */
    static final float PROB_COBRE = 0.15f;
    static final int MAX_COBRE = 3;
    static final ZoneId ZONA = ZoneId.of("America/Santo_Domingo");
    /** Cada cofre tiene siempre el mismo tipo de botín (según su sitio), para que no salga todo igual. */
    static final List<ResourceKey<LootTable>> TABLAS = List.of(
            BuiltInLootTables.VILLAGE_PLAINS_HOUSE, BuiltInLootTables.VILLAGE_PLAINS_HOUSE, BuiltInLootTables.VILLAGE_TAIGA_HOUSE,
            BuiltInLootTables.VILLAGE_SAVANNA_HOUSE, BuiltInLootTables.VILLAGE_TOOLSMITH, BuiltInLootTables.VILLAGE_WEAPONSMITH,
            BuiltInLootTables.VILLAGE_BUTCHER, BuiltInLootTables.VILLAGE_FLETCHER, BuiltInLootTables.VILLAGE_CARTOGRAPHER,
            BuiltInLootTables.VILLAGE_MASON, BuiltInLootTables.VILLAGE_SHEPHERD, BuiltInLootTables.VILLAGE_TANNERY,
            BuiltInLootTables.VILLAGE_FISHER, BuiltInLootTables.VILLAGE_TEMPLE);

    /** Solo para la prueba: otra moneda (en la prueba no está Treasure2) y forzar la probabilidad. */
    static Item monedaPrueba = null;
    static float probPrueba = -1;

    @SubscribeEvent
    public static void abrir(PlayerInteractEvent.RightClickBlock e) {
        if (!(e.getLevel() instanceof ServerLevel sl) || !(e.getEntity() instanceof ServerPlayer p)) return;
        if (p.isCreative() && p.hasPermissions(2)) return;
        renovar(sl, e.getPos(), p);
    }

    static String hoy() { return LocalDate.now(ZONA).toString(); }

    /** Si el cofre (o barril) de la aldea no se ha renovado hoy, lo vacía y lo vuelve a llenar. */
    public static boolean renovar(ServerLevel sl, BlockPos pos, @Nullable ServerPlayer p) {
        if (!(sl.getBlockEntity(pos) instanceof RandomizableContainerBlockEntity c)) return false;
        if (!Servidor.enAldea(sl, pos)) return false;
        Datos d = Datos.de(sl);
        String clave = sl.dimension().location() + "|" + pos.asLong(), dia = hoy();
        if (dia.equals(d.dias.get(clave))) return false;
        d.dias.put(clave, dia);
        d.setDirty();
        c.clearContent();
        c.setLootTable(TABLAS.get(Math.floorMod(Long.hashCode(pos.asLong() * 31 + 7), TABLAS.size())), sl.random.nextLong());
        c.unpackLootTable(p);   // se llena ya, con lo que los mods añaden a esas tablas
        float prob = probPrueba >= 0 ? probPrueba : PROB_COBRE;
        Item moneda = monedaPrueba != null ? monedaPrueba : Monedas.item(0);
        if (moneda != Items.AIR && sl.random.nextFloat() < prob) {
            ItemStack m = new ItemStack(moneda, 1 + sl.random.nextInt(MAX_COBRE));
            int n = c.getContainerSize();
            for (int i = 0, k = sl.random.nextInt(n); i < n; i++, k = (k + 1) % n) {
                if (c.getItem(k).isEmpty()) { c.setItem(k, m); break; }
            }
        }
        c.setChanged();
        // cofre doble: la otra mitad también
        BlockState st = sl.getBlockState(pos);
        if (st.getBlock() instanceof ChestBlock && st.getValue(ChestBlock.TYPE) != ChestType.SINGLE)
            renovar(sl, pos.relative(ChestBlock.getConnectedDirection(st)), p);
        return true;
    }

    /** Qué día se renovó cada cofre de la aldea (se guarda con el mundo). */
    static final class Datos extends SavedData {
        final Map<String, String> dias = new HashMap<>();

        static Datos de(ServerLevel sl) {
            return sl.getServer().overworld().getDataStorage().computeIfAbsent(
                    new SavedData.Factory<>(Datos::new, Datos::cargar, null), "engrasacoins_cofres_aldea");
        }

        static Datos cargar(CompoundTag t, HolderLookup.Provider r) {
            Datos d = new Datos();
            for (String k : t.getAllKeys()) d.dias.put(k, t.getString(k));
            return d;
        }

        @Override
        public CompoundTag save(CompoundTag t, HolderLookup.Provider r) {
            dias.forEach(t::putString);
            return t;
        }
    }
}
