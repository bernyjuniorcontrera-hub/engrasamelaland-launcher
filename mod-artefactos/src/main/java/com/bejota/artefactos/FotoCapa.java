package com.bejota.artefactos;

import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;

/** Prueba en la nube con el pack completo (-Dartefactos.fotocapa=true): fotos de la capa puesta y, cuadro a cuadro, la caída y el planeo. */
@EventBusSubscriber(modid = Artefactos.MODID, value = Dist.CLIENT)
public final class FotoCapa {
    private FotoCapa() {}
    private static final boolean SI = Boolean.getBoolean("artefactos.fotocapa");
    private static int t = -60;
    private static ArmorStand cam;
    private static float lado = 180, dist = 4, alto = 0.3F;

    private static void foto(Minecraft mc, String n) { Screenshot.grab(mc.gameDirectory, n + ".png", mc.getMainRenderTarget(), c -> {}); }
    private static void orden(Minecraft mc, String s) { mc.player.connection.sendCommand(s); }

    /** Cámara suelta mirando al jugador: lado 180 = de frente, 0 = por detrás. */
    private static void camara(Minecraft mc) {
        var p = mc.player;
        if (cam == null || cam.level() != mc.level) cam = new ArmorStand(EntityType.ARMOR_STAND, mc.level);
        double a = Math.toRadians(lado);
        Vec3 c = p.position().add(0, 1, 0), d = c.add(Math.sin(a) * dist, alto * dist, -Math.cos(a) * dist);
        cam.xo = cam.xOld = cam.getX(); cam.yo = cam.yOld = cam.getY(); cam.zo = cam.zOld = cam.getZ();
        cam.setPos(d.x, d.y - cam.getEyeHeight(), d.z);
        Vec3 m = c.subtract(d);
        cam.setYRot((float) Math.toDegrees(Math.atan2(-m.x, m.z))); cam.yRotO = cam.getYRot(); cam.yHeadRot = cam.yHeadRotO = cam.getYRot();
        cam.setXRot((float) Math.toDegrees(-Math.atan2(m.y, m.horizontalDistance()))); cam.xRotO = cam.getXRot();
        if (mc.getCameraEntity() != cam) mc.setCameraEntity(cam);
    }

    private static void ve(float l, float d, float h) { lado = l; dist = d; alto = h; }

    @SubscribeEvent
    public static void tick(ClientTickEvent.Post e) {
        if (!SI) return;
        Minecraft mc = Minecraft.getInstance();
        var p = mc.player;
        if (p == null || mc.level == null) return;
        if (!p.isAlive() || !Artefactos.lleva(p, Artefactos.CAPA.get())) return;       // espera a que el server la ponga
        if (mc.screen != null) mc.setScreen(null);
        t++;
        if (t < 0) return;
        if (t == 0) { Artefactos.LOG.info("FOTOCAPA empieza"); mc.options.setCameraType(CameraType.FIRST_PERSON); mc.options.fov().set(50); orden(mc, "tp @s 10.5 200 10.5 0 0"); }
        if (t == 158) { mc.options.hideGui = false; mc.setCameraEntity(p); p.setXRot(10); }
        boolean primera = t >= 158 && t < 176;
        if (!primera) {
            mc.options.hideGui = true;
            p.setYRot(0); p.yRotO = 0; p.yBodyRot = p.yBodyRotO = 0; p.yHeadRot = p.yHeadRotO = 0; p.setXRot(0); p.xRotO = 0;
            camara(mc);
        }
        switch (t) {
            case 2 -> ve(180, 4, 0.05F);
            case 14 -> { foto(mc, "a1-frente"); ve(215, 4, 0.3F); }
            case 26 -> { foto(mc, "a2-lado"); ve(0, 4, 0.05F); }
            case 38 -> { foto(mc, "a3-detras"); ve(35, 4, 0.35F); }
            case 50 -> { foto(mc, "a4-detras-lado"); ve(250, 4, 0.15F); }
            case 74 -> { foto(mc, "a5-caminando"); ve(35, 4, 0.25F); }
            case 88 -> { foto(mc, "a6-corriendo"); orden(mc, "tp @s 10.5 200 10.5 0 0"); orden(mc, "item replace entity @s armor.head with minecraft:iron_helmet"); orden(mc, "item replace entity @s armor.chest with minecraft:diamond_chestplate");
                orden(mc, "item replace entity @s weapon.mainhand with artefactos:espada_brasas"); ve(205, 4, 0.2F); }
            case 118 -> { foto(mc, "a7-armadura"); ve(25, 4, 0.2F); }
            case 130 -> { foto(mc, "a8-armadura-detras"); orden(mc, "clear @s"); }
            case 174 -> foto(mc, "a9-primera-persona");
            case 180 -> { ve(215, 5, 0.12F); orden(mc, "tp @s 10.5 300 3.5 0 0"); }
            case 330 -> { ve(35, 5, 0.3F); orden(mc, "tp @s 10.5 300 3.5 0 0"); }
            case 480 -> { Artefactos.LOG.info("FOTOCAPA FIN"); mc.setCameraEntity(p); orden(mc, "tp @s 10.5 200 10.5 0 0"); }
            default -> {}
        }
        if (t >= 52 && t < 74) p.setDeltaMovement(0, p.getDeltaMovement().y, 0.12);
        if (t >= 74 && t < 88) p.setDeltaMovement(0, p.getDeltaMovement().y, -0.0 + 0.2);
        // dos caídas de 130 ticks: cae, a los 38 abre, planea y a los 112 cierra
        int f = t >= 330 ? t - 330 : t - 180;
        if (t >= 180 && t < 480) {
            mc.options.keyJump.setDown(f == 38 || f == 39 || f == 112 || f == 113);
            if (f >= 10 && f < 134) foto(mc, (t >= 330 ? "g" : "f") + String.format("%03d", f - 10));
            if (f % 12 == 0) Artefactos.LOG.info("FOTOCAPA f={} y={} vy={} abierta={}", f, String.format("%.1f", p.getY()), String.format("%.2f", p.getDeltaMovement().y), ClienteArte.abierta(p, 1));
        }
        if (t == 484) t = 100000;
    }
}
