package com.bejota.artefactos;

import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/** Lo que pasa en el cliente: cargar el salto, planear, el combo en pantalla y el temblor. */
@EventBusSubscriber(modid = Artefactos.MODID, value = Dist.CLIENT)
public final class ClienteArte {
    private ClienteArte() {}

    public static final int CARGA_LLENA = 20;    // 1 segundo agachado
    static int carga = 0;
    static boolean planeando = false;
    static int combo = 0, destello = 0, temblor = 0, tiempo = 0;

    public static void combo(int n, boolean estallo) {
        combo = estallo ? 3 : n;
        if (estallo) { destello = 16; temblor = 10; }
    }

    @SubscribeEvent
    public static void tick(ClientTickEvent.Post e) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer p = mc.player;
        tiempo++;
        if (temblor > 0) temblor--;
        if (destello > 0 && --destello == 0) combo = 0;
        if (p == null || mc.level == null) { carga = 0; planeando = false; return; }

        // --- botas: cargar agachado y soltar ---
        boolean botas = Artefactos.lleva(p, Artefactos.BOTAS.get());
        boolean agachado = mc.options.keyShift.isDown() && mc.screen == null;
        if (botas && agachado && p.onGround()) {
            if (carga < 40) carga++;
            if (carga >= CARGA_LLENA && tiempo % 3 == 0)
                mc.level.addParticle(ParticleTypes.SMALL_FLAME, p.getX() + (p.getRandom().nextDouble() - 0.5) * 0.6, p.getY() + 0.05, p.getZ() + (p.getRandom().nextDouble() - 0.5) * 0.6, 0, 0.02, 0);
        } else if (carga > 0) {
            if (botas && !agachado && carga >= CARGA_LLENA && p.onGround()) despegar(p);
            carga = 0;
        }

        // --- capa: planear mientras cae con saltar apretado ---
        boolean capa = Artefactos.lleva(p, Artefactos.CAPA.get());
        boolean puede = capa && !p.onGround() && !p.getAbilities().flying && !p.isFallFlying() && !p.isInWater() && !p.onClimbable();
        Vec3 v = p.getDeltaMovement();
        if (puede && mc.options.keyJump.isDown() && (planeando || v.y < -0.1)) {
            if (!planeando) { planeando = true; PacketDistributor.sendToServer(new Red.Planeo(true)); }
            Vec3 mira = p.getLookAngle();
            Vec3 h = new Vec3(mira.x, 0, mira.z);
            if (h.lengthSqr() > 1e-4) h = h.normalize();
            double nx = v.x * 0.9 + h.x * 0.045, nz = v.z * 0.9 + h.z * 0.045;
            double vel = Math.sqrt(nx * nx + nz * nz);
            if (vel > 0.42) { nx *= 0.42 / vel; nz *= 0.42 / vel; }
            p.setDeltaMovement(nx, Math.max(v.y, -0.1), nz);
            p.fallDistance = 0;
            if (tiempo % 2 == 0)
                mc.level.addParticle(ParticleTypes.WHITE_ASH, p.getX() + (p.getRandom().nextDouble() - 0.5), p.getY() + 1.2, p.getZ() + (p.getRandom().nextDouble() - 0.5), 0, 0, 0);
        } else if (planeando) {
            planeando = false;
            PacketDistributor.sendToServer(new Red.Planeo(false));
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
        Artefactos.LOG.info("PRUEBA C despegue con carga {} velocidad {}", carga, v);
    }

    /** Golpe al aire con el guantelete puesto: se pierde el combo. */
    @SubscribeEvent
    public static void golpeAlAire(InputEvent.InteractionKeyMappingTriggered e) {
        Minecraft mc = Minecraft.getInstance();
        if (!e.isAttack() || mc.player == null || combo <= 0 || destello > 0) return;
        if (mc.hitResult != null && mc.hitResult.getType() == HitResult.Type.ENTITY) return;
        if (!Artefactos.lleva(mc.player, Artefactos.GUANTE.get())) return;
        combo = 0;
        PacketDistributor.sendToServer(new Red.Fallo(0));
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

        // rayas de viento en los bordes mientras planea
        if (planeando) {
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
