package io.github.brainage04.debughudbackport.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.brainage04.debughudbackport.DebugHudBackport;
import io.github.brainage04.debughudbackport.debug.DiscardingList;
import io.github.brainage04.debughudbackport.debug.VanillaLines;
import io.github.brainage04.debughudbackport.debug.VanillaOverlay;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import javax.annotation.Nullable;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.DebugScreenOverlay;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Replaces the two text columns of the 1.16.1 debug screen with the grouped layout. The fps/tps
 * charts that {@code DebugScreenOverlay.render} draws afterwards are left alone. When the renderer
 * leaves the screen to vanilla (the speedrun edition, when its groups would not fit), vanilla's
 * own columns are drawn instead; both read vanilla's chunk cache ({@link VanillaOverlay}).
 *
 * <p>For that edition the lines other mods add to vanilla's two lists are taken by running vanilla's
 * own {@code drawGameInformation} and {@code drawSystemInformation} with each list swapped for a
 * {@link DiscardingList} as it is stored in their local variable: everything that happens to the
 * list before that point (a mod's redirect of the getter call, an injection into the getter) is in
 * the real list that is kept, and nothing is drawn, whichever way a mod draws the list.
 */
@Mixin(DebugScreenOverlay.class)
public abstract class DebugScreenOverlayMixin implements VanillaOverlay {
    @Shadow
    @Nullable
    private ChunkPos lastPos;

    @Shadow
    @Final
    private Minecraft minecraft;

    @Shadow
    private HitResult block;

    @Shadow
    private HitResult liquid;

    @Unique
    private boolean debughudbackport$drewGroups;

    @Unique
    private boolean debughudbackport$capturing;

    @Unique
    @Nullable
    private List<String> debughudbackport$gameList;

    @Unique
    @Nullable
    private DiscardingList debughudbackport$gameSwap;

    @Unique
    @Nullable
    private List<String> debughudbackport$systemList;

    @Unique
    @Nullable
    private DiscardingList debughudbackport$systemSwap;

    @Shadow
    protected abstract void drawGameInformation(PoseStack poseStack);

    @Shadow
    protected abstract void drawSystemInformation(PoseStack poseStack);

    @Shadow
    public abstract void clearChunkCache();

    @Shadow
    @Nullable
    private LevelChunk getClientChunk() {
        throw new AssertionError();
    }

    @Shadow
    @Nullable
    private LevelChunk getServerChunk() {
        throw new AssertionError();
    }

    @Override
    public void debughudbackport$moveTo(@Nullable ChunkPos pos) {
        if (!Objects.equals(lastPos, pos)) {
            lastPos = pos;
            clearChunkCache();
        }
    }

    @Override
    @Nullable
    public LevelChunk debughudbackport$clientChunk() {
        return lastPos == null ? null : getClientChunk();
    }

    @Override
    @Nullable
    public LevelChunk debughudbackport$serverChunk() {
        return lastPos == null ? null : getServerChunk();
    }

    @Override
    @Nullable
    public List<String> debughudbackport$unaccountedLines(PoseStack poseStack) {
        debughudbackport$gameList = null;
        debughudbackport$systemList = null;
        debughudbackport$capturing = true;
        try {
            drawGameInformation(poseStack);
            drawSystemInformation(poseStack);
        } finally {
            debughudbackport$capturing = false;
        }
        List<String> game = debughudbackport$gameList;
        List<String> system = debughudbackport$systemList;
        DiscardingList gameSwap = debughudbackport$gameSwap;
        DiscardingList systemSwap = debughudbackport$systemSwap;
        debughudbackport$gameList = null;
        debughudbackport$systemList = null;
        debughudbackport$gameSwap = null;
        debughudbackport$systemSwap = null;
        if (game == null || system == null || gameSwap == null || systemSwap == null) {
            return null;
        }
        // Lines a mod appended after the list was stored come last, as they would on screen.
        List<String> gameLines = new ArrayList<>(game);
        gameLines.addAll(gameSwap.added());
        List<String> systemLines = new ArrayList<>(system);
        systemLines.addAll(systemSwap.added());
        return VanillaLines.unaccounted(minecraft, gameLines, systemLines, debughudbackport$targetBody(block, false), debughudbackport$targetBody(liquid, true));
    }

    /** How many lines vanilla prints under a Targeted Block or Targeted Fluid heading. */
    @Unique
    private int debughudbackport$targetBody(@Nullable HitResult hit, boolean fluid) {
        if (hit == null || hit.getType() != HitResult.Type.BLOCK) {
            return 0;
        }
        BlockHitResult blockHit = (BlockHitResult) hit;
        if (fluid) {
            FluidState state = minecraft.level.getFluidState(blockHit.getBlockPos());
            return 1 + state.getValues().size() + minecraft.getConnection().getTags().getFluids().getMatchingTags(state.getType()).size();
        }
        BlockState state = minecraft.level.getBlockState(blockHit.getBlockPos());
        return 1 + state.getValues().size() + minecraft.getConnection().getTags().getBlocks().getMatchingTags(state.getBlock()).size();
    }

    @ModifyVariable(method = "drawGameInformation", at = @At("STORE"), ordinal = 0)
    private List<String> debughudbackport$takeGameList(List<String> list) {
        if (!debughudbackport$capturing) {
            return list;
        }
        debughudbackport$gameList = list;
        debughudbackport$gameSwap = new DiscardingList();
        return debughudbackport$gameSwap;
    }

    @ModifyVariable(method = "drawSystemInformation", at = @At("STORE"), ordinal = 0)
    private List<String> debughudbackport$takeSystemList(List<String> list) {
        if (!debughudbackport$capturing) {
            return list;
        }
        debughudbackport$systemList = list;
        debughudbackport$systemSwap = new DiscardingList();
        return debughudbackport$systemSwap;
    }

    @Inject(method = "drawGameInformation", at = @At("HEAD"), cancellable = true)
    private void debughudbackport$renderGroups(PoseStack poseStack, CallbackInfo ci) {
        if (debughudbackport$capturing) {
            return;
        }
        debughudbackport$drewGroups = DebugHudBackport.renderer().render(poseStack, this);
        if (debughudbackport$drewGroups) {
            ci.cancel();
        }
    }

    @Inject(method = "drawSystemInformation", at = @At("HEAD"), cancellable = true)
    private void debughudbackport$skipSystemInformation(PoseStack poseStack, CallbackInfo ci) {
        if (!debughudbackport$capturing && debughudbackport$drewGroups) {
            ci.cancel();
        }
    }
}
