package fun.nightvisuals.module.utilities;

import fun.nightvisuals.event.Event;
import fun.nightvisuals.event.impl.EventKey;
import fun.nightvisuals.module.Module;
import fun.nightvisuals.module.ModuleRegister;
import fun.nightvisuals.protection.ConfigFetcher;
import fun.nightvisuals.settings.KeybindSetting;
import fun.nightvisuals.servers.ServerManager;
import net.minecraft.client.MinecraftClient;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.LoreComponent;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.network.packet.c2s.play.UpdateSelectedSlotC2SPacket;
import net.minecraft.text.Text;

import java.util.List;

@ModuleRegister(name = "FastSwap", description = "Мгновенный выбор предметов в хотбаре", category = Module.Category.UTILITIES)
public class FastSwap extends Module {

    private static final MinecraftClient mc = MinecraftClient.getInstance();

    public KeybindSetting bindEye = new KeybindSetting("Свап: Дезориентация", -1);
    public KeybindSetting bindTrap = new KeybindSetting("Свап: Трапка", -1);
    public KeybindSetting bindAura = new KeybindSetting("Свап: Божья аура", -1);
    public KeybindSetting bindPlast = new KeybindSetting("Свап: Пласт", -1);
    public KeybindSetting bindFreeze = new KeybindSetting("Свап: Снежок заморозка", -1);
    public KeybindSetting bindPearl = new KeybindSetting("Свап: Эндер-перл", -1);
    public KeybindSetting bindSugar = new KeybindSetting("Свап: Явная пыль", -1);
    public KeybindSetting bindChorus = new KeybindSetting("Свап: Хорус", -1);

    public FastSwap() {
        this.addSettings(bindEye, bindTrap, bindAura, bindPlast, bindFreeze, bindPearl, bindSugar, bindChorus);
    }

    @Override
    public void onEvent(Event event) {
        if (!ConfigFetcher.getBool("fastSwap")) return;
        if (event instanceof EventKey e) {
            if (!this.isEnabled() || mc.player == null || mc.currentScreen != null || e.getKey() == -1) return;

            if (ServerManager.shouldHide(this)) return;

            int key = e.getKey();

            if (key == bindChorus.getKey()) findAndSelect(Items.CHORUS_FRUIT, "хорус");
            else if (key == bindPearl.getKey()) findAndSelect(Items.ENDER_PEARL, "перл", "жемчуг");

            else if (key == bindEye.getKey()) findAndSelectSpecial(Items.ENDER_EYE, new String[]{"дезориентац"}, new String[]{"Радиус: 10", "Иссушение"});
            else if (key == bindTrap.getKey()) findAndSelectSpecial(Items.NETHERITE_SCRAP, new String[]{"трапка"}, new String[]{"Каст: Нерушимая клетка", "15 секунд"});
            else if (key == bindAura.getKey()) findAndSelectSpecial(Items.PHANTOM_MEMBRANE, new String[]{"божья", "аура"}, new String[]{"Радиус: 2", "Божественная аура"});
            else if (key == bindPlast.getKey()) findAndSelectSpecial(Items.DRIED_KELP, new String[]{"пласт"}, new String[]{"Каст: Нерушимая стена"});
            else if (key == bindFreeze.getKey()) findAndSelectSpecial(Items.SNOWBALL, new String[]{"снежок", "заморозк"}, new String[]{"Радиус: 7", "Заморозка"});
            else if (key == bindSugar.getKey()) findAndSelectSpecial(Items.SUGAR, new String[]{"явн", "пыль"}, new String[]{"Каст: Световая вспышка", "Свечение"});
        }
    }

    private void findAndSelect(Item targetItem, String... keywords) {
        for (int i = 0; i < 9; i++) {
            ItemStack stack = mc.player.getInventory().getStack(i);
            if (stack.isEmpty() || stack.getItem() != targetItem) continue;

            String displayName = stack.getName().getString().toLowerCase();
            boolean nameMatch = false;
            for (String k : keywords) {
                if (displayName.contains(k.toLowerCase())) {
                    nameMatch = true;
                    break;
                }
            }

            if (nameMatch) {
                selectSlot(i);
                return;
            }
        }
    }

    private void findAndSelectSpecial(Item targetItem, String[] nameMatchers, String[] loreMatchers) {
        for (int i = 0; i < 9; i++) {
            ItemStack stack = mc.player.getInventory().getStack(i);
            if (stack.isEmpty() || stack.getItem() != targetItem) continue;

            String displayName = stack.getName().getString().toLowerCase();
            boolean nameMatches = false;
            for (String m : nameMatchers) {
                if (displayName.contains(m.toLowerCase())) {
                    nameMatches = true;
                    break;
                }
            }

            if (nameMatches && verifySpecialLore(stack, loreMatchers)) {
                selectSlot(i);
                return;
            }
        }
    }

    private boolean verifySpecialLore(ItemStack stack, String[] loreMatchers) {
        LoreComponent loreComponent = stack.get(DataComponentTypes.LORE);
        if (loreComponent == null) return false;

        List<Text> lines = loreComponent.lines();
        if (lines.isEmpty()) return false;

        StringBuilder loreText = new StringBuilder();
        for (Text line : lines) {
            loreText.append(line.getString().toLowerCase()).append(" ");
        }

        String fullLore = loreText.toString();
        for (String required : loreMatchers) {
            if (!fullLore.contains(required.toLowerCase())) {
                return false;
            }
        }

        return true;
    }

    private void selectSlot(int slot) {
        if (mc.player.getInventory().selectedSlot == slot) return;
        mc.player.getInventory().selectedSlot = slot;
        if (mc.getNetworkHandler() != null) {
            mc.getNetworkHandler().sendPacket(new UpdateSelectedSlotC2SPacket(slot));
        }
    }
}