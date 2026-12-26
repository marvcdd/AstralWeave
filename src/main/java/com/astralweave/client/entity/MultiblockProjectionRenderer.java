package com.astralweave.client.entity;

import com.astralweave.projection.Blueprint;
import com.astralweave.projection.MultiblockHologram;
import com.astralweave.projection.MultiblockProjection;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;

/**
 * Draws a blueprint as translucent, colour-coded block ghosts. Missing blocks pulse in their
 * target colour and already-correct blocks are shown as faint cubes; a progress bar floats above
 * the structure. Nothing is rendered into the world and the player can walk through the hologram.
 */
public final class MultiblockProjectionRenderer extends EntityRenderer<MultiblockHologram, MultiblockProjectionRenderState> {
    private static final Identifier TEXTURE =
            Identifier.fromNamespaceAndPath("astralweave", "textures/entity/bestiary_atlas.png");
    private static final RenderType RENDER_TYPE = RenderTypes.entityTranslucent(TEXTURE);

    public MultiblockProjectionRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.shadowRadius = 0.0F;
        this.shadowStrength = 0.0F;
    }

    @Override
    public MultiblockProjectionRenderState createRenderState() {
        return new MultiblockProjectionRenderState();
    }

    @Override
    public void extractRenderState(MultiblockHologram entity, MultiblockProjectionRenderState state, float partialTicks) {
        super.extractRenderState(entity, state, partialTicks);
        Blueprint blueprint = entity.getBlueprint();
        state.blueprint = blueprint;
        state.anchor = entity.blockPosition();
        MultiblockProjection.ScanResult scan = MultiblockProjection.scan(entity.level(), state.anchor, blueprint);
        boolean[] flags = new boolean[blueprint.entries().size()];
        for (int i = 0; i < flags.length; i++) {
            flags[i] = !scan.missing().contains(blueprint.entries().get(i));
        }
        state.placed = flags;
        state.progress = scan.progress();
    }

    private static int colorFor(String blockId) {
        return switch (blockId) {
            case "astralweave:celestial_tile" -> 0x9080FF;
            case "astralweave:astral_ingot_block" -> 0xA8C8FF;
            case "astralweave:starwood_planks" -> 0xB783FF;
            case "astralweave:starwood_log" -> 0x8556CC;
            case "minecraft:amethyst_block" -> 0xC77DFF;
            case "minecraft:gold_block" -> 0xFFD35A;
            case "minecraft:beacon" -> 0x7CFFF0;
            case "minecraft:redstone_block" -> 0xFF5A5A;
            case "minecraft:lodestone" -> 0xB9C4D4;
            case "astralweave:celestial_core" -> 0x66F5FF;
            case "astralweave:astral_condenser" -> 0x7DFFB0;
            default -> 0xD0C0FF;
        };
    }

    @Override
    public void submit(
            MultiblockProjectionRenderState state,
            PoseStack poseStack,
            SubmitNodeCollector submitNodeCollector,
            CameraRenderState camera) {
        final Blueprint blueprint = state.blueprint;
        final BlockPos anchor = state.anchor;
        final boolean[] placed = state.placed;
        final float progress = Mth.clamp(state.progress, 0.0F, 1.0F);
        final float age = state.ageInTicks;
        poseStack.pushPose();
        // The entity is spawned at the centre of the clicked anchor block.
        poseStack.translate(-0.5F, 0.0F, -0.5F);
        submitNodeCollector.submitCustomGeometry(poseStack, RENDER_TYPE, (pose, buffer) -> {
            for (int i = 0; i < placed.length; i++) {
                Blueprint.Entry entry = blueprint.entries().get(i);
                BlockPos pos = blueprint.worldPos(anchor, entry);
                int dx = pos.getX() - anchor.getX();
                int dy = pos.getY() - anchor.getY();
                int dz = pos.getZ() - anchor.getZ();
                int color = colorFor(entry.blockId());
                int red = (color >> 16) & 255;
                int green = (color >> 8) & 255;
                int blue = color & 255;
                if (placed[i]) {
                    BestiaryModel.boxTinted(pose, buffer, BestiaryModel.FULL_BRIGHT,
                            dx + 0.10F, dy + 0.10F, dz + 0.10F, dx + 0.90F, dy + 0.90F, dz + 0.90F,
                            red, green, blue, 66, BestiaryModel.GLOW);
                } else {
                    int pulse = (int) (Mth.sin(age * 0.12F + dx * 0.7F + dy + dz * 0.5F) * 22.0F);
                    int alpha = Mth.clamp(132 + pulse, 96, 180);
                    BestiaryModel.boxTinted(pose, buffer, BestiaryModel.FULL_BRIGHT,
                            dx + 0.04F, dy + 0.04F, dz + 0.04F, dx + 0.96F, dy + 0.96F, dz + 0.96F,
                            Math.min(255, red + 30), Math.min(255, green + 18), blue, alpha, BestiaryModel.GLOW);
                }
            }
            // Thin amber frame around the clicked anchor block, the only solid reference point.
            for (int side = -1; side <= 1; side += 2) {
                float edge = side * 0.49F;
                BestiaryModel.boxTinted(pose, buffer, BestiaryModel.FULL_BRIGHT,
                        -0.49F, 0.01F, edge - 0.025F, 0.49F, 0.055F, edge + 0.025F, 255, 196, 86, 225, BestiaryModel.GLOW);
                BestiaryModel.boxTinted(pose, buffer, BestiaryModel.FULL_BRIGHT,
                        edge - 0.025F, 0.01F, -0.49F, edge + 0.025F, 0.055F, 0.49F, 255, 196, 86, 225, BestiaryModel.GLOW);
            }
        });

        // Progress bar hovering above the blueprint's highest layer.
        final float barX0 = -blueprint.anchorX();
        final float barX1 = blueprint.sizeX() - blueprint.anchorX();
        final float barY = blueprint.sizeY() + 0.35F;
        final float barZ0 = -blueprint.anchorZ();
        final float barZ1 = barZ0 + 0.07F;
        final float filledX = barX0 + (barX1 - barX0) * progress;
        submitNodeCollector.submitCustomGeometry(poseStack, RENDER_TYPE, (pose, buffer) -> {
            BestiaryModel.boxTinted(pose, buffer, BestiaryModel.FULL_BRIGHT,
                    barX0, barY, barZ0, barX1, barY + 0.09F, barZ1, 22, 26, 52, 170, BestiaryModel.GLOW);
            if (progress > 0.001F) {
                BestiaryModel.boxTinted(pose, buffer, BestiaryModel.FULL_BRIGHT,
                        barX0, barY - 0.008F, barZ0 - 0.008F, filledX, barY + 0.098F, barZ1 + 0.008F,
                        96, 248, 196, 225, BestiaryModel.GLOW);
            }
        });
        poseStack.popPose();
        super.submit(state, poseStack, submitNodeCollector, camera);
    }
}
