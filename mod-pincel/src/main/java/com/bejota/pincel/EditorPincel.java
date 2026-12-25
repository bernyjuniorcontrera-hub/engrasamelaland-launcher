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
    private static final int ALTO_BARRA = 28, FICHA = 32, CHIP = 22;
    private int yHerramientas, yFilas, anchoHerr, xHerr;
    private final java.util.List<Object[]> grupos = new java.util.ArrayList<>(); // {título, x, y, w, h}

    @Override
    protected void init() {
        clearWidgets();
        grupos.clear();
        // barra superior: Salir a la izquierda; acciones a la derecha
        addRenderableWidget(new BotonTexto(6, 4, "Salir", "Esc", null, this::onClose));
        int xd = this.width - 6;
        BotonTexto deshacer = new BotonTexto(0, 4, "Deshacer", "Ctrl+Z", null, ClientePincel::deshacer);
        xd -= deshacer.getWidth(); deshacer.setX(xd); addRenderableWidget(deshacer);
        BotonTexto girar = new BotonTexto(0, 4, "Girar", "R", null, ClientePincel::girarPuerta);
        xd -= girar.getWidth() + Tema.SEP; girar.setX(xd); addRenderableWidget(girar);
        BotonTexto borrar = new BotonTexto(0, 4, "Borrar", "E", () -> ClientePincel.modo == Modo.BORRADOR, () -> { ClientePincel.alternarBorrar(); init(); });
        xd -= borrar.getWidth() + Tema.SEP; borrar.setX(xd); addRenderableWidget(borrar);
        BotonTexto estiloB = new BotonTexto(0, 4, "Estilo", "T", () -> ClientePincel.modo == Modo.TEJADO, () -> { ClientePincel.alternarEstilo(); init(); });
        xd -= estiloB.getWidth() + Tema.SEP; estiloB.setX(xd); addRenderableWidget(estiloB);
        BotonTexto noclip = new BotonTexto(0, 4, "Noclip", "N", () -> Minecraft.getInstance().player != null && Noclip.activo(Minecraft.getInstance().player.getUUID()), ClientePincel::alternarNoclip);
        xd -= noclip.getWidth() + Tema.SEP; noclip.setX(xd); addRenderableWidget(noclip);
        if (ClientePincel.modo.porPuntos()) {
            BotonTexto construir = new BotonTexto(0, 4, ClientePincel.modo == Modo.CAMINO ? "Construir camino" : "Construir " + ClientePincel.trazado.nombre.toLowerCase(), "Enter", null, ClientePincel::construirCamino);
            xd -= construir.getWidth() + Tema.SEP; construir.setX(xd); addRenderableWidget(construir);
        }

        // barra de herramientas abajo, con su tecla en cada ficha
        Modo[] ms = Modo.fichas();
        anchoHerr = ms.length * FICHA + (ms.length - 1) * Tema.SEP + 12;
        xHerr = (this.width - anchoHerr) / 2;
        yHerramientas = this.height - FICHA - 34;
        for (int i = 0; i < ms.length; i++) {
            Modo m = ms[i];
            addRenderableWidget(new BotonIcono(xHerr + 6 + i * (FICHA + Tema.SEP), yHerramientas + 6, FICHA, FICHA, Iconos.herramienta(m), m.nombre, m.ayuda,
                    () -> ClientePincel.modo == m, () -> { ClientePincel.elegir(m, ClientePincel.tejado, ClientePincel.estilo); init(); })
                    .conMuestra(() -> Maqueta.herramienta(m)).conAtajo(String.valueOf(i + 1)));
        }

        // filas de opciones de la herramienta (encima), cada una en su tarjeta con título
        int y = yHerramientas - Tema.SEP * 2;
        if (ClientePincel.modo == Modo.DECORAR) {
            com.bejota.pincel.nucleo.Piezas.Pieza[] ps = com.bejota.pincel.nucleo.Piezas.Pieza.values();
            y = fila(y, "Pieza", ps.length, i -> new BotonIcono(0, 0, CHIP, CHIP, Iconos.pieza(ps[i]), ps[i].nombre, ps[i].descripcion,
                    () -> ClientePincel.pieza == ps[i], () -> ClientePincel.pieza = ps[i]).conMuestra(() -> Maqueta.pieza(ps[i])));
        } else if (ClientePincel.modo == Modo.TRAZADO) {
            com.bejota.pincel.nucleo.Trazados.Estilo[] ts = com.bejota.pincel.nucleo.Trazados.Estilo.values();
            y = fila(y, "Trazado", ts.length, i -> new BotonIcono(0, 0, CHIP, CHIP, Iconos.trazado(ts[i]), ts[i].nombre, ts[i].descripcion,
                    () -> ClientePincel.trazado == ts[i], () -> { ClientePincel.trazado = ts[i]; init(); }).conMuestra(() -> Maqueta.trazado(ts[i])));
        } else if (ClientePincel.modo == Modo.TERRENO || ClientePincel.modo == Modo.BOSQUE) {
            int[] rs = Iconos.RADIOS;
            y = fila(y, "Círculo", rs.length, i -> new BotonIcono(0, 0, CHIP, CHIP, Iconos.radio(rs[i]), "Radio " + rs[i], "Círculo de " + rs[i] + " bloques",
                    () -> ClientePincel.radio == rs[i], () -> ClientePincel.radio = rs[i]));
        } else if (ClientePincel.modo == Modo.ALDEA) {
            com.bejota.pincel.nucleo.PlanAldea.Tamano[] ts = com.bejota.pincel.nucleo.PlanAldea.Tamano.values();
            y = fila(y, "Muralla", 2, i -> new BotonIcono(0, 0, CHIP, CHIP, new net.minecraft.world.item.ItemStack(i == 0 ? net.minecraft.world.item.Items.GRASS_BLOCK : net.minecraft.world.item.Items.STONE_BRICK_WALL),
                    i == 0 ? "Sin muralla" : "Con muralla", i == 0 ? "Aldea abierta" : "Rodeada de muralla con almenas y torres (empalizada en las pequeñas), con puertas donde salen las calles",
                    () -> ClientePincel.aldeaMuralla == (i == 1), () -> ClientePincel.aldeaMuralla = i == 1));
            GeneradorCaminos.Estilo[] es = GeneradorCaminos.Estilo.values();
            y = fila(y, "Calles", es.length, i -> new BotonIcono(0, 0, CHIP, CHIP, Iconos.camino(es[i]), es[i].nombre, Iconos.descripcionCamino(es[i]),
                    () -> ClientePincel.estilo == es[i], () -> ClientePincel.elegir(ClientePincel.modo, ClientePincel.tejado, es[i])).conMuestra(() -> Maqueta.camino(es[i])));
            GeneradorCasas.Tejado[] tj = GeneradorCasas.Tejado.values();
            y = fila(y, "Tejados", tj.length, i -> new BotonIcono(0, 0, CHIP, CHIP, Iconos.tejado(tj[i]), tj[i].nombre, Iconos.descripcionTejado(tj[i]),
                    () -> ClientePincel.tejado == tj[i], () -> ClientePincel.elegir(ClientePincel.modo, tj[i], ClientePincel.estilo)).conMuestra(() -> Maqueta.tejado(tj[i])));
            y = fila(y, "Tamaño", ts.length, i -> new BotonIcono(0, 0, CHIP, CHIP, Iconos.tamano(ts[i]), ts[i].nombre, "Unos " + ts[i].casas + " edificios en " + ts[i].radio() + " bloques a la redonda",
                    () -> ClientePincel.tamano == ts[i], () -> ClientePincel.tamano = ts[i]).conMuestra(() -> Maqueta.aldea(ts[i])));
        } else if (ClientePincel.modo == Modo.CAMINO) {
            GeneradorCaminos.Estilo[] es = GeneradorCaminos.Estilo.values();
            y = fila(y, "Camino", es.length, i -> new BotonIcono(0, 0, CHIP, CHIP, Iconos.camino(es[i]), es[i].nombre, Iconos.descripcionCamino(es[i]),
                    () -> ClientePincel.estilo == es[i], () -> ClientePincel.elegir(ClientePincel.modo, ClientePincel.tejado, es[i])).conMuestra(() -> Maqueta.camino(es[i])));
        } else if (ClientePincel.modo == Modo.BORRADOR) {
            int[] rs = Iconos.RADIOS;
            y = fila(y, "Maleza y árboles", rs.length, i -> new BotonIcono(0, 0, CHIP, CHIP, Iconos.radio(rs[i]), "Radio " + rs[i], "Círculo de " + rs[i] + " bloques",
                    () -> ClientePincel.radio == rs[i], () -> ClientePincel.radio = rs[i]));
        } else if (ClientePincel.modo == Modo.CASA || ClientePincel.modo == Modo.TEJADO) {
            GeneradorCasas.Tejado[] ts = GeneradorCasas.Tejado.values();
            y = fila(y, "Tejado", ts.length, i -> new BotonIcono(0, 0, CHIP, CHIP, Iconos.tejado(ts[i]), ts[i].nombre, Iconos.descripcionTejado(ts[i]),
                    () -> ClientePincel.tejado == ts[i], () -> ClientePincel.elegir(ClientePincel.modo, ts[i], ClientePincel.estilo)).conMuestra(() -> Maqueta.tejado(ts[i])));
            GeneradorCasas.TipoEdificio[] tes = GeneradorCasas.TipoEdificio.values();
            y = fila(y, "Edificio", tes.length, i -> new BotonIcono(0, 0, CHIP, CHIP, Iconos.edificio(tes[i]), tes[i].nombre, tes[i].descripcion,
                    () -> ClientePincel.edificio == tes[i], () -> { ClientePincel.edificio = tes[i]; ClientePincel.elegir(ClientePincel.modo, ClientePincel.tejado, ClientePincel.estilo); })
                    .conMuestra(() -> Maqueta.edificio(tes[i])));
        }
        yFilas = y;
    }

    /** Fila de fichas pequeñas con su título a la izquierda, dentro de una tarjeta. Devuelve la y de la siguiente fila (hacia arriba). */
    private int fila(int yAbajo, String titulo, int n, java.util.function.IntFunction<BotonIcono> crear) {
        int tituloW = this.font.width(titulo) + 12;
        int w = tituloW + n * CHIP + (n - 1) * 3 + 10, h = CHIP + 8;
        int x = (this.width - w) / 2, y = yAbajo - h;
        grupos.add(new Object[]{titulo, x, y, w, h});
        for (int i = 0; i < n; i++) {
            BotonIcono b = crear.apply(i);
            b.setPosition(x + tituloW + i * (CHIP + 3), y + 4);
            addRenderableWidget(b);
        }
        return y - Tema.SEP;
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
        if (mc.level != null) {
            if (sobreBoton(mx, my) || my < ALTO_BARRA) { ClientePincel.objetivo = null; ClientePincel.puntoMira = null; }
            else ClientePincel.apuntar(mc.level, rayo());
        }
        // barra superior (tarjeta a todo lo ancho) con el título en el centro
        g.fill(0, 0, this.width, ALTO_BARRA, Tema.FONDO_SUAVE);
        g.fill(0, ALTO_BARRA - 1, this.width, ALTO_BARRA, Tema.BORDE);
        String titulo = "Modo construcción";
        g.drawCenteredString(this.font, titulo, this.width / 2, 6, Tema.TEXTO);
        g.drawCenteredString(this.font, ClientePincel.modo.nombre, this.width / 2, 16, Tema.TEXTO_2);
        // tarjetas de las filas de opciones y de la barra de herramientas
        for (Object[] gr : grupos) {
            int x = (int) gr[1], y = (int) gr[2], w = (int) gr[3], h = (int) gr[4];
            Tema.tarjeta(g, x, y, w, h);
            g.drawString(this.font, (String) gr[0], x + 6, y + h / 2 - 4, Tema.TEXTO_2, false);
        }
        Tema.tarjeta(g, xHerr, yHerramientas, anchoHerr, FICHA + 12);
        super.render(g, mx, my, pt);
        // estado de lo que hay bajo el ratón, en una píldora legible
        String ayuda = ClientePincel.textoAyuda();
        boolean aviso = ClientePincel.objetivo != null && !ClientePincel.objetivo.valido() && ClientePincel.modo != Modo.TEJADO && ClientePincel.modo != Modo.BORRADOR;
        Tema.pildora(g, ayuda, this.width / 2, this.height - 20, aviso ? Tema.AVISO : Tema.TEXTO);
        // leyenda de controles de cámara, abajo a la izquierda
        String[] controles = {"Arrastrar", "girar", "Clic der.", "mover", "Rueda", "acercar", "WASD", "desplazar"};
        int lw = Tema.anchoLeyenda(controles);
        if (lw + 16 < xHerr) {
            Tema.tarjeta(g, 6, this.height - 54, lw + 4, 17, Tema.FONDO_SUAVE);
            Tema.leyenda(g, 9, this.height - 51, controles);
        }
        // maqueta 3D de la ficha bajo el ratón: cómo se verá antes de elegirla
        for (var w : children()) {
            if (w instanceof BotonIcono b && b.isHovered() && b.muestra != null) {
                int pw = Math.min(190, this.width / 3), ph = pw + 20;
                Maqueta.dibujar(g, b.muestra.get(), this.width - pw - 8, Math.max(ALTO_BARRA + 8, yFilas - ph), pw, ph);
                break;
            }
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

    @Override
    public boolean mouseClicked(double x, double y, int b) {
        mouseX = x;
        mouseY = y;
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
        if (key == GLFW.GLFW_KEY_T) { ClientePincel.alternarEstilo(); init(); return true; }
        if (key == GLFW.GLFW_KEY_ENTER || key == GLFW.GLFW_KEY_KP_ENTER) { ClientePincel.construirCamino(); return true; }
        if (key == GLFW.GLFW_KEY_BACKSPACE) { ClientePincel.quitarPunto(); return true; }
        if (key >= GLFW.GLFW_KEY_1 && key < GLFW.GLFW_KEY_1 + Modo.fichas().length) {
            ClientePincel.elegir(Modo.fichas()[key - GLFW.GLFW_KEY_1], ClientePincel.tejado, ClientePincel.estilo);
            init();
            return true;
        }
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
