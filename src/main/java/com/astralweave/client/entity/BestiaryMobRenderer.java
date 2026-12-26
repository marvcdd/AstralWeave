package com.astralweave.client.entity;

import com.astralweave.bestiary.ConstellationMob;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;

/**
 * 26.1 render-state renderer for the 24 constellation creatures. Every species has its own atlas
 * skin and accent colour; its body plan selects one of the hand-built box-model archetypes.
 */
public final class BestiaryMobRenderer extends EntityRenderer<ConstellationMob, BestiaryMobRenderState> {
    private static final Identifier TEXTURE =
            Identifier.fromNamespaceAndPath("astralweave", "textures/entity/bestiary_atlas.png");
    private static final RenderType RENDER_TYPE = RenderTypes.entityCutout(TEXTURE);
    private static final int[] ACCENTS = {
            0xFF7A45, 0x8FEAFF, 0xFFE066, 0x8CFF72, 0xAF7CFF, 0xC7B8FF,
            0xFF8FE0, 0x9AB4FF, 0xFFC66E, 0xB07CFF, 0x7DF2FF, 0xE7E0FF,
            0xFF6FA3, 0xFF4D4D, 0xFF9A4D, 0x9BFF9B, 0xA6D87A, 0xC5B4FF,
            0xFFD65A, 0xFFB8F0, 0x7BFFC4, 0xFF8E72, 0x77D9FF, 0xE8D8FF
    };

    public BestiaryMobRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.shadowRadius = 0.68F;
        this.shadowStrength = 0.55F;
    }

    @Override
    public BestiaryMobRenderState createRenderState() {
        return new BestiaryMobRenderState();
    }

    @Override
    public void extractRenderState(ConstellationMob entity, BestiaryMobRenderState state, float partialTicks) {
        super.extractRenderState(entity, state, partialTicks);
        state.bodyRot = Mth.rotLerp(partialTicks, entity.yBodyRotO, entity.yBodyRot);
        state.attackTime = entity.getAttackAnim(partialTicks);
        state.walkPos = entity.walkAnimation.position(partialTicks);
        state.walkSpeed = entity.walkAnimation.speed(partialTicks);
        state.speciesIndex = entity.species().ordinal();
        state.bodyPlanIndex = entity.species().bodyPlan().ordinal();
        state.accent = ACCENTS[Math.floorMod(state.speciesIndex, ACCENTS.length)];
        state.modelScale = switch (state.bodyPlanIndex) {
            case 1 -> 1.02F + (state.speciesIndex % 3) * 0.06F;
            case 2 -> 0.92F + (state.speciesIndex % 3) * 0.04F;
            case 3 -> 0.92F + (state.speciesIndex % 2) * 0.08F;
            case 4 -> 0.96F + (state.speciesIndex % 3) * 0.035F;
            case 5 -> 0.94F + (state.speciesIndex % 3) * 0.04F;
            default -> 0.94F + (state.speciesIndex % 3) * 0.04F;
        };
    }

    @Override
    public void submit(
            BestiaryMobRenderState state,
            PoseStack poseStack,
            SubmitNodeCollector submitNodeCollector,
            CameraRenderState camera) {
        final int light = state.lightCoords;
        final int accent = state.accent;
        final float age = state.ageInTicks;
        final float stride = Mth.sin(state.walkPos * 0.45F) * Mth.clamp(state.walkSpeed * 1.6F, 0.0F, 1.0F);
        final float attack = (float) Math.sin(Math.sqrt(state.attackTime) * Math.PI);
        final BestiaryModel.Region skin = BestiaryModel.skin(state.speciesIndex);
        poseStack.pushPose();
        poseStack.mulPose(Axis.YP.rotationDegrees(-state.bodyRot));
        poseStack.scale(state.modelScale, state.modelScale, state.modelScale);
        switch (state.bodyPlanIndex) {
            case 1 -> {
                if (state.speciesIndex % 2 == 0) {
                    renderRiftGolem(poseStack, submitNodeCollector, light, skin, accent, age);
                } else {
                    renderCometRam(poseStack, submitNodeCollector, light, skin, accent, age, stride, attack);
                }
            }
            case 2 -> renderThunderRaiju(poseStack, submitNodeCollector, light, skin, accent, age, stride);
            case 3 -> renderStarSerpent(poseStack, submitNodeCollector, light, skin, accent, age, attack);
            case 4 -> renderMoonMedusa(poseStack, submitNodeCollector, light, skin, accent, age, stride);
            case 5 -> renderFrostMoth(poseStack, submitNodeCollector, light, skin, accent, age);
            default -> renderPrismMantis(poseStack, submitNodeCollector, light, skin, accent, age, attack);
        }
        poseStack.popPose();
        super.submit(state, poseStack, submitNodeCollector, camera);
    }

    /** Skill 0, Gravity Well: a floating basalt-and-nebula colossus with orbiting shards. */
    private static void renderRiftGolem(
            PoseStack poseStack, SubmitNodeCollector collector, int light,
            BestiaryModel.Region skin, int accent, float age) {
        final int red = (accent >> 16) & 255;
        final int green = (accent >> 8) & 255;
        final int blue = accent & 255;
        collector.submitCustomGeometry(poseStack, RENDER_TYPE, (pose, buffer) -> {
            BestiaryModel.box(pose, buffer, light, -0.52F, 0.0F, -0.30F, -0.16F, 0.90F, 0.30F, skin);
            BestiaryModel.box(pose, buffer, light, 0.16F, 0.0F, -0.30F, 0.52F, 0.90F, 0.30F, skin);
            BestiaryModel.box(pose, buffer, light, -0.20F, 0.0F, 0.18F, 0.20F, 0.18F, 0.48F, BestiaryModel.DARK);
            BestiaryModel.box(pose, buffer, light, -0.50F, 0.86F, -0.38F, 0.50F, 1.86F, 0.38F, skin);
            BestiaryModel.box(pose, buffer, light, -0.84F, 1.40F, -0.34F, 0.84F, 1.82F, 0.34F, skin);
            BestiaryModel.box(pose, buffer, light, -0.72F, 0.95F, -0.26F, -0.48F, 1.55F, 0.26F, BestiaryModel.METAL);
            BestiaryModel.box(pose, buffer, light, 0.48F, 0.95F, -0.26F, 0.72F, 1.55F, 0.26F, BestiaryModel.METAL);
            BestiaryModel.box(pose, buffer, light, -0.27F, 1.84F, -0.25F, 0.27F, 2.25F, 0.28F, skin);
            BestiaryModel.boxTinted(pose, buffer, BestiaryModel.FULL_BRIGHT,
                    -0.13F, 1.24F, 0.385F, 0.13F, 1.60F, 0.42F, red, green, blue, 255, BestiaryModel.GLOW);
            BestiaryModel.boxTinted(pose, buffer, BestiaryModel.FULL_BRIGHT,
                    -0.18F, 2.00F, 0.282F, -0.06F, 2.09F, 0.30F, red, green, blue, 255, BestiaryModel.GLOW);
            BestiaryModel.boxTinted(pose, buffer, BestiaryModel.FULL_BRIGHT,
                    0.06F, 2.00F, 0.282F, 0.18F, 2.09F, 0.30F, red, green, blue, 255, BestiaryModel.GLOW);
            for (int i = 0; i < 4; i++) {
                float orbit = (float) Math.toRadians(age * 2.4F + i * 90.0F);
                float px = Mth.cos(orbit) * 0.92F;
                float pz = Mth.sin(orbit) * 0.82F;
                float py = 1.32F + Mth.sin(age * 0.08F + i * 1.7F) * 0.22F;
                float half = 0.10F + (i % 2) * 0.035F;
                BestiaryModel.box(pose, buffer, BestiaryModel.FULL_BRIGHT,
                        px - half, py - half, pz - half, px + half, py + half, pz + half, BestiaryModel.METAL);
            }
        });
    }

    /** Skill 1, Solar Flare: six ascending coils ending in a blazing crested head. */
    private static void renderStarSerpent(
            PoseStack poseStack, SubmitNodeCollector collector, int light,
            BestiaryModel.Region skin, int accent, float age, float attack) {
        final int red = (accent >> 16) & 255;
        final int green = (accent >> 8) & 255;
        final int blue = accent & 255;
        collector.submitCustomGeometry(poseStack, RENDER_TYPE, (pose, buffer) -> {
            for (int i = 0; i < 6; i++) {
                float sway = Mth.sin(age * 0.11F + i * 0.85F) * 0.24F;
                float y = 0.05F + i * 0.27F;
                float z = sway + attack * i * 0.06F;
                float half = 0.34F - i * 0.032F;
                BestiaryModel.box(pose, buffer, light, -half, y, z - half, half, y + 0.30F, z + half, skin);
                if (i % 2 == 1) {
                    BestiaryModel.boxTinted(pose, buffer, BestiaryModel.FULL_BRIGHT,
                            -half * 0.55F, y + 0.09F, z + half, half * 0.55F, y + 0.20F, z + half + 0.018F,
                            red, green, blue, 255, BestiaryModel.GLOW);
                }
            }
            float hz = Mth.sin(age * 0.11F + 5 * 0.85F) * 0.24F + attack * 0.36F;
            BestiaryModel.box(pose, buffer, light, -0.27F, 1.68F, hz - 0.08F, 0.27F, 2.02F, hz + 0.46F, skin);
            BestiaryModel.box(pose, buffer, light, -0.19F, 2.02F, hz - 0.04F, 0.19F, 2.16F, hz + 0.34F, BestiaryModel.DARK);
            for (int side = -1; side <= 1; side += 2) {
                float sx = side * 0.18F;
                BestiaryModel.boxTinted(pose, buffer, BestiaryModel.FULL_BRIGHT,
                        Math.min(sx, sx + side * 0.08F), 1.74F, hz + 0.46F,
                        Math.max(sx, sx + side * 0.08F), 1.82F, hz + 0.485F, red, green, blue, 255, BestiaryModel.GLOW);
                BestiaryModel.boxTinted(pose, buffer, BestiaryModel.FULL_BRIGHT,
                        sx - 0.04F, 2.02F, hz + 0.16F, sx + 0.04F, 2.20F, hz + 0.24F, red, green, blue, 255, BestiaryModel.GLOW);
            }
            BestiaryModel.boxTinted(pose, buffer, BestiaryModel.FULL_BRIGHT,
                    -0.035F, 1.92F, hz + 0.46F, 0.035F, 2.16F, hz + 0.50F, red, green, blue, 255, BestiaryModel.GLOW);
        });
    }

    /** Skill 2, Lunar Tide: a pale domed bell trailing luminous tentacles. */
    private static void renderMoonMedusa(
            PoseStack poseStack, SubmitNodeCollector collector, int light,
            BestiaryModel.Region skin, int accent, float age, float stride) {
        final int red = (accent >> 16) & 255;
        final int green = (accent >> 8) & 255;
        final int blue = accent & 255;
        collector.submitCustomGeometry(poseStack, RENDER_TYPE, (pose, buffer) -> {
            BestiaryModel.box(pose, buffer, light, -0.56F, 1.30F, -0.52F, 0.56F, 1.62F, 0.52F, skin);
            BestiaryModel.box(pose, buffer, light, -0.43F, 1.62F, -0.40F, 0.43F, 1.94F, 0.40F, skin);
            BestiaryModel.box(pose, buffer, light, -0.25F, 1.94F, -0.24F, 0.25F, 2.12F, 0.24F, skin);
            BestiaryModel.box(pose, buffer, light, -0.63F, 1.38F, -0.40F, 0.63F, 1.53F, 0.40F, BestiaryModel.DARK);
            BestiaryModel.boxTinted(pose, buffer, BestiaryModel.FULL_BRIGHT,
                    -0.22F, 1.70F, 0.405F, 0.22F, 1.92F, 0.43F, red, green, blue, 255, BestiaryModel.GLOW);
            BestiaryModel.boxTinted(pose, buffer, BestiaryModel.FULL_BRIGHT,
                    -0.045F, 2.12F, -0.045F, 0.045F, 2.28F, 0.045F, red, green, blue, 255, BestiaryModel.GLOW);
            for (int i = 0; i < 5; i++) {
                float baseX = -0.42F + i * 0.21F;
                float sway = Mth.sin(age * 0.09F + i * 1.2F) * 0.10F + stride * 0.05F * (i - 2);
                float length = 0.46F + (i % 2) * 0.22F;
                float lowY = 1.30F - length;
                if (i % 2 == 0) {
                    BestiaryModel.box(pose, buffer, light,
                            baseX - 0.07F, lowY, -0.07F + sway, baseX + 0.07F, 1.34F, 0.07F + sway, skin);
                } else {
                    BestiaryModel.boxTinted(pose, buffer, BestiaryModel.FULL_BRIGHT,
                            baseX - 0.05F, lowY, -0.05F + sway, baseX + 0.05F, 1.34F, 0.05F + sway,
                            Math.min(255, red + 45), Math.min(255, green + 45), Math.min(255, blue + 45), 255, BestiaryModel.GLOW);
                }
            }
        });
    }

    /** Skill 3, Frost Bloom: a hovering moth with broad frost-rimmed wings. */
    private static void renderFrostMoth(
            PoseStack poseStack, SubmitNodeCollector collector, int light,
            BestiaryModel.Region skin, int accent, float age) {
        final int red = (accent >> 16) & 255;
        final int green = (accent >> 8) & 255;
        final int blue = accent & 255;
        final float flap = Mth.sin(age * 0.32F) * 16.0F;
        collector.submitCustomGeometry(poseStack, RENDER_TYPE, (pose, buffer) -> {
            BestiaryModel.box(pose, buffer, light, -0.18F, 0.92F, -0.22F, 0.18F, 1.72F, 0.22F, skin);
            BestiaryModel.box(pose, buffer, light, -0.23F, 1.68F, -0.18F, 0.23F, 1.98F, 0.25F, BestiaryModel.DARK);
            BestiaryModel.boxTinted(pose, buffer, BestiaryModel.FULL_BRIGHT,
                    -0.16F, 1.78F, 0.252F, -0.06F, 1.88F, 0.27F, red, green, blue, 255, BestiaryModel.GLOW);
            BestiaryModel.boxTinted(pose, buffer, BestiaryModel.FULL_BRIGHT,
                    0.06F, 1.78F, 0.252F, 0.16F, 1.88F, 0.27F, red, green, blue, 255, BestiaryModel.GLOW);
            BestiaryModel.boxTinted(pose, buffer, BestiaryModel.FULL_BRIGHT,
                    -0.055F, 0.80F, -0.13F, 0.055F, 0.95F, 0.13F, red, green, blue, 255, BestiaryModel.GLOW);
            BestiaryModel.boxTinted(pose, buffer, BestiaryModel.FULL_BRIGHT,
                    -0.32F, 1.97F, -0.06F, -0.24F, 2.24F, 0.04F, red, green, blue, 255, BestiaryModel.GLOW);
            BestiaryModel.boxTinted(pose, buffer, BestiaryModel.FULL_BRIGHT,
                    0.24F, 1.97F, -0.06F, 0.32F, 2.24F, 0.04F, red, green, blue, 255, BestiaryModel.GLOW);
        });
        poseStack.pushPose();
        poseStack.translate(-0.12F, 1.55F, 0.0F);
        poseStack.mulPose(Axis.ZP.rotationDegrees(-12.0F + flap));
        collector.submitCustomGeometry(poseStack, RENDER_TYPE, (pose, buffer) -> {
            BestiaryModel.box(pose, buffer, light, -0.94F, -0.18F, -0.045F, 0.0F, 0.34F, 0.045F, skin);
            BestiaryModel.box(pose, buffer, light, -0.72F, -0.54F, -0.04F, 0.0F, -0.08F, 0.04F, skin);
            BestiaryModel.boxTinted(pose, buffer, BestiaryModel.FULL_BRIGHT,
                    -0.95F, -0.16F, -0.02F, -0.87F, 0.32F, 0.02F, red, green, blue, 255, BestiaryModel.GLOW);
        });
        poseStack.popPose();
        poseStack.pushPose();
        poseStack.translate(0.12F, 1.55F, 0.0F);
        poseStack.mulPose(Axis.ZP.rotationDegrees(12.0F - flap));
        collector.submitCustomGeometry(poseStack, RENDER_TYPE, (pose, buffer) -> {
            BestiaryModel.box(pose, buffer, light, 0.0F, -0.18F, -0.045F, 0.94F, 0.34F, 0.045F, skin);
            BestiaryModel.box(pose, buffer, light, 0.0F, -0.54F, -0.04F, 0.72F, -0.08F, 0.04F, skin);
            BestiaryModel.boxTinted(pose, buffer, BestiaryModel.FULL_BRIGHT,
                    0.87F, -0.16F, -0.02F, 0.95F, 0.32F, 0.02F, red, green, blue, 255, BestiaryModel.GLOW);
        });
        poseStack.popPose();
    }

    /** Skill 4, Thunder Choir: a low, four-legged storm hound carrying an arc-spine. */
    private static void renderThunderRaiju(
            PoseStack poseStack, SubmitNodeCollector collector, int light,
            BestiaryModel.Region skin, int accent, float age, float stride) {
        final int red = (accent >> 16) & 255;
        final int green = (accent >> 8) & 255;
        final int blue = accent & 255;
        final float frontLeft = stride * 0.20F;
        final float frontRight = -stride * 0.20F;
        collector.submitCustomGeometry(poseStack, RENDER_TYPE, (pose, buffer) -> {
            BestiaryModel.box(pose, buffer, light, -0.34F, 0.76F, -0.66F, 0.34F, 1.24F, 0.50F, skin);
            BestiaryModel.box(pose, buffer, light, -0.27F, 1.02F, 0.42F, 0.27F, 1.50F, 0.86F, skin);
            BestiaryModel.box(pose, buffer, light, -0.18F, 1.06F, 0.86F, 0.18F, 1.26F, 1.04F, BestiaryModel.DARK);
            BestiaryModel.box(pose, buffer, light, -0.24F, 1.37F, 0.36F, -0.12F, 1.64F, 0.50F, skin);
            BestiaryModel.box(pose, buffer, light, 0.12F, 1.37F, 0.36F, 0.24F, 1.64F, 0.50F, skin);
            BestiaryModel.box(pose, buffer, light, -0.27F, 0.42F, -0.54F + frontLeft, -0.12F, 0.82F, -0.34F + frontLeft, skin);
            BestiaryModel.box(pose, buffer, light, 0.12F, 0.42F, -0.54F + frontRight, 0.27F, 0.82F, -0.34F + frontRight, skin);
            BestiaryModel.box(pose, buffer, light, -0.27F, 0.42F, 0.30F + frontRight, -0.12F, 0.82F, 0.50F + frontRight, skin);
            BestiaryModel.box(pose, buffer, light, 0.12F, 0.42F, 0.30F + frontLeft, 0.27F, 0.82F, 0.50F + frontLeft, skin);
            BestiaryModel.box(pose, buffer, light, -0.12F, 1.02F, -0.98F, 0.12F, 1.18F, -0.64F, skin);
            float tailSway = Mth.sin(age * 0.22F) * 0.10F;
            BestiaryModel.boxTinted(pose, buffer, BestiaryModel.FULL_BRIGHT,
                    -0.06F + tailSway, 1.16F, -1.36F, 0.06F + tailSway, 1.34F, -0.90F, red, green, blue, 255, BestiaryModel.GLOW);
            BestiaryModel.boxTinted(pose, buffer, BestiaryModel.FULL_BRIGHT,
                    -0.22F, 1.13F, 0.865F, -0.11F, 1.21F, 0.89F, red, green, blue, 255, BestiaryModel.GLOW);
            BestiaryModel.boxTinted(pose, buffer, BestiaryModel.FULL_BRIGHT,
                    0.11F, 1.13F, 0.865F, 0.22F, 1.21F, 0.89F, red, green, blue, 255, BestiaryModel.GLOW);
            for (int i = 0; i < 3; i++) {
                float z = -0.46F + i * 0.32F;
                BestiaryModel.boxTinted(pose, buffer, BestiaryModel.FULL_BRIGHT,
                        -0.15F, 1.24F, z, 0.15F, 1.31F, z + 0.12F, red, green, blue, 255, BestiaryModel.GLOW);
            }
        });
    }

    /** Skill 5, Verdant Reaping: a walking grove guardian with glowing sap and thorned boughs. */
    private static void renderThornTreant(
            PoseStack poseStack, SubmitNodeCollector collector, int light,
            BestiaryModel.Region skin, int accent, float age, float attack) {
        final int red = (accent >> 16) & 255;
        final int green = (accent >> 8) & 255;
        final int blue = accent & 255;
        final float branchSway = Mth.sin(age * 0.07F) * 0.09F + attack * 0.22F;
        collector.submitCustomGeometry(poseStack, RENDER_TYPE, (pose, buffer) -> {
            BestiaryModel.box(pose, buffer, light, -0.30F, 0.16F, -0.26F, -0.08F, 0.92F, 0.20F, skin);
            BestiaryModel.box(pose, buffer, light, 0.08F, 0.16F, -0.26F, 0.30F, 0.92F, 0.20F, skin);
            BestiaryModel.box(pose, buffer, light, -0.36F, 0.0F, 0.02F, -0.18F, 0.18F, 0.42F, skin);
            BestiaryModel.box(pose, buffer, light, 0.18F, 0.0F, 0.02F, 0.36F, 0.18F, 0.42F, skin);
            BestiaryModel.box(pose, buffer, light, -0.34F, 0.84F, -0.30F, 0.34F, 1.80F, 0.26F, skin);
            BestiaryModel.box(pose, buffer, light, -0.64F, 1.72F, -0.52F, 0.64F, 2.28F, 0.50F, skin);
            BestiaryModel.box(pose, buffer, light, -0.42F, 2.24F, -0.30F, 0.26F, 2.48F, 0.32F, skin);
            BestiaryModel.boxTinted(pose, buffer, BestiaryModel.FULL_BRIGHT,
                    -0.17F, 1.20F, 0.262F, -0.05F, 1.34F, 0.29F, red, green, blue, 255, BestiaryModel.GLOW);
            BestiaryModel.boxTinted(pose, buffer, BestiaryModel.FULL_BRIGHT,
                    0.05F, 1.20F, 0.262F, 0.17F, 1.34F, 0.29F, red, green, blue, 255, BestiaryModel.GLOW);
            BestiaryModel.boxTinted(pose, buffer, BestiaryModel.FULL_BRIGHT,
                    -0.08F, 1.53F, 0.262F, 0.08F, 1.67F, 0.29F, red, green, blue, 255, BestiaryModel.GLOW);
            BestiaryModel.box(pose, buffer, light, -1.04F, 1.30F + branchSway, -0.13F, -0.42F, 1.54F + branchSway, 0.15F, skin);
            BestiaryModel.box(pose, buffer, light, -1.22F, 1.22F + branchSway, -0.12F, -0.98F, 1.46F + branchSway, 0.14F, skin);
            BestiaryModel.box(pose, buffer, light, 0.42F, 1.30F - branchSway, -0.13F, 1.04F, 1.54F - branchSway, 0.15F, skin);
            BestiaryModel.box(pose, buffer, light, 0.98F, 1.22F - branchSway, -0.12F, 1.22F, 1.46F - branchSway, 0.14F, skin);
            BestiaryModel.boxTinted(pose, buffer, BestiaryModel.FULL_BRIGHT,
                    -1.30F, 1.24F + branchSway, -0.06F, -1.18F, 1.44F + branchSway, 0.08F, red, green, blue, 255, BestiaryModel.GLOW);
            BestiaryModel.boxTinted(pose, buffer, BestiaryModel.FULL_BRIGHT,
                    1.18F, 1.24F - branchSway, -0.06F, 1.30F, 1.44F - branchSway, 0.08F, red, green, blue, 255, BestiaryModel.GLOW);
            BestiaryModel.boxTinted(pose, buffer, BestiaryModel.FULL_BRIGHT,
                    -0.12F, 2.25F, 0.0F, 0.12F, 2.36F, 0.07F, red, green, blue, 255, BestiaryModel.GLOW);
        });
    }

    /** Skill 6, Flare Volley / mirage family: a tall prismatic mantis with folded blade-arms. */
    private static void renderPrismMantis(
            PoseStack poseStack, SubmitNodeCollector collector, int light,
            BestiaryModel.Region skin, int accent, float age, float attack) {
        final int red = (accent >> 16) & 255;
        final int green = (accent >> 8) & 255;
        final int blue = accent & 255;
        final float blade = attack * 0.26F;
        collector.submitCustomGeometry(poseStack, RENDER_TYPE, (pose, buffer) -> {
            BestiaryModel.box(pose, buffer, light, -0.12F, 0.24F, -0.42F, 0.12F, 0.42F, 0.12F, skin);
            BestiaryModel.box(pose, buffer, light, -0.09F, 0.46F, -0.52F, 0.09F, 0.62F, -0.16F, skin);
            BestiaryModel.box(pose, buffer, light, -0.17F, 0.90F, -0.20F, 0.17F, 1.68F, 0.10F, skin);
            BestiaryModel.box(pose, buffer, light, -0.22F, 1.66F, -0.06F, 0.22F, 1.94F, 0.24F, skin);
            BestiaryModel.box(pose, buffer, light, -0.14F, 1.80F, 0.22F, 0.14F, 1.93F, 0.34F, BestiaryModel.DARK);
            BestiaryModel.box(pose, buffer, light, -0.50F, 1.28F, -0.28F, -0.17F, 1.76F, -0.20F, skin);
            BestiaryModel.box(pose, buffer, light, 0.17F, 1.28F, -0.28F, 0.50F, 1.76F, -0.20F, skin);
            BestiaryModel.box(pose, buffer, light, -0.12F, 0.42F, 0.05F, -0.04F, 1.04F, 0.13F, skin);
            BestiaryModel.box(pose, buffer, light, 0.04F, 0.42F, 0.05F, 0.12F, 1.04F, 0.13F, skin);
            BestiaryModel.box(pose, buffer, light, -0.62F, 1.17F, -0.02F, -0.18F, 1.32F, 0.24F, skin);
            BestiaryModel.box(pose, buffer, light, 0.18F, 1.17F, -0.02F, 0.62F, 1.32F, 0.24F, skin);
            BestiaryModel.boxTinted(pose, buffer, BestiaryModel.FULL_BRIGHT,
                    -0.68F, 0.72F + blade, 0.28F + blade, -0.24F, 0.88F + blade, 0.38F + blade, red, green, blue, 255, BestiaryModel.GLOW);
            BestiaryModel.boxTinted(pose, buffer, BestiaryModel.FULL_BRIGHT,
                    0.24F, 0.72F + blade, 0.28F + blade, 0.68F, 0.88F + blade, 0.38F + blade, red, green, blue, 255, BestiaryModel.GLOW);
            BestiaryModel.boxTinted(pose, buffer, BestiaryModel.FULL_BRIGHT,
                    -0.16F, 1.85F, 0.342F, -0.07F, 1.91F, 0.36F, red, green, blue, 255, BestiaryModel.GLOW);
            BestiaryModel.boxTinted(pose, buffer, BestiaryModel.FULL_BRIGHT,
                    0.07F, 1.85F, 0.342F, 0.16F, 1.91F, 0.36F, red, green, blue, 255, BestiaryModel.GLOW);
            BestiaryModel.boxTinted(pose, buffer, BestiaryModel.FULL_BRIGHT,
                    -0.28F, 1.94F, 0.0F, -0.21F, 2.24F, 0.08F, red, green, blue, 255, BestiaryModel.GLOW);
            BestiaryModel.boxTinted(pose, buffer, BestiaryModel.FULL_BRIGHT,
                    0.21F, 1.94F, 0.0F, 0.28F, 2.24F, 0.08F, red, green, blue, 255, BestiaryModel.GLOW);
            BestiaryModel.boxTinted(pose, buffer, BestiaryModel.FULL_BRIGHT,
                    -0.06F, 1.30F, 0.10F, 0.06F, 1.56F, 0.135F, red, green, blue, 255, BestiaryModel.GLOW);
        });
    }

    /** Skill 7, Thorned Expanse: a heavy spiral-horned ram with a burning comet fleece. */
    private static void renderCometRam(
            PoseStack poseStack, SubmitNodeCollector collector, int light,
            BestiaryModel.Region skin, int accent, float age, float stride, float attack) {
        final int red = (accent >> 16) & 255;
        final int green = (accent >> 8) & 255;
        final int blue = accent & 255;
        final float lunge = attack * 0.18F;
        collector.submitCustomGeometry(poseStack, RENDER_TYPE, (pose, buffer) -> {
            BestiaryModel.box(pose, buffer, light, -0.40F, 0.82F, -0.48F, 0.40F, 1.38F, 0.44F, skin);
            BestiaryModel.box(pose, buffer, light, -0.48F, 1.26F, -0.32F, 0.48F, 1.62F, 0.32F, skin);
            BestiaryModel.box(pose, buffer, light, -0.31F, 1.06F, 0.40F + lunge, 0.31F, 1.56F, 0.84F + lunge, skin);
            BestiaryModel.box(pose, buffer, light, -0.22F, 1.02F, 0.82F + lunge, 0.22F, 1.26F, 1.02F + lunge, BestiaryModel.DARK);
            BestiaryModel.box(pose, buffer, light, -0.32F, 0.40F, -0.42F + stride * 0.16F, -0.16F, 0.86F, -0.20F + stride * 0.16F, skin);
            BestiaryModel.box(pose, buffer, light, 0.16F, 0.40F, -0.42F - stride * 0.16F, 0.32F, 0.86F, -0.20F - stride * 0.16F, skin);
            BestiaryModel.box(pose, buffer, light, -0.32F, 0.40F, 0.22F - stride * 0.16F, -0.16F, 0.86F, 0.44F - stride * 0.16F, skin);
            BestiaryModel.box(pose, buffer, light, 0.16F, 0.40F, 0.22F + stride * 0.16F, 0.32F, 0.86F, 0.44F + stride * 0.16F, skin);
            BestiaryModel.box(pose, buffer, light, -0.54F, 1.44F, 0.38F + lunge, -0.36F, 1.84F, 0.62F + lunge, BestiaryModel.BONE);
            BestiaryModel.box(pose, buffer, light, -0.54F, 1.74F, 0.42F + lunge, -0.38F, 1.98F, 0.62F + lunge, BestiaryModel.BONE);
            BestiaryModel.box(pose, buffer, light, -0.46F, 1.88F, 0.46F + lunge, -0.36F, 2.14F, 0.64F + lunge, BestiaryModel.BONE);
            BestiaryModel.box(pose, buffer, light, 0.36F, 1.44F, 0.38F + lunge, 0.54F, 1.84F, 0.62F + lunge, BestiaryModel.BONE);
            BestiaryModel.box(pose, buffer, light, 0.38F, 1.74F, 0.42F + lunge, 0.54F, 1.98F, 0.62F + lunge, BestiaryModel.BONE);
            BestiaryModel.box(pose, buffer, light, 0.36F, 1.88F, 0.46F + lunge, 0.46F, 2.14F, 0.64F + lunge, BestiaryModel.BONE);
            BestiaryModel.boxTinted(pose, buffer, BestiaryModel.FULL_BRIGHT,
                    -0.23F, 1.34F, 0.842F + lunge, -0.09F, 1.45F, 0.87F + lunge, red, green, blue, 255, BestiaryModel.GLOW);
            BestiaryModel.boxTinted(pose, buffer, BestiaryModel.FULL_BRIGHT,
                    0.09F, 1.34F, 0.842F + lunge, 0.23F, 1.45F, 0.87F + lunge, red, green, blue, 255, BestiaryModel.GLOW);
            for (int i = 0; i < 3; i++) {
                float flutter = Mth.sin(age * 0.20F + i * 1.1F) * 0.08F;
                float zEnd = -0.62F - i * 0.28F;
                float half = 0.22F - i * 0.065F;
                BestiaryModel.boxTinted(pose, buffer, BestiaryModel.FULL_BRIGHT,
                        -half + flutter, 1.10F + i * 0.09F, zEnd - 0.30F + flutter, half + flutter, 1.32F + i * 0.09F, zEnd,
                        red, green, blue, 255, BestiaryModel.GLOW);
            }
        });
    }
}
