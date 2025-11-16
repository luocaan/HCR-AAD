package com.example.hcrpoints.data;

import com.example.hcrpoints.network.PacketHandler;
import com.example.hcrpoints.network.SyncAllPlayerScoresPacket;
import com.example.hcrpoints.network.SyncPlayerScorePacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.server.ServerLifecycleHooks;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class PlayerScoreManager {
    private static PlayerScoreManager INSTANCE;
    
    // 存储玩家积分，key为玩家UUID，value为积分
    private final Map<UUID, Integer> playerScores = new HashMap<>();
    
    // 存储玩家持续占领据点的时间，key为玩家UUID，value为开始占领的游戏刻
    private final Map<UUID, Long> playerCaptureStartTicks = new HashMap<>();
    
    // 存储玩家上次获得持续积分的时间，key为玩家UUID，value为游戏刻
    private final Map<UUID, Long> playerLastContinuousPointsTicks = new HashMap<>();

    private PlayerScoreManager() {}
    
    public static PlayerScoreManager getInstance() {
        if (INSTANCE == null) {
            INSTANCE = new PlayerScoreManager();
        }
        return INSTANCE;
    }
    
    /**
     * 当玩家占领据点时给予100分
     * @param playerUUID 玩家UUID
     */
    public void awardCapturePoints(UUID playerUUID) {
        playerScores.merge(playerUUID, 100, Integer::sum);
    }

    /**
     * 记录玩家开始占领据点的时间
     * @param playerUUID 玩家UUID
     * @param currentTick 当前游戏刻
     */
    public void recordCaptureStartTime(UUID playerUUID, long currentTick) {
        playerCaptureStartTicks.put(playerUUID, currentTick);
        // 初始化上次获得积分的时间为开始时间
        playerLastContinuousPointsTicks.put(playerUUID, currentTick);
    }
    
    /**
     * 移除玩家占领据点的时间记录
     * @param playerUUID 玩家UUID
     */
    public void removeCaptureStartTime(UUID playerUUID) {
        playerCaptureStartTicks.remove(playerUUID);
        playerLastContinuousPointsTicks.remove(playerUUID);
    }

    /**
     * 检查玩家是否应该获得持续占领积分
     * @param playerUUID 玩家UUID
     * @param currentTick 当前游戏刻
     * @return 是否应该给予积分
     */
    public boolean shouldAwardContinuousPoints(UUID playerUUID, long currentTick) {
        Long startTick = playerCaptureStartTicks.get(playerUUID);
        if (startTick == null) {
            return false;
        }
        
        long duration = currentTick - startTick;
        
        // 检查是否已经超过5秒（100 ticks）
        if (duration >= 100) {
            Long lastPointsTick = playerLastContinuousPointsTicks.get(playerUUID);
            // 检查是否已经过了至少2秒（40 ticks）还没有给过积分
            if (lastPointsTick == null || currentTick - lastPointsTick >= 40) {
                return true;
            }
        }
        
        return false;
    }

    /**
     * 给予玩家持续占领积分（2分）
     * @param playerUUID 玩家UUID
     * @param currentTick 当前游戏刻
     */
    public void awardContinuousPoints(UUID playerUUID, long currentTick) {
        playerScores.merge(playerUUID, 2, Integer::sum);
        // 更新上次获得积分的时间
        playerLastContinuousPointsTicks.put(playerUUID, currentTick);
    }
    
    /**
     * 获取玩家积分
     * @param playerUUID 玩家UUID
     * @return 玩家积分
     */
    public int getPlayerScore(UUID playerUUID) {
        return playerScores.getOrDefault(playerUUID, 0);
    }

    /**
     * 获取所有玩家积分排行
     * @return 玩家积分映射
     */
    public Map<UUID, Integer> getAllPlayerScores() {
        return new HashMap<>(playerScores);
    }
    
    /**
     * 清除所有玩家积分
     */
    public void clearAllScores() {
        playerScores.clear();
        playerCaptureStartTicks.clear();
        playerLastContinuousPointsTicks.clear();
    }
    
    /**
     * 获取玩家数量
     * @return 玩家数量
     */
    public int getPlayerCount() {
        return playerScores.size();
    }
    
    /**
     * 设置玩家积分
     * @param playerUUID 玩家UUID
     * @param score 积分值
     */
    public void setPlayerScore(UUID playerUUID, int score) {
        playerScores.put(playerUUID, score);
    }

    /**
     * 同步特定玩家的积分到客户端
     * @param player 服务器玩家对象
     */
    public void syncPlayerScoreToClient(ServerPlayer player) {
        UUID playerUUID = player.getUUID();
        int playerScore = getPlayerScore(playerUUID);
        
        // 发送玩家积分数据包到指定客户端
        PacketHandler.INSTANCE.send(net.minecraftforge.network.PacketDistributor.PLAYER.with(() -> player), 
                                  new SyncPlayerScorePacket(playerScore));
    }

    /**
     * 同步所有玩家积分到所有客户端
     */
    public void syncAllPlayerScoresToClients() {
        MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
        if (server != null) {
            // 创建玩家名到积分的映射
            Map<String, Integer> playerNameScores = new HashMap<>();
            for (Map.Entry<UUID, Integer> entry : playerScores.entrySet()) {
                ServerPlayer player = server.getPlayerList().getPlayer(entry.getKey());
                if (player != null) {
                    playerNameScores.put(player.getName().getString(), entry.getValue());
                }
            }
            
            // 发送同步包给所有在线玩家
            SyncAllPlayerScoresPacket packet = new SyncAllPlayerScoresPacket(playerNameScores);
            PacketHandler.INSTANCE.send(PacketDistributor.ALL.noArg(), packet);
        }
    }
}