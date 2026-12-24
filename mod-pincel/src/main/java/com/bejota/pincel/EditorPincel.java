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

    @Override
    protected void init() {
        clearWidgets();
        Modo[] ms = Modo.values();
        int tw = 30, sep = 4;
        int total = ms.length * tw + (ms.length - 1) * sep;
        int x0 = (this.width - total) / 2, y = this.height - tw - 26;
        for (int i = 0; i < ms.length; i++) {
            Modo m = ms[i];
            addRenderableWidget(new BotonIcono(x0 + i * (tw + sep), y, tw, tw, Iconos.herramienta(m), m.nombre + " (" + (i + 1) + ")", m.ayuda,
                    () -> ClientePincel.modo == m, () -> { ClientePincel.elegir(m, ClientePincel.tejado, ClientePincel.estilo); init(); })
                    .conMuestra(() -> Maqueta.herramienta(m)));
        }
        // fichas de estilo según la herramienta (encima de la barra)
        int cy = y - 26;
        if (ClientePincel.modo == Modo.CAMINO) {
            GeneradorCaminos.Estilo[] es = GeneradorCaminos.Estilo.values();
            int t = es.length * 22 + (es.length - 1) * 3, cx = (this.width - t) / 2;
            for (int i = 0; i < es.length; i++) {
                GeneradorCaminos.Estilo e = es[i];
                addRenderableWidget(new BotonIcono(cx + i * 25, cy, 22, 22, Iconos.camino(e), e.nombre, Iconos.descripcionCamino(e),
                        () -> ClientePincel.estilo == e, () -> ClientePincel.elegir(ClientePincel.modo, ClientePincel.tejado, e))
                        .conMuestra(() -> Maqueta.camino(e)));
            }
        } else if (ClientePincel.modo == Modo.CASA || ClientePincel.modo == Modo.TEJADO) {
            // tipos de edificio en una fila y tejados en otra
            GeneradorCasas.TipoEdificio[] tes = GeneradorCasas.TipoEdificio.values();
            int t2 = tes.length * 22 + (tes.length - 1) * 3, cx2 = (this.width - t2) / 2;
            for (int i = 0; i < tes.length; i++) {
                GeneradorCasas.TipoEdificio te = tes[i];
                addRenderableWidget(new BotonIcono(cx2 + i * 25, cy - 25, 22, 22, Iconos.edificio(te), te.nombre, te.descripcion,
                        () -> ClientePincel.edificio == te, () -> { ClientePincel.edificio = te; ClientePincel.elegir(ClientePincel.modo, ClientePincel.tejado, ClientePincel.estilo); })
                        .conMuestra(() -> Maqueta.edificio(te)));
            }
            GeneradorCasas.Tejado[] ts = GeneradorCasas.Tejado.values();
            int t = ts.length * 22 + (ts.length - 1) * 3, cx = (this.width - t) / 2;
            for (int i = 0; i < ts.length; i++) {
                GeneradorCasas.Tejado te = ts[i];
                addRenderableWidget(new BotonIcono(cx + i * 25, cy, 22, 22, Iconos.tejado(te), te.nombre, Iconos.descripcionTejado(te),
                        () -> ClientePincel.tejado == te, () -> ClientePincel.elegir(ClientePincel.modo, te, ClientePincel.estilo))
                        .conMuestra(() -> Maqueta.tejado(te)));
            }
        } else if (ClientePincel.modo == Modo.LIMPIAR) {
            int[] rs = Iconos.RADIOS;
            int t = rs.length * 22 + (rs.length - 1) * 3, cx = (this.width - t) / 2;
            for (int i = 0; i < rs.length; i++) {
                int r = rs[i];
                addRenderableWidget(new BotonIcono(cx + i * 25, cy, 22, 22, Iconos.radio(r), "Radio " + r, "Círculo de " + r + " bloques",
                        () -> ClientePincel.radio == r, () -> ClientePincel.radio = r));
            }
        }
        addRenderableWidget(Button.builder(Component.literal("Salir (Esc)"), b -> onClose()).bounds(8, 8, 80, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Deshacer"), b -> ClientePincel.deshacer()).bounds(this.width - 88, 8, 80, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Girar (R)"), b -> ClientePincel.girarPuerta()).bounds(this.width - 172, 8, 80, 20).build());
        if (ClientePincel.modo == Modo.CAMINO) {
            addRenderableWidget(Button.builder(Component.literal("Construir camino (Enter)"), b -> ClientePincel.construirCamino())
                    .bounds(this.width - 168, 32, 160, 20).build());
        }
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
            if (sobreBoton(mx, my)) { ClientePincel.objetivo = null; ClientePincel.puntoMira = null; }
            else ClientePincel.apuntar(mc.level, rayo());
        }
        // barras de fondo, como en la página
        g.fill(0, 0, this.width, 36, 0x55000000);
        g.fill(0, this.height - 64, this.width, this.height, 0x55000000);
        super.render(g, mx, my, pt);
        g.drawCenteredString(this.font, "Modo construcción · " + ClientePincel.modo.nombre, this.width / 2, 8, 0xFFFFFF);
        g.drawCenteredString(this.font, "Arrastrar: girar · Clic derecho arrastrado: mover · Rueda: acercar · WASD: desplazar",
                this.width / 2, 20, 0xBBBBBB);
        g.drawCenteredString(this.font, ClientePincel.textoAyuda(), this.width / 2, this.height - 14, 0xFFFFFF);
        // maqueta 3D de la ficha bajo el ratón: cómo se verá antes de elegirla
        for (var w : children()) {
            if (w instanceof BotonIcono b && b.isHovered() && b.muestra != null) {
                int pw = Math.min(190, this.width / 3), ph = pw + 20;
                Maqueta.dibujar(g, b.muestra.get(), this.width - pw - 8, Math.max(40, this.height - 120 - ph), pw, ph);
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
            else if (b == 1 && ClientePincel.modo == Modo.CAMINO) ClientePincel.quitarPunto();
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
        if (key == GLFW.GLFW_KEY_R) { ClientePincel.girarPuerta(); return true; }
        if (key == GLFW.GLFW_KEY_N) { ClientePincel.alternarNoclip(); return true; }
        if (key == GLFW.GLFW_KEY_ENTER || key == GLFW.GLFW_KEY_KP_ENTER) { ClientePincel.construirCamino(); return true; }
        if (key == GLFW.GLFW_KEY_BACKSPACE) { ClientePincel.quitarPunto(); return true; }
        if (key >= GLFW.GLFW_KEY_1 && key < GLFW.GLFW_KEY_1 + Modo.values().length) {
            ClientePincel.elegir(Modo.values()[key - GLFW.GLFW_KEY_1], ClientePincel.tejado, ClientePincel.estilo);
            init();
            return true;
        }
        if (key == GLFW.GLFW_KEY_E) { ClientePincel.elegir(Modo.BORRADOR, ClientePincel.tejado, ClientePincel.estilo); init(); return true; }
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
