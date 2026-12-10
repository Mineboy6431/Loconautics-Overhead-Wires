package com.locoelectrics.content.catenary;

import com.locoelectrics.content.motor.ModBlockEntities;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Ausleger mit Isolator: Mast hinten, Arm nach vorn (in Blickrichtung beim Setzen).
 * Der Fahrdraht haengt vorn am Arm, das Tragseil darueber. ARM (0-2) stellt die Auslegerlaenge ein
 * (Rechtsklick mit leerer Hand).
 */
public class WireHolderBlock extends Block implements EntityBlock {
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
    public static final IntegerProperty ARM = IntegerProperty.create("arm", 0, 2);

    public static final double CONTACT_Y = 0.15;
    public static final double MESSENGER_Y = 1.05;

    private static final VoxelShape[] SHAPES = new VoxelShape[4];

    static {
        VoxelShape north = Shapes.or(Block.box(6, 0, 6, 10, 14, 10), Block.box(6.5, 12, 0, 9.5, 14, 10));
        for (Direction d : Direction.Plane.HORIZONTAL) {
            SHAPES[d.get2DDataValue()] = rotate(north, d);
        }
    }

    public WireHolderBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(ARM, 0));
    }

    private static VoxelShape rotate(VoxelShape shape, Direction to) {
        int times = (to.get2DDataValue() - Direction.NORTH.get2DDataValue() + 4) % 4;
        VoxelShape[] buffer = { shape, Shapes.empty() };
        for (int i = 0; i < times; i++) {
            buffer[0].forAllBoxes((x1, y1, z1, x2, y2, z2) ->
                    buffer[1] = Shapes.or(buffer[1], Shapes.box(1 - z2, y1, x1, 1 - z1, y2, x2)));
            buffer[0] = buffer[1];
            buffer[1] = Shapes.empty();
        }
        return buffer[0];
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, ARM);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getHorizontalDirection());
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPES[state.getValue(FACING).get2DDataValue()];
    }

    @Override
    public InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        // Nur mit leeren Haenden die Auslegerlaenge wechseln, sonst blockiert das den Draht und das Setzen von Bloecken.
        if (!player.getMainHandItem().isEmpty() || !player.getOffhandItem().isEmpty()) return InteractionResult.PASS;
        if (!level.isClientSide) {
            level.setBlock(pos, state.cycle(ARM), Block.UPDATE_ALL);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean isMoving) {
        if (!level.isClientSide && !state.is(newState.getBlock())) {
            BlockEntity be = level.getBlockEntity(pos);
            if (be instanceof WireHolderBlockEntity holder) holder.removeAllConnections(true);
        }
        super.onRemove(state, level, pos, newState, isMoving);
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new WireHolderBlockEntity(ModBlockEntities.WIRE_HOLDER.get(), pos, state);
    }

    // ------------------------------------------------------------ Anschlusspunkte

    private static Vec3 attach(BlockPos pos, BlockState state, double y) {
        Direction f = state.getValue(FACING);
        double forward = 0.30 + 0.5 * state.getValue(ARM);
        // Fahrdraht wechselt seitlich leicht von Mast zu Mast (Seitenversatz gegen einseitigen Verschleiss).
        double stagger = (((pos.getX() + pos.getZ()) & 1) == 0) ? 0.08 : -0.08;
        Direction side = f.getClockWise();
        return new Vec3(
                pos.getX() + 0.5 + f.getStepX() * forward + side.getStepX() * stagger,
                pos.getY() + y,
                pos.getZ() + 0.5 + f.getStepZ() * forward + side.getStepZ() * stagger);
    }

    public static Vec3 contactAttach(BlockPos pos, BlockState state) {
        return attach(pos, state, CONTACT_Y);
    }

    public static Vec3 messengerAttach(BlockPos pos, BlockState state) {
        return attach(pos, state, MESSENGER_Y);
    }
}
