package com.equilibrium.mod.machine;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** A furnace in copper with a kettle on top. "lit" makes it a burning heat source for rooms and players. */
public final class BoilerBlock extends MachineBlock {
    public static final BooleanProperty LIT = BlockStateProperties.LIT;
    private static final MapCodec<BoilerBlock> CODEC = simpleCodec(BoilerBlock::new);
    private static final VoxelShape SHAPE = Shapes.or(Block.box(0, 0, 0, 16, 11, 16), Block.box(2.5, 11, 2.5, 13.5, 16, 13.5));

    public BoilerBlock(Properties p) { super(p); }

    @Override protected MapCodec<? extends BaseEntityBlock> codec() { return CODEC; }

    @Override public BooleanProperty working() { return LIT; }

    @Override protected BlockEntityType<BoilerEntity> type() { return ModBlocks.BOILER_ENTITY; }

    @Override protected VoxelShape getShape(BlockState s, BlockGetter level, BlockPos pos, CollisionContext c) { return SHAPE; }

    @Override public void animateTick(BlockState s, Level level, BlockPos pos, RandomSource random) {
        if (!s.getValue(LIT)) return;
        double x = pos.getX() + 0.5, y = pos.getY(), z = pos.getZ() + 0.5;
        level.addParticle(ParticleTypes.WHITE_SMOKE, x + spread(random), y + 1, z + spread(random), 0, 0.04, 0);
        if (random.nextInt(10) == 0) level.playLocalSound(x, y, z, SoundEvents.FURNACE_FIRE_CRACKLE, SoundSource.BLOCKS, 1, 1, false);
        if (random.nextInt(20) == 0) level.playLocalSound(x, y, z, SoundEvents.BUBBLE_COLUMN_UPWARDS_AMBIENT, SoundSource.BLOCKS, 0.4F, 1, false);
    }

    /** Somewhere over the water in the kettle. */
    private static double spread(RandomSource random) { return (random.nextDouble() - 0.5) * 0.4; }
}
