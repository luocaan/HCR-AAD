package com.example.hcrpoints.manager;

import com.example.hcrpoints.data.PlayerScoreManager;
import com.example.hcrpoints.model.CapturePoint;
import com.example.hcrpoints.network.PacketHandler;
import com.example.hcrpoints.network.SyncCapturePointsPacket;
import com.example.hcrpoints.network.SyncPlayerScorePacket;
import com.google.gson.Gson;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.server.ServerLifecycleHooks;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

import java.util.*;

@Mod.EventBusSubscriber(modid = "hcrpoints")
public class CapturePointManager {
    private static CapturePointManager INSTANCE;
    private static final Gson gson = new Gson();
    
    private final Map<String, CapturePoint> capturePoints = new HashMap<>();
    private final Map<CapturePoint, Set<UUID>> playersInPoint = new HashMap<>();
    
    public static CapturePointManager getInstance() {
        if (INSTANCE == null) {
            INSTANCE = new CapturePointManager();
        }
        return INSTANCE;
    }
    
    public Collection<CapturePoint> getAllPoints() {
        return capturePoints.values();
    }
    
    // 获取据点信息用于HUD显示
    public Map<String, CapturePoint> getCapturePoints() {
        return new HashMap<>(capturePoints);
    }
    
    public CapturePoint getPointByName(String name) {
        return capturePoints.get(name);
    }
    
    public boolean createPoint(String name, BlockPos pos1, BlockPos pos2) {
        // 检查是否已经存在同名据点
        if (capturePoints.containsKey(name)) {
            return false;
        }
        
        // 检查是否超过最大数量（3个）
        if (capturePoints.size() >= 3) {
            return false;
        }
        
        // 检查名称是否有效（A/B/C）
        if (!name.equals("A") && !name.equals("B") && !name.equals("C")) {
            return false;
        }
        
        CapturePoint point = new CapturePoint(name, pos1, pos2);
        capturePoints.put(name, point);
        playersInPoint.put(point, new HashSet<>());
        
        // 同步到所有客户端
        syncToClients();
        return true;
    }
    
    public void clearAllPoints() {
        capturePoints.clear();
        playersInPoint.clear();
        
        // 同步到所有客户端
        syncToClients();
    }
    
    public void addPlayerToPoint(ServerPlayer player, CapturePoint point) {
        playersInPoint.computeIfAbsent(point, k -> new HashSet<>()).add(player.getUUID());
    }
    
    // 重载方法，支持传递玩家名称
    public void addPlayerToPoint(ServerPlayer player, CapturePoint point, String playerName) {
        playersInPoint.computeIfAbsent(point, k -> new HashSet<>()).add(player.getUUID());
    }
    
    // 通过UUID获取玩家名称
    private String getPlayerNameByUUID(UUID playerUUID) {
        MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
        if (server != null) {
            ServerPlayer player = server.getPlayerList().getPlayer(playerUUID);
            if (player != null) {
                return player.getName().getString();
            }
        }
        return "Unknown Player";
    }
    
    public void removePlayerFromPoint(ServerPlayer player, CapturePoint point) {
        Set<UUID> players = playersInPoint.get(point);
        if (players != null) {
            players.remove(player.getUUID());
        }
    }
    
    private int getPlayerCountInPoint(CapturePoint point) {
        Set<UUID> players = playersInPoint.get(point);
        return players != null ? players.size() : 0;
    }
    
    public Map<UUID, String> getPlayersInPoint(CapturePoint point) {
        Set<UUID> playerIds = playersInPoint.getOrDefault(point, new HashSet<>());
        Map<UUID, String> playerNames = new HashMap<>();
        for (UUID playerId : playerIds) {
            playerNames.put(playerId, getPlayerNameByUUID(playerId));
        }
        return playerNames;
    }
    
    // 同步特定玩家的积分到客户端
    public void syncPlayerScoreToClient(ServerPlayer player) {
        UUID playerUUID = player.getUUID();
        int playerScore = PlayerScoreManager.getInstance().getPlayerScore(playerUUID);
        
        // 发送玩家积分数据包到指定客户端
        PacketHandler.INSTANCE.send(PacketDistributor.PLAYER.with(() -> player), 
                                  new SyncPlayerScorePacket(playerScore));
    }
    
    public void syncToClients() {
        // 将据点数据转换为JSON字符串
        String pointData = gson.toJson(capturePoints);
        
        // 发送数据包到所有客户端
        PacketHandler.INSTANCE.send(PacketDistributor.ALL.noArg(), 
            new SyncCapturePointsPacket(pointData));
    }
    
    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase == TickEvent.Phase.END) {
            getInstance().updateCaptureProgress();
        }
    }
    
    private long tickCounter = 0; // 添加tick计数器
    
    private void updateCaptureProgress() {
        tickCounter++; // 增加tick计数器
        boolean needsSync = false;
        
        for (CapturePoint point : capturePoints.values()) {
            
            int playerCount = getPlayerCountInPoint(point);
            
            if (playerCount == 0) {
                // 没有玩家在据点内，进度衰减
                if (point.getCaptureProgress() > 0) {
                    point.setCaptureProgress(Math.max(0, point.getCaptureProgress() - 1));
                    
                    // 如果进度降到0，重置据点
                    if (point.getCaptureProgress() == 0) {
                        point.setState(CapturePoint.CaptureState.NEUTRAL);
                        // 移除占领者的占领时间记录
                        if (point.getOwner() != null) {
                            // 需要通过玩家名称找到UUID
                            Map<UUID, String> playersInPointMap = getPlayersInPoint(point);
                            for (Map.Entry<UUID, String> entry : playersInPointMap.entrySet()) {
                                if (entry.getValue().equals(point.getOwner())) {
                                    PlayerScoreManager.getInstance().removeCaptureStartTime(entry.getKey());
                                    break;
                                }
                            }
                        }
                        point.setOwner(null);
                    }
                    needsSync = true;
                }
            } else if (playerCount == 1) {
                // 只有一个玩家在据点内
                if (point.getState() == CapturePoint.CaptureState.CONTESTED) {
                    // 如果据点处于争夺状态，进度减少（回到中立状态）
                    point.setCaptureProgress(Math.max(0, point.getCaptureProgress() - 1));
                    
                    // 如果进度降到0，重置据点
                    if (point.getCaptureProgress() == 0) {
                        point.setState(CapturePoint.CaptureState.NEUTRAL);
                        point.setOwner(null);
                    }
                    needsSync = true;
                } else if (point.getState() == CapturePoint.CaptureState.NEUTRAL) {
                    // 如果据点处于中立状态，进度增长
                    point.setCaptureProgress(Math.min(100, point.getCaptureProgress() + 1));
                    
                    // 如果进度达到100，据点被占领
                    if (point.getCaptureProgress() == 100) {
                        point.setState(CapturePoint.CaptureState.CAPTURED);
                        // 设置占领者为唯一的玩家
                        Map<UUID, String> players = getPlayersInPoint(point);
                        if (!players.isEmpty()) {
                            // 获取玩家名称
                            UUID playerId = players.keySet().iterator().next();
                            String playerName = players.get(playerId);
                            point.setOwner(playerName);
                            
                            // 给予玩家100分积分
                            PlayerScoreManager.getInstance().awardCapturePoints(playerId);
                            
                            // 记录玩家开始占领的时间（使用游戏刻）
                            PlayerScoreManager.getInstance().recordCaptureStartTime(playerId, tickCounter);
                            
                            // 同步玩家积分到客户端
                            MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
                            if (server != null) {
                                ServerPlayer player = server.getPlayerList().getPlayer(playerId);
                                if (player != null) {
                                    syncPlayerScoreToClient(player);
                                }
                            }
                        }
                    }
                    needsSync = true;
                } else if (point.getState() == CapturePoint.CaptureState.CAPTURED) {
                    // 检查当前玩家是否是占领者
                    Map<UUID, String> playersInPoint = getPlayersInPoint(point);
                    if (!playersInPoint.isEmpty()) {
                        UUID currentPlayerId = playersInPoint.keySet().iterator().next();
                        String currentPlayerName = playersInPoint.get(currentPlayerId);
                        
                        // 如果当前玩家不是占领者，进入争夺状态
                        if (!currentPlayerName.equals(point.getOwner())) {
                            point.setState(CapturePoint.CaptureState.CONTESTED);
                            // 移除原占领者的占领时间记录
                            if (point.getOwner() != null) {
                                // 需要通过玩家名称找到UUID
                                Map<UUID, String> playersInPointMap = getPlayersInPoint(point);
                                for (Map.Entry<UUID, String> entry : playersInPointMap.entrySet()) {
                                    if (entry.getValue().equals(point.getOwner())) {
                                        PlayerScoreManager.getInstance().removeCaptureStartTime(entry.getKey());
                                        break;
                                    }
                                }
                            }
                            needsSync = true;
                        } else {
                            // 如果当前玩家是占领者，继续保持占领状态但可以恢复进度
                            // 如果进度不是100%，则逐渐恢复到100%
                            if (point.getCaptureProgress() < 100) {
                                point.setCaptureProgress(Math.min(100, point.getCaptureProgress() + 1));
                                needsSync = true;
                            }
                            
                            // 检查是否应该给予持续占领积分（使用游戏刻）
                            if (PlayerScoreManager.getInstance().shouldAwardContinuousPoints(currentPlayerId, tickCounter)) {
                                PlayerScoreManager.getInstance().awardContinuousPoints(currentPlayerId, tickCounter);
                                
                                // 同步玩家积分到客户端
                                MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
                                if (server != null) {
                                    ServerPlayer player = server.getPlayerList().getPlayer(currentPlayerId);
                                    if (player != null) {
                                        syncPlayerScoreToClient(player);
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                // 多个玩家在据点内，进入争夺状态
                if (point.getState() != CapturePoint.CaptureState.CONTESTED) {
                    point.setState(CapturePoint.CaptureState.CONTESTED);
                    needsSync = true;
                }
            }
        }
        
        // 如果有任何变化，同步到客户端
        if (needsSync) {
            syncToClients();
        }
    }
}