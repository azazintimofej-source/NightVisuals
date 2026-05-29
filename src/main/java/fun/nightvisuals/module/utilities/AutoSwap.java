package fun.nightvisuals.module.utilities;

import fun.nightvisuals.event.Event;
import fun.nightvisuals.event.impl.EventKey;
import fun.nightvisuals.module.Module;
import fun.nightvisuals.module.ModuleRegister;
import fun.nightvisuals.notifications.NotificationManager;
import fun.nightvisuals.render.input.KeyNameHelper;
import fun.nightvisuals.servers.ServerManager;
import fun.nightvisuals.settings.KeybindSetting;
import fun.nightvisuals.settings.ModeSetting;
import net.minecraft.client.gui.screen.ingame.InventoryScreen;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.screen.slot.SlotActionType;

@ModuleRegister(name = "AutoSwap", description = "Свап предметов во второй руке", category = Module.Category.UTILITIES)
public class AutoSwap extends Module {
    private static final int OFFHAND_SLOT_ID = 45;
    private static final int INVENTORY_CLOSE_TICKS = 2;
    private boolean shouldCloseInventory;
    private int closeTicks;
    private static final int STOP_DELAY_TICKS = 1;
    private boolean pendingSwap;
    private int stopTicks;
    private int pendingSlot;
    private String pendingItemName;

    public final ModeSetting fromItem = new ModeSetting("Свап с", "Тотем", "Тотем", "Сфера", "Талисман");
    public final ModeSetting toItem = new ModeSetting("Свап на", "Сфера", "Тотем", "Сфера", "Талисман");
    public final KeybindSetting bind = new KeybindSetting("Клавиша свапа", -1);

    public AutoSwap() {
        addSettings(fromItem, toItem, bind);
    }

    @Override
    public void onEvent(Event event) {
        if (!(event instanceof EventKey keyEvent)) return;
        if (mc.player == null || mc.interactionManager == null || mc.currentScreen != null) return;
        if (ServerManager.shouldHide(this)) return;
        if (bind.getKey() == -1 || keyEvent.getKey() != bind.getKey()) return;

        ItemCategory fromCategory = ItemCategory.byName(fromItem.getMode());
        ItemCategory toCategory = ItemCategory.byName(toItem.getMode());
        if (fromCategory == null || toCategory == null) {
            NotificationManager.show("AutoSwap", "Категория не найдена", NotificationManager.Type.ERROR);
            return;
        }

        ItemStack offhand = mc.player.getOffHandStack();
        boolean sameCategory = (fromCategory == toCategory);

        if (sameCategory) {
            if (!fromCategory.matches(offhand)) {
                int inventorySlot = findInventorySlot(fromCategory, null);
                if (inventorySlot == -1) {
                    NotificationManager.show("AutoSwap", fromCategory.displayName + " не найден", NotificationManager.Type.ERROR);
                    return;
                }
                performSwap(inventorySlot, fromCategory.displayName);
            } else {
                String currentName = offhand.getName().getString();
                int inventorySlot = findInventorySlot(fromCategory, currentName);
                if (inventorySlot == -1) {
                    NotificationManager.show("AutoSwap", "Другой " + fromCategory.displayName + " не найден", NotificationManager.Type.ERROR);
                    return;
                }
                performSwap(inventorySlot, fromCategory.displayName);
            }
            return;
        }

        ItemCategory targetCategory;
        if (fromCategory.matches(offhand)) {
            targetCategory = toCategory;
        } else if (toCategory.matches(offhand)) {
            targetCategory = fromCategory;
        } else if (offhand.isEmpty()) {
            targetCategory = toCategory;
        } else {
            NotificationManager.show("AutoSwap", "Во второй руке другой предмет", NotificationManager.Type.ERROR);
            return;
        }

        int inventorySlot = findInventorySlot(targetCategory, null);
        if (inventorySlot == -1) {
            NotificationManager.show("AutoSwap", targetCategory.displayName + " не найден", NotificationManager.Type.ERROR);
            return;
        }

        performSwap(inventorySlot, targetCategory.displayName);
    }

    private void performSwap(int inventorySlot, String itemName) {
        // Стопим игрока
        mc.options.forwardKey.setPressed(false);
        mc.options.backKey.setPressed(false);
        mc.options.leftKey.setPressed(false);
        mc.options.rightKey.setPressed(false);
        mc.player.setVelocity(0, mc.player.getVelocity().y, 0);
        mc.player.input.movementForward = 0;
        mc.player.input.movementSideways = 0;

        // Отложенный свап - ждём пока сервер увидит стоп
        pendingSwap = true;
        stopTicks = STOP_DELAY_TICKS;
        pendingSlot = inventorySlot;
        pendingItemName = itemName;
    }

    @Override
    public void onTick() {
        if (mc.player == null) {
            resetState();
            return;
        }

        // Фаза 1: ждём пока игрок остановится
        if (pendingSwap) {
            mc.options.forwardKey.setPressed(false);
            mc.options.backKey.setPressed(false);
            mc.options.leftKey.setPressed(false);
            mc.options.rightKey.setPressed(false);
            mc.player.setVelocity(0, mc.player.getVelocity().y, 0);
            mc.player.input.movementForward = 0;
            mc.player.input.movementSideways = 0;

            if (stopTicks > 0) {
                stopTicks--;
                return;
            }

            // Фаза 2: игрок стоит, делаем свап
            mc.setScreen(new InventoryScreen(mc.player));

            int screenSlot = inventorySlotToScreenSlot(pendingSlot);
            clickSlot(screenSlot);
            clickSlot(OFFHAND_SLOT_ID);
            clickSlot(screenSlot);

            shouldCloseInventory = true;
            closeTicks = INVENTORY_CLOSE_TICKS;
            pendingSwap = false;

            NotificationManager.show(
                    "AutoSwap",
                    pendingItemName + " [" + KeyNameHelper.getDisplayName(bind.getKey()) + "]",
                    NotificationManager.Type.BIND
            );
            return;
        }

        // Фаза 3: закрываем инвентарь
        if (shouldCloseInventory) {
            if (closeTicks > 0) {
                closeTicks--;
            } else {
                if (mc.currentScreen instanceof InventoryScreen) {
                    mc.setScreen(null);
                }
                shouldCloseInventory = false;
            }
        }
    }

    @Override
    public void onDisable() {
        resetState();
    }

    private void resetState() {
        shouldCloseInventory = false;
        closeTicks = 0;
        pendingSwap = false;
        stopTicks = 0;
    }

    private int findInventorySlot(ItemCategory category, String excludeName) {
        for (int slot = 0; slot < 36; slot++) {
            ItemStack stack = mc.player.getInventory().getStack(slot);
            if (!stack.isEmpty() && category.matches(stack)) {
                if (excludeName != null && stack.getName().getString().equals(excludeName)) {
                    continue;
                }
                return slot;
            }
        }
        return -1;
    }

    private int inventorySlotToScreenSlot(int slot) {
        return slot < 9 ? slot + 36 : slot;
    }

    private void clickSlot(int slotId) {
        mc.interactionManager.clickSlot(
                mc.player.playerScreenHandler.syncId,
                slotId,
                0,
                SlotActionType.PICKUP,
                mc.player
        );
    }

    private enum ItemCategory {
        TOTEM("Тотем"),
        SPHERE("Сфера"),
        TALISMAN("Талисман");

        private final String displayName;

        ItemCategory(String displayName) {
            this.displayName = displayName;
        }

        private static ItemCategory byName(String name) {
            for (ItemCategory category : values()) {
                if (category.displayName.equalsIgnoreCase(name)) {
                    return category;
                }
            }
            return null;
        }

        private boolean matches(ItemStack stack) {
            if (stack == null || stack.isEmpty()) return false;

            String lowerName = stack.getName().getString().toLowerCase();
            switch (this) {
                case TOTEM:
                    return stack.getItem() == Items.TOTEM_OF_UNDYING
                            && !containsAny(lowerName, "талисман", "сфера");
                case SPHERE:
                    return lowerName.contains("сфера");
                case TALISMAN:
                    return lowerName.contains("талисман");
                default:
                    return false;
            }
        }

        private static boolean containsAny(String value, String... keys) {
            for (String key : keys) {
                if (value.contains(key)) {
                    return true;
                }
            }
            return false;
        }
    }
}