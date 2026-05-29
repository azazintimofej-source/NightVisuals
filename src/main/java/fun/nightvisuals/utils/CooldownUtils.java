package fun.nightvisuals.utils;

import fun.nightvisuals.mixin.accessors.ItemCooldownEntryAccessor;
import fun.nightvisuals.mixin.accessors.ItemCooldownManagerAccessor;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.player.ItemCooldownManager;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Identifier;

import java.util.*;

public final class CooldownUtils {
    public static final float MAX_VISIBLE_COOLDOWN_SECONDS = 600.0f;

    private CooldownUtils() {}

    public static List<CooldownEntry> getActiveCooldowns(MinecraftClient mc) {
        List<CooldownEntry> result = new ArrayList<>();
        if (mc == null || mc.player == null) return result;

        ItemCooldownManager manager = mc.player.getItemCooldownManager();
        if (manager == null) return result;

        float tickDelta = mc.getRenderTickCounter().getTickDelta(true);

        PlayerInventory inventory = mc.player.getInventory();
        Set<Item> checked = new java.util.HashSet<>();

        for (int i = 0; i < inventory.size(); i++) {
            ItemStack stack = inventory.getStack(i);
            if (stack.isEmpty()) continue;
            if (!checked.add(stack.getItem())) continue;
            if (!manager.isCoolingDown(stack)) continue;

            float progress = manager.getCooldownProgress(stack, tickDelta);
            if (progress <= 0.0f) continue;

            ItemCooldownManagerAccessor acc = (ItemCooldownManagerAccessor) manager;
            Identifier groupId = manager.getGroup(stack);
            Object entry = acc.getEntries().get(groupId);
            if (entry == null) continue;

            ItemCooldownEntryAccessor entryAcc = (ItemCooldownEntryAccessor) entry;
            int totalTicks = entryAcc.getEndTick() - entryAcc.getStartTick();
            if (totalTicks <= 0) continue;

            float secondsLeft = (totalTicks * progress) / 20.0f;
            if (secondsLeft <= 0.05f) continue;
            if (secondsLeft > MAX_VISIBLE_COOLDOWN_SECONDS) continue;

            result.add(new CooldownEntry(stack.copy(), secondsLeft));
        }

        result.sort(Comparator.comparing(CooldownEntry::getSecondsLeft).reversed());
        return result;
    }

    private static boolean hasItemInInventory(PlayerInventory inventory, Item item) {
        for (int i = 0; i < inventory.size(); i++) {
            ItemStack stack = inventory.getStack(i);
            if (!stack.isEmpty() && stack.getItem() == item) {
                return true;
            }
        }
        return false;
    }

    public static String formatSeconds(float secondsLeft) {
        return secondsLeft >= 1.5f
                ? String.valueOf((int) Math.ceil(secondsLeft))
                : String.format("%.1f", secondsLeft);
    }

    public static final class CooldownEntry {
        private final ItemStack stack;
        private final float secondsLeft;

        public CooldownEntry(ItemStack stack, float secondsLeft) {
            this.stack = stack;
            this.secondsLeft = secondsLeft;
        }

        public ItemStack getStack() { return stack; }
        public float getSecondsLeft() { return secondsLeft; }
    }
}