package com.neonstrip;

import java.util.List;

import com.neonstrip.client.RemoteClient;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import org.jetbrains.annotations.Nullable;

public class RemoteItem extends Item {
    public static final double RANGE = 48.0;

    public RemoteItem(Properties props) {
        super(props);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!level.isClientSide) {
            return InteractionResultHolder.pass(stack);
        }
        HitResult hit = player.pick(RANGE, 1.0F, false);
        if (hit instanceof BlockHitResult bhr && hit.getType() == HitResult.Type.BLOCK
                && level.getBlockState(bhr.getBlockPos()).getBlock() instanceof NeonStripBlock) {
            final BlockPos target = bhr.getBlockPos();
            DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> RemoteClient.open(target));
            return InteractionResultHolder.success(stack);
        }
        player.displayClientMessage(Component.translatable("message.neonstrip.aim"), true);
        return InteractionResultHolder.fail(stack);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tips, TooltipFlag flag) {
        tips.add(Component.translatable("tooltip.neonstrip.remote1").withStyle(ChatFormatting.GRAY));
        tips.add(Component.translatable("tooltip.neonstrip.remote2").withStyle(ChatFormatting.DARK_GRAY));
    }
}
