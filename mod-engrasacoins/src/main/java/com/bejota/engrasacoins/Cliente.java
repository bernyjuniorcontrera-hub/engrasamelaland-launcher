package com.bejota.engrasacoins;

import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;

@EventBusSubscriber(modid = EngrasaCoins.MODID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class Cliente {
    private Cliente() {}

    /** El cielo de los cuentos: estrellas y auroras del color del cuento sobre la niebla. */
    @SubscribeEvent
    public static void cielos(net.neoforged.neoforge.client.event.RegisterDimensionSpecialEffectsEvent e) {
        e.register(ResourceLocation.fromNamespaceAndPath(EngrasaCoins.MODID, "cuento"), new CieloCuento());
    }

    @SubscribeEvent
    public static void capasHud(RegisterGuiLayersEvent event) {
        event.registerAboveAll(ResourceLocation.fromNamespaceAndPath(EngrasaCoins.MODID, "contador_monedas"),
                HudMonedas::dibujar);
        event.registerAboveAll(ResourceLocation.fromNamespaceAndPath(EngrasaCoins.MODID, "hud_cuentos"), HudCuentos::dibujar);
        event.registerBelowAll(ResourceLocation.fromNamespaceAndPath(EngrasaCoins.MODID, "waypoints"), Marcas::dibujar);
        event.registerBelow(net.neoforged.neoforge.client.gui.VanillaGuiLayers.CHAT, ResourceLocation.fromNamespaceAndPath(EngrasaCoins.MODID, "subtitulos_cuento"), Subtitulos::dibujar);
        event.registerBelow(net.neoforged.neoforge.client.gui.VanillaGuiLayers.CHAT, ResourceLocation.fromNamespaceAndPath(EngrasaCoins.MODID, "titulo_zona"), TituloZona::dibujar);
        event.registerAboveAll(ResourceLocation.fromNamespaceAndPath(EngrasaCoins.MODID, "fundido_cuento"), ClienteCuentos::dibujar);
        event.registerBelow(net.neoforged.neoforge.client.gui.VanillaGuiLayers.CHAT, ResourceLocation.fromNamespaceAndPath(EngrasaCoins.MODID, "aviso_hoguera"), HudEngrasa::avisoHoguera);
    }

    /** Eventos del juego en el cliente: cada tick mira si cambiaron tus monedas. */
    @EventBusSubscriber(modid = EngrasaCoins.MODID, value = Dist.CLIENT)
    public static final class Juego {
        private Juego() {}

        @SubscribeEvent
        static void tick(net.neoforged.neoforge.client.event.ClientTickEvent.Post e) {
            HudMonedas.tick();
            Marcas.tick();
            MarcadorAtril.tick();
            HudEngrasa.tick();
            ClienteCuentos.tick();
        }

        /** Monedero: fuera el texto de la bolsa de Treasure2, y lo que lleva dentro. */
        /** Con los ojos cerrados, la pantalla de "Cargando terreno" no se ve: solo negro y el título del cuento. */
        @SubscribeEvent
        static void taparCarga(net.neoforged.neoforge.client.event.ScreenEvent.Render.Pre e) {
            if (e.getScreen() instanceof net.minecraft.client.gui.screens.ReceivingLevelScreen && ClienteCuentos.activo()) {
                ClienteCuentos.dibujarNegro(e.getGuiGraphics());
                e.setCanceled(true);
            }
        }

        /** Los párpados también por encima de otras pantallas. */
        @SubscribeEvent
        static void ojosSobrePantallas(net.neoforged.neoforge.client.event.ScreenEvent.Render.Post e) {
            if (!(e.getScreen() instanceof ClienteCuentos.Libro)) ClienteCuentos.dibujar(e.getGuiGraphics(), net.minecraft.client.Minecraft.getInstance().getTimer());
        }

        /** La barra de objetos y lo que va encima (vida, hambre, experiencia...) un poco más arriba del borde. */
        static final java.util.Set<net.minecraft.resources.ResourceLocation> ABAJO = java.util.Set.of(
                net.neoforged.neoforge.client.gui.VanillaGuiLayers.HOTBAR, net.neoforged.neoforge.client.gui.VanillaGuiLayers.PLAYER_HEALTH,
                net.neoforged.neoforge.client.gui.VanillaGuiLayers.ARMOR_LEVEL, net.neoforged.neoforge.client.gui.VanillaGuiLayers.FOOD_LEVEL,
                net.neoforged.neoforge.client.gui.VanillaGuiLayers.VEHICLE_HEALTH, net.neoforged.neoforge.client.gui.VanillaGuiLayers.AIR_LEVEL,
                net.neoforged.neoforge.client.gui.VanillaGuiLayers.EXPERIENCE_BAR, net.neoforged.neoforge.client.gui.VanillaGuiLayers.EXPERIENCE_LEVEL,
                net.neoforged.neoforge.client.gui.VanillaGuiLayers.JUMP_METER, net.neoforged.neoforge.client.gui.VanillaGuiLayers.SELECTED_ITEM_NAME);
        static final int SUBIR = 3;

        @SubscribeEvent(priority = net.neoforged.bus.api.EventPriority.HIGHEST)
        static void subirAntes(net.neoforged.neoforge.client.event.RenderGuiLayerEvent.Pre e) {
            if (ABAJO.contains(e.getName())) { e.getGuiGraphics().pose().pushPose(); e.getGuiGraphics().pose().translate(0, -SUBIR, 0); }
        }

        /** Si alguien tapó la capa no llega el Post: se deshace aquí. */
        @SubscribeEvent(priority = net.neoforged.bus.api.EventPriority.LOWEST, receiveCanceled = true)
        static void subirTapada(net.neoforged.neoforge.client.event.RenderGuiLayerEvent.Pre e) {
            if (e.isCanceled() && ABAJO.contains(e.getName())) e.getGuiGraphics().pose().popPose();
        }

        @SubscribeEvent
        static void subirDespues(net.neoforged.neoforge.client.event.RenderGuiLayerEvent.Post e) {
            if (ABAJO.contains(e.getName())) e.getGuiGraphics().pose().popPose();
        }

        /** HUD propio: vida, hambre y experiencia con números. */
        @SubscribeEvent(priority = net.neoforged.bus.api.EventPriority.LOW)
        static void hudPropio(net.neoforged.neoforge.client.event.RenderGuiLayerEvent.Pre e) {
            HudEngrasa.antesDeCapa(e);
            if (e.isCanceled()) return;
            if (e.getName().equals(net.neoforged.neoforge.client.gui.VanillaGuiLayers.HOTBAR)) HudCuentos.barra(e.getGuiGraphics());
            else if (e.getName().equals(net.neoforged.neoforge.client.gui.VanillaGuiLayers.BOSS_OVERLAY)) HudCuentos.finJefes = 0;
        }

        /** La brújula se pone debajo de las barras de los jefes. */
        @SubscribeEvent(priority = net.neoforged.bus.api.EventPriority.LOWEST)
        static void barraDeJefe(net.neoforged.neoforge.client.event.CustomizeGuiOverlayEvent.BossEventProgress e) {
            HudCuentos.finJefes = Math.max(HudCuentos.finJefes, e.getY() + 5);
        }

        /** Con la cámara del ritual solo se ven las frases y los ojos: nada de barra, vida ni chat. */
        @SubscribeEvent
        static void soloFrases(net.neoforged.neoforge.client.event.RenderGuiLayerEvent.Pre e) {
            if (!ClienteCuentos.conCamara()) return;
            var n = e.getName();
            if (n.equals(net.neoforged.neoforge.client.gui.VanillaGuiLayers.TITLE) || n.getNamespace().equals(EngrasaCoins.MODID)) return;
            e.setCanceled(true);
        }

        /** Con la cámara del ritual no se ve tu propio nombre encima de la cabeza. */
        @SubscribeEvent
        static void sinNombrePropio(net.neoforged.neoforge.client.event.RenderNameTagEvent e) {
            var mc = net.minecraft.client.Minecraft.getInstance();
            if (ClienteCuentos.conCamara() && e.getEntity() == mc.player) e.setCanRender(net.neoforged.neoforge.common.util.TriState.FALSE);
        }

        /** Sentado junto a la hoguera o con los ojos cerrándose, no se ve la mano (deja ver el fuego y la historia). */
        @SubscribeEvent
        static void sinMano(net.neoforged.neoforge.client.event.RenderHandEvent e) {
            var mc = net.minecraft.client.Minecraft.getInstance();
            if (mc.player == null) return;
            boolean libro = mc.player.isUsingItem() && mc.player.getUseItem().is(Registro.LIBRO.get());   // el grimorio abriéndose en 3D
            if (libro) {
                e.setCanceled(true);
                Grimorio3D.pintar(e.getPoseStack(), e.getMultiBufferSource(), e.getPackedLight(), e.getPartialTick(), e.getHand());
                return;
            }
            if (mc.player.getVehicle() instanceof Asiento || ClienteCuentos.activo()) e.setCanceled(true);
        }

        @SubscribeEvent
        static void textoMonedero(net.neoforged.neoforge.event.entity.player.ItemTooltipEvent e) {
            if (!Bolsa.esBolsa(e.getItemStack())) return;
            e.getToolTip().removeIf(l -> l.getContents() instanceof net.minecraft.network.chat.contents.TranslatableContents tc && tc.getKey().startsWith("tooltip.treasure2.pouch")
                    || l.getSiblings().stream().anyMatch(c -> c.getContents() instanceof net.minecraft.network.chat.contents.TranslatableContents tc2 && tc2.getKey().startsWith("tooltip.treasure2.pouch")));
            var dentro = Bolsa.contenidoCompleto(e.getItemStack());
            int[] n = new int[3];
            for (var s : dentro) { int t = Monedas.tipo(s); if (t >= 0) n[t] += s.getCount(); }
            e.getToolTip().add(net.minecraft.network.chat.Component.translatable("tooltip.engrasacoins.monedero").withStyle(net.minecraft.ChatFormatting.GRAY));
            for (int t = 2; t >= 0; t--)
                e.getToolTip().add(net.minecraft.network.chat.Component.literal(Monedas.NOMBRES[t] + ": " + n[t] + "/" + Bolsa.LIMITE).withStyle(net.minecraft.ChatFormatting.WHITE));
        }

        @SubscribeEvent
        static void mundo(net.neoforged.neoforge.client.event.RenderLevelStageEvent e) {
            Marcas.capturar(e);
            MarcadorAtril.pintar(e);
            Anillos.pintar(e);
            Llamadas.pintar(e);
        }
    }

    /** El libro cambia de modelo mientras se abre en la mano. */
    @SubscribeEvent
    public static void propiedades(net.neoforged.fml.event.lifecycle.FMLClientSetupEvent e) {
        e.enqueueWork(() -> net.minecraft.client.renderer.item.ItemProperties.register(Registro.LIBRO.get(),
                net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(EngrasaCoins.MODID, "abriendo"),
                (s, nivel, ent, semilla) -> LibroCuentos.abriendo(s, ent)));
        e.enqueueWork(() -> net.minecraft.client.renderer.item.ItemProperties.register(Registro.LIBRO.get(),
                net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(EngrasaCoins.MODID, "tapa"),
                (s, nivel, ent, semilla) -> LibroCuentos.tapa(s)));
    }

    /** En primera persona el libro sube delante de la cara mientras se abre. */
    @SubscribeEvent
    public static void extensiones(net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent e) {
        e.registerItem(new net.neoforged.neoforge.client.extensions.common.IClientItemExtensions() {
            @Override
            public boolean applyForgeHandTransform(com.mojang.blaze3d.vertex.PoseStack ps, net.minecraft.client.player.LocalPlayer p,
                                                   net.minecraft.world.entity.HumanoidArm brazo, net.minecraft.world.item.ItemStack s,
                                                   float pt, float equip, float swing) {
                if (!p.isUsingItem() || p.getUseItem() != s) return false;
                float k = Math.min(1f, (LibroCuentos.ABRIR - p.getUseItemRemainingTicks() + pt) / 6f);
                k = k * k * (3 - 2 * k);
                int lado = brazo == net.minecraft.world.entity.HumanoidArm.RIGHT ? 1 : -1;
                // de la mano a delante de la cara, de frente (deshace el giro normal de los objetos en la mano)
                ps.translate(lado * (0.56f - 0.42f * k), -0.52f + 0.24f * k, -0.72f - 0.3f * k);
                ps.mulPose(com.mojang.math.Axis.ZP.rotationDegrees(lado * -25f * k));
                ps.mulPose(com.mojang.math.Axis.YP.rotationDegrees(lado * 90f * k));
                ps.mulPose(com.mojang.math.Axis.XP.rotationDegrees(-10f * k));
                float e = 1f - 0.3f * k;
                ps.scale(e, e, e);
                return true;
            }
        }, Registro.LIBRO.get());
    }

    /** El fuego del cuento es el fuego de alma de Minecraft recoloreado hacia #3283a8 (centro claro, cuerpo azul). */
    @SubscribeEvent
    public static void colores(net.neoforged.neoforge.client.event.RegisterColorHandlersEvent.Block e) {
        e.register((estado, nivel, pos, tinte) -> tinte == 0 ? 0x78AAD7 : -1, Registro.HOGUERA.get(), Registro.ATRIL.get());
    }

    @SubscribeEvent
    public static void particulas(net.neoforged.neoforge.client.event.RegisterParticleProvidersEvent e) {
        ClienteParticulas.proveedores(e);
    }

    @SubscribeEvent
    public static void renderers(net.neoforged.neoforge.client.event.EntityRenderersEvent.RegisterRenderers e) {
        e.registerEntityRenderer(Registro.ASIENTO.get(), net.minecraft.client.renderer.entity.NoopRenderer::new);
    }

    @SubscribeEvent
    public static void pantallas(RegisterMenuScreensEvent event) {
        event.register(Registro.MENU_BANCO.get(), PantallaBanco::new);
        event.register(Registro.MENU_MONEDERO.get(), PantallaMonedero::new);
    }
}
