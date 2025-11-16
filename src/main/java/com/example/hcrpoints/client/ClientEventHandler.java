package com.example.hcrpoints.client;

import net.minecraftforge.client.event.RegisterGuiOverlaysEvent;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import com.example.hcrpoints.client.HUDRenderer;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = "hcrpoints", bus = Mod.EventBusSubscriber.Bus.MOD)
public class ClientEventHandler {
    
    @SubscribeEvent
    public static void registerOverlays(RegisterGuiOverlaysEvent event) {
        event.registerBelowAll("capture_points_hud", new HUDRenderer());
    }
    
    // 注意：PointRangeRenderer已经通过@Mod.EventBusSubscriber自动注册
}