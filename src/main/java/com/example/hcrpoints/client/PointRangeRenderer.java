package com.example.hcrpoints.client;

import com.example.hcrpoints.model.CapturePoint;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.Collection;

@Mod.EventBusSubscriber(modid = "hcrpoints", bus = Mod.EventBusSubscriber.Bus.FORGE)
public class PointRangeRenderer {
    
    @SubscribeEvent
    public static void onRenderWorldLast(RenderLevelStageEvent event) {
        // 只在特定阶段渲染据点范围
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_TRANSLUCENT_BLOCKS) {
            return;
        }
        
        // 获取Minecraft实例
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) {
            return;
        }
        
        // 获取所有据点
        Collection<CapturePoint> points = ClientCapturePointManager.getAllPoints();
        
        if (points.isEmpty()) {
            return;
        }
        
        // 获取渲染相关对象
        PoseStack poseStack = event.getPoseStack();
        MultiBufferSource.BufferSource bufferSource = Minecraft.getInstance().renderBuffers().bufferSource();
        
        // 渲染每个据点的范围
        for (CapturePoint point : points) {
            // 获取据点包围盒
            AABB boundingBox = point.getBoundingBox();
            
            // 渲染包围盒
            renderBoundingBox(poseStack, bufferSource, boundingBox);
        }
        
        // 结束绘制
        bufferSource.endBatch();
    }

    private static void renderBoundingBox(PoseStack poseStack, MultiBufferSource.BufferSource bufferSource, AABB boundingBox) {
        // 获取摄像机位置（玩家视角位置）
        Vec3 cameraPos = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition();
        
        // 移动到包围盒位置
        poseStack.pushPose();
        poseStack.translate(-cameraPos.x, -cameraPos.y, -cameraPos.z);
        
        // 获取顶点消费者
        VertexConsumer consumer = bufferSource.getBuffer(RenderType.lines());
        
        // 设置颜色为更亮的半透明黄色 (RGBA: 1, 1, 0, 0.7)
        float red = 1.0f;
        float green = 1.0f;
        float blue = 0.0f;
        float alpha = 0.7f; // 增加透明度使更显眼
        
        // 渲染设置
        RenderSystem.enableDepthTest();
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        
        // 绘制包围盒的12条边，使用更粗的线条
        // 底面四条边
        drawThickLine(consumer, poseStack, boundingBox.minX, boundingBox.minY, boundingBox.minZ, boundingBox.maxX, boundingBox.minY, boundingBox.minZ, red, green, blue, alpha, 0.05f);
        drawThickLine(consumer, poseStack, boundingBox.maxX, boundingBox.minY, boundingBox.minZ, boundingBox.maxX, boundingBox.minY, boundingBox.maxZ, red, green, blue, alpha, 0.05f);
        drawThickLine(consumer, poseStack, boundingBox.maxX, boundingBox.minY, boundingBox.maxZ, boundingBox.minX, boundingBox.minY, boundingBox.maxZ, red, green, blue, alpha, 0.05f);
        drawThickLine(consumer, poseStack, boundingBox.minX, boundingBox.minY, boundingBox.maxZ, boundingBox.minX, boundingBox.minY, boundingBox.minZ, red, green, blue, alpha, 0.05f);
        
        // 顶面四条边
        drawThickLine(consumer, poseStack, boundingBox.minX, boundingBox.maxY, boundingBox.minZ, boundingBox.maxX, boundingBox.maxY, boundingBox.minZ, red, green, blue, alpha, 0.05f);
        drawThickLine(consumer, poseStack, boundingBox.maxX, boundingBox.maxY, boundingBox.minZ, boundingBox.maxX, boundingBox.maxY, boundingBox.maxZ, red, green, blue, alpha, 0.05f);
        drawThickLine(consumer, poseStack, boundingBox.maxX, boundingBox.maxY, boundingBox.maxZ, boundingBox.minX, boundingBox.maxY, boundingBox.maxZ, red, green, blue, alpha, 0.05f);
        drawThickLine(consumer, poseStack, boundingBox.minX, boundingBox.maxY, boundingBox.maxZ, boundingBox.minX, boundingBox.maxY, boundingBox.minZ, red, green, blue, alpha, 0.05f);
        
        // 垂直四条边
        drawThickLine(consumer, poseStack, boundingBox.minX, boundingBox.minY, boundingBox.minZ, boundingBox.minX, boundingBox.maxY, boundingBox.minZ, red, green, blue, alpha, 0.05f);
        drawThickLine(consumer, poseStack, boundingBox.maxX, boundingBox.minY, boundingBox.minZ, boundingBox.maxX, boundingBox.maxY, boundingBox.minZ, red, green, blue, alpha, 0.05f);
        drawThickLine(consumer, poseStack, boundingBox.maxX, boundingBox.minY, boundingBox.maxZ, boundingBox.maxX, boundingBox.maxY, boundingBox.maxZ, red, green, blue, alpha, 0.05f);
        drawThickLine(consumer, poseStack, boundingBox.minX, boundingBox.minY, boundingBox.maxZ, boundingBox.minX, boundingBox.maxY, boundingBox.maxZ, red, green, blue, alpha, 0.05f);
        
        // 恢复渲染状态
        RenderSystem.disableBlend();
        
        // 结束绘制
        poseStack.popPose();
    }
    
    private static void drawThickLine(VertexConsumer consumer, PoseStack poseStack, 
                                double x1, double y1, double z1, 
                                double x2, double y2, double z2, 
                                float red, float green, float blue, float alpha, float thickness) {
        // 计算方向向量
        double dx = x2 - x1;
        double dy = y2 - y1;
        double dz = z2 - z1;
        
        // 计算垂直于方向向量的向量，用于创建粗线条效果
        // 这里简化处理，实际Minecraft中有更复杂的向量计算方法
        double length = Math.sqrt(dx * dx + dy * dy + dz * dz);
        if (length == 0) return;
        
        // 归一化方向向量
        dx /= length;
        dy /= length;
        dz /= length;
        
        // 创建垂直向量（简化版本）
        double perpX, perpY, perpZ;
        if (Math.abs(dx) < 0.1 && Math.abs(dz) < 0.1) {
            // 如果线段接近垂直，使用水平向量
            perpX = 1.0;
            perpY = 0.0;
            perpZ = 0.0;
        } else {
            // 否则使用垂直于地面的向量
            perpX = -dz;
            perpY = 0.0;
            perpZ = dx;
        }
        
        // 归一化垂直向量
        double perpLength = Math.sqrt(perpX * perpX + perpY * perpY + perpZ * perpZ);
        if (perpLength > 0) {
            perpX = (perpX / perpLength) * thickness;
            perpY = (perpY / perpLength) * thickness;
            perpZ = (perpZ / perpLength) * thickness;
        }
        
        // 绘制四条平行线来创建粗线条效果
        consumer.vertex(poseStack.last().pose(), (float)(x1 + perpX), (float)(y1 + perpY), (float)(z1 + perpZ))
                .color(red, green, blue, alpha)
                .normal(poseStack.last().normal(), (float)dx, (float)dy, (float)dz)
                .endVertex();
        consumer.vertex(poseStack.last().pose(), (float)(x2 + perpX), (float)(y2 + perpY), (float)(z2 + perpZ))
                .color(red, green, blue, alpha)
                .normal(poseStack.last().normal(), (float)dx, (float)dy, (float)dz)
                .endVertex();
                
        consumer.vertex(poseStack.last().pose(), (float)(x1 - perpX), (float)(y1 - perpY), (float)(z1 - perpZ))
                .color(red, green, blue, alpha)
                .normal(poseStack.last().normal(), (float)dx, (float)dy, (float)dz)
                .endVertex();
        consumer.vertex(poseStack.last().pose(), (float)(x2 - perpX), (float)(y2 - perpY), (float)(z2 - perpZ))
                .color(red, green, blue, alpha)
                .normal(poseStack.last().normal(), (float)dx, (float)dy, (float)dz)
                .endVertex();
                
        consumer.vertex(poseStack.last().pose(), (float)x1, (float)(y1 + thickness), (float)z1)
                .color(red, green, blue, alpha)
                .normal(poseStack.last().normal(), (float)dx, (float)dy, (float)dz)
                .endVertex();
        consumer.vertex(poseStack.last().pose(), (float)x2, (float)(y2 + thickness), (float)z2)
                .color(red, green, blue, alpha)
                .normal(poseStack.last().normal(), (float)dx, (float)dy, (float)dz)
                .endVertex();
                
        consumer.vertex(poseStack.last().pose(), (float)x1, (float)(y1 - thickness), (float)z1)
                .color(red, green, blue, alpha)
                .normal(poseStack.last().normal(), (float)dx, (float)dy, (float)dz)
                .endVertex();
        consumer.vertex(poseStack.last().pose(), (float)x2, (float)(y2 - thickness), (float)z2)
                .color(red, green, blue, alpha)
                .normal(poseStack.last().normal(), (float)dx, (float)dy, (float)dz)
                .endVertex();
    }
}