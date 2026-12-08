package com.locoelectrics.content.battery;

import java.text.NumberFormat;
import java.util.Locale;

import com.locoelectrics.content.motor.ModBlockEntities;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;

/**
 * Multiblock-Batterie. Benachbarte Bloecke schliessen sich zu Quadern zusammen
 * (Quadrat bis 3x3, Laenge bis 9), siehe {@link BatteryGroups}. CHARGE (0-4) zeigt den Ladestand.
 */
public class BatteryBlock extends Block implements EntityBlock {
    public static final IntegerProperty CHARGE = IntegerProperty.create("charge", 0, 4);

    public BatteryBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(CHARGE, 0));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(CHARGE);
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
        if (state.is(this)) BatteryGroups.onPlaced(level, pos);
    }

    @Override
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean isMoving) {
        // Muss vor super.onRemove laufen, solange die BlockEntity noch existiert.
        if (!level.isClientSide && !state.is(newState.getBlock())) {
            BatteryGroups.onRemoved(level, pos);
        }
        super.onRemove(state, level, pos, newState, isMoving);
    }

    @Override
    public InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!level.isClientSide && level.getBlockEntity(pos) instanceof BatteryBlockEntity be) {
            BatteryBlockEntity controller = be.getControllerBE();
            if (controller != null) {
                NumberFormat nf = NumberFormat.getIntegerInstance(Locale.GERMANY);
                player.displayClientMessage(Component.translatable("message.locoelectrics.battery_status",
                        nf.format(controller.getStoredEnergy()),
                        nf.format(controller.getCapacity()),
                        controller.getDimsText()), true);
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new BatteryBlockEntity(pos, state);
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        if (type != ModBlockEntities.BATTERY.get()) return null;
        return (lvl, pos, st, be) -> ((BatteryBlockEntity) be).tick();
    }
}
