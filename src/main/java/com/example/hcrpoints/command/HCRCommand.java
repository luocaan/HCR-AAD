package com.example.hcrpoints.command;

import com.example.hcrpoints.data.CustomNoteManager;
import com.example.hcrpoints.data.PlayerScoreManager;
import com.example.hcrpoints.manager.CapturePointManager;
import com.example.hcrpoints.model.CapturePoint;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.coordinates.BlockPosArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.server.ServerLifecycleHooks;

import java.util.*;
import java.util.function.Supplier;

public class HCRCommand {
    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(
            Commands.literal("hcr")
                .requires(source -> source.hasPermission(2)) // 需要2级权限
                .executes(HCRCommand::showHelp)
                .then(Commands.literal("create")
                    .then(Commands.argument("name", StringArgumentType.string())
                        .then(Commands.argument("pos1", BlockPosArgument.blockPos())
                            .then(Commands.argument("pos2", BlockPosArgument.blockPos())
                                .executes(HCRCommand::createPoint)))))
                .then(Commands.literal("clear")
                    .executes(HCRCommand::clearPoints))
                .then(Commands.literal("list")
                    .executes(HCRCommand::listPoints))
                .then(Commands.literal("pointnote")
                    .then(Commands.argument("note", StringArgumentType.greedyString())
                        .executes(HCRCommand::setPointNote)))
        );
        
        // 注册不需要权限的pointsall命令，所有玩家都可以执行
        dispatcher.register(
            Commands.literal("hcr")
                .then(Commands.literal("pointsall")
                    .executes(HCRCommand::showPointsAll))
        );
    }

    private static int showHelp(CommandContext<CommandSourceStack> context) {
        CommandSourceStack source = context.getSource();
        source.sendSuccess(() -> Component.literal("=== HCR Points 命令帮助 ==="), false);
        source.sendSuccess(() -> Component.literal("/hcr - 显示此帮助信息"), false);
        source.sendSuccess(() -> Component.literal("/hcr create <A/B/C> <x1> <y1> <z1> <x2> <y2> <z2> - 创建据点"), false);
        source.sendSuccess(() -> Component.literal("/hcr clear - 清空所有据点"), false);
        source.sendSuccess(() -> Component.literal("/hcr list - 列出所有据点"), false);
        return 1;
    }

    private static int createPoint(CommandContext<CommandSourceStack> context) {
        CommandSourceStack source = context.getSource();
        String name = StringArgumentType.getString(context, "name");
        
        try {
            BlockPos pos1 = BlockPosArgument.getLoadedBlockPos(context, "pos1");
            BlockPos pos2 = BlockPosArgument.getLoadedBlockPos(context, "pos2");
            
            CapturePointManager manager = CapturePointManager.getInstance();
            if (manager.createPoint(name, pos1, pos2)) {
                source.sendSuccess(() -> Component.literal("成功创建据点 " + name), false);
                return 1;
            } else {
                source.sendFailure(Component.literal("创建据点失败！原因可能是：名称重复、超过最大数量限制或名称无效"));
                return 0;
            }
        } catch (Exception e) {
            source.sendFailure(Component.literal("创建据点时发生错误: " + e.getMessage()));
            return 0;
        }
    }

    private static int clearPoints(CommandContext<CommandSourceStack> context) {
        CommandSourceStack source = context.getSource();
        CapturePointManager.getInstance().clearAllPoints();
        CustomNoteManager.clearCustomNote();
        PlayerScoreManager.getInstance().clearAllScores();
        source.sendSuccess(() -> Component.literal("已清空所有据点、自定义文本和玩家积分"), false);
        return 1;
    }
    
    private static int showPointsAll(CommandContext<CommandSourceStack> context) {
        CommandSourceStack source = context.getSource();
        PlayerScoreManager scoreManager = PlayerScoreManager.getInstance();
        
        // 同步所有玩家积分到客户端
        scoreManager.syncAllPlayerScoresToClients();
        
        Map<UUID, Integer> allScores = scoreManager.getAllPlayerScores();
        
        if (allScores.isEmpty()) {
            source.sendSuccess(() -> Component.literal("当前没有玩家积分记录"), false);
            return 1;
        }
        
        // 获取服务器实例以获取玩家名称
        MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
        if (server == null) {
            source.sendFailure(Component.literal("无法获取服务器信息"));
            return 0;
        }
        
        // 创建玩家名称映射
        Map<UUID, String> playerNames = new HashMap<>();
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            playerNames.put(player.getUUID(), player.getName().getString());
        }
        
        // 按积分排序
        List<Map.Entry<UUID, Integer>> sortedScores = new ArrayList<>(allScores.entrySet());
        sortedScores.sort((e1, e2) -> e2.getValue().compareTo(e1.getValue()));
        
        source.sendSuccess(() -> Component.literal("=== 玩家积分排行榜 ==="), false);
        int rank = 1;
        for (Map.Entry<UUID, Integer> entry : sortedScores) {
            UUID playerId = entry.getKey();
            int score = entry.getValue();
            String playerName = playerNames.getOrDefault(playerId, "未知玩家");
            String message = String.format("%d. %s: %d", rank, playerName, score);
            source.sendSuccess(() -> Component.literal(message), false);
            rank++;
        }
        
        return 1;
    }
    
    private static int setPointNote(CommandContext<CommandSourceStack> context) {
        CommandSourceStack source = context.getSource();
        String note = StringArgumentType.getString(context, "note");
        CustomNoteManager.setCustomNote(note);
        source.sendSuccess(() -> Component.literal("已设置自定义文本: " + note), false);
        return 1;
    }

    private static int listPoints(CommandContext<CommandSourceStack> context) {
        CommandSourceStack source = context.getSource();
        CapturePointManager manager = CapturePointManager.getInstance();
        
        if (manager.getAllPoints().isEmpty()) {
            source.sendSuccess(() -> Component.literal("当前没有据点"), false);
            return 1;
        }
        
        source.sendSuccess(() -> Component.literal("=== 当前据点列表 ==="), false);
        for (CapturePoint point : manager.getAllPoints()) {
            String status = switch (point.getState()) {
                case NEUTRAL -> "中立";
                case CONTESTED -> "争夺中";
                case CAPTURED -> "已占领";
            };
            
            String ownerInfo = point.getOwner() != null ? "占领者: " + point.getOwner() : "无占领者";
            source.sendSuccess(() -> Component.literal(
                String.format("据点 %s - 状态: %s - 进度: %d%% - %s", 
                    point.getName(), status, point.getCaptureProgress(), ownerInfo)
            ), false);
        }
        
        return 1;
    }
}