package com.bejota.engrasacoins;

import java.util.List;

import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.neoforged.neoforge.network.PacketDistributor;

/** Parte del cliente de la hoguera de los cuentos: el libro y el fundido a negro. */
public final class ClienteCuentos {
    private ClienteCuentos() {}

    private static int entra, negro, sale, t = -1;
    private static String texto = "";
    private static int textoNegro = 0;

    public static void abrirLibro() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;
        boolean enCuento = mc.player.level().dimension() == Cuentos.DIM;
        boolean sentado = mc.player.getVehicle() instanceof Asiento;
        mc.setScreen(new Libro(enCuento, sentado));
    }

    public static void fundido(int e, int n, int s, String txt) {
        entra = e; negro = n; sale = s; texto = txt; t = 0;
    }

    // ---------- cámara del ritual: la vista del modo construcción del pincel ----------
    private static net.minecraft.world.entity.Marker camara;
    private static net.minecraft.world.phys.Vec3 desde, foco;
    private static int tc = -1, tcMax;
    private static net.minecraft.world.level.Level nivelCamara;

    public static void camaraRitual(net.minecraft.core.BlockPos fuego, int ticks) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null) return;
        camara = new net.minecraft.world.entity.Marker(net.minecraft.world.entity.EntityType.MARKER, mc.level);
        nivelCamara = mc.level;
        foco = net.minecraft.world.phys.Vec3.atCenterOf(fuego).add(0, 0.3, 0);
        desde = mc.player.getEyePosition();
        desde = desde.add(foco.subtract(desde).normalize().scale(0.6));   // delante de la cara, para no ver la cabeza por dentro
        tc = 0; tcMax = ticks;
        mc.options.setCameraType(net.minecraft.client.CameraType.FIRST_PERSON);
        colocar(0f);
        mc.setCameraEntity(camara);
    }

    public static boolean conCamara() {
        return tc >= 0;
    }

    /** Del jugador a la órbita (sube y se aleja en 2 s) y luego gira despacio alrededor del fuego, mirando desde arriba. */
    private static void colocar(float parcial) {
        float x = tc + parcial;
        double ang = Math.atan2(-(desde.x - foco.x), desde.z - foco.z) + Math.toRadians(x * 0.6);   // empieza detrás del jugador: se aleja sin cruzar el fuego
        double dist = 6.0, alto = 4.0;
        var orbita = foco.add(-Math.sin(ang) * dist * Math.cos(Math.toRadians(0)), alto, Math.cos(ang) * dist);
        float k = suave(Math.min(1f, x / 40f));
        var p = desde.lerp(orbita, k);
        p = new net.minecraft.world.phys.Vec3(p.x, desde.y + (orbita.y - desde.y) * Math.pow(k, 0.4), p.z);   // sube antes de irse hacia atrás: no atraviesa la cabeza
        var d = foco.subtract(p);
        float yaw = (float) Math.toDegrees(Math.atan2(-d.x, d.z));
        float pitch = (float) -Math.toDegrees(Math.atan2(d.y, Math.sqrt(d.x * d.x + d.z * d.z)));
        camara.setPos(p.x, p.y, p.z);
        camara.setYRot(yaw); camara.setXRot(pitch);
    }

    private static void tickCamara() {
        if (tc < 0) return;
        Minecraft mc = Minecraft.getInstance();
        // al cambiar de mundo (entrar al cuento) o al acabar: vuelve a primera persona
        if (mc.level == null || mc.level != nivelCamara || mc.player == null || ++tc > tcMax) {
            tc = -1;
            camara = null;
            if (mc.player != null) mc.setCameraEntity(mc.player);
            mc.options.setCameraType(net.minecraft.client.CameraType.FIRST_PERSON);
            return;
        }
        camara.xo = camara.getX(); camara.yo = camara.getY(); camara.zo = camara.getZ();
        camara.xOld = camara.getX(); camara.yOld = camara.getY(); camara.zOld = camara.getZ();
        camara.yRotO = camara.getYRot(); camara.xRotO = camara.getXRot();
        colocar(0f);
        if (mc.getCameraEntity() != camara) mc.setCameraEntity(camara);
    }

    private static net.minecraft.world.level.Level ultimoNivel;

    // ---------- texto letra a letra con bip (como Undertale) ----------
    private static String frase = "";
    private static int tf = -1, fEspera, fDura, letrasSonadas;
    /** Letras por tick al escribir. */
    private static final float VELOCIDAD = 1.2f;

    public static void texto(String txt, int espera, int dura) {
        frase = txt; fEspera = espera; fDura = dura; tf = 0; letrasSonadas = 0;
    }

    /** Cuántas letras se ven de 'txt' tras 'x' ticks escribiendo. */
    private static int letras(String txt, float x) {
        return Math.max(0, Math.min(txt.length(), (int) (x * VELOCIDAD)));
    }

    /** Un bip por letra (no por espacio ni signo), con un tono que varía un poco. */
    private static int bips(String txt, int ya, int ahora) {
        Minecraft mc = Minecraft.getInstance();
        for (int i = ya; i < ahora && i < txt.length(); i++) {
            char c = txt.charAt(i);
            if (!Character.isLetterOrDigit(c)) continue;
            if (i % 2 == 1) continue;   // uno de cada dos, como Undertale a esta velocidad
            float tono = 0.95f + (c % 5) * 0.03f;
            mc.getSoundManager().play(net.minecraft.client.resources.sounds.SimpleSoundInstance.forUI(
                    net.minecraft.sounds.SoundEvents.NOTE_BLOCK_BIT.value(), tono, 0.28f));
        }
        return Math.max(ya, ahora);
    }

    private static void tickTexto() {
        if (tf < 0) return;
        tf++;
        int x = tf - fEspera;
        if (x >= 0) letrasSonadas = bips(frase, letrasSonadas, letras(frase, x));
        if (tf > fEspera + fDura) tf = -1;
    }

    /** La frase en el centro de la pantalla, cursiva y blanca, apareciendo letra a letra. */
    private static void dibujarTexto(GuiGraphics g, DeltaTracker d) {
        if (tf < 0 || tf < fEspera) return;
        float x = tf - fEspera + d.getGameTimeDeltaPartialTick(true);
        String vis = frase.substring(0, letras(frase, x));
        float a = Mth.clamp((fEspera + fDura - (tf + d.getGameTimeDeltaPartialTick(true))) / 8f, 0f, 1f);
        if (vis.isEmpty() || a <= 0.02f) return;
        var f = Minecraft.getInstance().font;
        var comp = Component.literal(vis).withStyle(net.minecraft.ChatFormatting.ITALIC);
        int ancho = f.width(Component.literal(frase).withStyle(net.minecraft.ChatFormatting.ITALIC));
        int w = g.guiWidth(), h = g.guiHeight();
        float escala = Math.min(2f, (w - 20f) / Math.max(1, ancho));
        g.pose().pushPose();
        g.pose().translate(w / 2f, h / 2f + 4, 0);
        g.pose().scale(escala, escala, 1f);
        // se escribe desde la izquierda de la frase completa, así no baila mientras aparecen letras
        g.drawString(f, comp, -ancho / 2, 0, ((int) (a * 255) << 24) | 0xFFFFFF, true);
        g.pose().popPose();
    }

    public static boolean activo() {
        return t >= 0;
    }

    /** Ojos cerrados del todo: negro con el texto (para tapar la pantalla de carga al cambiar de dimensión). */
    public static boolean cerrados() {
        return t >= 0 && t >= entra && t < entra + negro;
    }

    public static void dibujarNegro(GuiGraphics g) {
        int w = g.guiWidth(), h = g.guiHeight();
        g.fill(0, 0, w, h, 0xFF000000);
        var f = Minecraft.getInstance().font;
        g.pose().pushPose();
        g.pose().translate(w / 2f, h / 2f - 6, 0);
        g.pose().scale(1.5f, 1.5f, 1f);
        g.drawString(f, texto, -f.width(texto) / 2, 0, 0xFFFFFFFF, false);
        g.pose().popPose();
    }

    public static void tick() {
        if (t >= 0) { t++; if (t > entra + negro + sale) t = -1; }
        tickCamara();
        tickTexto();
        if (t >= 0 && t >= (int) (entra * 0.9f)) textoNegro = bips(texto, textoNegro, letras(texto, t - entra * 0.9f));
        if (t < 0) textoNegro = 0;
        // al entrar o salir del cuento, siempre en primera persona
        Minecraft mc = Minecraft.getInstance();
        if (mc.level != ultimoNivel) {
            if (ultimoNivel != null && (mc.level != null && (mc.level.dimension() == Cuentos.DIM || ultimoNivel.dimension() == Cuentos.DIM)))
                mc.options.setCameraType(net.minecraft.client.CameraType.FIRST_PERSON);
            ultimoNivel = mc.level;
        }
    }

    /**
     * Capa encima de todo: los ojos se cierran (párpados de arriba y de abajo, con un parpadeo de sueño),
     * se quedan cerrados con el texto en medio y se vuelven a abrir.
     */
    public static void dibujar(GuiGraphics g, DeltaTracker d) {
        if (t < 0) { dibujarTexto(g, d); return; }
        float x = t + d.getGameTimeDeltaPartialTick(true);
        float abierto;
        if (x < entra) abierto = cerrando(x / entra);
        else if (x < entra + negro) abierto = 0f;
        else abierto = abriendo((x - entra - negro) / sale);
        desenfocar(g, d, 1f - abierto);
        parpados(g, abierto);
        if (x > entra * 0.9f && x < entra + negro + sale * 0.25f) {
            var f = Minecraft.getInstance().font;
            float ta = Mth.clamp(Math.min((x - entra * 0.9f) / 12f, (entra + negro + sale * 0.25f - x) / 10f), 0f, 1f);
            int col = ((int) (ta * 255) << 24) | 0xFFFFFF;
            if (ta > 0.02f) {
                int w = g.guiWidth(), h = g.guiHeight();
                g.pose().pushPose();
                g.pose().translate(w / 2f, h / 2f - 6, 0);
                g.pose().scale(1.5f, 1.5f, 1f);
                String vis = texto.substring(0, letras(texto, x - entra * 0.9f));
                g.drawString(f, vis, -f.width(texto) / 2, 0, col, false);
                g.pose().popPose();
            }
        }
        dibujarTexto(g, d);   // la frase por encima de los párpados
    }

    private static net.minecraft.client.renderer.PostChain desenfoque;
    private static int dw, dh;

    /** Todo se ve borroso mientras los ojos se cierran (y al abrirlos): el desenfoque de Minecraft con más o menos radio. */
    private static void desenfocar(GuiGraphics g, DeltaTracker d, float cuanto) {
        if (cuanto < 0.02f) return;
        Minecraft mc = Minecraft.getInstance();
        var rt = mc.getMainRenderTarget();
        try {
            if (desenfoque == null) {
                desenfoque = new net.minecraft.client.renderer.PostChain(mc.getTextureManager(), mc.getResourceManager(), rt,
                        net.minecraft.resources.ResourceLocation.withDefaultNamespace("shaders/post/blur.json"));
                dw = dh = -1;
            }
            if (dw != rt.width || dh != rt.height) { desenfoque.resize(rt.width, rt.height); dw = rt.width; dh = rt.height; }
        } catch (Exception ex) {
            desenfoque = null;
            return;
        }
        g.flush();
        desenfoque.setUniform("Radius", 2f + 14f * suave(cuanto));
        desenfoque.process(d.getGameTimeDeltaTicks());
        rt.bindWrite(false);
    }

    private static float suave(float a) {
        a = Mth.clamp(a, 0f, 1f);
        return a * a * (3 - 2 * a);
    }

    /** Dormirse: se cierran despacio, se abren un poco como quien lucha con el sueño, y se cierran del todo. */
    private static float cerrando(float a) {
        if (a < 0.45f) return 1f - 0.75f * suave(a / 0.45f);           // 1 -> 0.25
        if (a < 0.6f) return 0.25f + 0.25f * suave((a - 0.45f) / 0.15f); // 0.25 -> 0.5
        return 0.5f * (1f - suave((a - 0.6f) / 0.4f));                   // 0.5 -> 0
    }

    /** Despertar: se abren un poco, parpadean y se abren del todo. */
    private static float abriendo(float a) {
        if (a < 0.35f) return 0.45f * suave(a / 0.35f);                   // 0 -> 0.45
        if (a < 0.5f) return 0.45f * (1f - suave((a - 0.35f) / 0.15f));   // parpadeo
        return suave((a - 0.5f) / 0.5f);                                   // 0 -> 1
    }

    /**
     * Párpados: todo lo que queda fuera de una forma de ojo (almendra) es negro. Con 'abierto' = 1 la almendra
     * ya no cabe en la pantalla; con 0 los párpados se tocan. El borde es suave, como pestañas vistas desde dentro.
     */
    private static void parpados(GuiGraphics g, float abierto) {
        int w = g.guiWidth(), h = g.guiHeight();
        if (abierto >= 0.999f) return;
        if (abierto <= 0.001f) { g.fill(0, 0, w, h, 0xFF000000); return; }
        float cy = h / 2f;
        float alto = abierto * h * 0.95f;              // media altura del ojo en el centro
        float ancho = w * (0.62f + 0.5f * abierto);    // media anchura del ojo
        float borde = h * 0.07f;                       // difuminado del borde
        // malla de cuadriláteros con el borde interpolado: sin escalones (antes eran columnas de 2 píxeles)
        var m = g.pose().last().pose();
        var vc = g.bufferSource().getBuffer(net.minecraft.client.renderer.RenderType.gui());
        int n = 192;
        float xa = 0, arribaA = 0, abajoA = 0;
        for (int i = 0; i <= n; i++) {
            float x = w * i / (float) n;
            float dx = (x - w / 2f) / ancho;
            float forma = dx * dx >= 1f ? 0f : (float) Math.pow(1f - dx * dx, 0.75);
            float a = alto * forma;
            float arriba = cy - a, abajo = cy + a * 0.92f;
            if (i > 0) {
                float fA = Math.min(borde, (abajoA - arribaA) / 2f), fB = Math.min(borde, (abajo - arriba) / 2f);
                // párpado de arriba (negro) y su borde
                quad(vc, m, xa, 0, 255, xa, arribaA, 255, x, arriba, 255, x, 0, 255);
                quad(vc, m, xa, arribaA, 255, xa, arribaA + fA, 0, x, arriba + fB, 0, x, arriba, 255);
                // párpado de abajo y su borde
                quad(vc, m, xa, abajoA, 255, xa, h, 255, x, h, 255, x, abajo, 255);
                quad(vc, m, xa, abajoA - fA, 0, xa, abajoA, 255, x, abajo, 255, x, abajo - fB, 0);
            }
            xa = x; arribaA = arriba; abajoA = abajo;
        }
        g.flush();
        // oscurece un poco todo mientras se cierran (sueño)
        int sombra = (int) (110 * (1f - abierto)) << 24;
        g.fill(0, 0, w, h, sombra);
    }

    private static void quad(com.mojang.blaze3d.vertex.VertexConsumer vc, org.joml.Matrix4f m,
                             float x1, float y1, int a1, float x2, float y2, int a2, float x3, float y3, int a3, float x4, float y4, int a4) {
        vc.addVertex(m, x1, y1, 0).setColor(0, 0, 0, a1);
        vc.addVertex(m, x2, y2, 0).setColor(0, 0, 0, a2);
        vc.addVertex(m, x3, y3, 0).setColor(0, 0, 0, a3);
        vc.addVertex(m, x4, y4, 0).setColor(0, 0, 0, a4);
    }

    /** El libro de cuentos: páginas del cuento y, al final, el botón para empezarlo (o para despertar dentro del cuento). */
    public static final class Libro extends Screen {
        private static final int ANCHO = 230, ALTO = 120;
        private static final int FONDO = 0xF0141414, BORDE = 0xFFFFFFFF, TEXTO = 0xFFFFFF, TEXTO_2 = 0xBFBFBF;
        private final boolean enCuento, sentado;
        private final List<String> paginas;
        private int pagina = 0;
        private Button atras, adelante, accion;

        public Libro(boolean enCuento, boolean sentado) {
            super(Component.literal(Cuentos.TITULO));
            this.enCuento = enCuento;
            this.sentado = sentado;
            this.paginas = enCuento
                    ? List.of("Aquí estaría la mazmorra. En la prueba, toca el fuego azul para despertar.")
                    : Cuentos.PAGINAS;
        }

        private int x0() { return (width - ANCHO) / 2; }
        private int y0() { return (height - ALTO) / 2; }

        public int pagina() { return pagina; }
        public void irA(int p) { pagina = Mth.clamp(p, 0, paginas.size() - 1); actualizar(); }
        public void pulsarAccion() { if (accion.visible && accion.active) accion.onPress(); }

        @Override
        protected void init() {
            int x = x0(), y = y0();
            atras = addRenderableWidget(Button.builder(Component.literal("‹"), b -> irA(pagina - 1)).bounds(x + 10, y + ALTO - 26, 20, 16).build());
            adelante = addRenderableWidget(Button.builder(Component.literal("›"), b -> irA(pagina + 1)).bounds(x + ANCHO - 30, y + ALTO - 26, 20, 16).build());
            String txt = enCuento ? "Despertar junto a la hoguera" : "Empezar el cuento";
            accion = addRenderableWidget(Button.builder(Component.literal(txt), b -> {
                PacketDistributor.sendToServer(new RedCuentos.Accion(!enCuento));
                onClose();
            }).bounds(x + ANCHO / 2 - 85, y + ALTO - 28, 170, 20).build());
            actualizar();
        }

        private void actualizar() {
            boolean ultima = pagina == paginas.size() - 1;
            atras.visible = pagina > 0;
            adelante.visible = !ultima;
            accion.visible = ultima;
            accion.active = enCuento || sentado;
        }

        @Override
        public void renderBackground(GuiGraphics g, int mx, int my, float pt) {
            super.renderBackground(g, mx, my, pt);
            int x = x0(), y = y0();
            g.fill(x, y, x + ANCHO, y + ALTO, FONDO);
            g.renderOutline(x, y, ANCHO, ALTO, BORDE);
            g.renderOutline(x + 3, y + 3, ANCHO - 6, ALTO - 6, 0x40FFFFFF);
        }

        @Override
        public void render(GuiGraphics g, int mx, int my, float pt) {
            super.render(g, mx, my, pt);
            int x = x0(), y = y0();
            g.drawString(font, "Libro de cuentos", x + ANCHO / 2 - font.width("Libro de cuentos") / 2, y + 10, TEXTO_2, false);
            g.pose().pushPose();
            g.pose().translate(x + ANCHO / 2f, y + 24, 0);
            g.pose().scale(1.25f, 1.25f, 1f);
            g.drawString(font, Cuentos.TITULO, -font.width(Cuentos.TITULO) / 2, 0, TEXTO, false);
            g.pose().popPose();
            g.fill(x + 30, y + 40, x + ANCHO - 30, y + 41, 0x60FFFFFF);
            int ty = y + 50;
            for (String parrafo : paginas.get(pagina).split("\n", -1)) {
                for (FormattedCharSequence l : font.split(Component.literal(parrafo), ANCHO - 36)) {
                    g.drawString(font, l, x + ANCHO / 2 - font.width(l) / 2, ty, TEXTO_2, false);
                    ty += 11;
                }
                if (parrafo.isEmpty()) ty += 2;
            }
            String num = (pagina + 1) + " / " + paginas.size();
            boolean ultima = pagina == paginas.size() - 1;
            if (!ultima) g.drawString(font, num, x + ANCHO / 2 - font.width(num) / 2, y + ALTO - 22, TEXTO_2, false);
            if (ultima && !enCuento && !sentado) {
                String aviso = "Siéntate junto a la hoguera para empezar";
                g.drawString(font, aviso, x + ANCHO / 2 - font.width(aviso) / 2, y + ALTO - 42, TEXTO, false);
            }
            if (ultima && !enCuento && sentado) {
                String aviso = "Viajarán todos los que estén sentados";
                g.drawString(font, aviso, x + ANCHO / 2 - font.width(aviso) / 2, y + ALTO - 42, TEXTO_2, false);
            }
        }

        @Override
        public boolean isPauseScreen() {
            return false;
        }
    }
}
