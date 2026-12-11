package io.github.brainage04.debughudbackport.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.brainage04.debughudbackport.DebugHudBackport;
import io.github.brainage04.debughudbackport.debug.DiscardingList;
import io.github.brainage04.debughudbackport.debug.IVanillaOverlay;
import io.github.brainage04.debughudbackport.debug.VanillaLines;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.DebugScreenOverlay;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * The lines other mods add to vanilla's two lists are taken by running vanilla's own {@code
 * drawGameInformation} and {@code drawSystemInformation} with each list swapped for a {@link
 * DiscardingList} as it is stored in their local variable: everything that happens to the list
 * before that point (a mod's redirect of the getter call, an injection into the getter) is in the
 * real list that is kept, and nothing is drawn, whichever way a mod draws the list.
 */
@Mixin(DebugScreenOverlay.class)
public abstract class DebugScreenOverlayMixin implements IVanillaOverlay {
    @Shadow @Nullable private ChunkPos lastPos;

    @Shadow @Final private Minecraft minecraft;

    @Shadow private HitResult block;

    @Shadow private HitResult liquid;

    @Unique private boolean debughudbackport$drewGroups;

    @Unique private boolean debughudbackport$capturing;

    @Unique @Nullable private List<String> debughudbackport$gameList;

    @Unique @Nullable private DiscardingList debughudbackport$gameSwap;

    @Unique @Nullable private List<String> debughudbackport$systemList;

    @Unique @Nullable private DiscardingList debughudbackport$systemSwap;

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
    public void debughudbackport$moveTo(@Nullable final ChunkPos pos) {
        if (!Objects.equals(this.lastPos, pos)) {
            this.lastPos = pos;
            this.clearChunkCache();
        }
    }

    @Override
    @Nullable
    public LevelChunk debughudbackport$clientChunk() {
        return this.lastPos == null ? null : this.getClientChunk();
    }

    @Override
    @Nullable
    public LevelChunk debughudbackport$serverChunk() {
        return this.lastPos == null ? null : this.getServerChunk();
    }

    @Override
    @Nullable
    public VanillaLines.Result debughudbackport$vanillaLines(final PoseStack poseStack) {
        this.debughudbackport$gameList = null;
        this.debughudbackport$systemList = null;
        this.debughudbackport$capturing = true;
        try {
            this.drawGameInformation(poseStack);
            this.drawSystemInformation(poseStack);
        } finally {
            this.debughudbackport$capturing = false;
        }
        final List<String> game = this.debughudbackport$gameList;
        final List<String> system = this.debughudbackport$systemList;
        final DiscardingList gameSwap = this.debughudbackport$gameSwap;
        final DiscardingList systemSwap = this.debughudbackport$systemSwap;
        this.debughudbackport$gameList = null;
        this.debughudbackport$systemList = null;
        this.debughudbackport$gameSwap = null;
        this.debughudbackport$systemSwap = null;
        if (game == null || system == null || gameSwap == null || systemSwap == null) {
            return null;
        }
        // Lines a mod appended after the list was stored come last, as they would on screen.
        final List<String> gameLines = new ArrayList<>(game);
        gameLines.addAll(gameSwap.added());
        final List<String> systemLines = new ArrayList<>(system);
        systemLines.addAll(systemSwap.added());
        return VanillaLines.classify(
                this.minecraft,
                gameLines,
                systemLines,
                this.debughudbackport$targetBody(this.block, false),
                this.debughudbackport$targetBody(this.liquid, true));
    }

    @Unique
    private int debughudbackport$targetBody(@Nullable final HitResult hit, final boolean fluid) {
        if (hit == null || hit.getType() != HitResult.Type.BLOCK) {
            return 0;
        }
        final BlockHitResult blockHit = (BlockHitResult) hit;
        if (fluid) {
            final FluidState state = this.minecraft.level.getFluidState(blockHit.getBlockPos());
            return 1
                    + state.getValues().size()
                    + this.minecraft
                            .getConnection()
                            .getTags()
                            .getFluids()
                            .getMatchingTags(state.getType())
                            .size();
        }
        final BlockState state = this.minecraft.level.getBlockState(blockHit.getBlockPos());
        return 1
                + state.getValues().size()
                + this.minecraft
                        .getConnection()
                        .getTags()
                        .getBlocks()
                        .getMatchingTags(state.getBlock())
                        .size();
    }

    @ModifyVariable(method = "drawGameInformation", at = @At("STORE"), ordinal = 0)
    private List<String> debughudbackport$takeGameList(final List<String> list) {
        if (!this.debughudbackport$capturing) {
            return list;
        }
        this.debughudbackport$gameList = list;
        this.debughudbackport$gameSwap = new DiscardingList();
        return this.debughudbackport$gameSwap;
    }

    @ModifyVariable(method = "drawSystemInformation", at = @At("STORE"), ordinal = 0)
    private List<String> debughudbackport$takeSystemList(final List<String> list) {
        if (!this.debughudbackport$capturing) {
            return list;
        }
        this.debughudbackport$systemList = list;
        this.debughudbackport$systemSwap = new DiscardingList();
        return this.debughudbackport$systemSwap;
    }

    @Inject(method = "drawGameInformation", at = @At("HEAD"), cancellable = true)
    private void debughudbackport$renderGroups(final PoseStack poseStack, final CallbackInfo ci) {
        if (this.debughudbackport$capturing) {
            return;
        }
        this.debughudbackport$drewGroups = DebugHudBackport.renderer().render(poseStack, this);
        if (this.debughudbackport$drewGroups) {
            ci.cancel();
        }
    }

    @Inject(method = "drawSystemInformation", at = @At("HEAD"), cancellable = true)
    private void debughudbackport$skipSystemInformation(
            final PoseStack poseStack, final CallbackInfo ci) {
        if (!this.debughudbackport$capturing && this.debughudbackport$drewGroups) {
            ci.cancel();
        }
    }
}
