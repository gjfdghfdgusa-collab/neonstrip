package com.neonstrip;

import java.util.List;

import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.ChatFormatting;
import net.minecraft.world.item.TooltipFlag;
import org.jetbrains.annotations.Nullable;

public class NeonStripItem extends BlockItem {
    public NeonStripItem(Block block, Properties props) {
        super(block, props);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tips, TooltipFlag flag) {
        tips.add(Component.translatable("tooltip.neonstrip.strip").withStyle(ChatFormatting.GRAY));
    }
}
