package com.starspot;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/** The control block at the heart of a radio dish or an optical telescope. */
public class InstrumentBlock extends Block {
    public final boolean radio;

    public InstrumentBlock(Properties properties, boolean radio) {
        super(properties);
        this.radio = radio;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (player instanceof ServerPlayer serverPlayer) {
            Observatory.use(serverPlayer, pos, radio);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
}
