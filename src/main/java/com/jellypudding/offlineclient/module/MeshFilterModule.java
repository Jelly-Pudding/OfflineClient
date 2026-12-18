package com.jellypudding.offlineclient.module;

import com.jellypudding.offlineclient.event.Subscribe;
import com.jellypudding.offlineclient.event.events.TickEvent;
import com.jellypudding.offlineclient.render.TerrainAlpha;
import com.jellypudding.offlineclient.setting.NumberSetting;
import com.jellypudding.offlineclient.util.ChunkRebuild;
import net.minecraft.world.level.block.Block;

import java.util.Set;

// Worker threads read the block set and the opacity. Both are replaced whole and the chunks rebuilt
// whenever a setting changes.
public abstract class MeshFilterModule extends Module {

    protected final NumberSetting opacity;

    private volatile Set<Block> listed = Set.of();
    private volatile int alpha;
    private final ChunkRebuild rebuild = new ChunkRebuild();

    protected MeshFilterModule(String name, String description, String opacityText) {
        super(name, description, Category.RENDER);
        opacity = new NumberSetting("Opacity", opacityText, 0, 0, 100, 5, "%").max(100);
    }

    protected abstract Set<Block> chosenBlocks();

    @Override
    public ExclusivityGroup getExclusivityGroup() {
        return ExclusivityGroup.MESH_FILTER;
    }

    protected boolean snapshotExtra() {
        return false;
    }

    @Override
    protected void onEnable() {
        snapshot();
        ChunkRebuild.now();
    }

    @Override
    protected void onDisable() {
        ChunkRebuild.now();
    }

    @Subscribe
    private void onTick(TickEvent event) {
        rebuild.tick(snapshot());
    }

    private boolean snapshot() {
        Set<Block> next = Set.copyOf(chosenBlocks());
        int nextAlpha = TerrainAlpha.read() ? (int) Math.round(opacity.getValue() / 100.0 * 255.0) : 0;
        boolean changed = snapshotExtra();
        if (!next.equals(listed) || nextAlpha != alpha) {
            listed = next;
            alpha = nextAlpha;
            changed = true;
        }
        return changed;
    }

    protected final boolean listed(Block block) {
        return listed.contains(block);
    }

    protected final boolean seeThrough() {
        return alpha > 0;
    }

    // Zero skips the block and anything short of full is the alpha of a see through copy. Minus one
    // leaves it alone.
    protected final int hiddenAlpha() {
        int a = alpha;
        return a >= 255 ? -1 : a;
    }
}
