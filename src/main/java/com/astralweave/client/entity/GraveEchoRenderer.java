package com.astralweave.client.entity;

import com.astralweave.bestiary.GraveEcho;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;

/** Renderer for the short-lived summoned grave echo: a tattered indigo wisp with two pale eyes. */
public final class GraveEchoRenderer extends EntityRenderer<GraveEcho, BestiaryMobRenderState> {
    private static final Identifier TEXTURE =
            Identifier.fromNamespaceAndPath("astralweave", "textures/entity/bestiary_atlas.png");
    private static final RenderType RENDER_TYPE = RenderTypes.entityCutout(TEXTURE);

    public GraveEchoRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.shadowRadius = 0.42F;
        this.shadowStrength = 0.45F;
    }

    @Override
    public BestiaryMobRenderState createRenderState() {
        return new BestiaryMobRenderState();
    }

    @Override
    public void extractRenderState(GraveEcho entity, BestiaryMobRenderState state, float partialTicks) {
        super.extractRenderState(entity, state, partialTicks);
        state.bodyRot = Mth.rotLerp(partialTicks, entity.yBodyRotO, entity.yBodyRot);
        state.attackTime = entity.getAttackAnim(partialTicks);
        state.walkPos = entity.walkAnimation.position(partialTicks);
        state.walkSpeed = entity.walkAnimation.speed(partialTicks);
        state.speciesIndex = 23;
        state.bodyPlanIndex = 4;
        state.accent = 0x7DF2FF;
        state.modelScale = 0.82F;
    }

    @Override
    public void submit(
            BestiaryMobRenderState state,
            PoseStack poseStack,
            SubmitNodeCollector submitNodeCollector,
            CameraRenderState camera) {
        final int light = state.lightCoords;
        final float age = state.ageInTicks;
        final BestiaryModel.Region skin = BestiaryModel.skin(state.speciesIndex);
        poseStack.pushPose();
        poseStack.mulPose(Axis.YP.rotationDegrees(-state.bodyRot));
        poseStack.scale(state.modelScale, state.modelScale, state.modelScale);
        submitNodeCollector.submitCustomGeometry(poseStack, RENDER_TYPE, (pose, buffer) -> {
            BestiaryModel.box(pose, buffer, light, -0.27F, 0.08F, -0.18F, 0.27F, 0.58F, 0.18F, skin);
            BestiaryModel.box(pose, buffer, light, -0.34F, 0.65F, -0.22F, 0.34F, 1.25F, 0.22F, skin);
            BestiaryModel.box(pose, buffer, light, -0.24F, 1.25F, -0.18F, 0.24F, 1.66F, 0.20F, BestiaryModel.DARK);
            BestiaryModel.box(pose, buffer, light, -0.40F, 0.92F, -0.13F, -0.26F, 1.35F, 0.13F, skin);
            BestiaryModel.box(pose, buffer, light, 0.26F, 0.92F, -0.13F, 0.40F, 1.35F, 0.13F, skin);
            BestiaryModel.boxTinted(pose, buffer, BestiaryModel.FULL_BRIGHT,
                    -0.15F, 1.42F, 0.205F, -0.06F, 1.50F, 0.225F, 180, 245, 255, 255, BestiaryModel.GLOW);
            BestiaryModel.boxTinted(pose, buffer, BestiaryModel.FULL_BRIGHT,
                    0.06F, 1.42F, 0.205F, 0.15F, 1.50F, 0.225F, 180, 245, 255, 255, BestiaryModel.GLOW);
            BestiaryModel.boxTinted(pose, buffer, BestiaryModel.FULL_BRIGHT,
                    -0.08F, 0.78F + Mth.sin(age * 0.18F) * 0.05F, 0.225F,
                    0.08F, 0.98F + Mth.sin(age * 0.18F) * 0.05F, 0.245F, 120, 220, 255, 255, BestiaryModel.GLOW);
            BestiaryModel.box(pose, buffer, light, -0.20F, -0.10F + Mth.sin(age * 0.14F) * 0.04F, -0.12F,
                    0.20F, 0.12F, 0.12F, skin);
        });
        poseStack.popPose();
        super.submit(state, poseStack, submitNodeCollector, camera);
    }
}
