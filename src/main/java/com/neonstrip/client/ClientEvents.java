package com.neonstrip.client;

import com.neonstrip.NeonStripBlock;
import com.neonstrip.NeonStripBlockEntity;
import com.neonstrip.NeonStripMod;

import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterColorHandlersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = NeonStripMod.MODID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public class ClientEvents {
    @SubscribeEvent
    public static void onBlockColors(RegisterColorHandlersEvent.Block event) {
        event.register((state, level, pos, tintIndex) -> {
            if (level == null || pos == null) {
                return 0xFFFFFF;
            }
            int color = 0xFFFFFF;
            BlockEntity be = level.getBlockEntity(pos);
            if (be instanceof NeonStripBlockEntity strip) {
                color = strip.getColor();
            }
            int br = state.getValue(NeonStripBlock.BRIGHTNESS);
            float f = br == 0 ? 0.10F : 0.30F + 0.70F * (br / 15.0F);
            int r = (int) (((color >> 16) & 0xFF) * f);
            int g = (int) (((color >> 8) & 0xFF) * f);
            int b = (int) ((color & 0xFF) * f);
            return (r << 16) | (g << 8) | b;
        }, NeonStripMod.NEON_STRIP.get());
    }
}
