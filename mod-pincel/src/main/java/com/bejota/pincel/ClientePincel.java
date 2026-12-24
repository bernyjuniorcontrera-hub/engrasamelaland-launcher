package com.bejota.pincel;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import com.bejota.pincel.nucleo.Casillas;
import com.bejota.pincel.nucleo.GeneradorCaminos;
import com.bejota.pincel.nucleo.GeneradorCasas;
import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.client.settings.KeyConflictContext;
import net.neoforged.neoforge.client.settings.KeyModifier;
import net.neoforged.neoforge.network.PacketDistributor;
import org.lwjgl.glfw.GLFW;

/**
 * Lado del cliente del pincel, como el editor de VoxelDreamer: la casilla bajo la mira (hasta 96 bloques)
 * se marca con un contorno blanco si se puede pintar y rojo si no; el clic derecho la pinta, sube un piso,
 * borra o pone el tejado según la herramienta. En modo camino se marcan puntos y se ve el trazado antes de
 * construirlo con Enter.
 */
@EventBusSubscriber(modid = PincelMedieval.MODID, value = Dist.CLIENT)
public final class ClientePincel {
    private ClientePincel() {}

    private static final String CATEGORIA = "key.categories.pincelmedieval";
    static final KeyMapping MENU = new KeyMapping("key.pincelmedieval.menu", KeyConflictContext.IN_GAME, InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_V, CATEGORIA);
    static final KeyMapping PUERTA = new KeyMapping("key.pincelmedieval.puerta", KeyConflictContext.IN_GAME, InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_R, CATEGORIA);
    static final KeyMapping CONSTRUIR = new KeyMapping("key.pincelmedieval.construir", KeyConflictContext.IN_GAME, InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_ENTER, CATEGORIA);
    static final KeyMapping DESHACER = new KeyMapping("key.pincelmedieval.deshacer", KeyConflictContext.IN_GAME, KeyModifier.CONTROL, InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_Z, CATEGORIA);

    @EventBusSubscriber(modid = PincelMedieval.MODID, value = Dist.CLIENT, bus = EventBusSubscriber.Bus.MOD)
    public static final class Registro {
        private Registro() {}

        @SubscribeEvent
        static void teclas(RegisterKeyMappingsEvent e) {
            e.register(MENU);
            e.register(PUERTA);
            e.register(CONSTRUIR);
            e.register(DESHACER);
        }
    }

    private static final double ALCANCE = 96;
    private static final int L = Casillas.LADO;

    /** Lo que hay bajo la mira y lo que haría un clic. */
    private record Objetivo(int mx, int mz, int base, boolean valido, int casa, List<AABB> cajas, String texto) {
    }

    private static Objetivo objetivo;
    private static final List<BlockPos> puntos = new ArrayList<>();
    private static BlockPos puntoMira;
    private static long semillaCamino = System.nanoTime();
    private static List<GeneradorCaminos.Columna> previaCamino = List.of();
    private static String claveCamino = "";
    private static int espera;

    private static ItemStack pincel(Minecraft mc) {
        if (mc.player == null) return ItemStack.EMPTY;
        ItemStack s = mc.player.getMainHandItem();
        return s.is(PincelMedieval.PINCEL.get()) ? s : ItemStack.EMPTY;
    }

    private static int dirIndice(Direction d) {
        return switch (d) {
            case NORTH -> 0;
            case EAST -> 1;
            case SOUTH -> 2;
            default -> 3;
        };
    }

    // ----------------------------------------------------------------------------------- cada tick
    @SubscribeEvent
    static void tick(ClientTickEvent.Post e) {
        Minecraft mc = Minecraft.getInstance();
        if (espera > 0) espera--;
        ItemStack stack = pincel(mc);
        if (stack.isEmpty() || mc.level == null || mc.screen != null) {
            objetivo = null;
            puntoMira = null;
            return;
        }
        Modo modo = ItemPincel.modo(stack);
        while (MENU.consumeClick()) AccesoCliente.abrirMenu(stack);
        while (DESHACER.consumeClick()) PacketDistributor.sendToServer(new Paquetes.AccionCasa(Paquetes.AccionCasa.DESHACER, 0, 0));
        while (PUERTA.consumeClick()) {
            if (objetivo != null && objetivo.casa >= 0) PacketDistributor.sendToServer(new Paquetes.AccionCasa(Paquetes.AccionCasa.PUERTA, objetivo.casa, 0));
        }
        while (CONSTRUIR.consumeClick()) {
            if (modo == Modo.CAMINO && puntos.size() >= 2) {
                PacketDistributor.sendToServer(new Paquetes.ConstruirCamino(new ArrayList<>(puntos), ItemPincel.estilo(stack).ordinal(), semillaCamino));
                puntos.clear();
                semillaCamino = System.nanoTime();
            }
        }

        HitResult hit = mc.player.pick(ALCANCE, 1f, false);
        if (!(hit instanceof BlockHitResult bh) || hit.getType() != HitResult.Type.BLOCK) {
            objetivo = null;
            puntoMira = null;
            mc.gui.setOverlayMessage(Component.literal(modo.nombre + " · Clic derecho al aire o V: menú"), false);
            return;
        }
        if (modo == Modo.CAMINO) {
            objetivo = null;
            puntoMira = bh.getBlockPos();
            actualizarCamino(mc.level, ItemPincel.estilo(stack));
            mc.gui.setOverlayMessage(Component.literal("Camino · " + puntos.size() + " puntos · Clic derecho: punto · Clic izq.: quitar · Enter: construir · Ctrl+Z: deshacer"), false);
            return;
        }
        puntoMira = null;
        objetivo = calcular(mc.level, bh, modo, ItemPincel.tejado(stack));
        if (objetivo != null) mc.gui.setOverlayMessage(Component.literal(objetivo.texto), false);
    }

    private static AABB caja(int mx, int mz, int y0, int y1) {
        return new AABB(mx * L, y0, mz * L, mx * L + L, y1, mz * L + L);
    }

    private static Objetivo calcular(Level level, BlockHitResult bh, Modo modo, GeneradorCasas.Tejado tejado) {
        BlockPos pos = bh.getBlockPos();
        Direction cara = bh.getDirection();
        int mx = Casillas.casilla(pos.getX()), mz = Casillas.casilla(pos.getZ());
        int casa = PlanosCliente.casaDe(mx, mz);
        int alto = GeneradorCasas.ALTO_PISO;

        if (modo == Modo.BORRADOR) {
            if (casa < 0) return new Objetivo(mx, mz, 0, false, -1, List.of(), "Borrar · apunta a algo hecho con el pincel");
            Paquetes.CasaInfo info = PlanosCliente.casas().get(casa);
            int[] v = PlanosCliente.casilla(casa, mx, mz);
            int y0 = v[1] == Casillas.EDIFICIO ? info.base() + (v[0] - 1) * alto : info.base();
            int y1 = v[1] == Casillas.EDIFICIO ? info.base() + v[0] * alto : info.base() + (v[1] == Casillas.MARQUESINA ? 6 : 2);
            return new Objetivo(mx, mz, info.base(), false, casa, List.of(caja(mx, mz, y0, y1)), "Borrar · Clic derecho: quitar " + (v[1] == Casillas.EDIFICIO && v[0] > 1 ? "el piso de arriba" : "esta casilla"));
        }
        if (modo == Modo.TEJADO) {
            if (casa < 0) return new Objetivo(mx, mz, 0, false, -1, List.of(), "Tejado · apunta a una casa");
            Paquetes.CasaInfo info = PlanosCliente.casas().get(casa);
            List<AABB> cajas = new ArrayList<>();
            for (Map.Entry<Long, int[]> c : info.casillas().entrySet()) {
                int[] v = c.getValue();
                int y1 = v[1] == Casillas.EDIFICIO ? info.base() + v[0] * alto : info.base() + 2;
                cajas.add(caja(GeneradorCasas.cx(c.getKey()), GeneradorCasas.cz(c.getKey()), info.base(), y1));
            }
            return new Objetivo(mx, mz, info.base(), true, casa, cajas, "Tejado · Clic derecho: " + (tejado == GeneradorCasas.Tejado.AZAR ? "otro estilo al azar" : "tejado de " + tejado.nombre.toLowerCase()) + " · R: girar la puerta");
        }

        int tipo = modo == Modo.PORCHE ? Casillas.PORCHE : modo == Modo.MARQUESINA ? Casillas.MARQUESINA : Casillas.EDIFICIO;
        String nombre = modo.nombre;
        if (casa >= 0) {
            Paquetes.CasaInfo info = PlanosCliente.casas().get(casa);
            int[] v = PlanosCliente.casilla(casa, mx, mz);
            int top = info.base() + (v[1] == Casillas.EDIFICIO ? v[0] * alto : 1);
            boolean enTejado = pos.getY() >= top - 1;
            if (tipo == Casillas.EDIFICIO && v[1] == Casillas.EDIFICIO && enTejado) {
                boolean ok = v[0] < GeneradorCasas.MAX_PISOS;
                return new Objetivo(mx, mz, info.base(), ok, casa, List.of(caja(mx, mz, top, top + alto)),
                        ok ? "Edificio · Clic derecho: subir a " + (v[0] + 1) + " pisos" : "Edificio · ya tiene el máximo de pisos");
            }
            if (tipo == Casillas.EDIFICIO && v[1] != Casillas.EDIFICIO) {
                return new Objetivo(mx, mz, info.base(), true, casa, List.of(caja(mx, mz, info.base(), info.base() + alto)), "Edificio · Clic derecho: convertir en edificio");
            }
            if (cara.getAxis().isHorizontal()) {
                // apuntando a una pared: la casilla de al lado
                int nx = mx + cara.getStepX(), nz = mz + cara.getStepZ();
                if (PlanosCliente.casaDe(nx, nz) < 0) return nueva(level, nx, nz, tipo, nombre);
            }
            return new Objetivo(mx, mz, info.base(), false, casa, List.of(caja(mx, mz, info.base(), top)), nombre + " · aquí no se puede");
        }
        return nueva(level, mx, mz, tipo, nombre);
    }

    /** Casilla nueva en el suelo: a la altura de la casa vecina o del terreno. */
    private static Objetivo nueva(Level level, int mx, int mz, int tipo, String nombre) {
        int base = Integer.MIN_VALUE;
        for (int d = 0; d < 4; d++) {
            int v = PlanosCliente.casaDe(mx + GeneradorCasas.DX[d], mz + GeneradorCasas.DZ[d]);
            if (v >= 0) { base = PlanosCliente.casas().get(v).base(); break; }
        }
        boolean junto = base != Integer.MIN_VALUE;
        if (!junto) base = Terreno.baseCasa(level, mx * L, mz * L, mx * L + L - 1, mz * L + L - 1);
        int y1 = base + (tipo == Casillas.EDIFICIO ? GeneradorCasas.ALTO_PISO : tipo == Casillas.MARQUESINA ? 6 : 2);
        String texto = nombre + " · Clic derecho: " + (junto ? "añadir a la casa" : "casa nueva") + " · V: menú · Ctrl+Z: deshacer";
        return new Objetivo(mx, mz, base, true, -1, List.of(caja(mx, mz, base, y1)), texto);
    }

    private static void actualizarCamino(Level level, GeneradorCaminos.Estilo estilo) {
        List<BlockPos> pts = new ArrayList<>(puntos);
        if (puntoMira != null) pts.add(puntoMira);
        String clave = pts + "|" + estilo + "|" + semillaCamino;
        if (clave.equals(claveCamino)) return;
        claveCamino = clave;
        if (pts.size() < 2) {
            previaCamino = List.of();
            return;
        }
        List<int[]> xz = new ArrayList<>();
        for (BlockPos b : pts) xz.add(new int[]{b.getX(), b.getZ()});
        previaCamino = GeneradorCaminos.generar(xz, estilo, (x, z) -> Terreno.superficie(level, x, z), semillaCamino).columnas;
    }

    // ----------------------------------------------------------------------------------- clics
    @SubscribeEvent
    static void clic(InputEvent.InteractionKeyMappingTriggered e) {
        Minecraft mc = Minecraft.getInstance();
        ItemStack stack = pincel(mc);
        if (stack.isEmpty() || e.isPickBlock()) return;
        e.setCanceled(true);
        e.setSwingHand(false);
        if (espera > 0) return;
        espera = 5;
        Modo modo = ItemPincel.modo(stack);
        if (e.isAttack()) {
            if (modo == Modo.CAMINO && !puntos.isEmpty()) puntos.remove(puntos.size() - 1);
            return;
        }
        if (!e.isUseItem()) return;
        if (modo == Modo.CAMINO) {
            if (puntoMira == null) AccesoCliente.abrirMenu(stack);
            else if (puntos.size() < Caminos.MAX_PUNTOS) puntos.add(puntoMira);
            return;
        }
        Objetivo o = objetivo;
        if (o == null) {
            AccesoCliente.abrirMenu(stack);
            return;
        }
        switch (modo) {
            case BORRADOR -> { if (o.casa >= 0) PacketDistributor.sendToServer(new Paquetes.AccionCasa(Paquetes.AccionCasa.BORRAR, o.mx, o.mz)); }
            case TEJADO -> { if (o.casa >= 0) PacketDistributor.sendToServer(new Paquetes.AccionCasa(Paquetes.AccionCasa.TEJADO, o.casa, ItemPincel.tejado(stack).ordinal())); }
            default -> {
                if (!o.valido) return;
                int tipo = modo == Modo.PORCHE ? Casillas.PORCHE : modo == Modo.MARQUESINA ? Casillas.MARQUESINA : Casillas.EDIFICIO;
                int puerta = dirIndice(mc.player.getDirection().getOpposite());
                PacketDistributor.sendToServer(new Paquetes.PintarCasilla(o.mx, o.mz, tipo, o.base, puerta));
            }
        }
    }

    // ----------------------------------------------------------------------------------- dibujo
    @SubscribeEvent
    static void dibujar(RenderLevelStageEvent e) {
        if (e.getStage() != RenderLevelStageEvent.Stage.AFTER_TRANSLUCENT_BLOCKS) return;
        Minecraft mc = Minecraft.getInstance();
        if (pincel(mc).isEmpty()) return;
        Objetivo o = objetivo;
        boolean camino = puntoMira != null || !puntos.isEmpty();
        if (o == null && !camino) return;
        Vec3 cam = e.getCamera().getPosition();
        PoseStack ps = e.getPoseStack();
        ps.pushPose();
        ps.translate(-cam.x, -cam.y, -cam.z);
        MultiBufferSource.BufferSource buf = mc.renderBuffers().bufferSource();

        VertexConsumer relleno = buf.getBuffer(RenderType.debugFilledBox());
        if (o != null) {
            float r = 1f, g = o.valido ? 1f : 0.3f, b = o.valido ? 1f : 0.3f;
            if (ItemPincel.modo(pincel(mc)) == Modo.TEJADO) { r = 1f; g = 0.85f; b = 0.4f; }
            for (AABB c : o.cajas) LevelRenderer.addChainedFilledBoxVertices(ps, relleno, c.minX, c.minY, c.minZ, c.maxX, c.maxY, c.maxZ, r, g, b, 0.12f);
        }
        if (camino) {
            for (GeneradorCaminos.Columna c : previaCamino) {
                LevelRenderer.addChainedFilledBoxVertices(ps, relleno, c.x(), c.y() + 1.0, c.z(), c.x() + 1, c.y() + 1.06, c.z() + 1, 1f, 1f, 1f, 0.35f);
            }
        }
        buf.endBatch(RenderType.debugFilledBox());

        VertexConsumer lineas = buf.getBuffer(RenderType.lines());
        if (o != null) {
            float r = 1f, g = o.valido ? 1f : 0.3f, b = o.valido ? 1f : 0.3f;
            if (ItemPincel.modo(pincel(mc)) == Modo.TEJADO) { r = 1f; g = 0.85f; b = 0.4f; }
            for (AABB c : o.cajas) {
                LevelRenderer.renderLineBox(ps, lineas, c, r, g, b, 1f);
                LevelRenderer.renderLineBox(ps, lineas, c.inflate(0.03), r, g, b, 0.6f);
            }
        }
        if (camino) {
            List<BlockPos> pts = new ArrayList<>(puntos);
            if (puntoMira != null) pts.add(puntoMira);
            for (int i = 0; i < pts.size(); i++) {
                BlockPos p = pts.get(i);
                boolean provisional = i == pts.size() - 1 && puntoMira != null;
                LevelRenderer.renderLineBox(ps, lineas, new AABB(p.getX(), p.getY() + 1, p.getZ(), p.getX() + 1, p.getY() + 2, p.getZ() + 1),
                        1f, provisional ? 0.85f : 1f, provisional ? 0.4f : 1f, 1f);
            }
        }
        buf.endBatch(RenderType.lines());
        ps.popPose();
    }
}
