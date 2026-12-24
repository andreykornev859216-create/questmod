package com.questmod;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.EnumProperty;

/** Блок портала в мир заданий. */
public class QuestPortalBlock extends Block {
    public static final EnumProperty<Direction.Axis> AXIS = BlockStateProperties.HORIZONTAL_AXIS;

    public QuestPortalBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(AXIS, Direction.Axis.X));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(AXIS);
    }

    @Override
    protected void entityInside(BlockState state, Level level, BlockPos pos, Entity entity) {
        if (level.isClientSide || !(entity instanceof ServerPlayer player)) return;
        // Пока игрок стоит в портале, повторного переноса нет
        if (player.isOnPortalCooldown()) {
            player.setPortalCooldown();
            return;
        }
        player.setPortalCooldown();
        Portals.PENDING.add(player.getUUID());
    }

    /** Если рамку сломали, портал гаснет. */
    @Override
    protected BlockState updateShape(BlockState state, Direction side, BlockState neighbor,
                                     LevelAccessor level, BlockPos pos, BlockPos neighborPos) {
        boolean inPlane = side.getAxis().isVertical() || side.getAxis() == state.getValue(AXIS);
        if (inPlane && !neighbor.is(this) && !neighbor.is(Blocks.OBSIDIAN)) {
            return Blocks.AIR.defaultBlockState();
        }
        return state;
    }
}
