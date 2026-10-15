package io.github.brainage04.debughudbackport.debug.render;

import net.minecraft.client.renderer.chunk.ChunkRenderDispatcher;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;

/**
 * 26.4's {@code Octree} of render sections, which 26.4 uses for frustum culling and which 1.16.1
 * does not have. Built here from the sections 1.16.1 decided to render this frame.
 */
final class Octree {
    private final Branch root;
    private final BlockPos cameraSectionCenter;

    Octree(SectionPos cameraSection, int renderDistance, int sectionsPerChunk, int minBlockY) {
        int visibleAreaDiameterInSections = renderDistance * 2 + 1;
        int boundingBoxSizeInSections = Mth.smallestEncompassingPowerOfTwo(visibleAreaDiameterInSections);
        int distanceToBBEdgeInBlocks = renderDistance * 16;
        BlockPos cameraSectionOrigin = cameraSection.origin();
        cameraSectionCenter = cameraSection.center();
        int minX = cameraSectionOrigin.getX() - distanceToBBEdgeInBlocks;
        int maxX = minX + boundingBoxSizeInSections * 16 - 1;
        int minY = boundingBoxSizeInSections >= sectionsPerChunk ? minBlockY : cameraSectionOrigin.getY() - distanceToBBEdgeInBlocks;
        int maxY = minY + boundingBoxSizeInSections * 16 - 1;
        int minZ = cameraSectionOrigin.getZ() - distanceToBBEdgeInBlocks;
        int maxZ = minZ + boundingBoxSizeInSections * 16 - 1;
        root = new Branch(new int[] {minX, minY, minZ, maxX, maxY, maxZ});
    }

    boolean add(ChunkRenderDispatcher.RenderChunk section) {
        return root.add(section);
    }

    void visitNodes(Visitor visitor, DebugFrustum frustum, int closeDistance) {
        root.visitNodes(visitor, false, frustum, 0, closeDistance, true);
    }

    private boolean isClose(double minX, double minY, double minZ, double maxX, double maxY, double maxZ, int closeDistance) {
        int cameraX = cameraSectionCenter.getX();
        int cameraY = cameraSectionCenter.getY();
        int cameraZ = cameraSectionCenter.getZ();
        return cameraX > minX - closeDistance && cameraX < maxX + closeDistance
                && cameraY > minY - closeDistance && cameraY < maxY + closeDistance
                && cameraZ > minZ - closeDistance && cameraZ < maxZ + closeDistance;
    }

    interface Node {
        void visitNodes(Visitor visitor, boolean skipFrustumCheck, DebugFrustum frustum, int depth, int closeDistance, boolean isClose);

        AABB getAABB();
    }

    @FunctionalInterface
    interface Visitor {
        void visit(Node node, boolean fullyVisible, int depth, boolean isClose);
    }

    private enum AxisSorting {
        XYZ(4, 2, 1),
        XZY(4, 1, 2),
        YXZ(2, 4, 1),
        YZX(1, 4, 2),
        ZXY(2, 1, 4),
        ZYX(1, 2, 4);

        final int xShift;
        final int yShift;
        final int zShift;

        AxisSorting(int xShift, int yShift, int zShift) {
            this.xShift = xShift;
            this.yShift = yShift;
            this.zShift = zShift;
        }

        static AxisSorting of(int absXDiff, int absYDiff, int absZDiff) {
            if (absXDiff > absYDiff && absXDiff > absZDiff) {
                return absYDiff > absZDiff ? XYZ : XZY;
            } else if (absYDiff > absXDiff && absYDiff > absZDiff) {
                return absXDiff > absZDiff ? YXZ : YZX;
            } else {
                return absXDiff > absYDiff ? ZXY : ZYX;
            }
        }
    }

    private final class Branch implements Node {
        private final Node[] nodes = new Node[8];
        /** Inclusive block bounds: minX, minY, minZ, maxX, maxY, maxZ. */
        private final int[] box;
        private final int centerX;
        private final int centerY;
        private final int centerZ;
        private final AxisSorting sorting;
        private final boolean cameraXDiffNegative;
        private final boolean cameraYDiffNegative;
        private final boolean cameraZDiffNegative;

        Branch(int[] box) {
            this.box = box;
            centerX = box[0] + (box[3] - box[0] + 1) / 2;
            centerY = box[1] + (box[4] - box[1] + 1) / 2;
            centerZ = box[2] + (box[5] - box[2] + 1) / 2;
            int cameraXDiff = cameraSectionCenter.getX() - centerX;
            int cameraYDiff = cameraSectionCenter.getY() - centerY;
            int cameraZDiff = cameraSectionCenter.getZ() - centerZ;
            sorting = AxisSorting.of(Math.abs(cameraXDiff), Math.abs(cameraYDiff), Math.abs(cameraZDiff));
            cameraXDiffNegative = cameraXDiff < 0;
            cameraYDiffNegative = cameraYDiff < 0;
            cameraZDiffNegative = cameraZDiff < 0;
        }

        boolean add(ChunkRenderDispatcher.RenderChunk section) {
            BlockPos origin = section.getOrigin();
            boolean sectionXDiffNegative = origin.getX() - centerX < 0;
            boolean sectionYDiffNegative = origin.getY() - centerY < 0;
            boolean sectionZDiffNegative = origin.getZ() - centerZ < 0;
            int index = 0;
            if (sectionXDiffNegative != cameraXDiffNegative) {
                index += sorting.xShift;
            }
            if (sectionYDiffNegative != cameraYDiffNegative) {
                index += sorting.yShift;
            }
            if (sectionZDiffNegative != cameraZDiffNegative) {
                index += sorting.zShift;
            }
            if (box[3] - box[0] + 1 == 32) {
                boolean alreadyExisted = nodes[index] != null;
                nodes[index] = new Leaf(section);
                return !alreadyExisted;
            } else if (nodes[index] != null) {
                return ((Branch) nodes[index]).add(section);
            } else {
                Branch branch = new Branch(childBox(sectionXDiffNegative, sectionYDiffNegative, sectionZDiffNegative));
                nodes[index] = branch;
                return branch.add(section);
            }
        }

        private int[] childBox(boolean negativeX, boolean negativeY, boolean negativeZ) {
            return new int[] {
                negativeX ? box[0] : centerX,
                negativeY ? box[1] : centerY,
                negativeZ ? box[2] : centerZ,
                negativeX ? centerX - 1 : box[3],
                negativeY ? centerY - 1 : box[4],
                negativeZ ? centerZ - 1 : box[5]
            };
        }

        @Override
        public void visitNodes(Visitor visitor, boolean skipFrustumCheck, DebugFrustum frustum, int depth, int closeDistance, boolean isClose) {
            boolean isVisible = skipFrustumCheck;
            if (!skipFrustumCheck) {
                int checkResult = frustum.cubeInFrustum(box[0], box[1], box[2], box[3] + 1, box[4] + 1, box[5] + 1);
                skipFrustumCheck = checkResult == DebugFrustum.INSIDE;
                isVisible = checkResult == DebugFrustum.INSIDE || checkResult == DebugFrustum.INTERSECT;
            }
            if (isVisible) {
                isClose = isClose && Octree.this.isClose(box[0], box[1], box[2], box[3], box[4], box[5], closeDistance);
                visitor.visit(this, skipFrustumCheck, depth, isClose);
                for (Node node : nodes) {
                    if (node != null) {
                        node.visitNodes(visitor, skipFrustumCheck, frustum, depth + 1, closeDistance, isClose);
                    }
                }
            }
        }

        @Override
        public AABB getAABB() {
            return new AABB(box[0], box[1], box[2], box[3] + 1, box[4] + 1, box[5] + 1);
        }
    }

    private final class Leaf implements Node {
        private final ChunkRenderDispatcher.RenderChunk section;

        Leaf(ChunkRenderDispatcher.RenderChunk section) {
            this.section = section;
        }

        @Override
        public void visitNodes(Visitor visitor, boolean skipFrustumCheck, DebugFrustum frustum, int depth, int closeDistance, boolean isClose) {
            AABB box = getAABB();
            if (skipFrustumCheck || frustum.isVisible(box)) {
                isClose = isClose && Octree.this.isClose(box.minX, box.minY, box.minZ, box.maxX, box.maxY, box.maxZ, closeDistance);
                visitor.visit(this, skipFrustumCheck, depth, isClose);
            }
        }

        @Override
        public AABB getAABB() {
            BlockPos origin = section.getOrigin();
            return new AABB(origin.getX(), origin.getY(), origin.getZ(), origin.getX() + 16, origin.getY() + 16, origin.getZ() + 16);
        }
    }
}
