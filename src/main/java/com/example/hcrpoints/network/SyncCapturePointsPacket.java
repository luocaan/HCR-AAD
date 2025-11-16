package com.example.hcrpoints.network;

import com.example.hcrpoints.client.ClientCapturePointManager;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public class SyncCapturePointsPacket {
    private final String pointData; // JSON格式的据点数据
    
    public SyncCapturePointsPacket(String pointData) {
        this.pointData = pointData;
    }
    
    public SyncCapturePointsPacket(FriendlyByteBuf buf) {
        this.pointData = buf.readUtf(32767); // 读取字符串，最大长度32767
    }
    
    public void toBytes(FriendlyByteBuf buf) {
        buf.writeUtf(this.pointData);
    }
    
    public void handle(Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            // 在客户端接收数据包
            ClientCapturePointManager.handleSyncPacket(this.pointData);
        });
        ctx.get().setPacketHandled(true);
    }
    
    public String getPointData() {
        return pointData;
    }
}