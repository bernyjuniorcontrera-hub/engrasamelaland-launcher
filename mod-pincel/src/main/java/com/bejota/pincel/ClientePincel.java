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
    static final KeyMapping EDITOR = new KeyMapping("key.pincelmedieval.editor", KeyConflictContext.IN_GAME, InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_B, CATEGORIA);
    static final KeyMapping NOCLIP = new KeyMapping("key.pincelmedieval.noclip", KeyConflictContext.IN_GAME, InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_N, CATEGORIA);
    /** Vuelo rápido para vigilar las construcciones: cambia la velocidad de vuelo (x1, x3, x6, x10). */
    static final KeyMapping VOLAR = new KeyMapping("key.pincelmedieval.volar", KeyConflictContext.IN_GAME, InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_V, CATEGORIA);
    private static final float[] VELOCIDADES = {1f, 3f, 6f, 10f};
    private static int velocidad = 0;
    static final KeyMapping BORRAR = new KeyMapping("key.pincelmedieval.borrar", KeyConflictContext.IN_GAME, InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_X, CATEGORIA);
    static final KeyMapping PUERTA = new KeyMapping("key.pincelmedieval.puerta", KeyConflictContext.IN_GAME, InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_R, CATEGORIA);
    static final KeyMapping CONSTRUIR = new KeyMapping("key.pincelmedieval.construir", KeyConflictContext.IN_GAME, InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_ENTER, CATEGORIA);
    static final KeyMapping ESTILO = new KeyMapping("key.pincelmedieval.estilo", KeyConflictContext.IN_GAME, InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_T, CATEGORIA);
    static final KeyMapping REHACER = new KeyMapping("key.pincelmedieval.rehacer", KeyConflictContext.IN_GAME, KeyModifier.CONTROL, InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_Y, CATEGORIA);
    static final KeyMapping COPIAR = new KeyMapping("key.pincelmedieval.copiar", KeyConflictContext.IN_GAME, KeyModifier.CONTROL, InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_C, CATEGORIA);
    static final KeyMapping PEGAR = new KeyMapping("key.pincelmedieval.pegar", KeyConflictContext.IN_GAME, KeyModifier.CONTROL, InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_V, CATEGORIA);
    static final KeyMapping DESHACER = new KeyMapping("key.pincelmedieval.deshacer", KeyConflictContext.IN_GAME, KeyModifier.CONTROL, InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_Z, CATEGORIA);

    @EventBusSubscriber(modid = PincelMedieval.MODID, value = Dist.CLIENT, bus = EventBusSubscriber.Bus.MOD)
    public static final class Registro {
        private Registro() {}

        @SubscribeEvent
        static void teclas(RegisterKeyMappingsEvent e) {
            e.register(ESTILO);
            e.register(REHACER);
            e.register(COPIAR);
            e.register(PEGAR);
            e.register(EDITOR);
            e.register(NOCLIP);
            e.register(VOLAR);
            e.register(BORRAR);
            e.register(PUERTA);
            e.register(CONSTRUIR);
            e.register(DESHACER);
        }
    }

    static final double ALCANCE = 160;
    private static final int L = Casillas.LADO;

    // ------------------------------------------------------------------ lo elegido (herramienta, tejado, camino)
    static Modo modo = Modo.DECORAR;
    static GeneradorCasas.Tejado tejado = GeneradorCasas.Tejado.AZAR;
    static GeneradorCaminos.Estilo estilo = GeneradorCaminos.Estilo.AZAR;
    static int radio = 8;
    /** Giro elegido con R para el próximo edificio (-1: la puerta mira hacia quien construye). */
    static int giro = -1;
    static GeneradorCasas.TipoEdificio edificio = GeneradorCasas.TipoEdificio.AZAR;
    /** Semilla de la próxima casa nueva (o del próximo «Al azar»): la vista previa y el servidor usan la misma. */
    static long semillaNueva = new java.util.Random().nextLong();
    /** Decorar: pieza elegida, su giro (R) y la semilla de la próxima. */
    static com.bejota.pincel.nucleo.Piezas.Pieza pieza = com.bejota.pincel.nucleo.Piezas.Pieza.POZO;
    /** Construir: plantilla elegida (índice en Plantillas.todas()). */
    static int plantilla = 0;

    static com.bejota.pincel.nucleo.Plantillas.Plantilla plantillaActual() {
        var l = com.bejota.pincel.nucleo.Plantillas.todas();
        return l.get(Math.floorMod(plantilla, l.size()));
    }
    static int giroPieza = 0;
    static long semillaPieza = new java.util.Random().nextLong();
    /** Muralla: estilo del trazado. Aldea: tamaño y semilla. */
    static com.bejota.pincel.nucleo.Trazados.Estilo trazado = com.bejota.pincel.nucleo.Trazados.Estilo.MURALLA;
    static com.bejota.pincel.nucleo.PlanAldea.Tamano tamano = com.bejota.pincel.nucleo.PlanAldea.Tamano.MEDIANA;
    static long semillaAldea = new java.util.Random().nextLong();
    private static String claveAldea = "";
    static boolean aldeaMuralla = false;
    static long semillaZona = new java.util.Random().nextLong();
    /** Casa copiada (Ctrl+C): sus datos y sus casillas relativas. */
    private static Paquetes.CasaInfo copiada;
    private static Map<Long, int[]> copiadaRel;
    /** Último bloque bajo la mira o el ratón (para copiar y pegar). */
    private static BlockPos ultimoBloque;
    private static com.bejota.pincel.nucleo.PlanPueblo.Plan planPueblo;
    static com.bejota.pincel.nucleo.PlanPueblo.Plan planPueblo() { return modo == Modo.ALDEA ? planPueblo : null; }

    /** Cambia la selección y, si el jugador lleva el pincel, la guarda en el ítem (para el tooltip). */
    static void elegir(Modo m, GeneradorCasas.Tejado t, GeneradorCaminos.Estilo e) {
        if (m != modo) puntos.clear();
        clavePrevia = "";
        claveCamino = "";
        previa = List.of();
        modo = m;
        tejado = t;
        estilo = e;
        Minecraft mc = Minecraft.getInstance();
    }

    // ------------------------------------------------------------------ lo que hay bajo la mira o el ratón
    /** Lo que hay bajo la mira y lo que haría un clic. */
    record Objetivo(int mx, int mz, int base, boolean valido, int casa, List<AABB> cajas, String texto) {
    }

    static Objetivo objetivo;
    static final List<BlockPos> puntos = new ArrayList<>();
    static BlockPos puntoMira;
    private static long semillaCamino = System.nanoTime();
    private static List<Fantasmas.Fantasma> previa = List.of();
    private static String clavePrevia = "";
    private static List<BlockPos> previaLimpieza = List.of();
    static BlockPos centroLimpieza;
    private static String claveCamino = "";
    private static int espera;

    private static boolean llevaPincel(Minecraft mc) {
        return false; // ya no hay ítem: todo se hace en el modo construcción (B)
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
            centroLimpieza = null;
            previa = List.of();
            previaLimpieza = List.of();
            clavePrevia = "";
            if (modo.porPuntos()) actualizarCamino(level);
            return;
        }
        if (modo.porPuntos()) {
            objetivo = null;
            puntoMira = bh.getBlockPos();
            actualizarCamino(level);
            return;
        }
        puntoMira = null;
        ultimoBloque = bh.getBlockPos();
        objetivo = calcular(level, bh, modo, tejado);
        centroLimpieza = modo == Modo.BORRADOR && borrarNaturaleza ? bh.getBlockPos() : null;
        actualizarPrevia(level);
    }

    /** Hacia dónde mira la puerta de una casa nueva: hacia quien construye (o hacia la cámara). */
    private static int puertaHacia(int mx, int mz) {
        if (giro >= 0) return giro;
        Vec3 desde = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition();
        double dx = desde.x - (mx * L + L / 2.0), dz = desde.z - (mz * L + L / 2.0);
        return Math.abs(dx) > Math.abs(dz) ? (dx > 0 ? 1 : 3) : (dz > 0 ? 2 : 0);
    }

    private static int tipoActual() {
        return modo == Modo.PORCHE ? Casillas.PORCHE : modo == Modo.MARQUESINA ? Casillas.MARQUESINA : Casillas.EDIFICIO;
    }

    /** Vista previa 3D: cómo quedará la casa (o el tejado) si se hace clic, o qué va a quitar el eliminador. */
    private static void actualizarPrevia(Level level) {
        // con una casa copiada y Ctrl pulsado: se ve dónde quedaría al pegarla (Ctrl+V)
        if (copiada != null && net.minecraft.client.gui.screens.Screen.hasControlDown() && ultimoBloque != null) {
            int mx = Casillas.casilla(ultimoBloque.getX()), mz = Casillas.casilla(ultimoBloque.getZ());
            int giro = Math.floorMod(puertaHacia(mx, mz) - copiada.puerta(), 4);
            String clave = "P" + mx + "," + mz + ":" + giro + ":" + copiada.semilla();
            if (clave.equals(clavePrevia)) return;
            clavePrevia = clave;
            Map<Long, int[]> cs = new java.util.LinkedHashMap<>();
            int x0 = Integer.MAX_VALUE, z0 = Integer.MAX_VALUE, x1 = Integer.MIN_VALUE, z1 = Integer.MIN_VALUE;
            for (Map.Entry<Long, int[]> e : copiadaRel.entrySet()) {
                int rx = GeneradorCasas.cx(e.getKey()), rz = GeneradorCasas.cz(e.getKey());
                for (int g = 0; g < giro; g++) { int t = rx; rx = -rz; rz = t; }
                cs.put(GeneradorCasas.clave(mx + rx, mz + rz), e.getValue());
                x0 = Math.min(x0, (mx + rx) * L); z0 = Math.min(z0, (mz + rz) * L);
                x1 = Math.max(x1, (mx + rx) * L + L - 1); z1 = Math.max(z1, (mz + rz) * L + L - 1);
            }
            int base = Terreno.baseCasa(level, x0, z0, x1, z1);
            GeneradorCasas.Tejado t = GeneradorCasas.Tejado.values()[Math.floorMod(copiada.tejado(), GeneradorCasas.Tejado.values().length)];
            GeneradorCasas.TipoEdificio te = GeneradorCasas.TipoEdificio.values()[Math.floorMod(copiada.edificio(), GeneradorCasas.TipoEdificio.values().length)];
            previa = Fantasmas.de(level, GeneradorCasas.generar(Casillas.plano(cs, base, Math.floorMod(copiada.puerta() + giro, 4), copiada.semilla(), t, te)).bloques);
            return;
        }
        Objetivo o = objetivo;
        if (modo == Modo.BORRADOR && borrarNaturaleza) {
            previa = List.of();
            String clave = "L" + centroLimpieza + radio;
            if (clave.equals(clavePrevia)) return;
            clavePrevia = clave;
            previaLimpieza = centroLimpieza == null ? List.of() : Limpieza.zona(level, centroLimpieza, radio, ClientePincel::protegida);
            return;
        }
        previaLimpieza = List.of();
        if (modo == Modo.DECORAR) {
            if (o == null || !o.valido) { previa = List.of(); clavePrevia = ""; return; }
            String clave = "D" + o.mx + "," + o.mz + ":" + o.base + ":" + plantilla + ":" + giroPieza;
            if (clave.equals(clavePrevia)) return;
            clavePrevia = clave;
            var pl = plantillaActual();
            int w = pl.anchoGirado(giroPieza), l = pl.largoGirado(giroPieza);
            previa = Fantasmas.de(level, com.bejota.pincel.nucleo.Plantillas.generar(pl, o.mx - w / 2, o.base, o.mz - l / 2, giroPieza));
            return;
        }
        if (modo == Modo.ALDEA || modo == Modo.TERRENO) { previa = List.of(); clavePrevia = ""; return; }
        if (modo == Modo.BOSQUE) {
            if (o == null || !o.valido) { previa = List.of(); clavePrevia = ""; return; }
            String clave = "B" + o.mx + "," + o.mz + ":" + radio + ":" + semillaZona;
            if (clave.equals(clavePrevia)) return;
            clavePrevia = clave;
            java.util.Set<Long> cs = new java.util.HashSet<>();
            for (Paquetes.CasaInfo c : PlanosCliente.casas().values()) cs.addAll(c.casillas().keySet());
            List<com.bejota.pincel.nucleo.Bloque> todo = new ArrayList<>();
            for (List<com.bejota.pincel.nucleo.Bloque> a : Zonas.bosque(level, new BlockPos(o.mx, o.base, o.mz), radio, semillaZona, cs)) todo.addAll(a.subList(1, a.size()));
            previa = Fantasmas.de(level, todo);
            return;
        }
        if (o == null || modo == Modo.BORRADOR || (!o.valido && modo != Modo.TEJADO)) {
            previa = List.of();
            clavePrevia = "";
            return;
        }
        int puerta = puertaHacia(o.mx, o.mz);
        String clave = modo + ":" + o.mx + "," + o.mz + ":" + o.base + ":" + PlanosCliente.version() + ":" + tejado + ":" + edificio + ":" + semillaNueva + ":" + (o.casa < 0 ? puerta : -1);
        if (clave.equals(clavePrevia)) return;
        clavePrevia = clave;
        Map<Long, int[]> casillas = new java.util.LinkedHashMap<>();
        int base = o.base, pu = puerta;
        long semilla = semillaNueva;
        GeneradorCasas.Tejado te = tejado;
        GeneradorCasas.TipoEdificio tipoEd = edificio;
        long k = GeneradorCasas.clave(o.mx, o.mz);
        if (modo == Modo.TEJADO) {
            Paquetes.CasaInfo c = PlanosCliente.casas().get(o.casa);
            if (c == null) { previa = List.of(); return; }
            for (Map.Entry<Long, int[]> e : c.casillas().entrySet()) casillas.put(e.getKey(), e.getValue().clone());
            base = c.base(); pu = c.puerta();
            semilla = tejado == GeneradorCasas.Tejado.AZAR || edificio == GeneradorCasas.TipoEdificio.AZAR ? semillaNueva : c.semilla();
            tipoEd = edificio;
        } else if (o.casa >= 0) {
            // subir un piso o convertir en edificio
            Paquetes.CasaInfo c = PlanosCliente.casas().get(o.casa);
            for (Map.Entry<Long, int[]> e : c.casillas().entrySet()) casillas.put(e.getKey(), e.getValue().clone());
            int[] v = casillas.get(k);
            if (v[1] == Casillas.EDIFICIO) v[0]++; else { v[0] = 1; v[1] = Casillas.EDIFICIO; }
            base = c.base(); pu = c.puerta(); semilla = c.semilla();
            te = GeneradorCasas.Tejado.values()[Math.floorMod(c.tejado(), GeneradorCasas.Tejado.values().length)];
            tipoEd = GeneradorCasas.TipoEdificio.values()[Math.floorMod(c.edificio(), GeneradorCasas.TipoEdificio.values().length)];
        } else {
            // casilla nueva: se junta con las casas vecinas, como hará el servidor
            boolean primera = true;
            for (int d = 0; d < 4; d++) {
                int v = PlanosCliente.casaDe(o.mx + GeneradorCasas.DX[d], o.mz + GeneradorCasas.DZ[d]);
                if (v < 0) continue;
                Paquetes.CasaInfo c = PlanosCliente.casas().get(v);
                for (Map.Entry<Long, int[]> e : c.casillas().entrySet()) casillas.putIfAbsent(e.getKey(), e.getValue().clone());
                if (primera) {
                    primera = false;
                    base = c.base(); pu = c.puerta(); semilla = c.semilla();
                    te = GeneradorCasas.Tejado.values()[Math.floorMod(c.tejado(), GeneradorCasas.Tejado.values().length)];
                    tipoEd = GeneradorCasas.TipoEdificio.values()[Math.floorMod(c.edificio(), GeneradorCasas.TipoEdificio.values().length)];
                }
            }
            casillas.put(k, new int[]{1, tipoActual()});
        }
        GeneradorCasas.Resultado r = GeneradorCasas.generar(Casillas.plano(casillas, base, pu, semilla, te, tipoEd));
        List<com.bejota.pincel.nucleo.Bloque> todo = new ArrayList<>(r.bloques);
        // y su entorno (huerto, leña, terraza...), como lo pondrá el servidor
        for (GeneradorCasas.Entorno en : r.entorno) {
            int[] h = en.huella();
            boolean pisa = false;
            for (int mx = Casillas.casilla(h[0] - 1); mx <= Casillas.casilla(h[2] + 1) && !pisa; mx++)
                for (int mz = Casillas.casilla(h[1] - 1); mz <= Casillas.casilla(h[3] + 1) && !pisa; mz++)
                    if (!casillas.containsKey(GeneradorCasas.clave(mx, mz)) && PlanosCliente.casaDe(mx, mz) >= 0) pisa = true;
            if (pisa) continue;
            todo.addAll(com.bejota.pincel.nucleo.Piezas.generar(en.pieza(), en.x(), Terreno.superficie(level, en.x(), en.z()) + 1, en.z(), en.giro(), en.semilla()));
        }
        previa = Fantasmas.de(level, todo);
    }

    /** Columnas que el eliminador no toca (casas del pincel y un bloque alrededor). */
    private static boolean protegida(int x, int z) {
        for (int ox = -1; ox <= 1; ox++) for (int oz = -1; oz <= 1; oz++) {
            if (PlanosCliente.casaDe(Casillas.casilla(x + ox), Casillas.casilla(z + oz)) >= 0) return true;
        }
        return false;
    }

    /** Sitios de los NPC (se recalculan cuando cambian las casas). */
    private static List<GeneradorCasas.Npc> npcs = List.of();
    private static int versionNpcs = -1;

    private static List<GeneradorCasas.Npc> npcs() {
        if (versionNpcs != PlanosCliente.version()) {
            versionNpcs = PlanosCliente.version();
            npcs = Npcs.deCliente();
        }
        return npcs;
    }

    /** El NPC junto al bloque apuntado (para decir de quién es el sitio). */
    private static GeneradorCasas.Npc npcCerca() {
        BlockPos b = ultimoBloque;
        if (b == null) return null;
        for (GeneradorCasas.Npc n : npcs()) if (Math.abs(n.x() - b.getX()) <= 1 && Math.abs(n.z() - b.getZ()) <= 1 && Math.abs(n.y() - b.getY()) <= 2) return n;
        return null;
    }

    static String textoAyuda() {
        GeneradorCasas.Npc cerca = npcCerca();
        if (cerca != null && (modo == Modo.CASA || modo == Modo.TEJADO)) return "Sitio del NPC: " + cerca.oficio() + " · mira al " + new String[]{"norte", "este", "sur", "oeste"}[Math.floorMod(cerca.mira(), 4)];
        if (modo == Modo.CAMINO) return "Camino · " + puntos.size() + " puntos · Clic: punto · Retroceso/clic izq.: quitar · Enter: construir";
        if (modo == Modo.TRAZADO) return trazado.nombre + " · " + puntos.size() + " puntos · Clic: punto · Retroceso/clic izq.: quitar · Enter: construir";
        if (modo == Modo.BORRADOR && borrarNaturaleza) return "Borrar · círculo de " + radio + " · " + previaLimpieza.size() + " bloques de maleza y árboles · Clic: quitar · Ctrl+Z: deshacer";
        return objetivo != null ? objetivo.texto : modo.nombre + " · " + modo.ayuda;
    }

    // ------------------------------------------------------------------ acciones (las usan el modo normal y el editor)
    /** La acción principal de la herramienta sobre lo apuntado. Devuelve false si no había nada que hacer. */
    static boolean usar() {
        Minecraft mc = Minecraft.getInstance();
        if (modo == Modo.DECORAR) {
            Objetivo o = objetivo;
            if (o == null || !o.valido) return o != null;
            PacketDistributor.sendToServer(new Paquetes.PonerPieza(new BlockPos(o.mx, o.base, o.mz), plantilla, giroPieza, semillaPieza));
            semillaPieza = new java.util.Random().nextLong();
            clavePrevia = "";
            return true;
        }
        if (modo == Modo.TERRENO || modo == Modo.BOSQUE) {
            Objetivo o = objetivo;
            if (o == null || !o.valido) return o != null;
            PacketDistributor.sendToServer(new Paquetes.Zona(modo == Modo.TERRENO ? Zonas.ALLANAR : Zonas.BOSQUE, new BlockPos(o.mx, o.base, o.mz), radio, semillaZona));
            semillaZona = new java.util.Random().nextLong();
            clavePrevia = "";
            return true;
        }
        if (modo == Modo.ALDEA) {
            Objetivo o = objetivo;
            if (o == null || !o.valido) return o != null;
            if (CargadorPueblo.activo()) {
                Minecraft.getInstance().gui.setOverlayMessage(Component.literal("Ya se está construyendo un pueblo: espera a que termine"), false);
                return true;
            }
            CargadorPueblo.empezarLocal();
            PacketDistributor.sendToServer(new Paquetes.CrearAldea(new BlockPos(o.mx, o.base, o.mz), 0, 0, 0, semillaAldea, 0));
            semillaAldea = new java.util.Random().nextLong();
            claveAldea = "";
            return true;
        }
        if (modo.porPuntos()) {
            if (puntoMira == null) return false;
            if (puntos.size() < Caminos.MAX_PUNTOS) puntos.add(puntoMira);
            return true;
        }
        if (modo == Modo.BORRADOR && borrarNaturaleza) {
            if (centroLimpieza == null) return false;
            PacketDistributor.sendToServer(new Paquetes.Limpiar(centroLimpieza, radio));
            clavePrevia = "";
            return true;
        }
        Objetivo o = objetivo;
        if (o == null) return false;
        switch (modo) {
            case BORRADOR -> {
                if (caminoApuntado >= 0) PacketDistributor.sendToServer(new Paquetes.AccionCasa(Paquetes.AccionCasa.BORRAR_CAMINO, caminoApuntado, 0, 0));
                else if (o.casa >= 0) PacketDistributor.sendToServer(new Paquetes.AccionCasa(Paquetes.AccionCasa.BORRAR, o.mx, o.mz, 0));
            }
            case TEJADO -> {
                if (o.casa >= 0) PacketDistributor.sendToServer(new Paquetes.AccionCasa(Paquetes.AccionCasa.TEJADO, o.casa, tejado.ordinal() + edificio.ordinal() * 100, semillaNueva));
                semillaNueva = new java.util.Random().nextLong();
            }
            default -> {
                if (!o.valido) return true;
                PacketDistributor.sendToServer(new Paquetes.PintarCasilla(o.mx, o.mz, tipoActual(), o.base, puertaHacia(o.mx, o.mz), tejado.ordinal(), semillaNueva, edificio.ordinal()));
                if (o.casa < 0) semillaNueva = new java.util.Random().nextLong();
            }
        }
        return true;
    }

    static void quitarPunto() {
        if (!puntos.isEmpty()) puntos.remove(puntos.size() - 1);
    }

    static void construirCamino() {
        if (puntos.size() < 2) return;
        if (modo == Modo.TRAZADO) PacketDistributor.sendToServer(new Paquetes.ConstruirTrazado(new ArrayList<>(puntos), trazado.ordinal(), semillaCamino));
        else PacketDistributor.sendToServer(new Paquetes.ConstruirCamino(new ArrayList<>(puntos), estilo.ordinal(), semillaCamino));
        puntos.clear();
        semillaCamino = System.nanoTime();
    }

    /** N: atravesar bloques volando (y otra vez N para quitarlo). */
    static void alternarNoclip() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;
        boolean on = !Noclip.activo(mc.player.getUUID());
        if (on && !mc.player.isCreative()) {
            mc.gui.setOverlayMessage(Component.literal("El noclip es solo en creativo."), false);
            return;
        }
        Noclip.poner(mc.player.getUUID(), on);
        if (on) mc.player.getAbilities().flying = true;
        PacketDistributor.sendToServer(new Paquetes.AccionCasa(Paquetes.AccionCasa.NOCLIP, on ? 1 : 0, 0, 0));
    }

    /** Camino del pincel bajo la mira con la herramienta Borrar (-1 si no hay). */
    static int caminoApuntado = -1;
    /** Con Borrar, apuntando a la naturaleza (ni casa ni camino): quita maleza y árboles. */
    static boolean borrarNaturaleza;
    private static Modo antesDeBorrar = Modo.CASA;

    /** Botón Borrar: lo enciende o lo apaga (vuelve a la herramienta de antes). */
    static void alternarBorrar() {
        if (modo == Modo.BORRADOR) elegir(antesDeBorrar, tejado, estilo);
        else { antesDeBorrar = modo; elegir(Modo.BORRADOR, tejado, estilo); }
    }

    private static Modo antesDeEstilo = Modo.CASA;

    /** Botón Estilo (T): aplicar el tipo y el tejado elegidos a una casa ya hecha; otra vez T para volver. */
    static void alternarEstilo() {
        if (modo == Modo.TEJADO) elegir(antesDeEstilo, tejado, estilo);
        else { antesDeEstilo = modo == Modo.BORRADOR ? Modo.CASA : modo; elegir(Modo.TEJADO, tejado, estilo); }
    }

    static void rehacer() {
        PacketDistributor.sendToServer(new Paquetes.AccionCasa(Paquetes.AccionCasa.REHACER, 0, 0, 0));
    }

    /** Ctrl+C sobre una casa: la copia (casillas, tipo, tejado y semilla). */
    static void copiar() {
        Minecraft mc = Minecraft.getInstance();
        BlockPos b = ultimoBloque;
        int id = b == null ? -1 : PlanosCliente.casaDe(Casillas.casilla(b.getX()), Casillas.casilla(b.getZ()));
        if (id < 0) { mc.gui.setOverlayMessage(Component.literal("Apunta a una casa para copiarla."), false); return; }
        Paquetes.CasaInfo c = PlanosCliente.casas().get(id);
        int ox = Integer.MAX_VALUE, oz = Integer.MAX_VALUE;
        for (long k : c.casillas().keySet()) { ox = Math.min(ox, GeneradorCasas.cx(k)); oz = Math.min(oz, GeneradorCasas.cz(k)); }
        Map<Long, int[]> rel = new java.util.LinkedHashMap<>();
        for (Map.Entry<Long, int[]> e : c.casillas().entrySet()) rel.put(GeneradorCasas.clave(GeneradorCasas.cx(e.getKey()) - ox, GeneradorCasas.cz(e.getKey()) - oz), e.getValue().clone());
        copiada = c;
        copiadaRel = rel;
        mc.gui.setOverlayMessage(Component.literal("Casa copiada (" + rel.size() + " casillas). Ctrl+V para pegarla donde apuntes."), false);
    }

    /** Ctrl+V: pega la casa copiada en la casilla apuntada, con la puerta hacia ti. */
    static void pegar() {
        Minecraft mc = Minecraft.getInstance();
        BlockPos b = ultimoBloque;
        if (copiada == null) { mc.gui.setOverlayMessage(Component.literal("Primero copia una casa con Ctrl+C."), false); return; }
        if (b == null) return;
        int mx = Casillas.casilla(b.getX()), mz = Casillas.casilla(b.getZ());
        int giro = Math.floorMod(puertaHacia(mx, mz) - copiada.puerta(), 4);
        PacketDistributor.sendToServer(new Paquetes.PegarCasa(mx, mz, giro, copiada.puerta(), copiada.semilla(), copiada.tejado(), copiada.edificio(), copiadaRel));
    }

    static void deshacer() {
        PacketDistributor.sendToServer(new Paquetes.AccionCasa(Paquetes.AccionCasa.DESHACER, 0, 0, 0));
    }

    /** R: gira el edificio apuntado; si es una casilla nueva, gira el que se va a poner (se ve en la vista previa). */
    static void girarPuerta() {
        if (modo == Modo.DECORAR) {
            giroPieza = (giroPieza + 1) % 4;
            clavePrevia = "";
            Minecraft.getInstance().gui.setOverlayMessage(Component.literal(plantillaActual().nombre + " girado: mira al " + new String[]{"norte", "este", "sur", "oeste"}[giroPieza]), false);
            return;
        }
        if (modo == Modo.ALDEA) {
            semillaAldea = new java.util.Random().nextLong();
            claveAldea = "";
            Minecraft.getInstance().gui.setOverlayMessage(Component.literal("Otra distribución de la aldea"), false);
            return;
        }
        Objetivo o = objetivo;
        boolean nueva = o != null && o.casa < 0 && (modo == Modo.CASA || modo == Modo.PORCHE || modo == Modo.MARQUESINA);
        if (o != null && o.casa >= 0) {
            PacketDistributor.sendToServer(new Paquetes.AccionCasa(Paquetes.AccionCasa.PUERTA, o.casa, 0, 0));
        } else if (nueva || o == null) {
            int actual = o != null ? puertaHacia(o.mx, o.mz) : Math.max(giro, 0);
            giro = (actual + 1) % 4;
            clavePrevia = "";
            Minecraft.getInstance().gui.setOverlayMessage(Component.literal("Edificio girado: la puerta mira al " + new String[]{"norte", "este", "sur", "oeste"}[giro]), false);
        }
    }

    // ----------------------------------------------------------------------------------- cada tick
    @SubscribeEvent
    static void tick(ClientTickEvent.Post e) {
        Minecraft mc = Minecraft.getInstance();
        if (espera > 0) espera--;
        if (mc.player == null || mc.level == null) return;
        if (mc.screen == null) {
            while (EDITOR.consumeClick()) EditorPincel.abrir();
            while (NOCLIP.consumeClick()) alternarNoclip();
            while (VOLAR.consumeClick()) {
                velocidad = (velocidad + 1) % VELOCIDADES.length;
                mc.player.displayClientMessage(net.minecraft.network.chat.Component.literal(
                        velocidad == 0 ? "Vuelo normal" : "Vuelo rápido x" + (int) VELOCIDADES[velocidad] + " (V para cambiar)")
                        .withStyle(net.minecraft.ChatFormatting.GOLD), true);
            }
        }
        // vuelo rápido: solo cuando puedes volar (creativo o espectador)
        if (mc.player.getAbilities().mayfly) mc.player.getAbilities().setFlyingSpeed(0.05f * VELOCIDADES[velocidad]);
        if (EditorPincel.abierto() || mc.screen != null) return;
        if (!llevaPincel(mc)) {
            objetivo = null;
            puntoMira = null;
            return;
        }
        while (BORRAR.consumeClick()) alternarBorrar();
        while (ESTILO.consumeClick()) alternarEstilo();
        while (DESHACER.consumeClick()) deshacer();
        while (REHACER.consumeClick()) rehacer();
        while (COPIAR.consumeClick()) copiar();
        while (PEGAR.consumeClick()) pegar();
        while (PUERTA.consumeClick()) girarPuerta();
        while (CONSTRUIR.consumeClick()) if (modo.porPuntos()) construirCamino();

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

        caminoApuntado = -1;
        borrarNaturaleza = false;
        if (modo == Modo.DECORAR) {
            int x = pos.getX(), z = pos.getZ();
            int y = Terreno.superficie(level, x, z);
            var pl = plantillaActual();
            int w = pl.anchoGirado(giroPieza), l = pl.largoGirado(giroPieza);
            boolean ok = casa < 0;
            AABB caja = new AABB(x - w / 2, y + 1, z - l / 2, x - w / 2 + w, y + 1.05, z - l / 2 + l);
            return new Objetivo(x, z, y, ok, -1, List.of(caja), ok ? pl.nombre + " · " + w + "×" + l + " · Clic: poner · R: girar · Ctrl+Z: deshacer" : "Aquí no: encima de otra obra");
        }
        if (modo == Modo.TERRENO || modo == Modo.BOSQUE) {
            int x = pos.getX(), z = pos.getZ(), y = pos.getY();
            int rr = radio;
            AABB zona = new AABB(x - rr, y + 1, z - rr, x + rr + 1, y + 1.1, z + rr + 1);
            String t = modo == Modo.TERRENO ? "Allanar · círculo de " + rr + " a la altura " + y + " · Clic: allanar · Ctrl+Z: deshacer"
                    : "Bosque · círculo de " + rr + " · Clic: plantar · Borrar lo quita";
            return new Objetivo(x, z, y, true, -1, List.of(zona), t);
        }
        if (modo == Modo.ALDEA) {
            int x = pos.getX(), z = pos.getZ();
            String clave = (x >> 2) + "," + (z >> 2) + ":" + semillaAldea;
            if (!clave.equals(claveAldea)) {
                claveAldea = clave;
                planPueblo = com.bejota.pincel.nucleo.PlanPueblo.planificar(x, z, semillaAldea, Pueblo.mundo(level));
            }
            com.bejota.pincel.nucleo.PlanPueblo.Plan pl = planPueblo;
            List<AABB> cajas = new ArrayList<>();
            int y = Terreno.superficie(level, x, z);
            int rp = pl.radioPlaza();
            cajas.add(new AABB(pl.cx() - rp, y + 1, pl.cz() - rp, pl.cx() + rp + 1, y + 1.1, pl.cz() + rp + 1));
            int edificios = 0;
            // huellas planas en el suelo (no cajas altas): se ve dónde va cada cosa sin tapar la vista
            for (com.bejota.pincel.nucleo.PlanPueblo.Pieza e : pl.piezas()) {
                if (e.rol().startsWith("arbol")) continue;
                edificios++;
                int b0 = Terreno.superficie(level, e.cx(), e.cz());
                cajas.add(new AABB(e.x0(), b0 + 1, e.z0(), e.x1() + 1, b0 + 1.15, e.z1() + 1));
            }
            return new Objetivo(x, z, y, true, -1, cajas,
                    "Clic: construir el pueblo aquí (" + edificios + " construcciones) · R: otra distribución");
        }
        if (modo == Modo.BORRADOR) {
            int cam = PlanosCliente.caminoEn(pos.asLong());
            if (cam < 0) cam = PlanosCliente.caminoEn(pos.above().asLong());
            if (cam >= 0 && casa < 0) {
                caminoApuntado = cam;
                return new Objetivo(mx, mz, 0, false, -1, List.of(), "Borrar · Clic: quitar este camino (el suelo vuelve a como estaba) · Ctrl+Z: deshacer");
            }
            if (casa < 0) {
                // ni casa ni camino: el mismo botón quita la maleza y los árboles del círculo
                borrarNaturaleza = true;
                int r = ClientePincel.radio;
                AABB zona = new AABB(pos.getX() - r, pos.getY() + 1, pos.getZ() - r, pos.getX() + r + 1, pos.getY() + 1.1, pos.getZ() + r + 1);
                return new Objetivo(mx, mz, pos.getY(), true, -1, List.of(zona), "");
            }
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
            return new Objetivo(mx, mz, info.base(), true, casa, cajas, "Estilo · Clic: " + edificio.nombre.toLowerCase() + " con " + (tejado == GeneradorCasas.Tejado.AZAR ? "tejado al azar" : "tejado de " + tejado.nombre.toLowerCase()) + " · R: girar la puerta");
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
        String clave = pts + "|" + estilo + "|" + semillaCamino + "|" + modo + "|" + trazado;
        if (clave.equals(claveCamino)) return;
        claveCamino = clave;
        if (pts.size() < 2) {
            previa = List.of();
            return;
        }
        List<int[]> xz = new ArrayList<>();
        for (BlockPos b : pts) xz.add(new int[]{b.getX(), b.getZ()});
        if (modo == Modo.TRAZADO) {
            List<com.bejota.pincel.nucleo.Bloque> bl = new ArrayList<>();
            for (com.bejota.pincel.nucleo.Bloque b : com.bejota.pincel.nucleo.Trazados.generar(xz, trazado, com.bejota.pincel.nucleo.Trazados.Terreno.con((x, z) -> Terreno.superficie(level, x, z), (x, z) -> Caminos.esCamino(level, x, z)), semillaCamino))
                if (PlanosCliente.casaDe(Casillas.casilla(b.x()), Casillas.casilla(b.z())) < 0) bl.add(b);
            previa = Fantasmas.de(level, bl);
            return;
        }
        GeneradorCaminos.Resultado res = GeneradorCaminos.generar(xz, estilo, GeneradorCaminos.Terreno.con((x, z) -> Terreno.superficie(level, x, z),
                (x, z) -> PlanosCliente.casaDe(Casillas.casilla(x), Casillas.casilla(z)) < 0, (x, z) -> Caminos.esAgua(level, x, z)), semillaCamino);
        List<com.bejota.pincel.nucleo.Bloque> bl = new ArrayList<>();
        for (GeneradorCaminos.Columna c : res.columnas) {
            bl.add(new com.bejota.pincel.nucleo.Bloque(c.x(), c.y(), c.z(), c.estado()));
            if (c.losa() != null) bl.add(new com.bejota.pincel.nucleo.Bloque(c.x(), c.y() + 1, c.z(), c.losa()));
            if (c.pilar() != null) for (int y = c.y() - 1; y >= c.suelo() - 1; y--) bl.add(new com.bejota.pincel.nucleo.Bloque(c.x(), y, c.z(), c.pilar()));
        }
        for (GeneradorCaminos.Adorno a : res.adornos) bl.add(new com.bejota.pincel.nucleo.Bloque(a.x(), a.y(), a.z(), a.estado()));
        previa = Fantasmas.de(level, bl);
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
            if (modo.porPuntos()) quitarPunto();
            return;
        }
        if (e.isUseItem()) usar();
    }

    // ----------------------------------------------------------------------------------- dibujo
    @SubscribeEvent
    static void dibujar(RenderLevelStageEvent e) {
        if (e.getStage() != RenderLevelStageEvent.Stage.AFTER_TRANSLUCENT_BLOCKS) return;
        Minecraft mc = Minecraft.getInstance();
        if (!activo(mc)) return;
        Objetivo o = objetivo;
        boolean camino = modo.porPuntos() && (puntoMira != null || !puntos.isEmpty());
        if (o == null && !camino && previa.isEmpty() && caminoApuntado < 0 && npcs().isEmpty()) return;
        Vec3 cam = e.getCamera().getPosition();
        PoseStack ps = e.getPoseStack();
        ps.pushPose();
        ps.translate(-cam.x, -cam.y, -cam.z);
        MultiBufferSource.BufferSource buf = mc.renderBuffers().bufferSource();
        float r = 1f, g = 1f, b = 1f;
        if (o != null && !o.valido && modo != Modo.TEJADO) { g = 0.77f; b = 0.42f; } // ámbar, sin rojo
        if (modo == Modo.TEJADO) { g = 0.85f; b = 0.4f; }

        // vista previa 3D (bloques fantasma)
        if (mc.level != null && (modo.porPuntos() ? camino : true)) Fantasmas.dibujar(ps, buf, mc.level, previa, 150);

        VertexConsumer relleno = buf.getBuffer(RenderType.debugFilledBox());
        if (o != null && (previa.isEmpty() || modo == Modo.DECORAR) && !(modo == Modo.BORRADOR && borrarNaturaleza)) for (AABB c : o.cajas) LevelRenderer.addChainedFilledBoxVertices(ps, relleno, c.minX, c.minY, c.minZ, c.maxX, c.maxY, c.maxZ, r, g, b, 0.14f);
        if (modo == Modo.BORRADOR && caminoApuntado >= 0 && PlanosCliente.camino(caminoApuntado) != null) {
            for (long lp : PlanosCliente.camino(caminoApuntado)) {
                BlockPos p = BlockPos.of(lp);
                LevelRenderer.addChainedFilledBoxVertices(ps, relleno, p.getX() - 0.01, p.getY() - 0.01, p.getZ() - 0.01, p.getX() + 1.01, p.getY() + 1.01, p.getZ() + 1.01, 1f, 0.77f, 0.42f, 0.3f);
            }
        }
        if (modo == Modo.BORRADOR && borrarNaturaleza) for (BlockPos p : previaLimpieza) {
            LevelRenderer.addChainedFilledBoxVertices(ps, relleno, p.getX() - 0.01, p.getY() - 0.01, p.getZ() - 0.01, p.getX() + 1.01, p.getY() + 1.01, p.getZ() + 1.01, 1f, 1f, 1f, 0.28f);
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
        // sitios de los NPC: una silueta de 1x2 donde irá cada uno, con una marca hacia donde mira
        for (GeneradorCasas.Npc n : npcs()) {
            if (n.x() < cam.x - 96 || n.x() > cam.x + 96 || n.z() < cam.z - 96 || n.z() > cam.z + 96) continue;
            AABB cuerpo = new AABB(n.x() + 0.2, n.y(), n.z() + 0.2, n.x() + 0.8, n.y() + 1.85, n.z() + 0.8);
            LevelRenderer.renderLineBox(ps, lineas, cuerpo, 1f, 0.85f, 0.35f, 0.9f);
            double fx = n.x() + 0.5 + GeneradorCasas.DX[Math.floorMod(n.mira(), 4)] * 0.45, fz = n.z() + 0.5 + GeneradorCasas.DZ[Math.floorMod(n.mira(), 4)] * 0.45;
            LevelRenderer.renderLineBox(ps, lineas, new AABB(fx - 0.08, n.y() + 1.5, fz - 0.08, fx + 0.08, n.y() + 1.66, fz + 0.08), 1f, 1f, 1f, 1f);
        }
        buf.endBatch(RenderType.lines());
        ps.popPose();
    }
}
