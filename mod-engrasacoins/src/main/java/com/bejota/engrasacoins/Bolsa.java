package com.bejota.engrasacoins;

import net.minecraft.ChatFormatting;
import net.minecraft.core.NonNullList;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.raid.Raider;
import net.minecraft.world.inventory.MerchantMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemContainerContents;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.util.TriState;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.ItemEntityPickupEvent;
import net.neoforged.neoforge.event.entity.player.PlayerContainerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Dinero físico: las monedas solo se llevan dentro de la bolsa de Treasure2.
 * - Al recogerlas entran solas en la bolsa; sin bolsa o con la bolsa llena se quedan en el suelo.
 * - Puedes sacar monedas a la barra rápida (o a la otra mano) para tenerlas en la mano, lanzarlas con Q o pagar.
 *   Las del resto del inventario pasan a la bolsa (o caen al suelo si no caben).
 * - Al abrir el comercio con un NPC las monedas salen de la bolsa a la mano para pagar, y vuelven al cerrar.
 * - Límite: LIMITE monedas de cada tipo entre tus bolsas y la mano/barra rápida, y lo que quepa en los 9 huecos de la bolsa.
 * - Al morir se pierde PERDIDA_MUERTE de las monedas que llevas (lo del banco nunca se pierde).
 * - Los saqueadores (illagers) pueden robarte monedas al golpearte; si los matas, las sueltan.
 */
@EventBusSubscriber(modid = EngrasaCoins.MODID)
public final class Bolsa {
    private Bolsa() {}

    public static final int LIMITE = 64;
    public static final int HUECOS = 9;
    public static final float PERDIDA_MUERTE = 0.25f;
    public static final float PROB_ROBO = 0.35f;
    private static final String ROBADO = "engrasacoins_robado";
    private static final ResourceLocation BOLSA = ResourceLocation.fromNamespaceAndPath("treasure2", "pouch");
    private static final ResourceLocation BOLSA_INVENTARIO = ResourceLocation.fromNamespaceAndPath("treasure2", "pouch_inventory");
    private static final Map<UUID, Long> ULTIMO_AVISO = new HashMap<>();

    @SuppressWarnings("unchecked")
    private static DataComponentType<ItemContainerContents> componente() {
        return (DataComponentType<ItemContainerContents>) BuiltInRegistries.DATA_COMPONENT_TYPE.get(BOLSA_INVENTARIO);
    }

    public static boolean esBolsa(ItemStack s) {
        return !s.isEmpty() && BOLSA.equals(BuiltInRegistries.ITEM.getKey(s.getItem()));
    }

    public static boolean tieneBolsa(Player p) {
        Inventory inv = p.getInventory();
        for (int i = 0; i < inv.getContainerSize(); i++) if (esBolsa(inv.getItem(i))) return true;
        return false;
    }

    private static NonNullList<ItemStack> contenido(ItemStack bolsa) {
        NonNullList<ItemStack> lista = NonNullList.withSize(HUECOS, ItemStack.EMPTY);
        DataComponentType<ItemContainerContents> c = componente();
        if (c == null) return lista;
        ItemContainerContents cc = bolsa.get(c);
        if (cc != null) cc.copyInto(lista);
        return lista;
    }

    private static void guardar(ItemStack bolsa, NonNullList<ItemStack> lista) {
        DataComponentType<ItemContainerContents> c = componente();
        if (c != null) bolsa.set(c, ItemContainerContents.fromItems(lista));
    }

    /** Monedas del tipo que lleva el jugador dentro de sus bolsas. */
    public static int llevadas(Player p, int tipo) {
        int n = 0;
        Inventory inv = p.getInventory();
        for (int i = 0; i < inv.getContainerSize(); i++) {
            ItemStack b = inv.getItem(i);
            if (!esBolsa(b)) continue;
            for (ItemStack s : contenido(b)) if (Monedas.tipo(s) == tipo) n += s.getCount();
        }
        return n;
    }

    /** La barra rápida (0-8) y la otra mano: ahí sí se pueden tener monedas sueltas. */
    public static boolean esMano(int slot) {
        return slot < 9 || slot == Inventory.SLOT_OFFHAND;
    }

    /** Monedas del tipo sueltas en la barra rápida y la otra mano. */
    public static int enMano(Player p, int tipo) {
        Inventory inv = p.getInventory();
        int n = 0;
        for (int i = 0; i < inv.getContainerSize(); i++) if (esMano(i) && Monedas.tipo(inv.getItem(i)) == tipo) n += inv.getItem(i).getCount();
        return n;
    }

    /** Cuántas monedas del tipo caben todavía en sus bolsas (respetando el límite y los huecos). */
    public static int espacio(Player p, int tipo) {
        Item item = Monedas.item(tipo);
        if (item == Items.AIR) return 0;
        int max = new ItemStack(item).getMaxStackSize();
        int hueco = 0;
        Inventory inv = p.getInventory();
        for (int i = 0; i < inv.getContainerSize(); i++) {
            ItemStack b = inv.getItem(i);
            if (!esBolsa(b)) continue;
            for (ItemStack s : contenido(b)) {
                if (s.isEmpty()) hueco += max;
                else if (Monedas.tipo(s) == tipo) hueco += Math.max(0, max - s.getCount());
            }
        }
        return Math.max(0, Math.min(hueco, LIMITE - llevadas(p, tipo) - enMano(p, tipo)));
    }

    /** Mete hasta 'n' monedas del tipo en sus bolsas. Devuelve cuántas metió. */
    public static int meter(Player p, int tipo, int n) {
        int quedan = Math.min(n, espacio(p, tipo));
        int metidas = 0;
        Item item = Monedas.item(tipo);
        if (quedan <= 0 || item == Items.AIR) return 0;
        Inventory inv = p.getInventory();
        for (int i = 0; i < inv.getContainerSize() && quedan > 0; i++) {
            ItemStack b = inv.getItem(i);
            if (!esBolsa(b)) continue;
            NonNullList<ItemStack> lista = contenido(b);
            boolean cambio = false;
            // primero completar montones del mismo tipo, luego huecos vacíos
            for (int pasada = 0; pasada < 2 && quedan > 0; pasada++) {
                for (int k = 0; k < lista.size() && quedan > 0; k++) {
                    ItemStack s = lista.get(k);
                    if (pasada == 0 && Monedas.tipo(s) == tipo) {
                        int add = Math.min(quedan, s.getMaxStackSize() - s.getCount());
                        if (add > 0) { s.grow(add); quedan -= add; metidas += add; cambio = true; }
                    } else if (pasada == 1 && s.isEmpty()) {
                        ItemStack nuevo = new ItemStack(item, Math.min(quedan, item.getDefaultMaxStackSize()));
                        lista.set(k, nuevo);
                        quedan -= nuevo.getCount();
                        metidas += nuevo.getCount();
                        cambio = true;
                    }
                }
            }
            if (cambio) guardar(b, lista);
        }
        if (metidas > 0) inv.setChanged();
        return metidas;
    }

    /** Saca hasta 'max' monedas del tipo solo de las bolsas. */
    public static int sacarDeBolsas(Player p, int tipo, int max) {
        int sacadas = 0;
        Inventory inv = p.getInventory();
        for (int i = 0; i < inv.getContainerSize() && sacadas < max; i++) {
            ItemStack b = inv.getItem(i);
            if (!esBolsa(b)) continue;
            NonNullList<ItemStack> lista = contenido(b);
            boolean cambio = false;
            for (ItemStack s : lista) {
                if (sacadas >= max) break;
                if (Monedas.tipo(s) == tipo) {
                    int n = Math.min(s.getCount(), max - sacadas);
                    s.shrink(n);
                    sacadas += n;
                    cambio = true;
                }
            }
            if (cambio) guardar(b, lista);
        }
        if (sacadas > 0) inv.setChanged();
        return sacadas;
    }

    public static void aviso(Player p, String texto) {
        long ahora = p.level().getGameTime();
        Long antes = ULTIMO_AVISO.get(p.getUUID());
        if (antes != null && ahora - antes < 60) return;
        ULTIMO_AVISO.put(p.getUUID(), ahora);
        p.displayClientMessage(Component.literal(texto).withStyle(ChatFormatting.WHITE), true);
    }

    private static boolean aplica(Player p) {
        return p instanceof ServerPlayer sp && !sp.isCreative() && !sp.isSpectator();
    }

    /** Pasa a la bolsa las monedas sueltas del inventario (menos las de la mano); lo que no quepa cae al suelo. */
    public static void guardarSueltas(Player p) {
        guardarSueltas(p, false);
    }

    /** Con 'todas' también mete en la bolsa las de la barra rápida y la otra mano. */
    public static void guardarSueltas(Player p, boolean todas) {
        Inventory inv = p.getInventory();
        boolean tirado = false;
        boolean bolsa = tieneBolsa(p);   // sin bolsa no se pueden llevar monedas, ni en la mano
        for (int i = 0; i < inv.getContainerSize(); i++) {
            ItemStack s = inv.getItem(i);
            int t = Monedas.tipo(s);
            if (t < 0 || (!todas && bolsa && esMano(i))) continue;
            ItemStack c = s.copy();
            inv.setItem(i, ItemStack.EMPTY);   // fuera mientras se mete, para no contarla dos veces
            c.shrink(meter(p, t, c.getCount()));
            if (!c.isEmpty()) {
                if (bolsa && esMano(i) && llevadas(p, t) + enMano(p, t) + c.getCount() <= LIMITE) { inv.setItem(i, c); continue; }   // en la mano y dentro del límite: se queda
                p.drop(c, false);
                tirado = true;
            }
        }
        // en la mano tampoco se puede pasar del límite
        for (int t = 0; t < 3; t++) {
            int sobra = llevadas(p, t) + enMano(p, t) - LIMITE;
            for (int i = 0; i < inv.getContainerSize() && sobra > 0; i++) {
                ItemStack s = inv.getItem(i);
                if (!esMano(i) || Monedas.tipo(s) != t) continue;
                int k = Math.min(sobra, s.getCount());
                p.drop(s.split(k), false);
                sobra -= k;
                tirado = true;
            }
        }
        if (tirado) aviso(p, tieneBolsa(p) ? "No puedes llevar más de " + LIMITE + " monedas de cada tipo: las que sobran caen al suelo" : "Necesitas una bolsa para llevar monedas");
    }

    // ---------- recoger del suelo ----------

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void recoger(ItemEntityPickupEvent.Pre e) {
        Player p = e.getPlayer();
        if (!aplica(p)) return;
        ItemEntity ie = e.getItemEntity();
        ItemStack s = ie.getItem();
        int t = Monedas.tipo(s);
        if (t < 0) return;
        if (ie.hasPickUpDelay()) return;
        int n = meter(p, t, s.getCount());
        if (n > 0) {
            p.take(ie, n);
            Sonidos.tocar((ServerPlayer) p, 0.5f);
            ItemStack resto = s.copy();
            resto.shrink(n);
            if (resto.isEmpty()) ie.discard();
            else ie.setItem(resto);
        }
        if (!ie.isRemoved()) aviso(p, tieneBolsa(p) ? "Tu bolsa no tiene sitio para más " + Monedas.NOMBRES[t].toLowerCase() : "Necesitas una bolsa para recoger monedas");
        e.setCanPickup(TriState.FALSE);
    }

    // ---------- monedas sueltas ----------

    @SubscribeEvent
    public static void tick(PlayerTickEvent.Post e) {
        Player p = e.getEntity();
        if (!aplica(p) || p.tickCount % 20 != 0) return;
        if (p.containerMenu != p.inventoryMenu) return;   // con un menú abierto (comercio, cofre, la bolsa) se deja
        if (!p.inventoryMenu.getCarried().isEmpty()) return;
        guardarSueltas(p);
    }

    // ---------- comerciar: sacar la plata para pagar ----------

    @SubscribeEvent
    public static void abrir(PlayerContainerEvent.Open e) {
        Player p = e.getEntity();
        if (!aplica(p) || !(e.getContainer() instanceof MerchantMenu)) return;
        Inventory inv = p.getInventory();
        for (int t = 0; t < 3; t++) {
            int n = sacarDeBolsas(p, t, Integer.MAX_VALUE);
            if (n <= 0) continue;
            Item item = Monedas.item(t);
            while (n > 0) {
                ItemStack s = new ItemStack(item, Math.min(n, item.getDefaultMaxStackSize()));
                n -= s.getCount();
                inv.add(s);
                if (!s.isEmpty()) { meter(p, t, s.getCount() + n); n = 0; }   // sin sitio en el inventario: se queda en la bolsa
            }
        }
    }

    @SubscribeEvent
    public static void cerrar(PlayerContainerEvent.Close e) {
        if (aplica(e.getEntity()) && e.getContainer() instanceof MerchantMenu) guardarSueltas(e.getEntity(), true);
    }

    // ---------- morir ----------

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void morir(LivingDeathEvent e) {
        if (!(e.getEntity() instanceof ServerPlayer p)) {
            soltarRobado(e.getEntity());
            return;
        }
        if (aplica(p)) perderAlMorir(p);
    }

    /** Pierde PERDIDA_MUERTE de las monedas que lleva encima. Devuelve el total perdido. */
    static int perderAlMorir(ServerPlayer p) {
        int total = 0;
        StringBuilder sb = new StringBuilder();
        for (int t = 2; t >= 0; t--) {
            int llevas = llevadas(p, t) + sueltas(p, t);
            int pierde = (int) Math.ceil(llevas * PERDIDA_MUERTE);
            if (pierde <= 0) continue;
            int quitadas = Monedas.sacar(p, t, pierde);
            total += quitadas;
            if (quitadas > 0) sb.append(sb.length() > 0 ? ", " : "").append(quitadas).append(" de ").append(Monedas.NOMBRES[t].toLowerCase());
        }
        if (sb.length() > 0) {
            p.sendSystemMessage(Component.literal("Al morir perdiste " + sb + ". Lo que guardas en el banco nunca se pierde.").withStyle(ChatFormatting.GRAY));
            Servidor.registro(p.getServer(), "MUERTE " + p.getScoreboardName() + ": perdió " + sb);
        }
        return total;
    }

    private static int sueltas(Player p, int tipo) {
        int n = 0;
        Inventory inv = p.getInventory();
        for (int i = 0; i < inv.getContainerSize(); i++) if (Monedas.tipo(inv.getItem(i)) == tipo) n += inv.getItem(i).getCount();
        return n;
    }

    // ---------- ladrones ----------

    @SubscribeEvent
    public static void golpe(LivingIncomingDamageEvent e) {
        if (!(e.getEntity() instanceof ServerPlayer p) || !aplica(p)) return;
        DamageSource src = e.getSource();
        Entity atacante = src.getEntity();
        if (!(atacante instanceof Raider ladron) || src.getDirectEntity() != atacante) return;   // solo cuerpo a cuerpo
        robar(p, ladron);
    }

    /** El saqueador intenta robar. Devuelve cuántas monedas robó. */
    static int robar(ServerPlayer p, LivingEntity ladron) {
        RandomSource r = p.getRandom();
        if (r.nextFloat() >= (probRoboPrueba >= 0 ? probRoboPrueba : PROB_ROBO)) return 0;
        // roba del tipo más barato que lleves: entre 1 y la décima parte
        for (int t = 0; t < 3; t++) {
            int llevas = llevadas(p, t);
            if (llevas <= 0) continue;
            int roba = 1 + r.nextInt(Math.max(1, llevas / 10));
            int n = sacarDeBolsas(p, t, roba);
            if (n <= 0) return 0;
            CompoundTag d = ladron.getPersistentData().getCompound(ROBADO);
            d.putInt(Monedas.TIPOS[t], d.getInt(Monedas.TIPOS[t]) + n);
            ladron.getPersistentData().put(ROBADO, d);
            if (ladron instanceof net.minecraft.world.entity.Mob m) m.setPersistenceRequired();
            p.displayClientMessage(Component.literal("¡Un saqueador te robó " + n + " de " + Monedas.NOMBRES[t].toLowerCase() + "! Mátalo para recuperarlas.").withStyle(ChatFormatting.WHITE), true);
            Servidor.registro(p.getServer(), "ROBO a " + p.getScoreboardName() + ": " + n + " " + Monedas.NOMBRES[t].toLowerCase());
            return n;
        }
        return 0;
    }

    static void soltarRobado(LivingEntity muerto) {
        if (muerto.level().isClientSide || !muerto.getPersistentData().contains(ROBADO)) return;
        CompoundTag d = muerto.getPersistentData().getCompound(ROBADO);
        for (int t = 0; t < 3; t++) {
            int n = d.getInt(Monedas.TIPOS[t]);
            Item item = Monedas.item(t);
            while (n > 0 && item != Items.AIR) {
                int k = Math.min(n, item.getDefaultMaxStackSize());
                muerto.spawnAtLocation(new ItemStack(item, k));
                n -= k;
            }
        }
        muerto.getPersistentData().remove(ROBADO);
    }

    /** Solo para la prueba en la nube. */
    static float probRoboPrueba = -1f;
}
