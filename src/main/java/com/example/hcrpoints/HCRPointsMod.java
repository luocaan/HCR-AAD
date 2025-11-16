package com.example.hcrpoints;

import com.example.hcrpoints.client.KeyBindings;
import com.example.hcrpoints.manager.CapturePointManager;
import com.example.hcrpoints.network.PacketHandler;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

@Mod(HCRPointsMod.MOD_ID)
public class HCRPointsMod {
    public static final String MOD_ID = "hcrpoints";
    public static final Logger LOGGER = LogManager.getLogger();

    public HCRPointsMod(FMLJavaModLoadingContext context) {
        LOGGER.info("HCR Points mod is initializing...");
        
        // 获取事件总线
        IEventBus modEventBus = context.getModEventBus();
        
        // 注册事件处理器
        MinecraftForge.EVENT_BUS.register(this);
        MinecraftForge.EVENT_BUS.register(CapturePointManager.getInstance());
        
        // 注册mod事件
        modEventBus.addListener(this::setup);
        modEventBus.addListener(this::clientSetup);
    }
    
    private void setup(final FMLCommonSetupEvent event) {
        PacketHandler.register();
    }
    
    private void clientSetup(final FMLClientSetupEvent event) {
        // 客户端初始化
        LOGGER.info("HCR Points mod client setup complete.");
    }
}