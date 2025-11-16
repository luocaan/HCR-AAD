package com.example.hcrpoints.client;

import com.example.hcrpoints.HCRPointsMod;
import com.example.hcrpoints.gui.HCRGuiScreen;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.client.settings.KeyConflictContext;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.lwjgl.glfw.GLFW;

@Mod.EventBusSubscriber(modid = HCRPointsMod.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public class KeyBindings {
    public static final String KEY_CATEGORY_HCR = "key.category.hcrpoints.hcr";
    public static final String KEY_HCR_GUI = "key.hcrpoints.gui";
    
    public static KeyMapping HCR_GUI_KEY = new KeyMapping(
            KEY_HCR_GUI,
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_B,
            KEY_CATEGORY_HCR
    );
    
    @SubscribeEvent
    public static void registerKeyBindings(RegisterKeyMappingsEvent event) {
        event.register(HCR_GUI_KEY);
    }
    
    @Mod.EventBusSubscriber(modid = HCRPointsMod.MOD_ID, value = Dist.CLIENT)
    public static class ClientTickHandler {
        @SubscribeEvent
        public static void onClientTick(TickEvent.ClientTickEvent event) {
            if (event.phase == TickEvent.Phase.END && Minecraft.getInstance().player != null) {
                if (HCR_GUI_KEY.consumeClick()) {
                    Minecraft.getInstance().setScreen(new HCRGuiScreen());
                }
            }
        }
    }
}