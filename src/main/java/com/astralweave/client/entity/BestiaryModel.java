package com.astralweave.client.entity;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.texture.OverlayTexture;

/**
 * Textured-box geometry kit for the constellation bestiary. The atlas is 256x224: three rows of
 * eight 32x32 species skins (24 skins), followed by material swatches at y=192..223.
 */
final class BestiaryModel {
    static final int FULL_BRIGHT = 15728880;
    private static final float ATLAS_WIDTH = 256.0F;
    private static final float ATLAS_HEIGHT = 224.0F;

    private BestiaryModel() {
    }

    record Region(float u0, float v0, float u1, float v1) {
    }

    static Region region(int x0, int y0, int x1, int y1) {
        return new Region(x0 / ATLAS_WIDTH, y0 / ATLAS_HEIGHT, x1 / ATLAS_WIDTH, y1 / ATLAS_HEIGHT);
    }

    static Region skin(int index) {
        int safe = Math.floorMod(index, 24);
        int column = safe % 8;
        int row = safe / 8;
        return region(column * 32, row * 32, column * 32 + 32, row * 32 + 32);
    }

    static final Region GLOW = region(0, 192, 32, 224);
    static final Region METAL = region(32, 192, 64, 224);
    static final Region DARK = region(64, 192, 96, 224);
    static final Region BONE = region(96, 192, 128, 224);

    static void box(
            PoseStack.Pose pose,
            VertexConsumer buffer,
            int light,
            float x0, float y0, float z0,
            float x1, float y1, float z1,
            Region region) {
        boxTinted(pose, buffer, light, x0, y0, z0, x1, y1, z1, 255, 255, 255, 255, region);
    }

    static void boxTinted(
            PoseStack.Pose pose,
            VertexConsumer buffer,
            int light,
            float x0, float y0, float z0,
            float x1, float y1, float z1,
            int red, int green, int blue, int alpha,
            Region region) {
        float u0 = region.u0();
        float v0 = region.v0();
        float u1 = region.u1();
        float v1 = region.v1();

        vertex(pose, buffer, light, x0, y0, z1, u0, v1, 0.0F, 0.0F, 1.0F, red, green, blue, alpha);
        vertex(pose, buffer, light, x1, y0, z1, u1, v1, 0.0F, 0.0F, 1.0F, red, green, blue, alpha);
        vertex(pose, buffer, light, x1, y1, z1, u1, v0, 0.0F, 0.0F, 1.0F, red, green, blue, alpha);
        vertex(pose, buffer, light, x0, y1, z1, u0, v0, 0.0F, 0.0F, 1.0F, red, green, blue, alpha);

        vertex(pose, buffer, light, x1, y0, z0, u0, v1, 0.0F, 0.0F, -1.0F, red, green, blue, alpha);
        vertex(pose, buffer, light, x0, y0, z0, u1, v1, 0.0F, 0.0F, -1.0F, red, green, blue, alpha);
        vertex(pose, buffer, light, x0, y1, z0, u1, v0, 0.0F, 0.0F, -1.0F, red, green, blue, alpha);
        vertex(pose, buffer, light, x1, y1, z0, u0, v0, 0.0F, 0.0F, -1.0F, red, green, blue, alpha);

        vertex(pose, buffer, light, x1, y0, z1, u0, v1, 1.0F, 0.0F, 0.0F, red, green, blue, alpha);
        vertex(pose, buffer, light, x1, y0, z0, u1, v1, 1.0F, 0.0F, 0.0F, red, green, blue, alpha);
        vertex(pose, buffer, light, x1, y1, z0, u1, v0, 1.0F, 0.0F, 0.0F, red, green, blue, alpha);
        vertex(pose, buffer, light, x1, y1, z1, u0, v0, 1.0F, 0.0F, 0.0F, red, green, blue, alpha);

        vertex(pose, buffer, light, x0, y0, z0, u0, v1, -1.0F, 0.0F, 0.0F, red, green, blue, alpha);
        vertex(pose, buffer, light, x0, y0, z1, u1, v1, -1.0F, 0.0F, 0.0F, red, green, blue, alpha);
        vertex(pose, buffer, light, x0, y1, z1, u1, v0, -1.0F, 0.0F, 0.0F, red, green, blue, alpha);
        vertex(pose, buffer, light, x0, y1, z0, u0, v0, -1.0F, 0.0F, 0.0F, red, green, blue, alpha);

        vertex(pose, buffer, light, x0, y1, z1, u0, v1, 0.0F, 1.0F, 0.0F, red, green, blue, alpha);
        vertex(pose, buffer, light, x1, y1, z1, u1, v1, 0.0F, 1.0F, 0.0F, red, green, blue, alpha);
        vertex(pose, buffer, light, x1, y1, z0, u1, v0, 0.0F, 1.0F, 0.0F, red, green, blue, alpha);
        vertex(pose, buffer, light, x0, y1, z0, u0, v0, 0.0F, 1.0F, 0.0F, red, green, blue, alpha);

        vertex(pose, buffer, light, x0, y0, z0, u0, v1, 0.0F, -1.0F, 0.0F, red, green, blue, alpha);
        vertex(pose, buffer, light, x1, y0, z0, u1, v1, 0.0F, -1.0F, 0.0F, red, green, blue, alpha);
        vertex(pose, buffer, light, x1, y0, z1, u1, v0, 0.0F, -1.0F, 0.0F, red, green, blue, alpha);
        vertex(pose, buffer, light, x0, y0, z1, u0, v0, 0.0F, -1.0F, 0.0F, red, green, blue, alpha);
    }

    private static void vertex(
            PoseStack.Pose pose,
            VertexConsumer buffer,
            int light,
            float x, float y, float z,
            float u, float v,
            float nx, float ny, float nz,
            int red, int green, int blue, int alpha) {
        buffer.addVertex(pose, x, y, z)
                .setColor(red, green, blue, alpha)
                .setUv(u, v)
                .setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(light)
                .setNormal(pose, nx, ny, nz);
    }
}
