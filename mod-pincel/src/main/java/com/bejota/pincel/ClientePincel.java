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
import net.neoforged.neoforge.client.event.RenderFrameEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.client.settings.KeyConflictContext;
import net.neoforged.neoforge.client.settings.KeyModifier;
import net.neoforged.neoforge.network.PacketDistributor;
import org.lwjgl.glfw.GLFW;

/**
 * Lado del cliente del pincel, como el editor de VoxelDreamer: la casilla bajo la mira (o bajo el ratón en el
 * modo construcción) se marca con un contorno blanco si se puede pintar y rojo si no; el clic la pinta, sube
 * un piso, borra o pone el tejado según la herramienta. En modo camino se marcan puntos y se ve el trazado.
 */
@EventBusSubscriber(modid = PincelMedieval.MODID, value = Dist.CLIENT)
public final class ClientePincel {
    private ClientePincel() {}

    private static final String CATEGORIA = "key.categories.pincelmedieval";
    static final KeyMapping MENU = new KeyMapping("key.pincelmedieval.menu", KeyConflictContext.IN_GAME, InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_V, CATEGORIA);
    static final KeyMapping EDITOR = new KeyMapping("key.pincelmedieval.editor", KeyConflictContext.IN_GAME, InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_B, CATEGORIA);
    static final KeyMapping PUERTA = new KeyMapping("key.pincelmedieval.puerta", KeyConflictContext.IN_GAME, InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_R, CATEGORIA);
    static final KeyMapping CONSTRUIR = new KeyMapping("key.pincelmedieval.construir", KeyConflictContext.IN_GAME, InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_ENTER, CATEGORIA);
    static final KeyMapping DESHACER = new KeyMapping("key.pincelmedieval.deshacer", KeyConflictContext.IN_GAME, KeyModifier.CONTROL, InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_Z, CATEGORIA);

    @EventBusSubscriber(modid = PincelMedieval.MODID, value = Dist.CLIENT, bus = EventBusSubscriber.Bus.MOD)
    public static final class Registro {
        private Registro() {}

        @SubscribeEvent
        static void teclas(RegisterKeyMappingsEvent e) {
            e.register(MENU);
            e.register(EDITOR);
            e.register(PUERTA);
            e.register(CONSTRUIR);
            e.register(DESHACER);
        }
    }

    static final double ALCANCE = 160;
    private static final int L = Casillas.LADO;

    // ------------------------------------------------------------------ lo elegido (herramienta, tejado, camino)
    static Modo modo = Modo.CASA;
    static GeneradorCasas.Tejado tejado = GeneradorCasas.Tejado.AZAR;
    static GeneradorCaminos.Estilo estilo = GeneradorCaminos.Estilo.AZAR;
    private static ItemStack ultimoPincel = ItemStack.EMPTY;

    /** Cambia la selección y, si el jugador lleva el pincel, la guarda en el ítem (para el tooltip). */
    static void elegir(Modo m, GeneradorCasas.Tejado t, GeneradorCaminos.Estilo e) {
        if (m != modo && m != Modo.CAMINO) puntos.clear();
        modo = m;
        tejado = t;
        estilo = e;
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null && mc.player.getMainHandItem().is(PincelMedieval.PINCEL.get())) {
            PacketDistributor.sendToServer(new Seleccion(m.ordinal(), t.ordinal(), e.ordinal(), Seleccion.NADA));
        }
    }

    // ------------------------------------------------------------------ lo que hay bajo la mira o el ratón
    /** Lo que hay bajo la mira y lo que haría un clic. */
    record Objetivo(int mx, int mz, int base, boolean valido, int casa, List<AABB> cajas, String texto) {
    }

    static Objetivo objetivo;
    static final List<BlockPos> puntos = new ArrayList<>();
    static BlockPos puntoMira;
    private static long semillaCamino = System.nanoTime();
    private static List<GeneradorCaminos.Columna> previaCamino = List.of();
    private static String claveCamino = "";
    private static int espera;

    private static boolean llevaPincel(Minecraft mc) {
        return mc.player != null && mc.player.getMainHandItem().is(PincelMedieval.PINCEL.get());
    }

    /** ¿Se dibuja el contorno? Con el pincel en la mano o dentro del modo construcción. */
    static boolean activo(Minecraft mc) {
        return EditorPincel.abierto() || (llevaPincel(mc) && mc.screen == null);
    }

    private static int dirIndice(Direction d) {
        return switch (d) {
            case NORTH -> 0;
            case EAST -> 1;
            case SOUTH -> 2;
            default -> 3;
        };
    }

    /** Calcula el objetivo para un rayo que dio en un bloque (o null si no dio en nada). */
    static void apuntar(Level level, HitResult hit) {
        if (!(hit instanceof BlockHitResult bh) || hit.getType() != HitResult.Type.BLOCK) {
            objetivo = null;
            puntoMira = null;
            if (modo == Modo.CAMINO) actualizarCamino(level);
            return;
        }
        if (modo == Modo.CAMINO) {
            objetivo = null;
            puntoMira = bh.getBlockPos();
            actualizarCamino(level);
            return;
        }
        puntoMira = null;
        objetivo = calcular(level, bh, modo, tejado);
    }

    static String textoAyuda() {
        if (modo == Modo.CAMINO) return "Camino · " + puntos.size() + " puntos · Clic: punto · Retroceso/clic izq.: quitar · Enter: construir";
        return objetivo != null ? objetivo.texto : modo.nombre + " · " + modo.ayuda;
    }

    // ------------------------------------------------------------------ acciones (las usan el modo normal y el editor)
    /** La acción principal de la herramienta sobre lo apuntado. Devuelve false si no había nada que hacer. */
    static boolean usar() {
        Minecraft mc = Minecraft.getInstance();
        if (modo == Modo.CAMINO) {
            if (puntoMira == null) return false;
            if (puntos.size() < Caminos.MAX_PUNTOS) puntos.add(puntoMira);
            return true;
        }
        Objetivo o = objetivo;
        if (o == null) return false;
        switch (modo) {
            case BORRADOR -> { if (o.casa >= 0) PacketDistributor.sendToServer(new Paquetes.AccionCasa(Paquetes.AccionCasa.BORRAR, o.mx, o.mz)); }
            case TEJADO -> { if (o.casa >= 0) PacketDistributor.sendToServer(new Paquetes.AccionCasa(Paquetes.AccionCasa.TEJADO, o.casa, tejado.ordinal())); }
            default -> {
                if (!o.valido) return true;
                int tipo = modo == Modo.PORCHE ? Casillas.PORCHE : modo == Modo.MARQUESINA ? Casillas.MARQUESINA : Casillas.EDIFICIO;
                // la puerta mira hacia quien construye (o hacia la cámara en el modo construcción)
                Vec3 desde = mc.gameRenderer.getMainCamera().getPosition();
                double dx = desde.x - (o.mx * L + L / 2.0), dz = desde.z - (o.mz * L + L / 2.0);
                int puerta = Math.abs(dx) > Math.abs(dz) ? (dx > 0 ? 1 : 3) : (dz > 0 ? 2 : 0);
                PacketDistributor.sendToServer(new Paquetes.PintarCasilla(o.mx, o.mz, tipo, o.base, puerta, tejado.ordinal()));
            }
        }
        return true;
    }

    static void quitarPunto() {
        if (!puntos.isEmpty()) puntos.remove(puntos.size() - 1);
    }

    static void construirCamino() {
        if (puntos.size() < 2) return;
        PacketDistributor.sendToServer(new Paquetes.ConstruirCamino(new ArrayList<>(puntos), estilo.ordinal(), semillaCamino));
        puntos.clear();
        semillaCamino = System.nanoTime();
    }

    static void deshacer() {
        PacketDistributor.sendToServer(new Paquetes.AccionCasa(Paquetes.AccionCasa.DESHACER, 0, 0));
    }

    static void girarPuerta() {
        if (objetivo != null && objetivo.casa >= 0) PacketDistributor.sendToServer(new Paquetes.AccionCasa(Paquetes.AccionCasa.PUERTA, objetivo.casa, 0));
    }

    // ----------------------------------------------------------------------------------- cada tick
    @SubscribeEvent
    static void tick(ClientTickEvent.Post e) {
        Minecraft mc = Minecraft.getInstance();
        if (espera > 0) espera--;
        if (mc.player == null || mc.level == null) return;
        ItemStack mano = mc.player.getMainHandItem();
        if (mano.is(PincelMedieval.PINCEL.get()) && mano != ultimoPincel) {
            // al tomar el pincel, partir de lo que tiene guardado
            ultimoPincel = mano;
            modo = ItemPincel.modo(mano);
            tejado = ItemPincel.tejado(mano);
            estilo = ItemPincel.estilo(mano);
        }
        if (mc.screen == null) {
            while (EDITOR.consumeClick()) EditorPincel.abrir();
        }
        if (EditorPincel.abierto() || mc.screen != null) return;
        if (!llevaPincel(mc)) {
            objetivo = null;
            puntoMira = null;
            return;
        }
        while (MENU.consumeClick()) MenuPincel.abrir();
        while (DESHACER.consumeClick()) deshacer();
        while (PUERTA.consumeClick()) girarPuerta();
        while (CONSTRUIR.consumeClick()) if (modo == Modo.CAMINO) construirCamino();

        HitResult hit = mc.player.pick(ALCANCE, 1f, false);
        apuntar(mc.level, hit);
        String extra = hit.getType() == HitResult.Type.BLOCK ? "" : " · Clic derecho al aire o V: menú · B: modo construcción";
        mc.gui.setOverlayMessage(Component.literal(textoAyuda() + extra), false);
    }

    @SubscribeEvent
    static void marco(RenderFrameEvent.Pre e) {
        EditorPincel.moverCamara(e.getPartialTick().getGameTimeDeltaPartialTick(true));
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
            return new Objetivo(mx, mz, info.base(), false, casa, List.of(caja(mx, mz, y0, y1)), "Borrar · Clic: quitar " + (v[1] == Casillas.EDIFICIO && v[0] > 1 ? "el piso de arriba" : "esta casilla") + " · Ctrl+Z: deshacer");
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
            return new Objetivo(mx, mz, info.base(), true, casa, cajas, "Tejado · Clic: " + (tejado == GeneradorCasas.Tejado.AZAR ? "otro estilo al azar" : "tejado de " + tejado.nombre.toLowerCase()) + " · R: girar la puerta");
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
                        ok ? "Edificio · Clic: subir a " + (v[0] + 1) + " pisos" : "Edificio · ya tiene el máximo de pisos");
            }
            if (tipo == Casillas.EDIFICIO && v[1] != Casillas.EDIFICIO) {
                return new Objetivo(mx, mz, info.base(), true, casa, List.of(caja(mx, mz, info.base(), info.base() + alto)), "Edificio · Clic: convertir en edificio");
            }
            if (cara.getAxis().isHorizontal()) {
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
        String texto = nombre + " · Clic: " + (junto ? "añadir a la casa" : "casa nueva") + " · Ctrl+Z: deshacer";
        return new Objetivo(mx, mz, base, true, -1, List.of(caja(mx, mz, base, y1)), texto);
    }

    private static void actualizarCamino(Level level) {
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

    // ----------------------------------------------------------------------------------- clics con la mira
    @SubscribeEvent
    static void clic(InputEvent.InteractionKeyMappingTriggered e) {
        Minecraft mc = Minecraft.getInstance();
        if (!llevaPincel(mc) || e.isPickBlock() || mc.screen != null) return;
        e.setCanceled(true);
        e.setSwingHand(false);
        if (espera > 0) return;
        espera = 5;
        if (e.isAttack()) {
            if (modo == Modo.CAMINO) quitarPunto();
            return;
        }
        if (e.isUseItem() && !usar()) MenuPincel.abrir();
    }

    // ----------------------------------------------------------------------------------- dibujo
    @SubscribeEvent
    static void dibujar(RenderLevelStageEvent e) {
        if (e.getStage() != RenderLevelStageEvent.Stage.AFTER_TRANSLUCENT_BLOCKS) return;
        Minecraft mc = Minecraft.getInstance();
        if (!activo(mc)) return;
        Objetivo o = objetivo;
        boolean camino = modo == Modo.CAMINO && (puntoMira != null || !puntos.isEmpty());
        if (o == null && !camino) return;
        Vec3 cam = e.getCamera().getPosition();
        PoseStack ps = e.getPoseStack();
        ps.pushPose();
        ps.translate(-cam.x, -cam.y, -cam.z);
        MultiBufferSource.BufferSource buf = mc.renderBuffers().bufferSource();
        float r = 1f, g = 1f, b = 1f;
        if (o != null && !o.valido && modo != Modo.TEJADO) { g = 0.3f; b = 0.3f; }
        if (modo == Modo.TEJADO) { g = 0.85f; b = 0.4f; }

        VertexConsumer relleno = buf.getBuffer(RenderType.debugFilledBox());
        if (o != null) for (AABB c : o.cajas) LevelRenderer.addChainedFilledBoxVertices(ps, relleno, c.minX, c.minY, c.minZ, c.maxX, c.maxY, c.maxZ, r, g, b, 0.14f);
        if (camino) for (GeneradorCaminos.Columna c : previaCamino) {
            LevelRenderer.addChainedFilledBoxVertices(ps, relleno, c.x(), c.y() + 1.0, c.z(), c.x() + 1, c.y() + 1.06, c.z() + 1, 1f, 1f, 1f, 0.35f);
        }
        buf.endBatch(RenderType.debugFilledBox());

        VertexConsumer lineas = buf.getBuffer(RenderType.lines());
        if (o != null) for (AABB c : o.cajas) {
            LevelRenderer.renderLineBox(ps, lineas, c, r, g, b, 1f);
            LevelRenderer.renderLineBox(ps, lineas, c.inflate(0.03), r, g, b, 0.6f);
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
