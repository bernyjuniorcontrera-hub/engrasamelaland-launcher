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

    /** Ajusta escaleras, cristales y vallas a sus vecinos (esquinas del tejado, uniones de los paneles). */
    public static void ajustarForma(ServerLevel level, BlockPos pos) {
        BlockState st = level.getBlockState(pos);
        BlockState nuevo = Block.updateFromNeighbourShapes(st, level, pos);
        if (nuevo != st) level.setBlock(pos, nuevo, FLAGS);
    }

    public static boolean permitido(ServerPlayer p) {
        if (p.isCreative() || p.hasPermissions(2)) return true;
        aviso(p, "Solo en creativo o siendo OP.", ChatFormatting.GRAY);
        return false;
    }

    public static void aviso(ServerPlayer p, String texto, ChatFormatting color) {
        p.displayClientMessage(Component.literal(texto).withStyle(color), true);
    }
}
