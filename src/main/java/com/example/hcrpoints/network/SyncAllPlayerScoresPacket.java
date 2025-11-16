package com.example.hcrpoints.network;

import com.example.hcrpoints.client.ClientPlayerScoreManager;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;

import java.util.HashMap;
import java.util.Map;
import java.util.function.Supplier;

public class SyncAllPlayerScoresPacket {
    private final Map<String, Integer> playerScores;

    public SyncAllPlayerScoresPacket(Map<String, Integer> playerScores) {
        this.playerScores = playerScores;
    }

    public SyncAllPlayerScoresPacket(FriendlyByteBuf buf) {
        int size = buf.readInt();
        playerScores = new HashMap<>();
        for (int i = 0; i < size; i++) {
            String playerName = buf.readUtf(32767);
            int score = buf.readInt();
            playerScores.put(playerName, score);
        }
    }

    public void toBytes(FriendlyByteBuf buf) {
        buf.writeInt(playerScores.size());
        for (Map.Entry<String, Integer> entry : playerScores.entrySet()) {
            buf.writeUtf(entry.getKey());
            buf.writeInt(entry.getValue());
        }
    }

    public void handle(Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            // 在客户端更新所有玩家积分
            ClientPlayerScoreManager.setPlayerScores(playerScores);
        });
        ctx.get().setPacketHandled(true);
    }
}