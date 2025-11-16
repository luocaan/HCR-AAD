package com.example.hcrpoints.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public class PurchaseItemPacket {
    private final String itemName;

    public PurchaseItemPacket(String itemName) {
        this.itemName = itemName;
    }

    public PurchaseItemPacket(FriendlyByteBuf buf) {
        this.itemName = buf.readUtf(32767);
    }

    public void toBytes(FriendlyByteBuf buf) {
        buf.writeUtf(this.itemName);
    }

    public void handle(Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            ServerPlayer player = ctx.get().getSender();
            if (player != null) {
                // 在服务端处理购买逻辑
                PacketHandler.handlePurchaseItem(player, this.itemName);
            }
        });
        ctx.get().setPacketHandled(true);
    }

    public String getItemName() {
        return itemName;
    }
}