package fun.nightvisuals.module.utilities;

import fun.nightvisuals.event.Event;
import fun.nightvisuals.event.impl.EventKey;
import fun.nightvisuals.module.Module;
import fun.nightvisuals.module.ModuleRegister;
import fun.nightvisuals.notifications.NotificationManager;
import fun.nightvisuals.render.input.KeyNameHelper;
import fun.nightvisuals.servers.ServerManager;
import fun.nightvisuals.settings.KeybindSetting;
import net.minecraft.client.gui.screen.ingame.InventoryScreen;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.EquippableComponent;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.screen.slot.SlotActionType;

import java.util.function.Predicate;

@ModuleRegister(name = "ElytraSwap", description = "Свап элитры по бинду", category = Module.Category.UTILITIES)
public class ElytraSwap extends Module {
    private static final int CHEST_SLOT_ID = 6;
    private static final int INVENTORY_CLOSE_TICKS = 1;

    private final KeybindSetting swapKey = new KeybindSetting("Клавиша свапа", -1);

    private boolean shouldCloseInventory;
    private int closeTicks;

    public ElytraSwap() {
        addSettings(swapKey);
    }

    @Override
    public void onEvent(Event event) {
        if (!(event instanceof EventKey keyEvent)) return;
        if (mc.player == null || mc.interactionManager == null || mc.currentScreen != null) return;
        if (ServerManager.shouldHide(this)) return;
        if (swapKey.getKey() == -1 || keyEvent.getKey() != swapKey.getKey()) return;

        int inventorySlot = findSwapSlot();
        if (inventorySlot == -1) {
            return;
        }

        ItemStack equipped = mc.player.getEquippedStack(EquipmentSlot.CHEST);
        String swappedTo = equipped.getItem() == Items.ELYTRA
                ? "Нагрудник → Элитра"
                : "Элитра → Нагрудник";

        mc.setScreen(new InventoryScreen(mc.player));

        int screenSlot = inventorySlotToScreenSlot(inventorySlot);
        clickSlot(screenSlot);
        clickSlot(CHEST_SLOT_ID);
        clickSlot(screenSlot);

        shouldCloseInventory = true;
        closeTicks = INVENTORY_CLOSE_TICKS;

        NotificationManager.show(
                "ElytraSwap",
                swappedTo + " [" + KeyNameHelper.getDisplayName(swapKey.getKey()) + "]",
                NotificationManager.Type.BIND
        );
    }

    @Override
    public void onTick() {
        if (!shouldCloseInventory) return;

        if (closeTicks > 0) {
            closeTicks--;
            return;
        }

        if (mc.currentScreen instanceof InventoryScreen) {
            mc.setScreen(null);
        }

        shouldCloseInventory = false;
    }

    @Override
    public void onDisable() {
        shouldCloseInventory = false;
        closeTicks = 0;
    }

    private int findSwapSlot() {
        ItemStack equipped = mc.player.getEquippedStack(EquipmentSlot.CHEST);

        if (equipped.getItem() == Items.ELYTRA) {
            int slot = findInventorySlot(this::isChestplate);
            if (slot == -1) {
                NotificationManager.show("ElytraSwap", "Нагрудник не найден", NotificationManager.Type.ERROR);
            }
            return slot;
        }

        int slot = findInventorySlot(stack -> stack.getItem() == Items.ELYTRA);
        if (slot == -1) {
            NotificationManager.show("ElytraSwap", "Элитра не найдена", NotificationManager.Type.ERROR);
        }
        return slot;
    }

    private int findInventorySlot(Predicate<ItemStack> predicate) {
        for (int slot = 0; slot < 36; slot++) {
            ItemStack stack = mc.player.getInventory().getStack(slot);
            if (!stack.isEmpty() && predicate.test(stack)) {
                return slot;
            }
        }
        return -1;
    }

    private boolean isChestplate(ItemStack stack) {
        EquippableComponent equippable = stack.get(DataComponentTypes.EQUIPPABLE);
        return equippable != null && equippable.slot() == EquipmentSlot.CHEST
                && stack.getItem() != Items.ELYTRA;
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
}