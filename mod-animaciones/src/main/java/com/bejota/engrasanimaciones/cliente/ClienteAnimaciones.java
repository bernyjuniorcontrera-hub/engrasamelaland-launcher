package com.bejota.engrasanimaciones.cliente;

import com.bejota.engrasanimaciones.Biblioteca;
import com.bejota.engrasanimaciones.EngrasaAnimaciones;
import com.bejota.engrasanimaciones.Estado;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.resources.PlayerSkin;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.loading.FMLPaths;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterClientCommandsEvent;
import net.neoforged.neoforge.client.event.RegisterClientReloadListenersEvent;

import java.io.InputStreamReader;
import java.lang.reflect.Field;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;

/**
 * Lado del cliente: cambia el modelo de los jugadores por {@link ModeloAnimado}
 * y carga las animaciones. Orden de carga (el último gana):
 *   1) las del mod (assets/engrasanimaciones/animaciones)
 *   2) paquetes de recursos con esa misma carpeta
 *   3) .minecraft/morpher/animations  (igual que Morpher)
 *   4) .minecraft/config/engrasanimaciones
 */
@EventBusSubscriber(modid = EngrasaAnimaciones.MODID, value = Dist.CLIENT, bus = EventBusSubscriber.Bus.MOD)
public final class ClienteAnimaciones {
    private ClienteAnimaciones() {}

    @SubscribeEvent
    static void mallas(EntityRenderersEvent.RegisterLayerDefinitions e) {
        e.registerLayerDefinition(Malla.ANCHO, () -> Malla.crear(false));
        e.registerLayerDefinition(Malla.FINO, () -> Malla.crear(true));
    }

    @SubscribeEvent
    static void capas(EntityRenderersEvent.AddLayers e) {
        for (PlayerSkin.Model tipo : e.getSkins()) {
            var r = e.getSkin(tipo);
            if (!(r instanceof LivingEntityRenderer<?, ?> lr)) continue;
            boolean fino = tipo == PlayerSkin.Model.SLIM;
            var modelo = new ModeloAnimado<>(e.getContext().bakeLayer(fino ? Malla.FINO : Malla.ANCHO), fino);
            try {
                cambiarModelo(lr, modelo);
                EngrasaAnimaciones.LOG.info("Animaciones: modelo animado puesto para skins {}", tipo.id());
            } catch (Exception ex) {
                EngrasaAnimaciones.LOG.error("Animaciones: no pude cambiar el modelo del jugador", ex);
            }
        }
    }

    private static void cambiarModelo(LivingEntityRenderer<?, ?> r, EntityModel<?> m) throws Exception {
        for (Field f : LivingEntityRenderer.class.getDeclaredFields()) {
            if (EntityModel.class.isAssignableFrom(f.getType())) {
                f.setAccessible(true);
                f.set(r, m);
                return;
            }
        }
        throw new IllegalStateException("campo del modelo no encontrado");
    }

    @SubscribeEvent
    static void recarga(RegisterClientReloadListenersEvent e) {
        e.registerReloadListener((ResourceManagerReloadListener) ClienteAnimaciones::cargar);
    }

    static void cargar(ResourceManager rm) {
        Biblioteca b = new Biblioteca();
        var archivos = rm.listResources("animaciones", id -> id.getNamespace().equals(EngrasaAnimaciones.MODID) && id.getPath().endsWith(".json"));
        for (var e : archivos.entrySet()) {
            ResourceLocation id = e.getKey();
            String n = id.getPath().substring(id.getPath().lastIndexOf('/') + 1);
            String conj = n.replace(".animation.json", "").replace(".json", "");
            try (var r = new InputStreamReader(e.getValue().open(), StandardCharsets.UTF_8)) {
                b.leer(conj, r);
            } catch (Exception ex) {
                EngrasaAnimaciones.LOG.warn("Animaciones: no pude leer {}: {}", id, ex.toString());
            }
        }
        Path juego = FMLPaths.GAMEDIR.get();
        b.leerCarpeta(juego.resolve("morpher").resolve("animations"));
        b.leerCarpeta(FMLPaths.CONFIGDIR.get().resolve(EngrasaAnimaciones.MODID));
        Biblioteca.ACTUAL = b;
        EngrasaAnimaciones.LOG.info("Animaciones: conjuntos cargados {}", b.nombres());
    }

    /** Eventos del juego (no del mod): comandos del cliente y limpiar al salir del server. */
    @EventBusSubscriber(modid = EngrasaAnimaciones.MODID, value = Dist.CLIENT)
    public static final class Juego {
        private Juego() {}

        @SubscribeEvent
        static void comandos(RegisterClientCommandsEvent e) {
            e.getDispatcher().register(Commands.literal("animacionengrasa-recargar").executes(c -> {
                cargar(Minecraft.getInstance().getResourceManager());
                c.getSource().sendSuccess(() -> Component.literal("Animaciones recargadas: " + Biblioteca.ACTUAL.nombres()), false);
                return 1;
            }));
        }

        @SubscribeEvent
        static void salir(ClientPlayerNetworkEvent.LoggingOut e) {
            Estado.limpiar();
        }
    }
}
