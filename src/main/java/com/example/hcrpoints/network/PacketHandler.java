package com.example.hcrpoints.network;

import com.example.hcrpoints.HCRPointsMod;
import com.example.hcrpoints.data.PlayerScoreManager;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.simple.SimpleChannel;

public class PacketHandler {
    private static final String PROTOCOL_VERSION = "1";
    public static final SimpleChannel INSTANCE = NetworkRegistry.newSimpleChannel(
        ResourceLocation.fromNamespaceAndPath(HCRPointsMod.MOD_ID, "main"),
        () -> PROTOCOL_VERSION,
        PROTOCOL_VERSION::equals,
        PROTOCOL_VERSION::equals
    );
    
    private static int packetId = 0;
    
    public static int getNextId() {
        return packetId++;
    }
    
    public static void register() {
        INSTANCE.messageBuilder(SyncCapturePointsPacket.class, getNextId())
            .encoder(SyncCapturePointsPacket::toBytes)
            .decoder(SyncCapturePointsPacket::new)
            .consumerMainThread(SyncCapturePointsPacket::handle)
            .add();
            
        INSTANCE.messageBuilder(SyncPlayerScorePacket.class, getNextId())
            .encoder(SyncPlayerScorePacket::toBytes)
            .decoder(SyncPlayerScorePacket::new)
            .consumerMainThread(SyncPlayerScorePacket::handle)
            .add();
            
        INSTANCE.messageBuilder(SyncAllPlayerScoresPacket.class, getNextId())
            .encoder(SyncAllPlayerScoresPacket::toBytes)
            .decoder(SyncAllPlayerScoresPacket::new)
            .consumerMainThread(SyncAllPlayerScoresPacket::handle)
            .add();
            
        INSTANCE.messageBuilder(PurchaseItemPacket.class, getNextId())
            .encoder(PurchaseItemPacket::toBytes)
            .decoder(PurchaseItemPacket::new)
            .consumerMainThread(PurchaseItemPacket::handle)
            .add();
    }
    
    // 处理购买物品的逻辑
    public static void handlePurchaseItem(ServerPlayer player, String itemName) {
        // 根据物品名称处理不同的购买逻辑
        if ("铁门".equals(itemName)) {
            // 检查玩家积分是否足够（300分）
            int playerScore = PlayerScoreManager.getInstance().getPlayerScore(player.getUUID());
            if (playerScore >= 300) {
                // 扣除积分
                PlayerScoreManager.getInstance().setPlayerScore(player.getUUID(), playerScore - 300);
                
                // 给予玩家铁门物品
                ItemStack ironDoor = new ItemStack(Items.IRON_DOOR);
                
                // 添加CanPlaceOn NBT标签
                CompoundTag nbt = ironDoor.getOrCreateTag();
                ListTag canPlaceOnList = new ListTag();
                canPlaceOnList.add(StringTag.valueOf("oak_planks"));
                nbt.put("CanPlaceOn", canPlaceOnList);
                ironDoor.setTag(nbt);
                
                player.getInventory().add(ironDoor);
                
                // 同步玩家积分到客户端
                PlayerScoreManager.getInstance().syncPlayerScoreToClient(player);
            }
        } else if ("阵地支援".equals(itemName)) {
            // 检查玩家积分是否足够（1200分）
            int playerScore = PlayerScoreManager.getInstance().getPlayerScore(player.getUUID());
            if (playerScore >= 1200) {
                // 扣除积分
                PlayerScoreManager.getInstance().setPlayerScore(player.getUUID(), playerScore - 1200);
                
                // 杀死使用者方圆10格内的其他玩家（不包括使用者自己）
                Level level = player.level();
                if (level instanceof ServerLevel) {
                    // 创建一个以玩家为中心，半径为10的包围盒
                    AABB boundingBox = player.getBoundingBox().inflate(10.0D);
                    
                    // 获取包围盒内的所有玩家
                    for (Player target : level.getEntitiesOfClass(Player.class, boundingBox)) {
                        // 确保不伤害使用者自己
                        if (target != player && target instanceof ServerPlayer) {
                            // 对玩家造成致命伤害
                            target.hurt(target.damageSources().playerAttack(player), 1000.0F);
                        }
                    }
                }
                
                // 同步玩家积分到客户端
                PlayerScoreManager.getInstance().syncPlayerScoreToClient(player);
            }
        }
    }
}