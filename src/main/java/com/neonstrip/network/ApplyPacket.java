package com.neonstrip.network;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashSet;
import java.util.Set;
import java.util.function.Supplier;

import com.neonstrip.NeonStripBlock;
import com.neonstrip.RemoteItem;

import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkEvent;

/** Клиент -> сервер: применить цвет/яркость к ленте (или ко всей связной группе лент). */
public record ApplyPacket(BlockPos pos, int color, int brightness, boolean group) {
    private static final int MAX_GROUP = 1024;

    public static void encode(ApplyPacket p, FriendlyByteBuf buf) {
        buf.writeBlockPos(p.pos());
        buf.writeInt(p.color());
        buf.writeByte(p.brightness());
        buf.writeBoolean(p.group());
    }

    public static ApplyPacket decode(FriendlyByteBuf buf) {
        return new ApplyPacket(buf.readBlockPos(), buf.readInt(), buf.readByte(), buf.readBoolean());
    }

    public static void handle(ApplyPacket p, Supplier<NetworkEvent.Context> ctxSupplier) {
        NetworkEvent.Context ctx = ctxSupplier.get();
        ctx.enqueueWork(() -> {
            ServerPlayer player = ctx.getSender();
            if (player == null) {
                return;
            }
            boolean holdsRemote = player.getMainHandItem().getItem() instanceof RemoteItem
                    || player.getOffhandItem().getItem() instanceof RemoteItem;
            if (!holdsRemote) {
                return;
            }
            ServerLevel level = player.serverLevel();
            if (!level.isLoaded(p.pos())) {
                return;
            }
            double max = RemoteItem.RANGE + 6.0;
            if (player.distanceToSqr(Vec3.atCenterOf(p.pos())) > max * max) {
                return;
            }
            if (!(level.getBlockState(p.pos()).getBlock() instanceof NeonStripBlock)) {
                return;
            }
            int brightness = Mth.clamp(p.brightness(), 0, 15);
            int color = p.color() & 0xFFFFFF;

            if (!p.group()) {
                NeonStripBlock.apply(level, p.pos(), color, brightness);
                return;
            }

            Set<BlockPos> seen = new HashSet<>();
            Deque<BlockPos> queue = new ArrayDeque<>();
            seen.add(p.pos());
            queue.add(p.pos());
            while (!queue.isEmpty()) {
                BlockPos cur = queue.poll();
                NeonStripBlock.apply(level, cur, color, brightness);
                for (int dx = -1; dx <= 1; dx++) {
                    for (int dy = -1; dy <= 1; dy++) {
                        for (int dz = -1; dz <= 1; dz++) {
                            if (dx == 0 && dy == 0 && dz == 0) {
                                continue;
                            }
                            BlockPos n = cur.offset(dx, dy, dz);
                            if (seen.size() < MAX_GROUP && !seen.contains(n) && level.isLoaded(n)
                                    && level.getBlockState(n).getBlock() instanceof NeonStripBlock) {
                                seen.add(n);
                                queue.add(n);
                            }
                        }
                    }
                }
            }
        });
        ctx.setPacketHandled(true);
    }
}
