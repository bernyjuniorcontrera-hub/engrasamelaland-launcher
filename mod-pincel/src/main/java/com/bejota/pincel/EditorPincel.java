package com.bejota.pincel;

import com.bejota.pincel.nucleo.GeneradorCaminos;
import com.bejota.pincel.nucleo.GeneradorCasas;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Marker;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import org.joml.Vector3f;
import org.lwjgl.glfw.GLFW;

/**
 * Modo construcción, como la página de VoxelDreamer y el modo editor de Axiom: la cámara se separa del jugador
 * y gira alrededor de un punto, el ratón queda libre y se construye donde apunta el cursor.
 * Arrastrar con clic izquierdo: girar · con clic derecho: mover · rueda: acercar · WASD/Espacio/Mayús: mover
 * el punto · clic: usar la herramienta · 1-6: herramienta · Ctrl+Z: deshacer · Esc: salir.
 */
public class EditorPincel extends Screen {
    private static EditorPincel actual;
    private static Marker camara;
    private static double yaw, pitch = 50, dist = 26;
    private static Vec3 foco = Vec3.ZERO;
    private static boolean guiOculta;

    private double mouseX, mouseY, inicioX, inicioY;
    private int boton = -1;
    private boolean arrastrado;

    private EditorPincel() {
        super(Component.literal("Modo construcción"));
    }

    public static boolean abierto() {
        return actual != null;
    }

    public static void abrir() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null || abierto()) return;
        if (!mc.player.isCreative()) {
            mc.gui.setOverlayMessage(Component.literal("El modo construcción es solo en creativo."), false);
            return;
        }
        HitResult hit = mc.player.pick(64, 1f, false);
        foco = hit.getType() == HitResult.Type.BLOCK ? hit.getLocation() : mc.player.position().add(mc.player.getLookAngle().multiply(10, 0, 10));
        yaw = mc.player.getYRot();
        pitch = 50;
        dist = 26;
        camara = new Marker(EntityType.MARKER, mc.level);
        guiOculta = mc.options.hideGui;
        mc.options.hideGui = true;
        actual = new EditorPincel();
        mc.setScreen(actual);
        moverCamara(1f);
        mc.setCameraEntity(camara);
    }

    /** Coloca la cámara en órbita alrededor del foco (se llama en cada fotograma). */
    static void moverCamara(float parcial) {
        if (actual == null || camara == null) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;
        actual.moverConTeclas();
        Vec3 dir = Vec3.directionFromRotation((float) pitch, (float) yaw);
        Vec3 p = foco.subtract(dir.scale(dist));
        camara.setPos(p.x, p.y, p.z);
        camara.xo = p.x; camara.yo = p.y; camara.zo = p.z;
        camara.xOld = p.x; camara.yOld = p.y; camara.zOld = p.z;
        camara.setYRot((float) yaw);
        camara.setXRot((float) pitch);
        camara.yRotO = (float) yaw;
        camara.xRotO = (float) pitch;
        if (mc.getCameraEntity() != camara) mc.setCameraEntity(camara);
    }

    private long ultimoMovimiento = System.nanoTime();

    private void moverConTeclas() {
        long ahora = System.nanoTime();
        double dt = Math.min(0.1, (ahora - ultimoMovimiento) / 1e9);
        ultimoMovimiento = ahora;
        long w = Minecraft.getInstance().getWindow().getWindow();
        double vel = Math.max(8, dist * 0.9) * dt;
        double f = 0, r = 0, u = 0;
        if (InputConstants.isKeyDown(w, GLFW.GLFW_KEY_W)) f += 1;
        if (InputConstants.isKeyDown(w, GLFW.GLFW_KEY_S)) f -= 1;
        if (InputConstants.isKeyDown(w, GLFW.GLFW_KEY_D)) r += 1;
        if (InputConstants.isKeyDown(w, GLFW.GLFW_KEY_A)) r -= 1;
        if (InputConstants.isKeyDown(w, GLFW.GLFW_KEY_SPACE)) u += 1;
        if (InputConstants.isKeyDown(w, GLFW.GLFW_KEY_LEFT_SHIFT)) u -= 1;
        if (f == 0 && r == 0 && u == 0) return;
        double rad = Math.toRadians(yaw);
        Vec3 adelante = new Vec3(-Math.sin(rad), 0, Math.cos(rad));
        Vec3 derecha = new Vec3(-Math.cos(rad), 0, -Math.sin(rad));
        foco = foco.add(adelante.scale(f * vel)).add(derecha.scale(r * vel)).add(0, u * vel, 0);
    }

    // ------------------------------------------------------------------ diseño (rejilla de 4 px)
    private static final int ALTO_BARRA = 26, CHIP = 22, ANCHO_PANEL = 176;
    private int panelY, panelH, listaY0, listaY1, mapaY = -1, leyendaY;
    private static int scroll;
    private static String categoria = "Casas";
    private final java.util.List<String> titulos = new java.util.ArrayList<>(); // texto|y
    /** Menú radial (Q o clic en la herramienta): abierto y desde cuándo. */
    private boolean radial;
    private long radialDesde;

    private static final String[] CATEGORIAS = {"Casas", "Edificios", "Plaza", "Campo", "Árboles"};

    static net.minecraft.world.item.ItemStack iconoPlantilla(com.bejota.pincel.nucleo.Plantillas.Plantilla p) {
        var i = net.minecraft.world.item.Items.class;
        net.minecraft.world.item.Item it = switch (p.rol) {
            case "casa" -> net.minecraft.world.item.Items.SPRUCE_DOOR;
            case "granja" -> net.minecraft.world.item.Items.HAY_BLOCK;
            case "taberna", "posada" -> net.minecraft.world.item.Items.BARREL;
            case "banco" -> net.minecraft.world.item.Items.GOLD_INGOT;
            case "herreria" -> net.minecraft.world.item.Items.ANVIL;
            case "panaderia" -> net.minecraft.world.item.Items.BREAD;
            case "iglesia" -> net.minecraft.world.item.Items.BELL;
            case "almacen" -> net.minecraft.world.item.Items.CHEST;
            case "establo" -> net.minecraft.world.item.Items.SADDLE;
            case "molino" -> net.minecraft.world.item.Items.WHEAT;
            case "fuente", "fuente_p" -> net.minecraft.world.item.Items.WATER_BUCKET;
            case "pozo", "pozo_p" -> net.minecraft.world.item.Items.BUCKET;
            case "puesto" -> net.minecraft.world.item.Items.EMERALD;
            case "campo" -> net.minecraft.world.item.Items.WHEAT_SEEDS;
            case "puente" -> net.minecraft.world.item.Items.STONE_BRICK_WALL;
            default -> p.slug.contains("birch") ? net.minecraft.world.item.Items.BIRCH_SAPLING
                    : p.slug.contains("spruce") ? net.minecraft.world.item.Items.SPRUCE_SAPLING : net.minecraft.world.item.Items.OAK_SAPLING;
        };
        return new net.minecraft.world.item.ItemStack(it);
    }

    @Override
    protected void init() {
        clearWidgets();
        titulos.clear();
        mapaY = -1;
        // ---- barra superior: Salir y la herramienta a la izquierda; acciones a la derecha (sin solaparse)
        BotonTexto salir = new BotonTexto(6, 3, "Salir", "Esc", null, this::onClose);
        addRenderableWidget(salir);
        Modo m = ClientePincel.modo;
        BotonTexto herramienta = new BotonTexto(salir.getX() + salir.getWidth() + 8, 3, "Herramienta: " + m.nombre, "Q", () -> radial, () -> { radial = true; radialDesde = 0; });
        addRenderableWidget(herramienta);
        int izquierda = herramienta.getX() + herramienta.getWidth() + 12;
        java.util.List<Object[]> acciones = new java.util.ArrayList<>();
        if (m.porPuntos()) acciones.add(new Object[]{m == Modo.CAMINO ? "Construir camino" : "Construir muralla", "Enter", (Runnable) ClientePincel::construirCamino, null});
        acciones.add(new Object[]{"Girar", "R", (Runnable) ClientePincel::girarPuerta, null});
        acciones.add(new Object[]{"Deshacer", "Ctrl+Z", (Runnable) ClientePincel::deshacer, null});
        acciones.add(new Object[]{"Rehacer", "Ctrl+Y", (Runnable) ClientePincel::rehacer, null});
        acciones.add(new Object[]{"Noclip", "N", (Runnable) ClientePincel::alternarNoclip,
                (java.util.function.BooleanSupplier) () -> Minecraft.getInstance().player != null && Noclip.activo(Minecraft.getInstance().player.getUUID())});
        boolean conTecla = true;
        int total = 0;
        for (Object[] ac : acciones) total += BotonTexto.ancho((String) ac[0], (String) ac[1]) + Tema.SEP;
        if (this.width - 6 - total < izquierda) conTecla = false; // pantalla estrecha: sin las teclas
        int xd = this.width - 6;
        for (int i = acciones.size() - 1; i >= 0; i--) {
            Object[] ac = acciones.get(i);
            BotonTexto bt = new BotonTexto(0, 3, (String) ac[0], conTecla ? (String) ac[1] : null, (java.util.function.BooleanSupplier) ac[3], (Runnable) ac[2]);
            xd -= bt.getWidth();
            if (xd < izquierda) break;
            bt.setX(xd);
            addRenderableWidget(bt);
            xd -= Tema.SEP;
        }

        // ---- panel lateral con las opciones de la herramienta
        int x = 6, y = ALTO_BARRA + 6, w = ANCHO_PANEL;
        panelY = y;
        y += 22; // cabecera: icono + nombre de la herramienta
        if (m == Modo.DECORAR) {
            // pestañas de categoría (dos filas de texto)
            int tx = x + 6, ty = y;
            for (String c : CATEGORIAS) {
                int tw = BotonTexto.ancho(c, null) - 6;
                if (tx + tw > x + w - 6) { tx = x + 6; ty += 22; }
                final String cat = c;
                addRenderableWidget(new BotonTexto(tx, ty, c, null, () -> categoria.equals(cat), () -> { categoria = cat; scroll = 0; init(); }));
                tx += tw + 4;
            }
            y = ty + 26;
            listaY0 = y;
            var todas = com.bejota.pincel.nucleo.Plantillas.todas();
            java.util.List<Integer> idx = new java.util.ArrayList<>();
            for (int i = 0; i < todas.size(); i++) if (todas.get(i).categoria.equals(categoria)) idx.add(i);
            int cabe = Math.max(3, (this.height - 60 - y) / 20);
            scroll = Math.max(0, Math.min(scroll, Math.max(0, idx.size() - cabe)));
            for (int k = scroll; k < Math.min(idx.size(), scroll + cabe); k++) {
                int i = idx.get(k);
                var p = todas.get(i);
                BotonFila f = new BotonFila(x + 4, y, w - 8, iconoPlantilla(p), p.nombre, p.ancho + "×" + p.largo,
                        () -> ClientePincel.plantilla == i, () -> { ClientePincel.plantilla = i; ClientePincel.elegir(Modo.DECORAR, ClientePincel.tejado, ClientePincel.estilo); });
                f.muestra = () -> muestra(p);
                addRenderableWidget(f);
                y += 20;
            }
            listaY1 = y;
            if (idx.size() > cabe) { titulos.add((scroll + 1) + "-" + Math.min(idx.size(), scroll + cabe) + " de " + idx.size() + " · rueda para ver más|" + (y + 4)); y += 14; }
        } else if (m == Modo.ALDEA) {
            mapaY = y + 2;
            int lado = ANCHO_PANEL - 12;
            y += lado + 8;
            leyendaY = y;
            y += 5 * 12 + 4;
            titulos.add("Clic en el mundo: construir|" + y); y += 11;
            titulos.add("R: otra distribución|" + y); y += 14;
        } else if (m == Modo.CAMINO) {
            titulos.add("Estilo del camino|" + y); y += 12;
            for (GeneradorCaminos.Estilo e : GeneradorCaminos.Estilo.values()) {
                addRenderableWidget(new BotonFila(x + 4, y, w - 8, Iconos.camino(e), e.nombre, null,
                        () -> ClientePincel.estilo == e, () -> ClientePincel.elegir(ClientePincel.modo, ClientePincel.tejado, e)));
                y += 20;
            }
        } else if (m == Modo.TRAZADO) {
            titulos.add("Tipo|" + y); y += 12;
            for (com.bejota.pincel.nucleo.Trazados.Estilo e : com.bejota.pincel.nucleo.Trazados.Estilo.values()) {
                addRenderableWidget(new BotonFila(x + 4, y, w - 8, Iconos.trazado(e), e.nombre, null,
                        () -> ClientePincel.trazado == e, () -> { ClientePincel.trazado = e; init(); }));
                y += 20;
            }
        } else if (m == Modo.TERRENO || m == Modo.BOSQUE || m == Modo.BORRADOR) {
            titulos.add("Tamaño del círculo|" + y); y += 12;
            for (int rr : Iconos.RADIOS) {
                addRenderableWidget(new BotonFila(x + 4, y, w - 8, Iconos.radio(rr), "Radio " + rr, rr * 2 + 1 + " bl.",
                        () -> ClientePincel.radio == rr, () -> ClientePincel.radio = rr));
                y += 20;
            }
        }
        panelH = y - panelY + 6;
    }

    private static final java.util.Map<String, Maqueta.Muestra> MUESTRAS = new java.util.HashMap<>();

    static Maqueta.Muestra muestra(com.bejota.pincel.nucleo.Plantillas.Plantilla p) {
        return MUESTRAS.computeIfAbsent(p.slug, s -> new Maqueta.Muestra("plantilla:" + s, p.nombre,
                () -> com.bejota.pincel.nucleo.Plantillas.generar(p, -p.ancho / 2, 0, -p.largo / 2, 0)));
    }

    /** Herramienta bajo el ratón en el menú radial (-1 = ninguna). */
    private int radialEn(double mx, double my) {
        Modo[] ms = Modo.fichas();
        double dx = mx - this.width / 2.0, dy = my - this.height / 2.0;
        if (dx * dx + dy * dy < 26 * 26) return -1;
        double ang = Math.atan2(dy, dx) + Math.PI / 2; // 0 arriba, sentido de las agujas
        int i = (int) Math.floor(Math.floorMod((long) Math.round(Math.toDegrees(ang) * 10), 3600) / 3600.0 * ms.length + 0.5) % ms.length;
        return i;
    }

    private void dibujarRadial(GuiGraphics g, int mx, int my) {
        Modo[] ms = Modo.fichas();
        int cx = this.width / 2, cy = this.height / 2, rad = Math.min(96, Math.min(this.width, this.height) / 3);
        g.fill(0, 0, this.width, this.height, 0x66000000);
        int en = radialEn(mx, my);
        for (int i = 0; i < ms.length; i++) {
            double ang = -Math.PI / 2 + i * Math.PI * 2 / ms.length;
            int ix = cx + (int) Math.round(Math.cos(ang) * rad), iy = cy + (int) Math.round(Math.sin(ang) * rad);
            boolean sel = i == en, actual = ms[i] == ClientePincel.modo;
            String n = ms[i].nombre;
            int tw = this.font.width(n);
            int bw = Math.max(54, tw + 14), bh = 40;
            Tema.tarjeta(g, ix - bw / 2, iy - bh / 2, bw, bh, sel ? 0xF0F1F5F9 : Tema.FONDO);
            if (actual && !sel) Tema.marco(g, ix - bw / 2, iy - bh / 2, bw, bh, Tema.ELEGIDO, 1);
            g.renderItem(Iconos.herramienta(ms[i]), ix - 8, iy - 15);
            g.drawCenteredString(this.font, n, ix, iy + 5, sel ? 0xFF0F172A : Tema.TEXTO);
            g.drawString(this.font, String.valueOf(i + 1), ix + bw / 2 - 8, iy - bh / 2 + 3, sel ? 0xFF475569 : Tema.TEXTO_3, false);
        }
        // centro: qué hace la herramienta señalada
        Modo m = en >= 0 ? ms[en] : ClientePincel.modo;
        Tema.tarjeta(g, cx - 24, cy - 12, 48, 24, Tema.FONDO);
        g.drawCenteredString(this.font, en >= 0 ? "Soltar" : "Q", cx, cy - 4, Tema.TEXTO_2);
        String ayuda = m.ayuda;
        Tema.pildora(g, ayuda.length() > 90 ? ayuda.substring(0, 88) + "…" : ayuda, cx, cy + rad + 32, Tema.TEXTO);
    }

    /** Rayo desde la cámara por el punto del ratón. */
    private HitResult rayo() {
        Minecraft mc = Minecraft.getInstance();
        Camera cam = mc.gameRenderer.getMainCamera();
        Vec3 o = cam.getPosition();
        Vector3f look = cam.getLookVector(), up = cam.getUpVector(), left = cam.getLeftVector();
        double tan = Math.tan(Math.toRadians(mc.options.fov().get()) / 2);
        double aspecto = (double) mc.getWindow().getWidth() / Math.max(1, mc.getWindow().getHeight());
        double nx = 2 * mouseX / this.width - 1, ny = 1 - 2 * mouseY / this.height;
        Vec3 dir = new Vec3(look.x(), look.y(), look.z())
                .add(new Vec3(up.x(), up.y(), up.z()).scale(ny * tan))
                .add(new Vec3(left.x(), left.y(), left.z()).scale(-nx * tan * aspecto)).normalize();
        return mc.level.clip(new ClipContext(o, o.add(dir.scale(ClientePincel.ALCANCE)), ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, CollisionContext.empty()));
    }

    private boolean sobreBoton(double x, double y) {
        for (var w : children()) if (w.isMouseOver(x, y)) return true;
        return false;
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        Minecraft mc = Minecraft.getInstance();
        boolean sobrePanel = mx < 6 + ANCHO_PANEL && my > panelY && my < panelY + panelH;
        if (mc.level != null) {
            if (radial || sobreBoton(mx, my) || sobrePanel || my < ALTO_BARRA) { ClientePincel.objetivo = null; ClientePincel.puntoMira = null; }
            else ClientePincel.apuntar(mc.level, rayo());
        }
        // barra superior
        g.fill(0, 0, this.width, ALTO_BARRA, Tema.FONDO_SUAVE);
        g.fill(0, ALTO_BARRA - 1, this.width, ALTO_BARRA, Tema.BORDE);
        // panel lateral
        Tema.tarjeta(g, 6, panelY, ANCHO_PANEL, panelH);
        g.renderItem(Iconos.herramienta(ClientePincel.modo), 12, panelY + 4);
        g.drawString(this.font, ClientePincel.modo.nombre, 32, panelY + 8, Tema.TEXTO, false);
        g.fill(10, panelY + 22, 6 + ANCHO_PANEL - 4, panelY + 23, Tema.BORDE);
        for (String t : titulos) {
            int sep = t.lastIndexOf('|');
            g.drawString(this.font, t.substring(0, sep), 12, Integer.parseInt(t.substring(sep + 1)) + 2, Tema.TEXTO_2, false);
        }
        if (mapaY >= 0) dibujarMapa(g, 12, mapaY, ANCHO_PANEL - 12);
        super.render(g, mx, my, pt);
        // estado de lo que hay bajo el ratón
        String ayuda = ClientePincel.textoAyuda();
        boolean aviso = ClientePincel.objetivo != null && !ClientePincel.objetivo.valido() && ClientePincel.modo != Modo.BORRADOR;
        // controles de cámara abajo a la izquierda; la ayuda a su derecha, sin pisarse
        String[] controles = {"Arrastrar", "girar", "Clic der.", "mover", "Rueda", "acercar", "WASD", "desplazar"};
        int lw = Tema.anchoLeyenda(controles);
        boolean conControles = !radial && panelY + panelH < this.height - 30 && lw + 40 < this.width / 2;
        if (conControles) {
            Tema.tarjeta(g, 6, this.height - 24, lw + 4, 17, Tema.FONDO_SUAVE);
            Tema.leyenda(g, 9, this.height - 21, controles);
        }
        if (!radial) {
            int x0 = conControles ? lw + 18 : 6 + ANCHO_PANEL + 6;
            int maxW = this.width - x0 - 8 - 16;
            String t = ayuda;
            if (this.font.width(t) > maxW) { while (t.length() > 4 && this.font.width(t + "…") > maxW) t = t.substring(0, t.length() - 1); t = t + "…"; }
            Tema.pildora(g, t, (x0 + this.width - 8) / 2, this.height - 25, aviso ? Tema.AVISO : Tema.TEXTO);
        }
        // vista 3D de la construcción bajo el ratón, a la derecha
        if (!radial) for (var w : children()) {
            if (w instanceof BotonFila b && b.isHovered() && b.muestra != null) {
                int pw = Math.min(220, this.width / 3), ph = pw + 20;
                Maqueta.dibujar(g, b.muestra.get(), this.width - pw - 8, ALTO_BARRA + 8, pw, ph);
                break;
            }
        }
        if (radial) dibujarRadial(g, mx, my);
    }

    // colores del plano (sin rojo)
    private static final int C_CALLE = 0xFFB8B0A0, C_SENDERO = 0xFF8A7458, C_PLAZA = 0xFFD8D4CC, C_CASA = 0xFFFFFFFF,
            C_EDIF = 0xFFF5C56B, C_CAMPO = 0xFFB9D27A, C_ARBOL = 0xFF3F7A3A, C_GRANJA = 0xFF9C7A50;

    private static final int C_MURO = 0xFF9AA3AE;
    private static com.bejota.pincel.nucleo.PlanPueblo.Plan planMuro;
    private static java.util.List<int[]> muro = java.util.List.of();

    private static int colorPieza(String rol) {
        if (rol.startsWith("arbol")) return C_ARBOL;
        return switch (rol) {
            case "casa" -> C_CASA;
            case "campo", "huerto" -> C_CAMPO;
            case "granja", "establo", "molino", "almacen" -> C_GRANJA;
            default -> C_EDIF;
        };
    }

    /** Plano del pueblo visto desde arriba, con leyenda, para entender qué se va a construir. */
    private void dibujarMapa(GuiGraphics g, int x, int y, int lado) {
        var pl = ClientePincel.planPueblo();
        g.fill(x, y, x + lado, y + lado, 0xFF2A3A24);
        g.fill(x, y, x + lado, y + 1, Tema.BORDE); g.fill(x, y + lado - 1, x + lado, y + lado, Tema.BORDE);
        if (pl == null) {
            g.drawCenteredString(this.font, "Apunta al suelo", x + lado / 2, y + lado / 2 - 4, Tema.TEXTO_2);
        } else {
            double esc = (lado - 4) / (2.0 * pl.alcance());
            int ox = x + lado / 2, oz = y + lado / 2;
            for (var c : pl.calles()) {
                int hw = c.principal() ? 3 : 2;
                int col = c.principal() ? C_CALLE : C_SENDERO;
                for (int[] q : com.bejota.pincel.nucleo.Trazados.linea(c.puntos())) {
                    int px = ox + (int) Math.floor((q[0] - pl.cx()) * esc), pz = oz + (int) Math.floor((q[1] - pl.cz()) * esc);
                    int r = Math.max(0, (int) Math.round(hw * esc));
                    g.fill(px - r, pz - r, px + r + 1, pz + r + 1, col);
                }
            }
            for (int[] tg : pl.trigales()) {
                int tx = ox + (int) Math.floor((tg[0] - pl.cx()) * esc), tz = oz + (int) Math.floor((tg[1] - pl.cz()) * esc);
                int tr = Math.max(1, (int) Math.round(tg[2] * 0.9 * esc));
                for (int a = -tr; a <= tr; a++) {
                    int h = (int) Math.sqrt(tr * tr - a * a);
                    g.fill(Math.max(x, tx + a), Math.max(y, tz - h), Math.min(x + lado, tx + a + 1), Math.min(y + lado, tz + h + 1), C_CAMPO);
                }
            }
            if (pl != planMuro) { planMuro = pl; muro = com.bejota.pincel.nucleo.PlanPueblo.muralla(pl); }
            for (int[] q : com.bejota.pincel.nucleo.Trazados.linea(muro)) {
                int px = ox + (int) Math.floor((q[0] - pl.cx()) * esc), pz = oz + (int) Math.floor((q[1] - pl.cz()) * esc);
                g.fill(px - 1, pz - 1, px + 1, pz + 1, C_MURO);
            }
            int rp = pl.radioPlaza();
            g.fill(ox - (int) (rp * esc), oz - (int) (rp * esc), ox + (int) (rp * esc) + 1, oz + (int) (rp * esc) + 1, C_PLAZA);
            for (var e : pl.piezas()) {
                int x0 = ox + (int) Math.floor((e.x0() - pl.cx()) * esc), z0 = oz + (int) Math.floor((e.z0() - pl.cz()) * esc);
                int x1 = ox + (int) Math.ceil((e.x1() + 1 - pl.cx()) * esc), z1 = oz + (int) Math.ceil((e.z1() + 1 - pl.cz()) * esc);
                if (x1 <= x0) x1 = x0 + 1;
                if (z1 <= z0) z1 = z0 + 1;
                g.fill(Math.max(x, x0), Math.max(y, z0), Math.min(x + lado, x1), Math.min(y + lado, z1), colorPieza(e.rol()));
            }
            // norte arriba
            g.drawString(this.font, "N", x + lado - 9, y + 3, Tema.TEXTO_2, false);
        }
        // leyenda en dos columnas
        String[] nombres = {"Casas", "Edificios", "Plaza", "Calles", "Granjas", "Campos", "Senderos", "Árboles", "Muralla"};
        int[] colores = {C_CASA, C_EDIF, C_PLAZA, C_CALLE, C_GRANJA, C_CAMPO, C_SENDERO, C_ARBOL, C_MURO};
        for (int i = 0; i < nombres.length; i++) {
            int lx = x + (i % 2) * (lado / 2), ly = leyendaY + (i / 2) * 12;
            g.fill(lx, ly + 2, lx + 7, ly + 9, colores[i]);
            g.drawString(this.font, nombres[i], lx + 10, ly + 1, Tema.TEXTO_2, false);
        }
    }

    @Override
    public void renderBackground(GuiGraphics g, int mx, int my, float pt) {
        // sin fondo: se ve el mundo
    }

    @Override
    public void mouseMoved(double x, double y) {
        mouseX = x;
        mouseY = y;
    }

    private void elegirRadial(double x, double y) {
        int i = radialEn(x, y);
        radial = false;
        if (i >= 0) { scroll = 0; ClientePincel.elegir(Modo.fichas()[i], ClientePincel.tejado, ClientePincel.estilo); }
        init();
    }

    @Override
    public boolean keyReleased(int key, int scan, int mods) {
        if (key == GLFW.GLFW_KEY_Q && radial) {
            // soltar Q: elige lo señalado (si no se señaló nada, el menú se queda abierto para hacer clic)
            if (radialEn(mouseX, mouseY) >= 0) elegirRadial(mouseX, mouseY);
            return true;
        }
        return super.keyReleased(key, scan, mods);
    }

    @Override
    public boolean mouseClicked(double x, double y, int b) {
        mouseX = x;
        mouseY = y;
        if (radial) { elegirRadial(x, y); return true; }
        if (super.mouseClicked(x, y, b)) return true;
        boton = b;
        inicioX = x;
        inicioY = y;
        arrastrado = false;
        return true;
    }

    @Override
    public boolean mouseDragged(double x, double y, int b, double dx, double dy) {
        mouseX = x;
        mouseY = y;
        if (boton < 0) return super.mouseDragged(x, y, b, dx, dy);
        if (Math.abs(x - inicioX) + Math.abs(y - inicioY) > 4) arrastrado = true;
        if (!arrastrado) return true;
        if (b == 0) {
            yaw += dx * 0.5;
            pitch = Mth.clamp(pitch + dy * 0.5, 5, 89);
        } else if (b == 1 || b == 2) {
            double rad = Math.toRadians(yaw), k = dist / 220.0;
            Vec3 adelante = new Vec3(-Math.sin(rad), 0, Math.cos(rad));
            Vec3 derecha = new Vec3(-Math.cos(rad), 0, -Math.sin(rad));
            foco = foco.subtract(derecha.scale(dx * k)).add(adelante.scale(dy * k));
        }
        return true;
    }

    @Override
    public boolean mouseReleased(double x, double y, int b) {
        if (boton == b && !arrastrado) {
            if (b == 0) ClientePincel.usar();
            else if (b == 1 && ClientePincel.modo.porPuntos()) ClientePincel.quitarPunto();
        }
        boton = -1;
        return super.mouseReleased(x, y, b);
    }

    @Override
    public boolean mouseScrolled(double x, double y, double sx, double sy) {
        if (x < 6 + ANCHO_PANEL && y > panelY && y < panelY + panelH) {
            if (ClientePincel.modo == Modo.DECORAR) { scroll += sy > 0 ? -2 : 2; init(); }
            return true;
        }
        if (sobreBoton(x, y)) return super.mouseScrolled(x, y, sx, sy);
        dist = Mth.clamp(dist * (sy > 0 ? 0.88 : 1.14), 6, 140);
        return true;
    }

    @Override
    public boolean keyPressed(int key, int scan, int mods) {
        boolean ctrl = (mods & GLFW.GLFW_MOD_CONTROL) != 0;
        if (ctrl && key == GLFW.GLFW_KEY_Z) { ClientePincel.deshacer(); return true; }
        if (ctrl && key == GLFW.GLFW_KEY_Y) { ClientePincel.rehacer(); return true; }
        if (ctrl && key == GLFW.GLFW_KEY_C) { ClientePincel.copiar(); return true; }
        if (ctrl && key == GLFW.GLFW_KEY_V) { ClientePincel.pegar(); return true; }
        if (key == GLFW.GLFW_KEY_R) { ClientePincel.girarPuerta(); return true; }
        if (key == GLFW.GLFW_KEY_N) { ClientePincel.alternarNoclip(); return true; }
        if (key == GLFW.GLFW_KEY_Q) { radial = true; return true; }
        if (key == GLFW.GLFW_KEY_ENTER || key == GLFW.GLFW_KEY_KP_ENTER) { ClientePincel.construirCamino(); return true; }
        if (key == GLFW.GLFW_KEY_BACKSPACE) { ClientePincel.quitarPunto(); return true; }
        if (key >= GLFW.GLFW_KEY_1 && key < GLFW.GLFW_KEY_1 + Modo.fichas().length) {
            scroll = 0;
            ClientePincel.elegir(Modo.fichas()[key - GLFW.GLFW_KEY_1], ClientePincel.tejado, ClientePincel.estilo);
            init();
            return true;
        }
        if (key == GLFW.GLFW_KEY_ESCAPE && radial) { radial = false; return true; }
        if (key == GLFW.GLFW_KEY_E || key == GLFW.GLFW_KEY_X) { ClientePincel.alternarBorrar(); init(); return true; }
        return super.keyPressed(key, scan, mods);
    }

    @Override
    public void removed() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null) mc.setCameraEntity(mc.player);
        mc.options.hideGui = guiOculta;
        actual = null;
        camara = null;
        ClientePincel.objetivo = null;
        ClientePincel.puntoMira = null;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
