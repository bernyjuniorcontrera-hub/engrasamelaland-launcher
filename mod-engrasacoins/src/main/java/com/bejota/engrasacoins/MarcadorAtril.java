package com.bejota.engrasacoins;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;

import java.util.ArrayList;
import java.util.List;

/**
 * Marcador del atril (como los iconos flotantes de los objetos con los que se interactúa en los juegos):
 * la última hoja flota y gira encima del atril, brillando, y al acercarte y mirarlo sale
 * "Clic derecho · Tomar la última hoja del cuento". Desaparece cuando ya la tienes.
 */
public final class MarcadorAtril {
    private MarcadorAtril() {}

    private static List<BlockPos> atriles = new ArrayList<>();
    private static int espera;
    private static final ItemStack HOJA = new ItemStack(Registro.HOJA.get());

    private static boolean activo(Minecraft mc) {
        return mc.player != null && mc.level != null && mc.level.dimension() == Cuentos.DIM
                && !mc.player.getInventory().contains(st -> st.is(Registro.HOJA.get()));
    }

    public static void tick() {
        Minecraft mc = Minecraft.getInstance();
        if (!activo(mc)) { atriles = new ArrayList<>(); return; }
        if (--espera <= 0) {   // busca atriles cerca cada segundo
            espera = 20;
            List<BlockPos> l = new ArrayList<>();
            BlockPos c = mc.player.blockPosition();
            for (BlockPos b : BlockPos.betweenClosed(c.offset(-20, -6, -20), c.offset(20, 6, 20)))
                if (mc.level.getBlockState(b).getBlock() instanceof AtrilCuento) l.add(b.immutable());
            atriles = l;
        }
        // aviso al mirarlo de cerca
        if (mc.hitResult instanceof BlockHitResult h && h.getType() == HitResult.Type.BLOCK && atriles.contains(h.getBlockPos())
                && mc.player.distanceToSqr(h.getBlockPos().getCenter()) < 25 && mc.player.tickCount % 10 == 0)
            mc.player.displayClientMessage(Component.literal("Clic derecho").withStyle(ChatFormatting.WHITE, ChatFormatting.BOLD)
                    .append(Component.literal(" · Tomar la última hoja del cuento").withStyle(ChatFormatting.GRAY).withStyle(s -> s.withBold(false))), true);
    }

    public static void pintar(RenderLevelStageEvent e) {
        if (e.getStage() != RenderLevelStageEvent.Stage.AFTER_TRANSLUCENT_BLOCKS || atriles.isEmpty()) return;
        Minecraft mc = Minecraft.getInstance();
        if (!activo(mc)) return;
        var cam = e.getCamera().getPosition();
        float t = (mc.level.getGameTime() % 360) + e.getPartialTick().getGameTimeDeltaPartialTick(false);
        var buf = mc.renderBuffers().bufferSource();
        PoseStack ps = e.getPoseStack();
        for (BlockPos b : atriles) {
            ps.pushPose();
            ps.translate(b.getX() + 0.5 - cam.x, b.getY() + 1.75 + Math.sin(t * 0.08) * 0.12 - cam.y, b.getZ() + 0.5 - cam.z);
            ps.mulPose(Axis.YP.rotationDegrees(t * 3f));
            ps.scale(0.9f, 0.9f, 0.9f);
            mc.getItemRenderer().renderStatic(HOJA, ItemDisplayContext.FIXED, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, ps, buf, mc.level, 0);
            ps.popPose();
            // chispas que suben hacia el icono
            if (mc.level.random.nextInt(4) == 0)
                mc.level.addParticle(Particulas.CHISPA.get(), b.getX() + 0.5 + mc.level.random.nextGaussian() * 0.2, b.getY() + 1.1, b.getZ() + 0.5 + mc.level.random.nextGaussian() * 0.2, 0, 0.04, 0);
        }
        buf.endBatch();
    }
}
