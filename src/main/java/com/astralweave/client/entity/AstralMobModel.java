package com.astralweave.client.entity;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.texture.OverlayTexture;

/**
 * Small textured-box geometry kit for the mod's hand-built mob models. All mob atlases are 128x128,
 * so regions and UV coordinates stay compact and independent of vanilla ModelPart/layer plumbing.
 */
final class AstralMobModel {
    static final int FULL_BRIGHT = 15728880;

    private AstralMobModel() {
    }

    record Region(float u0, float v0, float u1, float v1) {
    }

    static Region region(int x0, int y0, int x1, int y1) {
        return new Region(x0 / 128.0F, y0 / 128.0F, x1 / 128.0F, y1 / 128.0F);
    }

    /**
     * Emits six counter-clockwise (outside-facing) quads for an axis-aligned box. Each face maps the
     * supplied atlas region upright. Coordinates are model-space with +Y up and +Z toward the face.
     */
    static void box(
            PoseStack.Pose pose,
            VertexConsumer buffer,
            int light,
            float x0, float y0, float z0,
            float x1, float y1, float z1,
            Region region) {
        float u0 = region.u0();
        float v0 = region.v0();
        float u1 = region.u1();
        float v1 = region.v1();

        // Front (+Z)
        vertex(pose, buffer, light, x0, y0, z1, u0, v1, 0.0F, 0.0F, 1.0F);
        vertex(pose, buffer, light, x1, y0, z1, u1, v1, 0.0F, 0.0F, 1.0F);
        vertex(pose, buffer, light, x1, y1, z1, u1, v0, 0.0F, 0.0F, 1.0F);
        vertex(pose, buffer, light, x0, y1, z1, u0, v0, 0.0F, 0.0F, 1.0F);

        // Back (-Z)
        vertex(pose, buffer, light, x1, y0, z0, u0, v1, 0.0F, 0.0F, -1.0F);
        vertex(pose, buffer, light, x0, y0, z0, u1, v1, 0.0F, 0.0F, -1.0F);
        vertex(pose, buffer, light, x0, y1, z0, u1, v0, 0.0F, 0.0F, -1.0F);
        vertex(pose, buffer, light, x1, y1, z0, u0, v0, 0.0F, 0.0F, -1.0F);

        // Right (+X)
        vertex(pose, buffer, light, x1, y0, z1, u0, v1, 1.0F, 0.0F, 0.0F);
        vertex(pose, buffer, light, x1, y0, z0, u1, v1, 1.0F, 0.0F, 0.0F);
        vertex(pose, buffer, light, x1, y1, z0, u1, v0, 1.0F, 0.0F, 0.0F);
        vertex(pose, buffer, light, x1, y1, z1, u0, v0, 1.0F, 0.0F, 0.0F);

        // Left (-X)
        vertex(pose, buffer, light, x0, y0, z0, u0, v1, -1.0F, 0.0F, 0.0F);
        vertex(pose, buffer, light, x0, y0, z1, u1, v1, -1.0F, 0.0F, 0.0F);
        vertex(pose, buffer, light, x0, y1, z1, u1, v0, -1.0F, 0.0F, 0.0F);
        vertex(pose, buffer, light, x0, y1, z0, u0, v0, -1.0F, 0.0F, 0.0F);

        // Top (+Y)
        vertex(pose, buffer, light, x0, y1, z1, u0, v1, 0.0F, 1.0F, 0.0F);
        vertex(pose, buffer, light, x1, y1, z1, u1, v1, 0.0F, 1.0F, 0.0F);
        vertex(pose, buffer, light, x1, y1, z0, u1, v0, 0.0F, 1.0F, 0.0F);
        vertex(pose, buffer, light, x0, y1, z0, u0, v0, 0.0F, 1.0F, 0.0F);

        // Bottom (-Y)
        vertex(pose, buffer, light, x0, y0, z0, u0, v1, 0.0F, -1.0F, 0.0F);
        vertex(pose, buffer, light, x1, y0, z0, u1, v1, 0.0F, -1.0F, 0.0F);
        vertex(pose, buffer, light, x1, y0, z1, u1, v0, 0.0F, -1.0F, 0.0F);
        vertex(pose, buffer, light, x0, y0, z1, u0, v0, 0.0F, -1.0F, 0.0F);
    }

    private static void vertex(
            PoseStack.Pose pose,
            VertexConsumer buffer,
            int light,
            float x, float y, float z,
            float u, float v,
            float nx, float ny, float nz) {
        buffer.addVertex(pose, x, y, z)
                .setColor(255, 255, 255, 255)
                .setUv(u, v)
                .setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(light)
                .setNormal(pose, nx, ny, nz);
    }
}
