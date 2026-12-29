package com.bejota.engrasacoins;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.mojang.authlib.GameProfile;

import io.netty.channel.embedded.EmbeddedChannel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.network.registration.NetworkRegistry;

/**
 * Prueba del cuento en grupo (se corre tras Prueba, con -Dengrasacoins.prueba=true):
 * tres jugadores de prueba se sientan en la hoguera, uno abre el grimorio, uno se levanta a mitad.
 * Viajan los dos que siguen sentados; la Brasa saca solo a quien la usa; la última hoja despierta al resto,
 * que vuelve sentado a su tronco y recibe el premio del cuento.
 */
@EventBusSubscriber(modid = EngrasaCoins.MODID)
public final class PruebaGrupo {
    private PruebaGrupo() {}

    private static final Logger LOG = LoggerFactory.getLogger(EngrasaCoins.MODID);

    private static MinecraftServer server;
    private static boolean okAntes, ok = true, activa;
    private static int t;
    private static ServerPlayer a, b, c;
    private static BlockPos fuego;
    private static final List<BlockPos> troncos = new ArrayList<>();
    private static int finPrimero, finSegundo;

    /** Lo llama Prueba al terminar sus comprobaciones: en vez de apagar, sigue con esta prueba. */
    static void empezar(MinecraftServer s, boolean okPrevio) {
        server = s; okAntes = okPrevio;
        try {
            ServerLevel n = s.overworld();
            BlockPos sp = n.getSharedSpawnPos();
            int x = sp.getX() + 24, z = sp.getZ() + 24;
            fuego = new BlockPos(x, n.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z), z);
            Cuentos.construirPrueba(n, fuego, Direction.SOUTH);
            for (Direction d : Direction.Plane.HORIZONTAL) troncos.add(fuego.relative(d, 2));
            a = bot(s, n, "Bot_Ana");
            b = bot(s, n, "Bot_Beto");
            c = bot(s, n, "Bot_Caro");
            ServerPlayer[] g = {a, b, c};
            for (int i = 0; i < 3; i++) {
                BlockPos tr = troncos.get(i);
                g[i].teleportTo(n, tr.getX() + 0.5, tr.getY() + 1, tr.getZ() + 0.5, 0f, 0f);
                Cuentos.sentar(g[i], tr);
            }
            CatalogoCuentos.Cuento cu = CatalogoCuentos.TODOS.get(0);
            a.getInventory().placeItemBackInInventory(CatalogoCuentos.grimorio(cu));
            activa = true;
        } catch (Throwable ex) {
            LOG.error("PRUEBA GRUPO no pudo empezar", ex);
            terminar(false);
        }
    }

    /** Un jugador de prueba con conexión simulada (como los de las pruebas de juego de NeoForge). */
    private static ServerPlayer bot(MinecraftServer s, ServerLevel n, String nombre) {
        GameProfile perfil = new GameProfile(UUID.nameUUIDFromBytes(("bot:" + nombre).getBytes()), nombre);
        CommonListenerCookie galleta = CommonListenerCookie.createInitial(perfil, false);
        ServerPlayer p = new ServerPlayer(s, n, perfil, galleta.clientInformation());
        Connection con = new Connection(PacketFlow.SERVERBOUND);
        new EmbeddedChannel(con);
        NetworkRegistry.configureMockConnection(con);
        s.getPlayerList().placeNewPlayer(con, p, galleta);
        return p;
    }

    private static int cuenta(ServerPlayer p, Item it) {
        int k = 0;
        for (int i = 0; i < p.getInventory().getContainerSize(); i++) if (p.getInventory().getItem(i).is(it)) k += p.getInventory().getItem(i).getCount();
        return k;
    }

    private static boolean dentro(ServerPlayer p) { return p.level().dimension() == Cuentos.DIM; }

    private static boolean sentado(ServerPlayer p) { return p.getVehicle() instanceof Asiento; }

    private static void comprobar(String que, boolean bien) {
        LOG.info("PRUEBA GRUPO {}: {}", que, bien ? "bien" : "MAL");
        if (!bien) ok = false;
    }

    @SubscribeEvent
    public static void tick(ServerTickEvent.Post e) {
        if (!activa) return;
        try {
            t++;
            if (t == 10) {
                comprobar("los tres sentados en sus troncos", sentado(a) && sentado(b) && sentado(c));
                Cuentos.empezar(a);
                comprobar("el grimorio se gasta al abrirlo", cuenta(a, Registro.LIBRO.get()) == 0);
            }
            if (t == 60) c.stopRiding();   // Caro se levanta a mitad de la historia
            finPrimero = 10 + Cuentos.DURACION + 20;
            if (t == finPrimero) {
                comprobar("Ana y Beto viajaron al cuento", dentro(a) && dentro(b));
                comprobar("Caro, que se levantó, se quedó en la aldea", c.level().dimension() == Level.OVERWORLD);
                comprobar("cada uno lleva su Brasa del regreso", cuenta(a, Registro.BRASA.get()) == 1 && cuenta(b, Registro.BRASA.get()) == 1);
                Cuentos.despertar(a, true);   // Ana usa la Brasa: sale ella sola
            }
            if (t == finPrimero + 70) {
                comprobar("con la Brasa sale solo Ana", !dentro(a) && dentro(b));
                comprobar("Ana vuelve junto a su tronco", a.blockPosition().distManhattan(troncos.get(0)) <= 3);
                comprobar("Ana no se lleva la Brasa fuera", cuenta(a, Registro.BRASA.get()) == 0);
                comprobar("salir con la Brasa no da el premio", cuenta(a, ObjetosDiarios.CORAZON.get()) == 0);
                b.getInventory().placeItemBackInInventory(new ItemStack(Registro.HOJA.get()));
                Cuentos.despertar(b);   // Beto lee la última hoja
                comprobar("la última hoja se gasta al leerla", cuenta(b, Registro.HOJA.get()) == 0);
            }
            finSegundo = finPrimero + 70 + 80;
            if (t == finSegundo) {
                comprobar("Beto despierta en la aldea", !dentro(b) && b.level().dimension() == Level.OVERWORLD);
                comprobar("Beto vuelve sentado a su tronco", sentado(b) && b.getVehicle().blockPosition().distManhattan(troncos.get(1)) <= 2);
                comprobar("Beto recibe el premio del cuento (corazón de brasa)", cuenta(b, ObjetosDiarios.CORAZON.get()) == 1);
                comprobar("sin Brasa ni hoja fuera del cuento", cuenta(b, Registro.BRASA.get()) == 0 && cuenta(b, Registro.HOJA.get()) == 0);
                comprobar("la hoguera vuelve a su estado normal", !server.overworld().getBlockState(fuego).getValue(HogueraCuentos.CUENTO));
                terminar(true);
            }
        } catch (Throwable ex) {
            LOG.error("PRUEBA GRUPO FALLO", ex);
            terminar(false);
        }
    }

    private static void terminar(boolean llego) {
        activa = false;
        boolean todo = okAntes && ok && llego;
        LOG.info("PRUEBA GRUPO {}", ok && llego ? "OK" : "FALLO");
        LOG.info(todo ? "PRUEBA ENGRASACOINS OK" : "PRUEBA ENGRASACOINS FALLO");
        server.halt(false);
    }
}
