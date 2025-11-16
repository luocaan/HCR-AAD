package com.example.hcrpoints.gui;

import com.example.hcrpoints.client.ClientPlayerScoreManager;
import com.example.hcrpoints.network.PacketHandler;
import com.example.hcrpoints.network.PurchaseItemPacket;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

import java.util.ArrayList;
import java.util.List;

@OnlyIn(Dist.CLIENT)
public class HCRGuiScreen extends Screen {
    
    // 商店物品类
    public static class ShopItem {
        private final String name;
        private final int price;
        private final String description;
        private final ItemStack itemStack;
        
        public ShopItem(String name, int price, String description, ItemStack itemStack) {
            this.name = name;
            this.price = price;
            this.description = description;
            this.itemStack = itemStack;
        }
        
        public String getName() { return name; }
        public int getPrice() { return price; }
        public String getDescription() { return description; }
        public ItemStack getItemStack() { return itemStack; }
    }
    
    private static final int GUI_WIDTH = 300;
    private static final int GUI_HEIGHT = 200;
    
    // Panel positions
    private static final int BALANCE_PANEL_WIDTH = 60;  // 左侧1/5用于显示余额
    private static final int ITEMS_PANEL_X = 60;        // 中间商品区域
    private static final int ITEMS_PANEL_WIDTH = 180;   // 中间商品区域宽度
    private static final int PRICE_PANEL_X = 240;       // 右侧价格和购买按钮区域
    private static final int PRICE_PANEL_WIDTH = 60;    // 右侧区域宽度
    
    private static final int PANEL_Y = 20;
    private static final int PANEL_HEIGHT = 160;
    
    // 商店物品列表
    private List<ShopItem> shopItems = new ArrayList<>();
    private int selectedShopItem = -1;
    private Button purchaseButton;
    
    // 余额闪烁相关
    private long balanceFlashStartTime = 0;
    private static final long BALANCE_FLASH_DURATION = 1000; // 1秒闪烁

    public HCRGuiScreen() {
        super(Component.translatable("gui.hcrpoints.shop.title"));
        initializeShopItems();
    }
    
    private void initializeShopItems() {
        // 添加测试商品：铁门，价格300分
        // 创建一个可以在冒险模式下放置在橡木木板上的特殊铁门
        ItemStack specialIronDoor = new ItemStack(Items.IRON_DOOR);
        // 添加CanPlaceOn NBT标签，允许在橡木木板上放置
        CompoundTag nbt = specialIronDoor.getOrCreateTag();
        ListTag canPlaceOnList = new ListTag();
        canPlaceOnList.add(StringTag.valueOf("oak_planks"));
        nbt.put("CanPlaceOn", canPlaceOnList);
        specialIronDoor.setTag(nbt);
        
        shopItems.add(new ShopItem(
            "铁门", 
            300, 
            "可以放在木板上的铁门", 
            specialIronDoor
        ));
        
        // 添加"阵地支援"商品
        ItemStack supportItem = new ItemStack(Items.DIAMOND_SWORD);
        shopItems.add(new ShopItem(
            "阵地支援", 
            1200, 
            "清除您周边的敌人，大概不会炸到你(?)", 
            supportItem
        ));
    }

    @Override
    protected void init() {
        super.init();
        
        int guiLeft = (this.width - GUI_WIDTH) / 2;
        int guiTop = (this.height - GUI_HEIGHT) / 2;
        
        // 添加购买按钮
        purchaseButton = Button.builder(Component.translatable("gui.hcrpoints.shop.purchase"), (button) -> {
            if (selectedShopItem >= 0 && selectedShopItem < shopItems.size()) {
                ShopItem item = shopItems.get(selectedShopItem);
                int playerScore = ClientPlayerScoreManager.getPlayerScore();
                
                // 检查积分是否足够
                if (playerScore >= item.getPrice()) {
                    // 扣除积分并给予商品
                    PacketHandler.INSTANCE.sendToServer(new PurchaseItemPacket(item.getName()));
                    // 在客户端立即更新显示（实际积分会在服务器同步后更新）
                    purchaseButton.active = false;
                } else {
                    // 积分不足，闪烁余额显示
                    balanceFlashStartTime = System.currentTimeMillis();
                }
            }
        }).bounds(guiLeft + PRICE_PANEL_X + 5, guiTop + PANEL_Y + PANEL_HEIGHT - 30, 50, 20).build();
        purchaseButton.active = false; // 初始时禁用购买按钮
        this.addRenderableWidget(purchaseButton);
    }
    
    @Override
    public void render(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTicks) {
        this.renderBackground(guiGraphics);
        super.render(guiGraphics, mouseX, mouseY, partialTicks);
        
        int guiLeft = (this.width - GUI_WIDTH) / 2;
        int guiTop = (this.height - GUI_HEIGHT) / 2;
        
        // 绘制白色背景矩形（不使用贴图）
        guiGraphics.fill(guiLeft, guiTop, guiLeft + GUI_WIDTH, guiTop + GUI_HEIGHT, 0xFFFFFFFF); // 白色背景
        guiGraphics.fill(guiLeft + 1, guiTop + 1, guiLeft + GUI_WIDTH - 1, guiTop + GUI_HEIGHT - 1, 0xFF000000); // 黑色边框内侧
        
        // 渲染标题
        guiGraphics.drawCenteredString(this.font, this.title, this.width / 2, guiTop + 5, 0xFFFFFF);
        
        // 渲染余额面板（左侧1/5）
        renderBalancePanel(guiGraphics, guiLeft, guiTop);
        
        // 渲染商品面板（中间）
        renderItemsPanel(guiGraphics, guiLeft, guiTop, mouseX, mouseY);
        
        // 渲染价格和购买按钮面板（右侧）
        renderPricePanel(guiGraphics, guiLeft, guiTop);
    }
    
    private void renderBalancePanel(GuiGraphics guiGraphics, int guiLeft, int guiTop) {
        // 绘制余额面板背景
        guiGraphics.fill(guiLeft, guiTop + PANEL_Y, guiLeft + BALANCE_PANEL_WIDTH, guiTop + PANEL_Y + PANEL_HEIGHT, 0xFFCCCCCC);
        
        // 显示"余额"标题（橙色）
        guiGraphics.drawCenteredString(this.font, Component.translatable("gui.hcrpoints.shop.balance"), 
                      guiLeft + BALANCE_PANEL_WIDTH / 2, guiTop + PANEL_Y + 5, 0xFFA500);
        
        // 获取玩家积分
        int playerScore = ClientPlayerScoreManager.getPlayerScore();
        
        // 检查是否需要闪烁余额
        boolean shouldFlash = (balanceFlashStartTime > 0) && 
                             (System.currentTimeMillis() - balanceFlashStartTime < BALANCE_FLASH_DURATION);
        
        // 计算闪烁颜色（红色和正常颜色交替）
        int balanceColor = 0x000000; // 默认黑色
        if (shouldFlash) {
            long timeInFlash = System.currentTimeMillis() - balanceFlashStartTime;
            // 每200ms切换一次颜色
            if ((timeInFlash / 200) % 2 == 0) {
                balanceColor = 0xFF0000; // 红色
            }
        }
        
        // 显示玩家积分
        String balanceText = String.valueOf(playerScore);
        guiGraphics.drawCenteredString(this.font, balanceText, 
                      guiLeft + BALANCE_PANEL_WIDTH / 2, guiTop + PANEL_Y + 40, balanceColor);
    }
    
    private void renderItemsPanel(GuiGraphics guiGraphics, int guiLeft, int guiTop, int mouseX, int mouseY) {
        // 绘制商品面板背景
        guiGraphics.fill(guiLeft + ITEMS_PANEL_X, guiTop + PANEL_Y, 
                        guiLeft + ITEMS_PANEL_X + ITEMS_PANEL_WIDTH, guiTop + PANEL_Y + PANEL_HEIGHT, 0xFFEEEEEE);
        
        // 显示"商品"标题（橙色）
        guiGraphics.drawCenteredString(this.font, Component.translatable("gui.hcrpoints.shop.items"), 
                      guiLeft + ITEMS_PANEL_X + ITEMS_PANEL_WIDTH / 2, guiTop + PANEL_Y + 5, 0xFFA500);
        
        // 显示商品列表
        int startY = guiTop + PANEL_Y + 25;
        for (int i = 0; i < shopItems.size(); i++) {
            ShopItem item = shopItems.get(i);
            
            // 计算商品区域位置
            int itemY = startY + i * 30;
            
            // 检查鼠标是否悬停在商品上
            boolean isHovered = mouseX >= guiLeft + ITEMS_PANEL_X && mouseX <= guiLeft + ITEMS_PANEL_X + ITEMS_PANEL_WIDTH &&
                               mouseY >= itemY && mouseY <= itemY + 30;
            
            // 如果是选中的商品，绘制高亮背景
            if (i == selectedShopItem) {
                guiGraphics.fill(guiLeft + ITEMS_PANEL_X + 2, itemY, 
                                guiLeft + ITEMS_PANEL_X + ITEMS_PANEL_WIDTH - 2, itemY + 30, 0xFFAAAAAA);
            } else if (isHovered) {
                // 鼠标悬停时的背景色
                guiGraphics.fill(guiLeft + ITEMS_PANEL_X + 2, itemY, 
                                guiLeft + ITEMS_PANEL_X + ITEMS_PANEL_WIDTH - 2, itemY + 30, 0xFFCCCCCC);
            }
            
            // 显示商品名称
            guiGraphics.drawString(this.font, item.getName(), 
                          guiLeft + ITEMS_PANEL_X + 10, itemY + 5, 0x000000);
            
            // 显示商品描述
            guiGraphics.drawString(this.font, item.getDescription(), 
                          guiLeft + ITEMS_PANEL_X + 10, itemY + 17, 0x666666);
        }
    }
    
    private void renderPricePanel(GuiGraphics guiGraphics, int guiLeft, int guiTop) {
        // 绘制价格面板背景
        guiGraphics.fill(guiLeft + PRICE_PANEL_X, guiTop + PANEL_Y, 
                        guiLeft + PRICE_PANEL_X + PRICE_PANEL_WIDTH, guiTop + PANEL_Y + PANEL_HEIGHT, 0xFFDDDDDD);
        
        // 显示"价格"标题（橙色）
        guiGraphics.drawCenteredString(this.font, Component.translatable("gui.hcrpoints.shop.price"), 
                      guiLeft + PRICE_PANEL_X + PRICE_PANEL_WIDTH / 2, guiTop + PANEL_Y + 5, 0xFFA500);
        
        // 如果有选中的商品，显示其价格
        if (selectedShopItem >= 0 && selectedShopItem < shopItems.size()) {
            ShopItem item = shopItems.get(selectedShopItem);
            String priceText = String.valueOf(item.getPrice());
            guiGraphics.drawCenteredString(this.font, priceText, 
                          guiLeft + PRICE_PANEL_X + PRICE_PANEL_WIDTH / 2, guiTop + PANEL_Y + 40, 0x000000);
        }
    }

    @Override
    public boolean isPauseScreen() {
        return false; // 不暂停游戏
    }
    
    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        int guiLeft = (this.width - GUI_WIDTH) / 2;
        int guiTop = (this.height - GUI_HEIGHT) / 2;
        
        // 检查鼠标是否在商品面板内
        if (mouseX >= guiLeft + ITEMS_PANEL_X && mouseX <= guiLeft + ITEMS_PANEL_X + ITEMS_PANEL_WIDTH &&
            mouseY >= guiTop + PANEL_Y && mouseY <= guiTop + PANEL_Y + PANEL_HEIGHT) {
            
            // 计算点击的是哪个商品
            int startY = guiTop + PANEL_Y + 25;
            int relativeY = (int) (mouseY - startY);
            int itemIndex = relativeY / 30;
            
            if (itemIndex >= 0 && itemIndex < shopItems.size()) {
                selectedShopItem = itemIndex;
                purchaseButton.active = true; // 启用购买按钮
                return true;
            }
        }
        
        return super.mouseClicked(mouseX, mouseY, button);
    }
    
    // 重置余额闪烁状态
    public void resetBalanceFlash() {
        balanceFlashStartTime = 0;
    }
}