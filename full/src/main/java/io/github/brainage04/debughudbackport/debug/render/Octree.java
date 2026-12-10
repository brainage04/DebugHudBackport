package io.github.brainage04.debughudbackport.debug.render;

import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;

final class Octree {

    private static final int LEAF_NODE_SIZE = 32;
    private static final int SECTION_SIZE = 16;
    private static final int CHILD_COUNT = 8;
    private static final int BOX_MAX_X = 3;
    private static final int BOX_MAX_Y = 4;
    private static final int BOX_MAX_Z = 5;
    private final Branch root;
    private final BlockPos cameraSectionCenter;

    Octree(
            final SectionPos cameraSection,
            final int renderDistance,
            final int sectionsPerChunk,
            final int minBlockY) {
        final int visibleAreaDiameterInSections = renderDistance * 2 + 1;
        final int boundingBoxSizeInSections =
                Mth.smallestEncompassingPowerOfTwo(visibleAreaDiameterInSections);
        final int distanceToBBEdgeInBlocks = renderDistance * 16;
        final BlockPos cameraSectionOrigin = cameraSection.origin();
        this.cameraSectionCenter = cameraSection.center();
        final int minX = cameraSectionOrigin.getX() - distanceToBBEdgeInBlocks;
        final int maxX = minX + boundingBoxSizeInSections * 16 - 1;
        final int minY =
                boundingBoxSizeInSections >= sectionsPerChunk
                        ? minBlockY
                        : cameraSectionOrigin.getY() - distanceToBBEdgeInBlocks;
        final int maxY = minY + boundingBoxSizeInSections * 16 - 1;
        final int minZ = cameraSectionOrigin.getZ() - distanceToBBEdgeInBlocks;
        final int maxZ = minZ + boundingBoxSizeInSections * 16 - 1;
        this.root = new Branch(new int[] {minX, minY, minZ, maxX, maxY, maxZ});
    }

    boolean add(final BlockPos sectionOrigin) {
        return this.root.add(sectionOrigin);
    }

    void visitNodes(final IVisitor visitor, final DebugFrustum frustum, final int closeDistance) {
        this.root.visitNodes(visitor, false, frustum, 0, closeDistance, true);
    }

    private boolean isClose(
            final double minX,
            final double minY,
            final double minZ,
            final double maxX,
            final double maxY,
            final double maxZ,
            final int closeDistance) {
        final int cameraX = this.cameraSectionCenter.getX();
        final int cameraY = this.cameraSectionCenter.getY();
        final int cameraZ = this.cameraSectionCenter.getZ();
        return cameraX > minX - closeDistance
                && cameraX < maxX + closeDistance
                && cameraY > minY - closeDistance
                && cameraY < maxY + closeDistance
                && cameraZ > minZ - closeDistance
                && cameraZ < maxZ + closeDistance;
    }

    interface INode {
        void visitNodes(
                IVisitor visitor,
                boolean skipFrustumCheck,
                DebugFrustum frustum,
                int depth,
                int closeDistance,
                boolean isClose);

        AABB getAABB();
    }

    @FunctionalInterface
    interface IVisitor {
        void visit(INode node, boolean fullyVisible, int depth, boolean isClose);
    }

    private enum EnumAxisSorting {
        XYZ(4, 2, 1),
        XZY(4, 1, 2),
        YXZ(2, 4, 1),
        YZX(1, 4, 2),
        ZXY(2, 1, 4),
        ZYX(1, 2, 4);

        final int xShift;
        final int yShift;
        final int zShift;

        EnumAxisSorting(final int xShift, final int yShift, final int zShift) {
            this.xShift = xShift;
            this.yShift = yShift;
            this.zShift = zShift;
        }

        static EnumAxisSorting of(final int absXDiff, final int absYDiff, final int absZDiff) {
            if (absXDiff > absYDiff && absXDiff > absZDiff) {
                return absYDiff > absZDiff ? XYZ : XZY;
            } else if (absYDiff > absXDiff && absYDiff > absZDiff) {
                return absXDiff > absZDiff ? YXZ : YZX;
            } else {
                return absXDiff > absYDiff ? ZXY : ZYX;
            }
        }
    }

    private final class Branch implements INode {
        private final INode[] nodes = new INode[CHILD_COUNT];
        private final int[] box;
        private final int centerX;
        private final int centerY;
        private final int centerZ;
        private final EnumAxisSorting sorting;
        private final boolean cameraXDiffNegative;
        private final boolean cameraYDiffNegative;
        private final boolean cameraZDiffNegative;

        Branch(final int[] box) {
            this.box = box;
            this.centerX = box[0] + (box[BOX_MAX_X] - box[0] + 1) / 2;
            this.centerY = box[1] + (box[BOX_MAX_Y] - box[1] + 1) / 2;
            this.centerZ = box[2] + (box[BOX_MAX_Z] - box[2] + 1) / 2;
            final int cameraXDiff = Octree.this.cameraSectionCenter.getX() - this.centerX;
            final int cameraYDiff = Octree.this.cameraSectionCenter.getY() - this.centerY;
            final int cameraZDiff = Octree.this.cameraSectionCenter.getZ() - this.centerZ;
            this.sorting =
                    EnumAxisSorting.of(
                            Math.abs(cameraXDiff), Math.abs(cameraYDiff), Math.abs(cameraZDiff));
            this.cameraXDiffNegative = cameraXDiff < 0;
            this.cameraYDiffNegative = cameraYDiff < 0;
            this.cameraZDiffNegative = cameraZDiff < 0;
        }

        boolean add(final BlockPos origin) {
            final boolean sectionXDiffNegative = origin.getX() - this.centerX < 0;
            final boolean sectionYDiffNegative = origin.getY() - this.centerY < 0;
            final boolean sectionZDiffNegative = origin.getZ() - this.centerZ < 0;
            int index = 0;
            if (sectionXDiffNegative != this.cameraXDiffNegative) {
                index += this.sorting.xShift;
            }
            if (sectionYDiffNegative != this.cameraYDiffNegative) {
                index += this.sorting.yShift;
            }
            if (sectionZDiffNegative != this.cameraZDiffNegative) {
                index += this.sorting.zShift;
            }
            if (this.box[BOX_MAX_X] - this.box[0] + 1 == LEAF_NODE_SIZE) {
                final boolean alreadyExisted = this.nodes[index] != null;
                this.nodes[index] = new Leaf(origin);
                return !alreadyExisted;
            } else if (this.nodes[index] != null) {
                return ((Branch) this.nodes[index]).add(origin);
            } else {
                final Branch branch =
                        new Branch(
                                this.childBox(
                                        sectionXDiffNegative,
                                        sectionYDiffNegative,
                                        sectionZDiffNegative));
                this.nodes[index] = branch;
                return branch.add(origin);
            }
        }

        private int[] childBox(
                final boolean negativeX, final boolean negativeY, final boolean negativeZ) {
            return new int[] {
                negativeX ? this.box[0] : this.centerX,
                negativeY ? this.box[1] : this.centerY,
                negativeZ ? this.box[2] : this.centerZ,
                negativeX ? this.centerX - 1 : this.box[BOX_MAX_X],
                negativeY ? this.centerY - 1 : this.box[BOX_MAX_Y],
                negativeZ ? this.centerZ - 1 : this.box[BOX_MAX_Z]
            };
        }

        @Override
        public void visitNodes(
                final IVisitor visitor,
                final boolean skipFrustumCheck,
                final DebugFrustum frustum,
                final int depth,
                final int closeDistance,
                final boolean isClose) {
            boolean isVisible = skipFrustumCheck;
            boolean childSkipFrustumCheck = skipFrustumCheck;
            if (!skipFrustumCheck) {
                final int checkResult =
                        frustum.cubeInFrustum(
                                this.box[0],
                                this.box[1],
                                this.box[2],
                                this.box[BOX_MAX_X] + 1,
                                this.box[BOX_MAX_Y] + 1,
                                this.box[BOX_MAX_Z] + 1);
                childSkipFrustumCheck = checkResult == DebugFrustum.INSIDE;
                isVisible =
                        checkResult == DebugFrustum.INSIDE || checkResult == DebugFrustum.INTERSECT;
            }
            if (isVisible) {
                final boolean nodeIsClose =
                        isClose
                                && Octree.this.isClose(
                                        this.box[0],
                                        this.box[1],
                                        this.box[2],
                                        this.box[BOX_MAX_X],
                                        this.box[BOX_MAX_Y],
                                        this.box[BOX_MAX_Z],
                                        closeDistance);
                visitor.visit(this, childSkipFrustumCheck, depth, nodeIsClose);
                for (INode node : this.nodes) {
                    if (node != null) {
                        node.visitNodes(
                                visitor,
                                childSkipFrustumCheck,
                                frustum,
                                depth + 1,
                                closeDistance,
                                nodeIsClose);
                    }
                }
            }
        }

        @Override
        public AABB getAABB() {
            return new AABB(
                    this.box[0],
                    this.box[1],
                    this.box[2],
                    this.box[BOX_MAX_X] + 1,
                    this.box[BOX_MAX_Y] + 1,
                    this.box[BOX_MAX_Z] + 1);
        }
    }

    private final class Leaf implements INode {
        private final BlockPos origin;

        Leaf(final BlockPos origin) {
            this.origin = origin;
        }

        @Override
        public void visitNodes(
                final IVisitor visitor,
                final boolean skipFrustumCheck,
                final DebugFrustum frustum,
                final int depth,
                final int closeDistance,
                final boolean isClose) {
            final AABB box = this.getAABB();
            if (skipFrustumCheck || frustum.isVisible(box)) {
                final boolean leafIsClose =
                        isClose
                                && Octree.this.isClose(
                                        box.minX,
                                        box.minY,
                                        box.minZ,
                                        box.maxX,
                                        box.maxY,
                                        box.maxZ,
                                        closeDistance);
                visitor.visit(this, skipFrustumCheck, depth, leafIsClose);
            }
        }

        @Override
        public AABB getAABB() {
            return new AABB(
                    this.origin.getX(),
                    this.origin.getY(),
                    this.origin.getZ(),
                    this.origin.getX() + SECTION_SIZE,
                    this.origin.getY() + SECTION_SIZE,
                    this.origin.getZ() + SECTION_SIZE);
        }
    }
}
