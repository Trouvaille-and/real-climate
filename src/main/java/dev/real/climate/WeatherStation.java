package dev.real.climate;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

final class WeatherStation extends Block {
    static final IntegerProperty ROTATION = IntegerProperty.create("direction", 0, 3);
    private static final VoxelShape SHAPE = box(3, 0, 3, 13, 12, 13);
    private final Reading reading;

    WeatherStation(Properties properties, Reading reading) {
        super(properties);
        this.reading = reading;
        registerDefaultState(stateDefinition.any().setValue(ROTATION, 0));
    }

    @Override public MapCodec<WeatherStation> codec() { return simpleCodec(properties -> new WeatherStation(properties, reading)); }

    @Override protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(ROTATION);
    }

    @Override protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState old, boolean moving) {
        if (reading == Reading.WIND && !old.is(this) && !level.isClientSide()) level.scheduleTick(pos, this, 1);
    }

    @Override protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (Climate.wind(level, pos.above()) > 0) {
            int direction = Math.floorMod((int) Math.round(Climate.angle(level, pos) / (Math.PI / 2)), 4);
            if (state.getValue(ROTATION) != direction) level.setBlock(pos, state.setValue(ROTATION, direction), UPDATE_CLIENTS);
        }
        level.scheduleTick(pos, this, 100);
    }

    @Override protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player,
                                                          BlockHitResult hit) {
        if (!level.isClientSide()) player.displayClientMessage(reading.message(level, pos.above()), true);
        return InteractionResult.sidedSuccess(level.isClientSide());
    }
}
