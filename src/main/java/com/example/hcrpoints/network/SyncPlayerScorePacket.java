package com.example.hcrpoints.network;

import com.example.hcrpoints.client.ClientPlayerScoreManager;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public class SyncPlayerScorePacket {
    private final int playerScore; // 玩家积分
    
    public SyncPlayerScorePacket(int playerScore) {
        this.playerScore = playerScore;
    }
    
    public SyncPlayerScorePacket(FriendlyByteBuf buf) {
        this.playerScore = buf.readInt();
    }
    
    public void toBytes(FriendlyByteBuf buf) {
        buf.writeInt(this.playerScore);
    }
    
    public void handle(Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            // 在客户端接收数据包
            ClientPlayerScoreManager.setPlayerScore(this.playerScore);
        });
        ctx.get().setPacketHandled(true);
    }
    
    public int getPlayerScore() {
        return playerScore;
    }
}