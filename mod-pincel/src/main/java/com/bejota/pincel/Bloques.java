package com.bejota.pincel;

import java.util.HashMap;
import java.util.Map;

import net.minecraft.commands.arguments.blocks.BlockStateParser;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.ChatFormatting;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/** Utilidades: leer estados de bloque escritos como en /setblock y colocar bloques sin romper nada. */
public final class Bloques {
    private Bloques() {}

    /** Enviar al cliente y no actualizar a los vecinos (así no se caen puertas ni plantas mientras se construye). */
    public static final int FLAGS = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;

    private static final Map<String, BlockState> CACHE = new HashMap<>();

    public static BlockState estado(net.minecraft.world.level.Level level, String texto) {
        int barra = texto.indexOf('|');
        if (barra >= 0) texto = texto.substring(0, barra); // "|texto=..." es para los carteles
        return CACHE.computeIfAbsent(texto, t -> {
            try {
                return BlockStateParser.parseForBlock(level.holderLookup(Registries.BLOCK), t, false).blockState();
            } catch (Exception e) {
                // bloques de otros mods del pack (como el mostrador del banco de Engrasacoins) si no están instalados
                if (t.startsWith("engrasacoins:banco")) return Blocks.CHISELED_STONE_BRICKS.defaultBlockState();
                org.slf4j.LoggerFactory.getLogger("pincelmedieval").warn("Bloque no válido en el pincel: {}", t);
                return Blocks.AIR.defaultBlockState();
            }
        });
    }

    /**
     * Pone el bloque y, si es un cartel con "|texto=Línea 1/Línea 2" (y opcional "|detras=..."), le escribe el texto.
     */
    public static void poner(ServerLevel level, BlockPos pos, String texto) {
        level.setBlock(pos, estado(level, texto), FLAGS);
        int barra = texto.indexOf('|');
        if (barra < 0) return;
        if (!(level.getBlockEntity(pos) instanceof net.minecraft.world.level.block.entity.SignBlockEntity cartel)) return;
        String delante = null, detras = null;
        for (String parte : texto.substring(barra + 1).split("\\|")) {
            if (parte.startsWith("texto=")) delante = parte.substring(6);
            else if (parte.startsWith("detras=")) detras = parte.substring(7);
        }
        if (delante != null) cartel.setText(lineas(cartel.getFrontText(), delante), true);
        cartel.setText(lineas(cartel.getBackText(), detras != null ? detras : delante != null ? delante : ""), false);
        cartel.setWaxed(true);
        cartel.setChanged();
        level.sendBlockUpdated(pos, level.getBlockState(pos), level.getBlockState(pos), Block.UPDATE_CLIENTS);
    }

    private static net.minecraft.world.level.block.entity.SignText lineas(net.minecraft.world.level.block.entity.SignText t, String texto) {
        String[] ls = texto.split("/");
        for (int i = 0; i < 4; i++) t = t.setMessage(i, Component.literal(i < ls.length ? ls[i] : ""));
        return t;
    }

    /** Ajusta escaleras, cristales y vallas a sus vecinos (esquinas del tejado, uniones de los paneles). */
    public static void ajustarForma(ServerLevel level, BlockPos pos) {
        BlockState st = level.getBlockState(pos);
        BlockState nuevo = Block.updateFromNeighbourShapes(st, level, pos);
        if (nuevo != st) level.setBlock(pos, nuevo, FLAGS);
    }

    public static boolean permitido(ServerPlayer p) {
        if (p == null) return true; // prueba automática del servidor
        if (p.isCreative() || p.hasPermissions(2)) return true;
        aviso(p, "Solo en creativo o siendo OP.", ChatFormatting.GRAY);
        return false;
    }

    public static void aviso(ServerPlayer p, String texto, ChatFormatting color) {
        if (p == null) { org.slf4j.LoggerFactory.getLogger("pincelmedieval").info("[aviso] {}", texto); return; }
        p.displayClientMessage(Component.literal(texto).withStyle(color), true);
    }
}
