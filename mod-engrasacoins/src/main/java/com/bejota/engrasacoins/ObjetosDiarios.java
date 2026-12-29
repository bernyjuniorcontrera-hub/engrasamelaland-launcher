package com.bejota.engrasacoins;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.LongTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.PickaxeItem;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.saveddata.SavedData;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.ArrayList;
import java.util.List;

/**
 * Objetos del día a día del evento:
 *  - Corazón de brasa: +1 corazón para siempre (máximo 3). Se gana al completar un cuento por primera vez.
 *  - Amuleto de la hoguera: el "tótem" del evento; si vas a morir se rompe y despiertas junto a la hoguera del pueblo.
 *  - Silbato del grupo: marca tu sitio unos segundos para los que estén cerca (se ve a través de las paredes).
 *  - Comida de la posada: platos con un efecto propio cada uno (no repiten la Nutrición de Farmer's Delight).
 */
@EventBusSubscriber(modid = EngrasaCoins.MODID)
public final class ObjetosDiarios {
    private ObjetosDiarios() {}

    public static final DeferredRegister<MobEffect> EFECTOS = DeferredRegister.create(Registries.MOB_EFFECT, EngrasaCoins.MODID);
    private static ResourceLocation id(String s) { return ResourceLocation.fromNamespaceAndPath(EngrasaCoins.MODID, s); }

    /** Efecto simple con modificadores de atributos (o vacío, si lo lleva un evento). */
    public static class Efecto extends MobEffect {
        public Efecto(int color) { super(MobEffectCategory.BENEFICIAL, color); }
    }

    /** Calor de hogar: no te congelas, y junto a un fuego te curas despacio. */
    public static class CalorHogar extends Efecto {
        public CalorHogar() { super(0xFFA552); }
        @Override public boolean shouldApplyEffectTickThisTick(int duracion, int nivel) { return true; }
        @Override public boolean applyEffectTick(LivingEntity e, int nivel) {
            if (e.getTicksFrozen() > 0) e.setTicksFrozen(0);
            if (!e.level().isClientSide && e.tickCount % 50 == 0 && e.getHealth() < e.getMaxHealth() && cercaDeFuego(e)) e.heal(1f);
            return true;
        }
        private static boolean cercaDeFuego(LivingEntity e) {
            BlockPos c = e.blockPosition();
            for (BlockPos b : BlockPos.betweenClosed(c.offset(-6, -2, -6), c.offset(6, 2, 6))) {
                var s = e.level().getBlockState(b);
                if ((s.getBlock() instanceof CampfireBlock && s.getValue(CampfireBlock.LIT)) || s.getBlock() instanceof HogueraCuentos) return true;
            }
            return false;
        }
    }

    public static final DeferredHolder<MobEffect, MobEffect> PASO_LIGERO = EFECTOS.register("paso_ligero", () -> new Efecto(0x9FD8E8)
            .addAttributeModifier(Attributes.STEP_HEIGHT, id("paso_ligero_escalon"), 0.6, AttributeModifier.Operation.ADD_VALUE)
            .addAttributeModifier(Attributes.MOVEMENT_SPEED, id("paso_ligero_velocidad"), 0.1, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
    public static final DeferredHolder<MobEffect, MobEffect> CALOR_HOGAR = EFECTOS.register("calor_hogar", CalorHogar::new);
    public static final DeferredHolder<MobEffect, MobEffect> PULMONES = EFECTOS.register("pulmones_pescador", () -> new Efecto(0x4FA3C7)
            .addAttributeModifier(Attributes.OXYGEN_BONUS, id("pulmones_aire"), 3.0, AttributeModifier.Operation.ADD_VALUE)
            .addAttributeModifier(Attributes.WATER_MOVEMENT_EFFICIENCY, id("pulmones_nado"), 0.5, AttributeModifier.Operation.ADD_VALUE));
    public static final DeferredHolder<MobEffect, MobEffect> BRAZOS_LENADOR = EFECTOS.register("brazos_lenador", () -> new Efecto(0x8B6A3E));
    public static final DeferredHolder<MobEffect, MobEffect> MANO_MINERO = EFECTOS.register("mano_minero", () -> new Efecto(0x9AA3AD));
    public static final DeferredHolder<MobEffect, MobEffect> BRAZO_LARGO = EFECTOS.register("brazo_largo", () -> new Efecto(0xD8C27A)
            .addAttributeModifier(Attributes.BLOCK_INTERACTION_RANGE, id("brazo_largo_alcance"), 2.5, AttributeModifier.Operation.ADD_VALUE));

    // ---------- objetos ----------

    private static final int MAX_CORAZONES = 3;
    private static final ResourceLocation MOD_CORAZON = id("corazon_brasa");

    public static class CorazonBrasa extends Item {
        public CorazonBrasa(Properties p) { super(p); }
        @Override public InteractionResultHolder<ItemStack> use(Level l, Player p, InteractionHand mano) {
            ItemStack st = p.getItemInHand(mano);
            if (!(p instanceof ServerPlayer sp)) return InteractionResultHolder.success(st);
            int n = corazones(sp);
            if (n >= MAX_CORAZONES) {
                sp.displayClientMessage(Component.literal("Ya tienes todos los corazones de brasa (" + MAX_CORAZONES + ").").withStyle(ChatFormatting.GRAY), true);
                return InteractionResultHolder.fail(st);
            }
            datos(sp).putInt("corazones", n + 1);
            aplicarCorazones(sp);
            sp.heal(2f);
            st.consume(1, sp);
            ServerLevel lv = sp.serverLevel();
            anillo(lv, sp, 16);
            lv.playSound(null, sp.blockPosition(), Sonidos.HOGUERA_ACTIVAR.get(), SoundSource.PLAYERS, 0.9f, 1.3f);
            Cuentos.subtitulo(sp, "Corazón de brasa · " + (n + 1) + " de " + MAX_CORAZONES, 0xFFB46B, true, 60, false);
            return InteractionResultHolder.consume(st);
        }
        @Override public void appendHoverText(ItemStack s, TooltipContext c, List<Component> t, TooltipFlag f) {
            t.add(Component.literal("Clic derecho: +1 corazón para siempre").withStyle(ChatFormatting.GRAY));
            t.add(Component.literal("Máximo " + MAX_CORAZONES + " por jugador").withStyle(ChatFormatting.DARK_GRAY));
        }
    }

    public static class Amuleto extends Item {
        public Amuleto(Properties p) { super(p); }
        @Override public void appendHoverText(ItemStack s, TooltipContext c, List<Component> t, TooltipFlag f) {
            t.add(Component.literal("Llévalo encima: si vas a morir, se rompe").withStyle(ChatFormatting.GRAY));
            t.add(Component.literal("y despiertas junto a la hoguera del pueblo").withStyle(ChatFormatting.GRAY));
        }
    }

    public static class Silbato extends Item {
        public Silbato(Properties p) { super(p); }
        @Override public InteractionResultHolder<ItemStack> use(Level l, Player p, InteractionHand mano) {
            ItemStack st = p.getItemInHand(mano);
            p.getCooldowns().addCooldown(this, 30 * 20);
            if (p instanceof ServerPlayer sp) {
                sp.serverLevel().playSound(null, sp.blockPosition(), SoundEvents.NOTE_BLOCK_FLUTE.value(), SoundSource.PLAYERS, 1.6f, 1.5f);
                PacketDistributor.sendToPlayersNear(sp.serverLevel(), null, sp.getX(), sp.getY(), sp.getZ(), 160,
                        new RedCuentos.Llamada(sp.getName().getString(), sp.getX(), sp.getY() + 2.4, sp.getZ(), 200));
            }
            return InteractionResultHolder.sidedSuccess(st, l.isClientSide);
        }
        @Override public void appendHoverText(ItemStack s, TooltipContext c, List<Component> t, TooltipFlag f) {
            t.add(Component.literal("Clic derecho: marca tu sitio para tu grupo").withStyle(ChatFormatting.GRAY));
            t.add(Component.literal("Se ve 10 segundos a través de las paredes").withStyle(ChatFormatting.DARK_GRAY));
        }
    }

    /** Un plato de la posada: llena y da su efecto propio (5 minutos). */
    public static class Plato extends Item {
        private final String efecto;
        public Plato(Properties p, String efecto) { super(p); this.efecto = efecto; }
        @Override public void appendHoverText(ItemStack s, TooltipContext c, List<Component> t, TooltipFlag f) {
            t.add(Component.literal(efecto).withStyle(ChatFormatting.GRAY));
            t.add(Component.literal("Comida de la posada · 5 min").withStyle(ChatFormatting.DARK_GRAY));
        }
    }

    private static Item.Properties comida(int hambre, float sat, Holder<MobEffect> ef) {
        return new Item.Properties().stacksTo(16).food(new FoodProperties.Builder().nutrition(hambre).saturationModifier(sat)
                .effect(() -> new MobEffectInstance(ef, 5 * 60 * 20, 0), 1f).build());
    }

    public static final DeferredItem<CorazonBrasa> CORAZON = Registro.ITEMS.register("corazon_brasa", () -> new CorazonBrasa(new Item.Properties().stacksTo(16).rarity(Rarity.RARE)));
    public static final DeferredItem<Amuleto> AMULETO = Registro.ITEMS.register("amuleto_hoguera", () -> new Amuleto(new Item.Properties().stacksTo(1).rarity(Rarity.UNCOMMON)));
    public static final DeferredItem<Silbato> SILBATO = Registro.ITEMS.register("silbato_grupo", () -> new Silbato(new Item.Properties().stacksTo(1)));
    public static final DeferredItem<Plato> SOPA_VIAJERO = Registro.ITEMS.register("sopa_viajero", () -> new Plato(comida(7, 0.6f, PASO_LIGERO), "Paso ligero: subes bloques sin saltar y andas más rápido"));
    public static final DeferredItem<Plato> CALDO_HOGUERA = Registro.ITEMS.register("caldo_hoguera", () -> new Plato(comida(7, 0.6f, CALOR_HOGAR), "Calor de hogar: no te congelas y te curas junto al fuego"));
    public static final DeferredItem<Plato> PESCADO_AHUMADO = Registro.ITEMS.register("pescado_ahumado", () -> new Plato(comida(6, 0.7f, PULMONES), "Pulmones de pescador: más aire y nadas más rápido"));
    public static final DeferredItem<Plato> ESTOFADO_LENADOR = Registro.ITEMS.register("estofado_lenador", () -> new Plato(comida(8, 0.6f, BRAZOS_LENADOR), "Brazos de leñador: talas la madera más rápido"));
    public static final DeferredItem<Plato> GUISO_MINERO = Registro.ITEMS.register("guiso_minero", () -> new Plato(comida(8, 0.6f, MANO_MINERO), "Mano de minero: picas piedra y menas más rápido"));
    public static final DeferredItem<Plato> BOCADILLO_CONSTRUCTOR = Registro.ITEMS.register("bocadillo_constructor", () -> new Plato(comida(6, 0.6f, BRAZO_LARGO), "Brazo largo: alcanzas bloques más lejos"));

    /** El material de las mazmorras: solo sale en cofres de estructuras (no de aldeas) y de monstruos que mueren dentro de ellas. */
    public static final DeferredItem<Item> FRAGMENTO = Registro.ITEMS.register("fragmento_brasa", () -> new Item(new Item.Properties().rarity(Rarity.UNCOMMON)) {
        @Override public void appendHoverText(ItemStack s, TooltipContext c, List<Component> t, TooltipFlag f) {
            t.add(Component.literal("Solo se encuentra en mazmorras").withStyle(ChatFormatting.GRAY));
            t.add(Component.literal("Para el corazón de brasa, el amuleto y el silbato").withStyle(ChatFormatting.DARK_GRAY));
        }
    });

    /** Añade fragmentos de brasa a los cofres de las estructuras (todas menos aldeas y las nuestras). */
    public static class FragmentoCofres extends net.neoforged.neoforge.common.loot.LootModifier {
        public static final com.mojang.serialization.MapCodec<FragmentoCofres> CODEC = com.mojang.serialization.codecs.RecordCodecBuilder.mapCodec(i ->
                codecStart(i).and(com.mojang.serialization.Codec.FLOAT.fieldOf("probabilidad").forGetter(m -> m.prob)).apply(i, FragmentoCofres::new));
        private final float prob;
        public FragmentoCofres(net.minecraft.world.level.storage.loot.predicates.LootItemCondition[] c, float prob) { super(c); this.prob = prob; }
        @Override protected it.unimi.dsi.fastutil.objects.ObjectArrayList<ItemStack> doApply(it.unimi.dsi.fastutil.objects.ObjectArrayList<ItemStack> loot, net.minecraft.world.level.storage.loot.LootContext ctx) {
            ResourceLocation tabla = ctx.getQueriedLootTableId();
            String ruta = tabla.getPath();
            if (!ruta.startsWith("chests/") || ruta.contains("village") || tabla.getNamespace().equals(EngrasaCoins.MODID)) return loot;
            if (ctx.getRandom().nextFloat() < prob) loot.add(new ItemStack(FRAGMENTO.get(), 1 + ctx.getRandom().nextInt(2)));
            return loot;
        }
        @Override public com.mojang.serialization.MapCodec<? extends net.neoforged.neoforge.common.loot.IGlobalLootModifier> codec() { return CODEC; }
    }

    public static final DeferredRegister<com.mojang.serialization.MapCodec<? extends net.neoforged.neoforge.common.loot.IGlobalLootModifier>> MODIFICADORES =
            DeferredRegister.create(net.neoforged.neoforge.registries.NeoForgeRegistries.Keys.GLOBAL_LOOT_MODIFIER_SERIALIZERS, EngrasaCoins.MODID);
    public static final DeferredHolder<com.mojang.serialization.MapCodec<? extends net.neoforged.neoforge.common.loot.IGlobalLootModifier>, com.mojang.serialization.MapCodec<FragmentoCofres>> FRAGMENTO_COFRES =
            MODIFICADORES.register("fragmento_cofres", () -> FragmentoCofres.CODEC);

    /** Monstruos que mueren dentro de una estructura (no aldeas) a manos de un jugador: a veces sueltan un fragmento. */
    @SubscribeEvent
    public static void soltar(net.neoforged.neoforge.event.entity.living.LivingDropsEvent e) {
        if (!(e.getEntity() instanceof net.minecraft.world.entity.monster.Enemy) || !(e.getSource().getEntity() instanceof ServerPlayer)) return;
        if (!(e.getEntity().level() instanceof ServerLevel sl) || sl.dimension() == Cuentos.DIM) return;
        if (sl.random.nextFloat() >= 0.05f) return;
        BlockPos p = e.getEntity().blockPosition();
        var dentro = sl.structureManager().getStructureWithPieceAt(p, (java.util.function.Predicate<Holder<net.minecraft.world.level.levelgen.structure.Structure>>)
                h -> !h.is(net.minecraft.tags.StructureTags.VILLAGE));
        if (!dentro.isValid()) return;
        e.getDrops().add(new net.minecraft.world.entity.item.ItemEntity(sl, e.getEntity().getX(), e.getEntity().getY(), e.getEntity().getZ(), new ItemStack(FRAGMENTO.get())));
    }

    public static List<DeferredItem<? extends Item>> todos() {
        return List.of(FRAGMENTO, CORAZON, AMULETO, SILBATO, SOPA_VIAJERO, CALDO_HOGUERA, PESCADO_AHUMADO, ESTOFADO_LENADOR, GUISO_MINERO, BOCADILLO_CONSTRUCTOR);
    }

    public static void registrar(IEventBus bus) {
        EFECTOS.register(bus);
        MODIFICADORES.register(bus);
        bus.addListener((net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent e) -> {
            if (e.getTabKey() == net.minecraft.world.item.CreativeModeTabs.FOOD_AND_DRINKS)
                for (var i : List.of(SOPA_VIAJERO, CALDO_HOGUERA, PESCADO_AHUMADO, ESTOFADO_LENADOR, GUISO_MINERO, BOCADILLO_CONSTRUCTOR)) e.accept(i.get());
            if (e.getTabKey() == net.minecraft.world.item.CreativeModeTabs.TOOLS_AND_UTILITIES)
                for (var i : List.of(FRAGMENTO, CORAZON, AMULETO, SILBATO)) e.accept(i.get());
        });
    }

    /** Un sitio libre junto a la hoguera (suelo firme y dos bloques de aire), para no aparecer dentro de un tronco o una pared. */
    private static BlockPos sitioLibre(ServerLevel l, BlockPos h) {
        for (int r = 2; r <= 5; r++)
            for (int dy = 1; dy >= -2; dy--)
                for (int dx = -r; dx <= r; dx++)
                    for (int dz = -r; dz <= r; dz++) {
                        if (Math.max(Math.abs(dx), Math.abs(dz)) != r) continue;
                        BlockPos p = h.offset(dx, dy, dz);
                        if (l.getBlockState(p).getCollisionShape(l, p).isEmpty() && l.getBlockState(p.above()).getCollisionShape(l, p.above()).isEmpty()
                                && l.getBlockState(p.below()).isFaceSturdy(l, p.below(), net.minecraft.core.Direction.UP)) return p;
                    }
        return l.getHeightmapPos(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, h.south(3));
    }

    /** Chispas en un anillo a los pies que suben (lejos de la cámara, para que no tapen la vista en primera persona). */
    private static void anillo(ServerLevel lv, ServerPlayer p, int n) {
        for (int i = 0; i < n; i++) {
            double a = Math.PI * 2 * i / n;
            lv.sendParticles(Particulas.CHISPA.get(), p.getX() + Math.cos(a) * 0.9, p.getY() + 0.1, p.getZ() + Math.sin(a) * 0.9, 1, 0, 0.05, 0, 0.02);
        }
    }

    // ---------- corazones ----------

    private static CompoundTag datos(ServerPlayer p) {
        CompoundTag per = p.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG);
        p.getPersistentData().put(Player.PERSISTED_NBT_TAG, per);
        CompoundTag d = per.getCompound("engrasacoins_objetos");
        per.put("engrasacoins_objetos", d);
        return d;
    }

    public static int corazones(ServerPlayer p) { return Math.min(MAX_CORAZONES, datos(p).getInt("corazones")); }

    static void aplicarCorazones(ServerPlayer p) {
        var vida = p.getAttribute(Attributes.MAX_HEALTH);
        if (vida == null) return;
        vida.removeModifier(MOD_CORAZON);
        int n = corazones(p);
        if (n > 0) vida.addPermanentModifier(new AttributeModifier(MOD_CORAZON, 2.0 * n, AttributeModifier.Operation.ADD_VALUE));
    }

    @SubscribeEvent
    public static void entrar(PlayerEvent.PlayerLoggedInEvent e) {
        if (e.getEntity() instanceof ServerPlayer sp) aplicarCorazones(sp);
    }

    @SubscribeEvent
    public static void reaparecer(PlayerEvent.PlayerRespawnEvent e) {
        if (e.getEntity() instanceof ServerPlayer sp) { aplicarCorazones(sp); sp.setHealth(sp.getMaxHealth()); }
    }

    /** Premio del cuento: un corazón de brasa la primera vez que completas cada cuento. */
    static void premioCuento(ServerPlayer p, String cuento) {
        CompoundTag d = datos(p);
        String hechos = d.getString("cuentos_premiados");
        if (("," + hechos + ",").contains("," + cuento + ",")) return;
        d.putString("cuentos_premiados", hechos.isEmpty() ? cuento : hechos + "," + cuento);
        p.getInventory().placeItemBackInInventory(new ItemStack(CORAZON.get()));
    }

    // ---------- comida: los efectos que van por evento ----------

    @SubscribeEvent
    public static void picar(PlayerEvent.BreakSpeed e) {
        Player p = e.getEntity();
        var s = e.getState();
        if (p.hasEffect(BRAZOS_LENADOR) && s.is(BlockTags.LOGS)) e.setNewSpeed(e.getNewSpeed() * 1.5f);
        if (p.hasEffect(MANO_MINERO) && s.is(BlockTags.MINEABLE_WITH_PICKAXE) && p.getMainHandItem().getItem() instanceof PickaxeItem)
            e.setNewSpeed(e.getNewSpeed() * 1.4f);
    }

    // ---------- amuleto de la hoguera ----------

    /** Va antes que todo lo demás de la muerte (p. ej. perder monedas): si el amuleto salva, no se murió. */
    @SubscribeEvent(priority = net.neoforged.bus.api.EventPriority.HIGHEST)
    public static void salvar(LivingDeathEvent e) {
        if (!(e.getEntity() instanceof ServerPlayer p) || p.isSpectator()) return;
        int slot = -1;
        for (int i = 0; i < p.getInventory().getContainerSize(); i++) if (p.getInventory().getItem(i).is(AMULETO.get())) { slot = i; break; }
        if (slot < 0) return;
        e.setCanceled(true);
        p.getInventory().getItem(slot).shrink(1);
        p.setHealth(8f);
        p.clearFire();
        p.removeEffect(MobEffects.POISON);
        p.removeEffect(MobEffects.WITHER);
        p.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 200, 1, false, false, true));
        p.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 200, 0, false, false, true));
        p.fallDistance = 0;
        ServerLevel lv = p.serverLevel();
        anillo(lv, p, 24);
        lv.playSound(null, p.blockPosition(), SoundEvents.GLASS_BREAK, SoundSource.PLAYERS, 1f, 0.8f);
        // dentro de un cuento despiertas en la hoguera del cuento; fuera, en la hoguera del pueblo
        ServerLevel destino; double x, y, z;
        if (lv.dimension() == Cuentos.DIM) { destino = lv; x = 0.5; y = 65; z = 0.5; }
        else {
            destino = p.server.overworld();
            BlockPos h = Hogueras.de(p.server).masCerca(destino.getSharedSpawnPos());
            h = h == null ? destino.getSharedSpawnPos() : sitioLibre(destino, h);
            x = h.getX() + 0.5; y = h.getY(); z = h.getZ() + 0.5;
        }
        p.teleportTo(destino, x, y, z, p.getYRot(), 0f);
        PacketDistributor.sendToPlayer(p, new RedCuentos.Fundido(0, 10, 30, "El amuleto de la hoguera se rompió"));
        destino.playSound(null, BlockPos.containing(x, y, z), Sonidos.HOGUERA_ACTIVAR.get(), SoundSource.PLAYERS, 0.8f, 1.1f);
    }

    /** Dónde están las hogueras del pueblo (para el amuleto). */
    public static final class Hogueras extends SavedData {
        private final List<Long> sitios = new ArrayList<>();

        public static Hogueras de(net.minecraft.server.MinecraftServer s) {
            return s.overworld().getDataStorage().computeIfAbsent(new SavedData.Factory<>(Hogueras::new, Hogueras::leer, null), "engrasacoins_hogueras");
        }

        private static Hogueras leer(CompoundTag t, net.minecraft.core.HolderLookup.Provider r) {
            Hogueras h = new Hogueras();
            for (Tag x : t.getList("sitios", Tag.TAG_LONG)) h.sitios.add(((LongTag) x).getAsLong());
            return h;
        }

        @Override public CompoundTag save(CompoundTag t, net.minecraft.core.HolderLookup.Provider r) {
            var l = new net.minecraft.nbt.ListTag();
            for (long s : sitios) l.add(LongTag.valueOf(s));
            t.put("sitios", l);
            return t;
        }

        public void poner(BlockPos p) { if (!sitios.contains(p.asLong())) { sitios.add(p.asLong()); setDirty(); } }
        public void quitar(BlockPos p) { if (sitios.remove(Long.valueOf(p.asLong()))) setDirty(); }

        public BlockPos masCerca(BlockPos a) {
            BlockPos mejor = null;
            for (long s : sitios) { BlockPos b = BlockPos.of(s); if (mejor == null || b.distSqr(a) < mejor.distSqr(a)) mejor = b; }
            return mejor;
        }
    }
}
