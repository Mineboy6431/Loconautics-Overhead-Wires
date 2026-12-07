package com.locoelectrics.content.modular;

import com.locoelectrics.content.motor.ModBlockEntities;
import com.simibubi.create.content.kinetics.base.DirectionalKineticBlock;
import com.simibubi.create.foundation.block.IBE;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Axis;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;

/**
 * Modularer Elektromotor. Benachbarte Bloecke schliessen sich automatisch zu Quadern
 * (Quadrat bis 3x3, Laenge bis 5) zusammen, siehe {@link ModularMotorGroups}.
 *
 * FACING = Richtung der Ausgangswelle der Gruppe, OUTPUT = dieser Block traegt die Welle.
 */
public class ModularMotorBlock extends DirectionalKineticBlock implements IBE<ModularMotorBlockEntity> {
    public static final BooleanProperty OUTPUT = BooleanProperty.create("output");

    public ModularMotorBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(OUTPUT, true));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(OUTPUT);
    }

    @Override
    public boolean hasShaftTowards(LevelReader world, BlockPos pos, BlockState state, Direction face) {
        return state.getValue(OUTPUT) && face == state.getValue(BlockStateProperties.FACING);
    }

    @Override
    public Axis getRotationAxis(BlockState state) {
        return state.getValue(BlockStateProperties.FACING).getAxis();
    }

    @Override
    public void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean isMoving) {
        super.onPlace(state, level, pos, oldState, isMoving);
        if (level.isClientSide || oldState.is(this)) return;
        // Die BlockEntity wird erst nach onPlace angelegt, daher im naechsten Tick gruppieren.
        level.scheduleTick(pos, this, 1);
    }

    @Override
    public void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        super.tick(state, level, pos, random);
        if (state.is(this)) ModularMotorGroups.onPlaced(level, pos);
    }

    @Override
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean isMoving) {
        // Muss vor super.onRemove laufen, solange die BlockEntity noch existiert.
        if (!level.isClientSide && !state.is(newState.getBlock())) {
            ModularMotorGroups.onRemoved(level, pos);
        }
        super.onRemove(state, level, pos, newState, isMoving);
    }

    @Override
    public Class<ModularMotorBlockEntity> getBlockEntityClass() {
        return ModularMotorBlockEntity.class;
    }

    @Override
    public BlockEntityType<? extends ModularMotorBlockEntity> getBlockEntityType() {
        return ModBlockEntities.MODULAR_MOTOR.get();
    }
}
