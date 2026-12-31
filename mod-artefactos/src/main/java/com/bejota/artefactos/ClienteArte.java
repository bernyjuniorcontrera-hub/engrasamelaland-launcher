package com.bejota.artefactos;

import net.minecraft.world.entity.player.Player;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/** Lo que pasa en el cliente: cargar el salto, planear, el combo en pantalla y el temblor. */
@EventBusSubscriber(modid = Artefactos.MODID, value = Dist.CLIENT)
public final class ClienteArte {
    private ClienteArte() {}

    public static final int CARGA_LLENA = 20;    // 1 segundo agachado
    static int carga = 0;
    static boolean planeando = false;
    static long desdeLocal = -1;                                                   // tick en que abrió la túnica
    static final java.util.Map<Integer, Long> OTROS = new java.util.HashMap<>();   // otros jugadores planeando -> tick en que abrieron

    static void otroPlanea(int id, boolean si) {
        var l = Minecraft.getInstance().level;
        if (l == null) return;
        if (si) OTROS.putIfAbsent(id, l.getGameTime()); else OTROS.remove(id);
    }

    /** Cuánto está abierta la túnica de este jugador (0 cerrada, 1 abierta del todo), suave. */
    static float abierta(Player p, float pt) {
        var l = Minecraft.getInstance().level;
        if (l == null) return 0;
        long desde = p == Minecraft.getInstance().player ? (planeando ? desdeLocal : -1) : OTROS.getOrDefault(p.getId(), -1L);
        if (desde < 0) return 0;
        float k = Mth.clamp((l.getGameTime() - desde + pt) / 7F, 0F, 1F);
        return 1F - (1F - k) * (1F - k) * (1F - k);
    }
    static int combo = 0, destello = 0, temblor = 0, tiempo = 0, embiste = 0;
    static int ticksAire = 0;
    static boolean escudoAntes = false, corriaAntes = false, escudoManoAntes = false, saltoAntes = false, dobleUsado = false;
    public static final int PUNO_LLENO = 12;
    static int puno = 0;

    public static void combo(int n, boolean estallo) {
        combo = estallo ? 3 : n;
        if (estallo) { destello = 16; efecto(3); }
    }

    // efectos en pantalla al estilo DEDsafío/Eufonia: aros pixelados y brasas grandes que salen del centro
    private record Pantalla(int tipo, int inicio) {}
    private static final java.util.List<Pantalla> PANTALLA = new java.util.ArrayList<>();
    private static final net.minecraft.resources.ResourceLocation ARO_TEX = Artefactos.id("textures/particle/aro_2.png");
    private static final net.minecraft.resources.ResourceLocation BRASA_TEX = Artefactos.id("textures/particle/brasa_0.png");
    private static final net.minecraft.resources.ResourceLocation MAGMA_TEX = Artefactos.id("textures/particle/magma_0.png");

    public static void efecto(int tipo) {
        if (tipo >= 100) { temblor = Math.round(2 + 6 * (tipo - 100) / 100f); return; }   // aterrizaje de las botas: solo un temblor
        if (tipo == 1) { }
        else if (tipo == 4) { PantallaEfectos.lanzar(PantallaEfectos.TUMBA); }
        else if (tipo == 5) { }
        else if (tipo == 6) { PantallaEfectos.lanzar(PantallaEfectos.ESPADA); }
    }

    private static void dibujarPantalla(GuiGraphics g, float pt) {
        PANTALLA.removeIf(e -> tiempo - e.inicio > 20);
        if (PANTALLA.isEmpty()) return;
        int cx = g.guiWidth() / 2, cy = g.guiHeight() / 2;
        com.mojang.blaze3d.systems.RenderSystem.enableBlend();
        for (Pantalla e : PANTALLA) {
            float a = tiempo - e.inicio + pt;
            float vida = e.tipo == 1 ? 14f : 18f;
            if (a > vida) continue;
            float f = a / vida, alfa = 1f - f;
            // aro que se agranda (naranja que se va aclarando)
            int lado = (int) (24 + a * (e.tipo == 2 ? 22 : 16));
            com.mojang.blaze3d.systems.RenderSystem.setShaderColor(1f, 0.75f + 0.25f * f, 0.45f + 0.5f * f, alfa);
            g.blit(ARO_TEX, cx - lado / 2, cy - lado / 2, lado, lado, 0, 0, 10, 10, 10, 10);
            if (e.tipo != 1) {   // estallido y anillo: brasas y magma grandes volando hacia los bordes
                int n = e.tipo == 2 ? 10 : 8;
                for (int i = 0; i < n; i++) {
                    double ang = i * Math.PI * 2 / n + e.inicio;
                    float dist = a * (9 + (i % 3) * 3);
                    int t = 14 + (i % 3) * 5;
                    int x = (int) (cx + Math.cos(ang) * dist) - t / 2, y = (int) (cy + Math.sin(ang) * dist) - t / 2;
                    com.mojang.blaze3d.systems.RenderSystem.setShaderColor(1f, 1f, 1f, alfa);
                    if (i % 2 == 0) g.blit(BRASA_TEX, x, y, t, t, 0, 0, 10, 10, 10, 10); else g.blit(MAGMA_TEX, x, y, t, t, 0, 0, 11, 11, 11, 11);
                }
            }
        }
        com.mojang.blaze3d.systems.RenderSystem.setShaderColor(1f, 1f, 1f, 1f);
        com.mojang.blaze3d.systems.RenderSystem.disableBlend();
    }

    @SubscribeEvent
    public static void tick(ClientTickEvent.Post e) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer p = mc.player;
        tiempo++;
        PantallaEfectos.tick();
        if (temblor > 0) temblor--;
        if (destello > 0 && --destello == 0) combo = 0;
        if (p == null || mc.level == null) { carga = 0; planeando = false; OTROS.clear(); return; }
        if (planeando && desdeLocal < 0) desdeLocal = mc.level.getGameTime();
        if (!planeando) desdeLocal = -1;

        // --- escudo: subirlo corriendo = embestida ---
        boolean escudo = p.isUsingItem() && p.getUseItem().getItem() instanceof EscudoBrasas;
        if (escudo && !escudoAntes && corriaAntes && !p.getCooldowns().isOnCooldown(p.getUseItem().getItem())) {
            embiste = Servidor.DURA;
            PacketDistributor.sendToServer(new Red.Embestida(0));
            PantallaEfectos.lanzar(PantallaEfectos.EMBESTIDA);

        }
        if (embiste > 0) {
            embiste--;
            Vec3 m = new Vec3(p.getLookAngle().x, 0, p.getLookAngle().z);
            if (m.lengthSqr() > 1e-4) { m = m.normalize().scale(0.95); p.setDeltaMovement(m.x, p.getDeltaMovement().y, m.z); }
        }
        escudoAntes = escudo;
        corriaAntes = p.isSprinting();

        // --- escudo en la mano: decir con qué teclas se embiste ---
        boolean escudoMano = p.getMainHandItem().getItem() instanceof EscudoBrasas || p.getOffhandItem().getItem() instanceof EscudoBrasas;
        if (escudoMano && !escudoManoAntes)
            p.displayClientMessage(net.minecraft.network.chat.Component.literal("Embestida: corre (")
                    .append(mc.options.keySprint.getTranslatedKeyMessage()).append(" o doble ")
                    .append(mc.options.keyUp.getTranslatedKeyMessage()).append(") y mantén ")
                    .append(mc.options.keyUse.getTranslatedKeyMessage()).withStyle(net.minecraft.ChatFormatting.GOLD), true);
        escudoManoAntes = escudoMano;

        // --- guantelete: puñetazo cargado con la mano vacía ---
        boolean guante = Artefactos.lleva(p, Artefactos.GUANTE.get());
        boolean cargaPuno = guante && p.getMainHandItem().isEmpty() && mc.options.keyUse.isDown() && mc.screen == null;
        if (cargaPuno) { if (puno < 30) puno++; }
        else if (puno > 0) {
            if (guante && puno >= PUNO_LLENO) { PacketDistributor.sendToServer(new Red.Puno(puno)); p.swing(net.minecraft.world.InteractionHand.MAIN_HAND); PantallaEfectos.lanzar(PantallaEfectos.PUNO); }
            puno = 0;
        }

        // --- botas: cargar agachado y soltar ---
        boolean botas = Artefactos.lleva(p, Artefactos.BOTAS.get());
        boolean agachado = mc.options.keyShift.isDown() && mc.screen == null;
        if (botas && agachado && p.onGround()) {
            if (carga < 40) carga++;
            if (carga >= CARGA_LLENA && tiempo % 3 == 0)
                Efectos.cargaBotas(mc.level, p);
        } else if (carga > 0) {
            if (botas && !agachado && carga >= CARGA_LLENA && p.onGround()) despegar(p);
            carga = 0;
        }

        // --- saltar en el aire: doble salto (botas) o abrir la capa (solo en caída libre) ---
        boolean salto = mc.options.keyJump.isDown() && mc.screen == null;
        boolean pulsoSalto = salto && !saltoAntes;
        saltoAntes = salto;
        boolean enAire = !p.onGround() && !p.getAbilities().flying && !p.isFallFlying() && !p.isInWater() && !p.onClimbable() && !p.isPassenger();
        if (!enAire) { dobleUsado = false; ticksAire = 0; } else ticksAire++;
        boolean capa = Artefactos.lleva(p, Artefactos.CAPA.get());
        Vec3 v = p.getDeltaMovement();
        boolean caidaLibre = enAire && p.fallDistance > 2.5F && v.y < -0.35;
        if (pulsoSalto && enAire && !planeando) {
            if (capa && caidaLibre) {
                planeando = true;
                PacketDistributor.sendToServer(new Red.Planeo(true));
                PantallaEfectos.lanzar(PantallaEfectos.CAPA);
            } else if (botas && !dobleUsado && ticksAire >= 4 && v.y < 0.2 && p.fallDistance < 2.5F) {   // el salto normal no cuenta
                dobleUsado = true;
                Vec3 mira = new Vec3(p.getLookAngle().x, 0, p.getLookAngle().z);
                if (mira.lengthSqr() > 1e-4) mira = mira.normalize().scale(0.25);
                p.setDeltaMovement(v.x + mira.x, 0.62, v.z + mira.z);
                p.fallDistance = 0;
                PacketDistributor.sendToServer(new Red.Salto(-1));
                PantallaEfectos.lanzar(PantallaEfectos.DOBLE);
            }
        } else if (pulsoSalto && planeando) {
            planeando = false;                                // saltar otra vez la cierra
            PacketDistributor.sendToServer(new Red.Planeo(false));
        }
        if (planeando && (!enAire || !capa)) {
            planeando = false;
            PacketDistributor.sendToServer(new Red.Planeo(false));
        }
        if (planeando) {
            v = p.getDeltaMovement();
            Vec3 mira = p.getLookAngle();
            Vec3 h = new Vec3(mira.x, 0, mira.z);
            if (h.lengthSqr() > 1e-4) h = h.normalize();
            // planear como Batman: avanza hacia donde miras; mirar abajo = más rápido y baja más, mirar al frente = baja lento
            float baja = Mth.clamp(p.getXRot() / 60F, 0F, 1F);
            double vel = 0.32 + 0.4 * baja;
            double nx = Mth.lerp(0.12, v.x, h.x * vel), nz = Mth.lerp(0.12, v.z, h.z * vel);
            double ny = Mth.lerp(0.35, v.y, -0.05 - 0.28 * baja);
            p.setDeltaMovement(nx, ny, nz);
            p.fallDistance = 0;
        }
    }

    static void despegar(LocalPlayer p) {
        float f = Math.min(carga, 40) / 40f;
        Vec3 mira = p.getLookAngle();
        Vec3 v = mira.scale(1.25 + 0.55 * f);
        v = new Vec3(v.x, Math.max(v.y, 0.65 + 0.3 * f), v.z);
        p.setDeltaMovement(v);
        p.hasImpulse = true;
        PacketDistributor.sendToServer(new Red.Salto(carga));
        PantallaEfectos.lanzar(PantallaEfectos.DESPEGUE);
        Artefactos.LOG.info("PRUEBA C despegue con carga {} velocidad {}", carga, v);
    }

    @SubscribeEvent
    public static void camara(ViewportEvent.ComputeCameraAngles e) {
        if (temblor <= 0) return;
        float k = (temblor - (float) e.getPartialTick()) / 10f;
        if (k <= 0) return;
        double t = (tiempo + e.getPartialTick()) * 2.7;
        e.setYaw(e.getYaw() + (float) (Math.sin(t * 3.1) * 1.6 * k));
        e.setPitch(e.getPitch() + (float) (Math.cos(t * 2.3) * 1.4 * k));
        e.setRoll((float) (Math.sin(t * 4.0) * 2.5 * k));
    }

    // ---------- lo que se dibuja en pantalla ----------
    public static void hud(GuiGraphics g, DeltaTracker dt) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.options.hideGui) return;
        int cx = g.guiWidth() / 2, cy = g.guiHeight() / 2;
        float pt = dt.getGameTimeDeltaPartialTick(false);
        dibujarPantalla(g, pt);

        // aro de chispas que se llena alrededor de la mira
        if (carga > 0) {
            int n = 16, llenos = Math.min(n, carga * n / CARGA_LLENA);
            boolean lleno = carga >= CARGA_LLENA;
            float pulso = lleno ? 0.5f + 0.5f * Mth.sin((tiempo + pt) * 0.6f) : 0;
            double rad = lleno ? 10 + pulso : 10;
            for (int i = 0; i < n; i++) {
                double a = -Math.PI / 2 + i * Math.PI * 2 / n;
                int x = cx + (int) Math.round(Math.cos(a) * rad), y = cy + (int) Math.round(Math.sin(a) * rad);
                int col = i < llenos ? (lleno ? mezclar(0xFFFFB13B, 0xFFFFF1A0, pulso) : 0xFFFF8A1F) : 0x60FFFFFF;
                g.fill(x - 1, y - 1, x + 1, y + 1, col);
                if (i < llenos) g.fill(x, y - 1, x + 1, y, 0xFFFFF4C8);
            }
        }

        // contador del guantelete: 3 brasas bajo la mira
        if ((combo > 0 || destello > 0) && Artefactos.lleva(mc.player, Artefactos.GUANTE.get())) {
            int y = cy + 9;
            for (int i = 0; i < 3; i++) {
                int x = cx - 9 + i * 7;
                boolean on = i < combo;
                int borde = on ? 0xFF7A2A08 : 0x90202020;
                int cuerpo = on ? (destello > 0 ? mezclar(0xFFFFF3B0, 0xFFFF9A2A, destello / 16f) : 0xFFFF8A1F) : 0x70505050;
                int s = destello > 0 ? 1 : 0;
                g.fill(x - s, y - s, x + 5 + s, y + 5 + s, borde);
                g.fill(x + 1 - s, y + 1 - s, x + 4 + s, y + 4 + s, cuerpo);
                if (on) g.fill(x + 1, y + 1, x + 3, y + 2, 0xFFFFE9A8);
            }
        }

        // rayas de viento en los bordes mientras planea: quitadas (sin efectos en pantalla)
        if (false && planeando) {
            int w = g.guiWidth(), h = g.guiHeight();
            for (int i = 0; i < 14; i++) {
                int semilla = i * 7919;
                int y = Math.floorMod(semilla * 31 + (int) ((tiempo + pt) * (3 + i % 4)), h + 40) - 20;
                int largo = 14 + (semilla % 23);
                boolean izq = i % 2 == 0;
                int x = izq ? 4 + (semilla % 18) : w - 5 - (semilla % 18);
                int alfa = 0x30 + (semilla % 0x30);
                g.fill(x, y, x + 1, y + largo, (alfa << 24) | 0xFFFFFF);
            }
            g.fillGradient(0, 0, 18, h, 0x28D8D8D8, 0x08D8D8D8);
            g.fillGradient(w - 18, 0, w, h, 0x28D8D8D8, 0x08D8D8D8);
        }
    }

    static int mezclar(int a, int b, float t) {
        t = Mth.clamp(t, 0, 1);
        int aa = (a >>> 24), ar = (a >> 16) & 255, ag = (a >> 8) & 255, ab = a & 255;
        int ba = (b >>> 24), br = (b >> 16) & 255, bg = (b >> 8) & 255, bb = b & 255;
        return ((int) (aa + (ba - aa) * t) << 24) | ((int) (ar + (br - ar) * t) << 16) | ((int) (ag + (bg - ag) * t) << 8) | (int) (ab + (bb - ab) * t);
    }
}
