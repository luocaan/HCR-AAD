package com.example.hcrpoints.event;

import com.example.hcrpoints.manager.CapturePointManager;
import com.example.hcrpoints.model.CapturePoint;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

@Mod.EventBusSubscriber(modid = "hcrpoints")
public class PlayerEventHandler {
    // 存储玩家上一次所在据点的信息
    private static final Map<UUID, CapturePoint> playerLastPoint = new HashMap<>();
    // 存储玩家名称
    private static final Map<UUID, String> playerNames = new HashMap<>();
    
    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase == TickEvent.Phase.END && event.player instanceof ServerPlayer serverPlayer) {
            BlockPos playerPos = serverPlayer.blockPosition();
            CapturePointManager manager = CapturePointManager.getInstance();
            
            // 查找玩家当前所在的据点
            CapturePoint currentPoint = null;
            for (CapturePoint point : manager.getAllPoints()) {
                if (point.isInside(playerPos)) {
                    currentPoint = point;
                    break;
                }
            }
            
            UUID playerUUID = serverPlayer.getUUID();
            String playerName = serverPlayer.getName().getString();
            // 存储玩家名称
            playerNames.put(playerUUID, playerName);
            CapturePoint lastPoint = playerLastPoint.get(playerUUID);
            
            // 如果玩家进入了一个新的据点
            if (currentPoint != null && currentPoint != lastPoint) {
                // 从旧据点移除玩家
                if (lastPoint != null) {
                    manager.removePlayerFromPoint(serverPlayer, lastPoint);
                }
                
                // 添加玩家到新据点
                manager.addPlayerToPoint(serverPlayer, currentPoint);
                
                // 更新玩家的最后据点
                playerLastPoint.put(playerUUID, currentPoint);
            }
            // 如果玩家离开了据点
            else if (currentPoint == null && lastPoint != null) {
                // 从据点移除玩家
                manager.removePlayerFromPoint(serverPlayer, lastPoint);
                
                // 清除玩家的最后据点
                playerLastPoint.remove(playerUUID);
            }
        }
    }
    
    @SubscribeEvent
    public static void onPlayerLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        // 玩家登出时，从所有据点中移除该玩家
        if (event.getEntity() instanceof ServerPlayer serverPlayer) {
            CapturePointManager manager = CapturePointManager.getInstance();
            UUID playerUUID = serverPlayer.getUUID();
            
            // 从所有据点中移除玩家
            for (CapturePoint point : manager.getAllPoints()) {
                manager.removePlayerFromPoint(serverPlayer, point);
            }
            
            // 清除玩家的最后据点记录
            playerLastPoint.remove(playerUUID);
        }
    }
}