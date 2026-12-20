package com.neonstrip;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.SimpleWaterloggedBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Тонкая неоновая лента. FACING = сторона, в которую лента "приклеена" (направление на опорный блок),
 * AXIS = ось, вдоль которой лента вытянута. BRIGHTNESS = яркость (она же уровень света блока).
 * Цвет хранится в BlockEntity.
 */
public class NeonStripBlock extends Block implements SimpleWaterloggedBlock, EntityBlock {
    public static final DirectionProperty FACING = BlockStateProperties.FACING;
    public static final EnumProperty<Direction.Axis> AXIS = BlockStateProperties.AXIS;
    public static final IntegerProperty BRIGHTNESS = IntegerProperty.create("brightness", 0, 15);
    public static final BooleanProperty WATERLOGGED = BlockStateProperties.WATERLOGGED;

    /** Форма для выделения (чуть шире самой ленты, чтобы в неё было проще попасть). */
    private static final VoxelShape[][] SHAPES = new VoxelShape[6][3];

    static {
        for (Direction face : Direction.values()) {
            for (Direction.Axis axis : Direction.Axis.values()) {
                SHAPES[face.get3DDataValue()][axis.ordinal()] = makeShape(face, axis, 2.0, 2.0);
            }
        }
    }

    private static VoxelShape makeShape(Direction face, Direction.Axis run, double thick, double half) {
        double[] min = new double[3];
        double[] max = new double[3];
        int fa = face.getAxis().ordinal();
        int ra = run.ordinal();
        for (int i = 0; i < 3; i++) {
            if (i == fa) {
                if (face.getAxisDirection() == Direction.AxisDirection.POSITIVE) {
                    min[i] = 16 - thick;
                    max[i] = 16;
                } else {
                    min[i] = 0;
                    max[i] = thick;
                }
            } else if (i == ra) {
                min[i] = 0;
                max[i] = 16;
            } else {
                min[i] = 8 - half;
                max[i] = 8 + half;
            }
        }
        return Block.box(min[0], min[1], min[2], max[0], max[1], max[2]);
    }

    public NeonStripBlock() {
        super(BlockBehaviour.Properties.of()
                .noCollission()
                .noOcclusion()
                .instabreak()
                .sound(SoundType.GLASS)
                .lightLevel(state -> state.getValue(BRIGHTNESS)));
        registerDefaultState(stateDefinition.any()
                .setValue(FACING, Direction.DOWN)
                .setValue(AXIS, Direction.Axis.X)
                .setValue(BRIGHTNESS, 15)
                .setValue(WATERLOGGED, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, AXIS, BRIGHTNESS, WATERLOGGED);
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return SHAPES[state.getValue(FACING).get3DDataValue()][state.getValue(AXIS).ordinal()];
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        Direction support = ctx.getClickedFace().getOpposite();
        Direction.Axis axis;
        if (support.getAxis() == Direction.Axis.Y) {
            // на пол/потолок — вдоль направления взгляда игрока
            axis = ctx.getHorizontalDirection().getAxis();
        } else if (ctx.getPlayer() != null && ctx.getPlayer().isShiftKeyDown()) {
            // на стену с Shift — вертикально
            axis = Direction.Axis.Y;
        } else {
            // на стену — горизонтально
            axis = support.getAxis() == Direction.Axis.X ? Direction.Axis.Z : Direction.Axis.X;
        }
        FluidState fluid = ctx.getLevel().getFluidState(ctx.getClickedPos());
        return defaultBlockState()
                .setValue(FACING, support)
                .setValue(AXIS, axis)
                .setValue(WATERLOGGED, fluid.getType() == Fluids.WATER);
    }

    @Override
    public boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        Direction f = state.getValue(FACING);
        BlockPos sp = pos.relative(f);
        return level.getBlockState(sp).isFaceSturdy(level, sp, f.getOpposite());
    }

    @Override
    public BlockState updateShape(BlockState state, Direction dir, BlockState neighbor, LevelAccessor level,
                                  BlockPos pos, BlockPos neighborPos) {
        if (state.getValue(WATERLOGGED)) {
            level.scheduleTick(pos, Fluids.WATER, Fluids.WATER.getTickDelay(level));
        }
        if (dir == state.getValue(FACING) && !state.canSurvive(level, pos)) {
            return Blocks.AIR.defaultBlockState();
        }
        return state;
    }

    @Override
    public FluidState getFluidState(BlockState state) {
        return state.getValue(WATERLOGGED) ? Fluids.WATER.getSource(false) : super.getFluidState(state);
    }

    @Override
    public PushReaction getPistonPushReaction(BlockState state) {
        return PushReaction.DESTROY;
    }

    /** ПКМ пустой рукой — повернуть ленту на 90°. */
    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player,
                                 InteractionHand hand, BlockHitResult hit) {
        if (!player.getMainHandItem().isEmpty() || !player.getOffhandItem().isEmpty()) {
            return InteractionResult.PASS;
        }
        Direction.Axis f = state.getValue(FACING).getAxis();
        Direction.Axis a = state.getValue(AXIS);
        for (Direction.Axis ax : Direction.Axis.values()) {
            if (ax != f && ax != a) {
                if (!level.isClientSide) {
                    level.setBlock(pos, state.setValue(AXIS, ax), 3);
                }
                return InteractionResult.sidedSuccess(level.isClientSide);
            }
        }
        return InteractionResult.PASS;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new NeonStripBlockEntity(pos, state);
    }

    /** Применить цвет и яркость к ленте в данной позиции (только на сервере). */
    public static void apply(Level level, BlockPos pos, int color, int brightness) {
        BlockState st = level.getBlockState(pos);
        if (!(st.getBlock() instanceof NeonStripBlock)) {
            return;
        }
        if (level.getBlockEntity(pos) instanceof NeonStripBlockEntity be) {
            be.setColor(color);
        }
        if (st.getValue(BRIGHTNESS) != brightness) {
            level.setBlock(pos, st.setValue(BRIGHTNESS, brightness), 3);
        }
    }
}
