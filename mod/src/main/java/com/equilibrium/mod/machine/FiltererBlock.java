package com.equilibrium.mod.machine;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** A tub over a basin. */
public final class FiltererBlock extends MachineBlock {
    public static final BooleanProperty FILTERING = BooleanProperty.create("filtering");
    private static final MapCodec<FiltererBlock> CODEC = simpleCodec(FiltererBlock::new);
    private static final VoxelShape SHAPE = Shapes.or(Block.box(0, 0, 0, 16, 2, 16), Block.box(1, 2, 1, 15, 6, 15), Block.box(2, 6, 2, 14, 16, 14));

    public FiltererBlock(Properties p) { super(p); }

    @Override protected MapCodec<? extends BaseEntityBlock> codec() { return CODEC; }

    @Override public BooleanProperty working() { return FILTERING; }

    @Override protected BlockEntityType<FiltererEntity> type() { return ModBlocks.FILTERER_ENTITY; }

    @Override protected VoxelShape getShape(BlockState s, BlockGetter level, BlockPos pos, CollisionContext c) { return SHAPE; }
}
