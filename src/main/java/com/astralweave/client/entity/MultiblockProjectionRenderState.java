package com.astralweave.client.entity;

import com.astralweave.projection.Blueprint;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.core.BlockPos;

public class MultiblockProjectionRenderState extends EntityRenderState {
    public Blueprint blueprint = Blueprint.STARHAVEN_OBSERVATORY;
    public BlockPos anchor = BlockPos.ZERO;
    public boolean[] placed = new boolean[0];
    public float progress;
}
