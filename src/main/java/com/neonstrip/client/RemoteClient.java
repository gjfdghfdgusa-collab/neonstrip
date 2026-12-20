package com.neonstrip.client;

import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;

public class RemoteClient {
    public static void open(BlockPos pos) {
        Minecraft.getInstance().setScreen(new RemoteScreen(pos));
    }
}
