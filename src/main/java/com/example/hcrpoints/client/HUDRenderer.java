package com.example.hcrpoints.client;

import com.example.hcrpoints.data.CustomNoteManager;
import com.example.hcrpoints.model.CapturePoint;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.core.BlockPos;
import net.minecraftforge.client.gui.overlay.ForgeGui;
import com.example.hcrpoints.client.ClientCapturePointManager;
import com.example.hcrpoints.client.ClientPlayerScoreManager;
import net.minecraftforge.client.gui.overlay.IGuiOverlay;

import java.util.Collection;

public class HUDRenderer implements IGuiOverlay {
    @Override
    public void render(ForgeGui gui, GuiGraphics guiGraphics, float partialTick, int screenWidth, int screenHeight) {
        // 从ClientCapturePointManager获取据点信息
        Collection<CapturePoint> points = ClientCapturePointManager.getAllPoints();
        
        // 如果没有据点，不显示HUD
        if (points.isEmpty()) {
            return;
        }
        
        // 获取玩家当前位置
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null) {
            BlockPos playerPos = mc.player.blockPosition();
            
            // 查找玩家当前所在的据点
            CapturePoint currentPoint = null;
            for (CapturePoint point : points) {
                if (point.isInside(playerPos)) {
                    currentPoint = point;
                    break;
                }
            }
            
            // 如果玩家在某个据点内，显示顶部中央HUD
            if (currentPoint != null && currentPoint.getState() == CapturePoint.CaptureState.CONTESTED) {
                Font font = mc.font;
                String hudText = currentPoint.getName() + ":【据点争夺进度：" + currentPoint.getCaptureProgress() + "%】";
                
                // 计算文本位置（顶部中央）
                int textWidth = font.width(hudText);
                int x = (screenWidth - textWidth) / 2;
                int y = 10;
                
                // 绘制文本
                guiGraphics.drawString(font, hudText, x, y, 0xFFFFFF);
            }
        }
        
        // 在屏幕顶部中央显示自定义文本（如果有的话）
        renderCustomNote(guiGraphics, screenWidth, screenHeight);
        
        // 在屏幕顶部中央显示据点状态HUD
        int hudBottomY = renderTopCenterHUD(guiGraphics, points, screenWidth, screenHeight);
        
        // 显示玩家积分
        renderPlayerScore(guiGraphics, screenWidth, hudBottomY);
        
        // 转换为数组用于渲染
        CapturePoint[] pointArray = points.toArray(new CapturePoint[0]);
        String[] pointNames = new String[pointArray.length];
        String[] pointStatus = new String[pointArray.length];
        int[] pointProgress = new int[pointArray.length];
        
        for (int i = 0; i < pointArray.length; i++) {
            CapturePoint point = pointArray[i];
            pointNames[i] = point.getName();
            pointStatus[i] = point.getState().toString();
            pointProgress[i] = point.getCaptureProgress();
        }
        
        // 绘制右侧HUD背景
        int hudWidth = 200;
        int hudHeight = 20 + pointNames.length * 20;
        int hudX = screenWidth - hudWidth - 10;
        int hudY = 10;
        
        // 绘制半透明背景
        guiGraphics.fill(hudX, hudY, hudX + hudWidth, hudY + hudHeight, 0x80000000);
        
        // 绘制标题
        Font font = Minecraft.getInstance().font;
        guiGraphics.drawString(font, "据点信息", hudX + 10, hudY + 5, 0xFFFFFF);
        
        // 绘制每个据点的信息
        for (int i = 0; i < pointNames.length; i++) {
            int y = hudY + 25 + i * 20;
            
            // 据点名称
            guiGraphics.drawString(font, pointNames[i], hudX + 10, y, 0xFFFFFF);
            
            // 据点状态
            String statusText = "";
            CapturePoint point = pointArray[i];
            if (point.getState() == CapturePoint.CaptureState.CAPTURED && point.getOwner() != null) {
                // 只显示玩家名字，而不是"Captured by xxx"
                statusText = point.getOwner();
            } else {
                statusText = getPointStatusText(pointStatus[i], pointProgress[i]);
            }
            guiGraphics.drawString(font, statusText, hudX + 30, y, 0xFFFFFF);
            
            // 进度条背景
            guiGraphics.fill(hudX + 120, y, hudX + 190, y + 10, 0xFF555555);
            
            // 进度条前景（淡黄色）
            int progressWidth = (int) ((pointProgress[i] / 100.0) * 70);
            guiGraphics.fill(hudX + 120, y, hudX + 120 + progressWidth, y + 10, 0xFFFFFF55); // 淡黄色
        }
    }
    
    private void renderCustomNote(GuiGraphics guiGraphics, int screenWidth, int screenHeight) {
        // 检查是否有自定义文本
        if (com.example.hcrpoints.data.CustomNoteManager.hasCustomNote()) {
            String note = com.example.hcrpoints.data.CustomNoteManager.getCustomNote();
            Font font = Minecraft.getInstance().font;
            
            // 计算文本位置（屏幕顶部中央，在据点HUD上方）
            int textWidth = font.width(note);
            int x = (screenWidth - textWidth) / 2;
            int y = 30; // 距离顶部的距离，位于据点HUD上方
            
            // 绘制文本
            guiGraphics.drawString(font, note, x, y, 0xFFFFFF);
        }
    }
    
    private int renderTopCenterHUD(GuiGraphics guiGraphics, Collection<CapturePoint> points, int screenWidth, int screenHeight) {
        // 设置方形大小和间距
        int squareSize = 30;
        int spacing = 10;
        int totalWidth = points.size() * squareSize + (points.size() - 1) * spacing;
        
        // 计算起始位置（屏幕顶部中央）
        int startX = (screenWidth - totalWidth) / 2;
        int y = 50; // 距离顶部的距离
        
        int i = 0;
        Font font = Minecraft.getInstance().font;
        
        // 为每个据点绘制方形
        for (CapturePoint point : points) {
            int x = startX + i * (squareSize + spacing);
            
            // 根据据点状态设置颜色
            int color = getPointColor(point.getState());
            int borderColor = getDarkerColor(color); // 使用更深的颜色作为边框
            
            // 绘制方形背景
            guiGraphics.fill(x, y, x + squareSize, y + squareSize, color);
            
            // 绘制方形边框（使用比背景更深的颜色）
            guiGraphics.fill(x, y, x + squareSize, y + 1, borderColor); // 顶部边框
            guiGraphics.fill(x, y + squareSize - 1, x + squareSize, y + squareSize, borderColor); // 底部边框
            guiGraphics.fill(x, y, x + 1, y + squareSize, borderColor); // 左侧边框
            guiGraphics.fill(x + squareSize - 1, y, x + squareSize, y + squareSize, borderColor); // 右侧边框
            
            // 绘制据点名称（居中）
            String name = point.getName();
            if (name.length() > 3) {
                name = name.substring(0, 3); // 如果名称太长，截取前3个字符
            }
            int textWidth = font.width(name);
            int textX = x + (squareSize - textWidth) / 2;
            int textY = y + (squareSize - 8) / 2; // 8是字体高度的一半
            
            // 直接绘制文字，去除暗色背景
            guiGraphics.drawString(font, name, textX, textY, 0xFFFFFF);
            
            i++;
        }
        
        // 返回HUD底部的Y坐标，用于定位下一个元素
        return y + squareSize;
    }
    
    private void renderPlayerScore(GuiGraphics guiGraphics, int screenWidth, int startY) {
        // 获取玩家积分
        int playerScore = ClientPlayerScoreManager.getPlayerScore();
        
        // 构造显示文本
        String scoreText = "积分: " + playerScore;
        
        // 获取字体
        Font font = Minecraft.getInstance().font;
        
        // 计算文本位置（在方形HUD下方居中显示）
        int textWidth = font.width(scoreText);
        int x = (screenWidth - textWidth) / 2;
        int y = startY + 10; // 在方形HUD下方10像素处显示
        
        // 绘制文本
        guiGraphics.drawString(font, scoreText, x, y, 0xFFFFFF);
    }
    
    private int getPointColor(CapturePoint.CaptureState state) {
        switch (state) {
            case NEUTRAL:
                return 0xFF808080; // 中立为灰色
            case CAPTURED:
                return 0xFFFFD700; // 已占领为金色（不太鲜艳的黄色）
            case CONTESTED:
                return 0xFFFF4500; // 争夺为橙红色（不太鲜艳的红色）
            default:
                return 0xFF1E90FF; // 未知为道奇蓝（不太鲜艳的蓝色）
        }
    }
    
    private int getDarkerColor(int color) {
        // 提取RGB分量
        int r = (color >> 16) & 0xFF;
        int g = (color >> 8) & 0xFF;
        int b = color & 0xFF;
        
        // 将每个分量减少20%，但不低于0
        r = Math.max(0, (int)(r * 0.8));
        g = Math.max(0, (int)(g * 0.8));
        b = Math.max(0, (int)(b * 0.8));
        
        // 返回更深的颜色
        return (color & 0xFF000000) | (r << 16) | (g << 8) | b;
    }
    
    private static String getPointStatusText(String status, int progress) {
        switch (status) {
            case "NEUTRAL":
                return "中立";
            case "CAPTURED":
                return "已占领";
            case "CONTESTED":
                return "争夺中 (" + progress + "%)";
            default:
                return "未知";
        }
    }
}