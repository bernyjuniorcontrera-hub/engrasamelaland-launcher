package com.bejota.engrasanimaciones.cliente;

import com.bejota.engrasanimaciones.EngrasaAnimaciones;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.resources.ResourceLocation;

/**
 * El modelo del jugador de siempre (misma skin, mismas coordenadas), pero con brazos y
 * piernas partidos en dos: muslo + espinilla y brazo + antebrazo, para doblar rodillas y codos.
 */
public final class Malla {
    private Malla() {}

    public static final ModelLayerLocation ANCHO = new ModelLayerLocation(ResourceLocation.fromNamespaceAndPath(EngrasaAnimaciones.MODID, "jugador"), "main");
    public static final ModelLayerLocation FINO = new ModelLayerLocation(ResourceLocation.fromNamespaceAndPath(EngrasaAnimaciones.MODID, "jugador_fino"), "main");
    public static final String ESPINILLA = "espinilla", ANTEBRAZO = "antebrazo";

    public static LayerDefinition crear(boolean fino) {
        CubeDeformation cd = CubeDeformation.NONE, capa = cd.extend(0.25f);
        MeshDefinition mesh = PlayerModel.createMesh(cd, fino);
        PartDefinition r = mesh.getRoot();
        int ab = fino ? 3 : 4;          // ancho del brazo
        float hy = fino ? 2.5f : 2f;    // altura del hombro
        float bx = fino ? -2f : -3f;    // x del cubo del brazo derecho
        // brazos: parte de arriba (6) + antebrazo (6) que cuelga del codo
        partir(r, "right_arm", 40, 16, bx, -2, ab, cd, -5, hy, false);
        partir(r, "left_arm", 32, 48, -1, -2, ab, cd, 5, hy, false);
        partir(r, "right_sleeve", 40, 32, bx, -2, ab, capa, -5, hy, false);
        partir(r, "left_sleeve", 48, 48, -1, -2, ab, capa, 5, hy, false);
        // piernas: muslo (6) + espinilla (6) desde la rodilla
        partir(r, "right_leg", 0, 16, -2, 0, 4, cd, -1.9f, 12, true);
        partir(r, "left_leg", 16, 48, -2, 0, 4, cd, 1.9f, 12, true);
        partir(r, "right_pants", 0, 32, -2, 0, 4, capa, -1.9f, 12, true);
        partir(r, "left_pants", 0, 48, -2, 0, 4, capa, 1.9f, 12, true);
        return LayerDefinition.create(mesh, 64, 64);
    }

    private static void partir(PartDefinition raiz, String nombre, int u, int v, float x0, float y0, int ancho, CubeDeformation d,
                               float px, float py, boolean pierna) {
        PartDefinition arriba = raiz.addOrReplaceChild(nombre,
                CubeListBuilder.create().texOffs(u, v).addBox(x0, y0, -2, ancho, 6, 4, d), PartPose.offset(px, py, 0));
        // la mitad de abajo usa la mitad de abajo de la textura (6 píxeles más abajo)
        arriba.addOrReplaceChild(pierna ? ESPINILLA : ANTEBRAZO,
                CubeListBuilder.create().texOffs(u, v + 6).addBox(x0, 0, -2, ancho, 6, 4, d), PartPose.offset(0, y0 + 6, 0));
    }
}
