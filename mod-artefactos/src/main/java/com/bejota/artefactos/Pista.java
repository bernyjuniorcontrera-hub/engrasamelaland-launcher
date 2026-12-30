package com.bejota.artefactos;

import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.LadderBlock;
import net.minecraft.world.level.block.StandingSignBlock;
import net.minecraft.world.level.block.WallSignBlock;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import net.minecraft.world.level.block.entity.SignText;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

/**
 * Pista de puzzles para probar los artefactos, en fila hacia el este:
 * cofre con los artefactos → muro de roca agrietada (escudo) → pared de piedra (guantelete) →
 * foso de lava (botas) → torre y lago de lava (capa). Se construye con /artefactos pista.
 */
@EventBusSubscriber(modid = Artefactos.MODID)
public final class Pista {
    private Pista() {}

    @SubscribeEvent
    public static void comandos(RegisterCommandsEvent e) {
        e.getDispatcher().register(Commands.literal("artefactos").requires(s -> s.hasPermission(2))
                .then(Commands.literal("pista").executes(c -> {
                    BlockPos p = BlockPos.containing(c.getSource().getPosition());
                    construir(c.getSource().getLevel(), p.below());
                    c.getSource().sendSuccess(() -> Component.literal("Pista de puzzles construida hacia el este."), true);
                    return 1;
                })));
    }

    private static void llenar(ServerLevel n, BlockPos a, BlockPos b, BlockState s) {
        for (BlockPos p : BlockPos.betweenClosed(a, b)) n.setBlock(p, s, 2);
    }

    private static void cartel(ServerLevel n, BlockPos p, String... lineas) {
        n.setBlock(p, Blocks.OAK_SIGN.defaultBlockState().setValue(StandingSignBlock.ROTATION, 12), 3);   // mirando al oeste (al que llega)
        if (n.getBlockEntity(p) instanceof SignBlockEntity s) {
            SignText t = new SignText();
            for (int i = 0; i < Math.min(4, lineas.length); i++) t = t.setMessage(i, Component.literal(lineas[i]));
            s.setText(t, true);
            s.setChanged();
        }
    }

    /** o: el bloque del suelo donde empieza la pista. */
    public static void construir(ServerLevel n, BlockPos o) {
        BlockState aire = Blocks.AIR.defaultBlockState();
        // limpiar y allanar la zona
        llenar(n, o.offset(-4, 1, -8), o.offset(100, 26, 8), aire);
        llenar(n, o.offset(-4, 0, -8), o.offset(100, 0, 8), Blocks.GRASS_BLOCK.defaultBlockState());

        // 0. inicio: cofre con los artefactos
        n.setBlock(o.offset(0, 1, 2), Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, Direction.NORTH), 3);
        if (n.getBlockEntity(o.offset(0, 1, 2)) instanceof ChestBlockEntity c) {
            c.setItem(0, new ItemStack(Artefactos.ESCUDO.get()));
            c.setItem(1, new ItemStack(Artefactos.GUANTE.get()));
            c.setItem(2, new ItemStack(Artefactos.BOTAS.get()));
            c.setItem(3, new ItemStack(Artefactos.CAPA.get()));
            c.setItem(9, new ItemStack(Items.COOKED_BEEF, 32));
            c.setItem(10, new ItemStack(Items.TOTEM_OF_UNDYING, 2));
        }
        cartel(n, o.offset(1, 1, 2), "Artefactos", "en el cofre.", "Clic derecho", "para ponértelos");

        // 1. escudo: pasillo con techo de cristal y un muro de roca agrietada
        int x1 = 8;
        llenar(n, o.offset(x1, 0, -2), o.offset(x1 + 12, 0, 2), Blocks.POLISHED_DEEPSLATE.defaultBlockState());
        llenar(n, o.offset(x1, 1, -2), o.offset(x1 + 12, 4, -2), Blocks.DEEPSLATE_TILES.defaultBlockState());
        llenar(n, o.offset(x1, 1, 2), o.offset(x1 + 12, 4, 2), Blocks.DEEPSLATE_TILES.defaultBlockState());
        llenar(n, o.offset(x1, 5, -2), o.offset(x1 + 12, 5, 2), Blocks.GLASS.defaultBlockState());
        llenar(n, o.offset(x1 + 8, 1, -1), o.offset(x1 + 8, 4, 1), Artefactos.ROCA.get().defaultBlockState());
        cartel(n, o.offset(x1 - 1, 1, -3), "1. ESCUDO", "Sube el escudo", "mientras corres", "contra el muro");

        // 2. guantelete: pasillo de 1 con techo; la caja pesada tapa el paso y hay que echarla al hoyo a puñetazos
        int x2 = 25;
        llenar(n, o.offset(x2, 0, -1), o.offset(x2 + 9, 0, 1), Blocks.POLISHED_DEEPSLATE.defaultBlockState());
        llenar(n, o.offset(x2, 1, -1), o.offset(x2 + 9, 2, -1), Blocks.DEEPSLATE_TILES.defaultBlockState());
        llenar(n, o.offset(x2, 1, 1), o.offset(x2 + 9, 2, 1), Blocks.DEEPSLATE_TILES.defaultBlockState());
        llenar(n, o.offset(x2, 3, -1), o.offset(x2 + 9, 3, 1), Blocks.GLASS.defaultBlockState());
        n.setBlock(o.offset(x2 + 2, 1, 0), Artefactos.CAJA.get().defaultBlockState(), 2);
        n.setBlock(o.offset(x2 + 7, 0, 0), aire, 2);                 // el hoyo donde cae la caja
        n.setBlock(o.offset(x2 + 7, -1, 0), aire, 2);
        cartel(n, o.offset(x2 - 1, 1, -2), "2. GUANTELETE", "Mano vacía: mantén", "clic derecho y suelta", "para empujar la caja");

        // 3. botas: dos plataformas y un foso de lava de 7 bloques
        int x3 = 38;
        llenar(n, o.offset(x3, 1, -2), o.offset(x3 + 4, 3, 2), Blocks.DEEPSLATE_BRICKS.defaultBlockState());
        for (int y = 1; y <= 3; y++) n.setBlock(o.offset(x3 - 1, y, 0), Blocks.LADDER.defaultBlockState().setValue(LadderBlock.FACING, Direction.WEST), 2);
        llenar(n, o.offset(x3 + 5, 0, -3), o.offset(x3 + 11, 0, 3), Blocks.LAVA.defaultBlockState());
        llenar(n, o.offset(x3 + 12, 1, -2), o.offset(x3 + 16, 3, 2), Blocks.DEEPSLATE_BRICKS.defaultBlockState());
        cartel(n, o.offset(x3 + 2, 4, -2), "3. BOTAS", "Agáchate 1 seg", "y suelta mirando", "al otro lado");

        // 4. capa: torre de 20 y un lago de lava de 24 bloques
        int x4 = 60;
        llenar(n, o.offset(x4, 1, -1), o.offset(x4 + 2, 20, 1), Blocks.DEEPSLATE_BRICKS.defaultBlockState());
        for (int y = 1; y <= 21; y++) n.setBlock(o.offset(x4 - 1, y, 0), Blocks.LADDER.defaultBlockState().setValue(LadderBlock.FACING, Direction.WEST), 2);
        llenar(n, o.offset(x4 + 3, 0, -5), o.offset(x4 + 26, 0, 5), Blocks.LAVA.defaultBlockState());
        llenar(n, o.offset(x4 + 27, 0, -3), o.offset(x4 + 31, 2, 3), Blocks.DEEPSLATE_BRICKS.defaultBlockState());
        n.setBlock(o.offset(x4 + 29, 3, 0), Blocks.GOLD_BLOCK.defaultBlockState(), 2);
        cartel(n, o.offset(x4 + 1, 21, -1), "4. CAPA", "Salta y mantén", "saltar mientras", "caes: planeas");
        Artefactos.LOG.info("PRUEBA pista de puzzles construida en {}", o);
    }

    /** En la nube (PISTA=true): construye la pista en el spawn de un mundo plano y deja el mundo listo para jugar. */
    static void mundoDePuzzles(net.minecraft.server.MinecraftServer s) {
        ServerLevel n = s.overworld();
        BlockPos sp = n.getSharedSpawnPos();
        int y = n.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, sp.getX(), sp.getZ()) - 1;
        BlockPos o = new BlockPos(sp.getX(), y, sp.getZ());
        for (int cx = -1; cx <= 8; cx++) for (int cz = -1; cz <= 1; cz++) n.getChunk((o.getX() >> 4) + cx, (o.getZ() >> 4) + cz);
        construir(n, o);
        n.setDefaultSpawnPos(o.above().west(2), -90f);
        GameRules g = n.getGameRules();
        g.getRule(GameRules.RULE_DAYLIGHT).set(false, s);
        g.getRule(GameRules.RULE_WEATHER_CYCLE).set(false, s);
        g.getRule(GameRules.RULE_DOMOBSPAWNING).set(false, s);
        g.getRule(GameRules.RULE_KEEPINVENTORY).set(true, s);
        g.getRule(GameRules.RULE_SPAWN_RADIUS).set(0, s);
        n.setDayTime(6000);
        Artefactos.LOG.info("PRUEBA mundo de puzzles listo");
    }
}
