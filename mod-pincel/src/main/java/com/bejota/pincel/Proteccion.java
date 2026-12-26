package com.bejota.pincel;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.decoration.HangingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BoneMealItem;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.item.FireChargeItem;
import net.minecraft.world.item.FlintAndSteelItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.util.TriState;
import net.neoforged.neoforge.event.entity.EntityMobGriefingEvent;
import net.neoforged.neoforge.event.entity.player.AttackEntityEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.event.level.ExplosionEvent;

/**
 * Protección de los pueblos hechos con el pincel: dentro de la muralla se puede interactuar (puertas, cofres,
 * barriles, botones, mesas, camas...) pero no romper ni poner bloques, ni vaciar cubos, ni prender fuego.
 * Las explosiones y los mobs no rompen nada, y no aparecen monstruos. Un OP en creativo sí puede editar (para seguir construyendo).
 */
public final class Proteccion {
    private Proteccion() {}

    public static void registrar() {
        var bus = NeoForge.EVENT_BUS;
        bus.addListener(Proteccion::romper);
        bus.addListener(Proteccion::poner);
        bus.addListener(Proteccion::usarItem);
        bus.addListener(Proteccion::explosion);
        bus.addListener(Proteccion::mobs);
        bus.addListener(Proteccion::pisarCultivo);
        bus.addListener(Proteccion::atacarDecoracion);
        bus.addListener(Proteccion::aparicion);
    }

    /** OP en creativo: puede editar la aldea. */
    static boolean libre(Player p) {
        return p != null && p.isCreative() && p.hasPermissions(2);
    }

    /** ¿Está dentro de un pueblo vigente (no deshecho)? */
    public static boolean dentro(Level level, BlockPos pos) {
        if (!(level instanceof ServerLevel sl)) return false;
        DatosObras d = DatosObras.de(sl);
        for (var e : d.aldeas.entrySet()) {
            if (!d.caminos.containsKey(e.getKey())) continue; // deshecho o borrado
            if (dentroDe(e.getValue(), pos.getX() + 0.5, pos.getZ() + 0.5)) return true;
        }
        return false;
    }

    /** zona = {cx, cz, alcance} o, en los pueblos nuevos, {cx, cz, alcance, n, x1, z1, ... xn, zn} (muralla). */
    static boolean dentroDe(int[] z, double x, double y) {
        if (z.length >= 4 && z[3] >= 3 && z.length >= 4 + 2 * z[3]) {
            int n = z[3];
            boolean in = false;
            for (int i = 0, j = n - 1; i < n; j = i++) {
                double xi = z[4 + 2 * i], yi = z[5 + 2 * i], xj = z[4 + 2 * j], yj = z[5 + 2 * j];
                if ((yi > y) != (yj > y) && x < (xj - xi) * (y - yi) / (yj - yi) + xi) in = !in;
            }
            return in;
        }
        double dx = x - z[0], dz = y - z[1];
        return dx * dx + dz * dz <= (double) z[2] * z[2];
    }

    private static void avisar(Player p) {
        if (p instanceof ServerPlayer sp) Bloques.aviso(sp, "La aldea está protegida: puedes usar puertas y cofres, pero no romper ni construir.", ChatFormatting.YELLOW);
    }

    private static void romper(BlockEvent.BreakEvent e) {
        if (libre(e.getPlayer()) || !(e.getLevel() instanceof Level l) || !dentro(l, e.getPos())) return;
        e.setCanceled(true);
        avisar(e.getPlayer());
    }

    private static void poner(BlockEvent.EntityPlaceEvent e) {
        Entity en = e.getEntity();
        if (en instanceof Player p && libre(p)) return;
        if (!(e.getLevel() instanceof Level l) || !dentro(l, e.getPos())) return;
        e.setCanceled(true);
        if (en instanceof Player p) avisar(p);
    }

    /** Clic derecho en un bloque: la interacción (abrir, pulsar) sí; usar cubos, mechero, huevos o polvo de hueso no. */
    private static void usarItem(PlayerInteractEvent.RightClickBlock e) {
        if (libre(e.getEntity())) return;
        Item it = e.getItemStack().getItem();
        boolean peligroso = it instanceof BucketItem || it instanceof FlintAndSteelItem || it instanceof FireChargeItem
                || it instanceof SpawnEggItem || it instanceof BoneMealItem;
        if (!peligroso) return;
        if (!dentro(e.getLevel(), e.getPos()) && !dentro(e.getLevel(), e.getPos().relative(e.getFace() == null ? net.minecraft.core.Direction.UP : e.getFace()))) return;
        e.setUseItem(TriState.FALSE);
        avisar(e.getEntity());
    }

    private static void explosion(ExplosionEvent.Detonate e) {
        e.getAffectedBlocks().removeIf(p -> dentro(e.getLevel(), p));
        e.getAffectedEntities().removeIf(en -> (en instanceof HangingEntity || en instanceof ArmorStand) && dentro(e.getLevel(), en.blockPosition()));
    }

    private static void mobs(EntityMobGriefingEvent e) {
        Entity en = e.getEntity();
        if (en != null && !(en instanceof Player) && dentro(en.level(), en.blockPosition())) e.setCanGrief(false);
    }

    private static void pisarCultivo(BlockEvent.FarmlandTrampleEvent e) {
        if (e.getLevel() instanceof Level l && dentro(l, e.getPos())) e.setCanceled(true);
    }

    /**
     * Dentro de la aldea no aparecen monstruos ni murciélagos (la muralla y las torres son huecas y oscuras por dentro);
     * los aldeanos, animales y NPC sí; los generadores de mazmorra también.
     */
    private static void aparicion(net.neoforged.neoforge.event.entity.living.FinalizeSpawnEvent e) {
        boolean murcielago = e.getEntity() instanceof net.minecraft.world.entity.ambient.AmbientCreature;
        if (!(e.getEntity() instanceof net.minecraft.world.entity.monster.Enemy) && !murcielago) return;
        var tipo = e.getSpawnType();
        if (tipo == net.minecraft.world.entity.MobSpawnType.SPAWNER || tipo == net.minecraft.world.entity.MobSpawnType.SPAWN_EGG
                || tipo == net.minecraft.world.entity.MobSpawnType.COMMAND || tipo == net.minecraft.world.entity.MobSpawnType.TRIAL_SPAWNER) return;
        if (e.getLevel() instanceof net.minecraft.world.level.ServerLevelAccessor la && dentro(la.getLevel(), BlockPos.containing(e.getX(), e.getY(), e.getZ())))
            e.setSpawnCancelled(true);
    }

    /** Cuadros, marcos y soportes de armadura: no se rompen a golpes. */
    private static void atacarDecoracion(AttackEntityEvent e) {
        Entity t = e.getTarget();
        if (libre(e.getEntity()) || !(t instanceof HangingEntity || t instanceof ArmorStand)) return;
        if (!dentro(t.level(), t.blockPosition())) return;
        e.setCanceled(true);
        avisar(e.getEntity());
    }
}
