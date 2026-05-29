package fun.nightvisuals.module.utilities;

import fun.nightvisuals.module.Module;
import fun.nightvisuals.module.ModuleRegister;
import fun.nightvisuals.servers.ServerManager;
import fun.nightvisuals.settings.BooleanSetting;
import fun.nightvisuals.settings.NumberSetting;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.item.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.network.packet.c2s.play.UpdateSelectedSlotC2SPacket;
import net.minecraft.screen.slot.SlotActionType;
import net.minecraft.util.Hand;

import java.util.Locale;

@ModuleRegister(name = "RWJoiner", description = "Авто-заход на грифы ReallyWorld", category = Module.Category.UTILITIES)
public class RWJoiner extends Module {

    public static final BooleanSetting normalGrief = new BooleanSetting("Обычный гриф", true);
    public static final NumberSetting normalGriefNumber = new NumberSetting("Гриф (1-76)", 1.0f, 1.0f, 76.0f, 1.0f);

    public static final BooleanSetting normalGriefRu = new BooleanSetting("Обычный гриф РУ", false);
    public static final NumberSetting normalGriefRuNumber = new NumberSetting("Гриф РУ (1-6)", 1.0f, 1.0f, 6.0f, 1.0f);

    public static final BooleanSetting grief1214 = new BooleanSetting("Гриф 1.21.4", false);
    public static final NumberSetting grief1214Number = new NumberSetting("Гриф 1.21.4 (1-4)", 1.0f, 1.0f, 4.0f, 1.0f);

    private static final int NEXT_PAGE_SLOT = 44;
    private static final int PREVIOUS_PAGE_SLOT = 36;
    private static final int ACTION_DELAY_TICKS = 6;

    private static final int SLOT_NORMAL_GRIEF = 21;
    private static final int SLOT_NORMAL_GRIEF_RU = 22;
    private static final int SLOT_GRIEF_1214 = 25;

    private int actionCooldown;
    private State state;

    private enum State {
        IDLE,
        FIND_COMPASS,
        WAIT_FIRST_MENU,
        CLICK_CATEGORY,
        WAIT_GRIEF_MENU,
        NAVIGATE_PAGE,
        CLICK_GRIEF,
        WAIT_JOIN,
        DONE
    }

    public RWJoiner() {
        normalGriefNumber.setVisible(normalGrief::get);
        normalGriefRuNumber.setVisible(normalGriefRu::get);
        grief1214Number.setVisible(grief1214::get);
        addSettings(normalGrief, normalGriefNumber, normalGriefRu, normalGriefRuNumber, grief1214, grief1214Number);
    }

    @Override
    public void onEnable() {
        state = State.FIND_COMPASS;
        actionCooldown = 0;
    }

    @Override
    public void onDisable() {
        state = State.IDLE;
        actionCooldown = 0;
    }

    @Override
    public void onTick() {
        if (ServerManager.shouldHide(this) || mc.player == null) return;
        if (state == State.IDLE || state == State.DONE) return;

        if (actionCooldown > 0) {
            actionCooldown--;
            return;
        }

        switch (state) {
            case FIND_COMPASS -> findAndUseCompass();
            case WAIT_FIRST_MENU -> waitForMenu("выбор сервера");
            case CLICK_CATEGORY -> clickCategory();
            case WAIT_GRIEF_MENU -> waitForMenu("выбор мира грифа");
            case NAVIGATE_PAGE, CLICK_GRIEF -> handleGriefMenu();
            case WAIT_JOIN -> checkIfJoined();
        }
    }

    private void findAndUseCompass() {
        for (int i = 0; i < 9; i++) {
            ItemStack stack = mc.player.getInventory().getStack(i);
            if (stack.getItem() == Items.COMPASS) {
                if (mc.player.getInventory().selectedSlot != i) {
                    mc.player.getInventory().selectedSlot = i;
                    if (mc.getNetworkHandler() != null) {
                        mc.getNetworkHandler().sendPacket(new UpdateSelectedSlotC2SPacket(i));
                    }
                }
                mc.interactionManager.interactItem(mc.player, Hand.MAIN_HAND);
                mc.player.swingHand(Hand.MAIN_HAND);
                state = State.WAIT_FIRST_MENU;
                actionCooldown = ACTION_DELAY_TICKS;
                return;
            }
        }
    }

    private void waitForMenu(String titleContains) {
        if (mc.currentScreen instanceof HandledScreen<?> screen) {
            String title = screen.getTitle().getString().toLowerCase(Locale.ROOT);
            if (title.contains(titleContains)) {
                if (titleContains.contains("выбор сервера")) {
                    state = State.CLICK_CATEGORY;
                } else {
                    state = State.NAVIGATE_PAGE;
                }
                actionCooldown = ACTION_DELAY_TICKS;
            }
        }
    }

    private void clickCategory() {
        if (!(mc.currentScreen instanceof HandledScreen<?> screen)) return;

        int slot;
        if (normalGrief.get()) {
            slot = SLOT_NORMAL_GRIEF;
        } else if (normalGriefRu.get()) {
            slot = SLOT_NORMAL_GRIEF_RU;
        } else if (grief1214.get()) {
            slot = SLOT_GRIEF_1214;
        } else {
            state = State.DONE;
            setEnabled(false);
            return;
        }

        clickSlot(screen, slot);
        state = State.WAIT_GRIEF_MENU;
        actionCooldown = ACTION_DELAY_TICKS;
    }

    private void handleGriefMenu() {
        if (!(mc.currentScreen instanceof HandledScreen<?> screen)) return;

        String title = screen.getTitle().getString().toLowerCase(Locale.ROOT);
        if (!title.contains("выбор мира грифа")) return;

        int grief = getTargetGrief();

        if (normalGriefRu.get() || grief1214.get()) {
            int slot = getSmallGriefSlot(grief);
            clickSlot(screen, slot);
            state = State.WAIT_JOIN;
            actionCooldown = 20;
            return;
        }

        int targetPage = getTargetPage(grief);
        int currentPage = parseCurrentPage(title);

        if (currentPage != -1 && currentPage < targetPage) {
            clickSlot(screen, NEXT_PAGE_SLOT);
            actionCooldown = ACTION_DELAY_TICKS;
            return;
        }

        if (currentPage != -1 && currentPage > targetPage) {
            clickSlot(screen, PREVIOUS_PAGE_SLOT);
            actionCooldown = ACTION_DELAY_TICKS;
            return;
        }

        int slotIndex = getGriefSlotOnPage(grief);
        clickSlot(screen, slotIndex);
        state = State.WAIT_JOIN;
        actionCooldown = 20;
    }

    private void checkIfJoined() {
        if (mc.currentScreen == null) {
            state = State.DONE;
            setEnabled(false);
            return;
        }

        if (mc.currentScreen instanceof HandledScreen<?> screen) {
            String title = screen.getTitle().getString().toLowerCase(Locale.ROOT);
            if (title.contains("выбор мира грифа")) {
                state = State.NAVIGATE_PAGE;
                actionCooldown = ACTION_DELAY_TICKS;
            } else {
                state = State.DONE;
                setEnabled(false);
            }
        }
    }

    private int getTargetGrief() {
        if (normalGrief.get()) return normalGriefNumber.getInt();
        if (normalGriefRu.get()) return normalGriefRuNumber.getInt();
        if (grief1214.get()) return grief1214Number.getInt();
        return 1;
    }

    private int getTargetPage(int grief) {
        if (grief <= 32) return 1;
        if (grief <= 64) return 2;
        return 3;
    }

    private int parseCurrentPage(String lowerTitle) {
        if (lowerTitle.contains("1/3") || lowerTitle.contains("1/1")) return 1;
        if (lowerTitle.contains("2/3")) return 2;
        if (lowerTitle.contains("3/3")) return 3;
        return 1;
    }

    private int getGriefSlotOnPage(int grief) {
        int localIndex = (grief - 1) % 32;
        int column = localIndex % 8;
        int row = localIndex / 8;
        int screenColumn = column >= 4 ? column + 1 : column;
        return row * 9 + screenColumn;
    }

    private int getSmallGriefSlot(int grief) {
        if (normalGriefRu.get()) {
            if (grief <= 3) {
                return 9 + grief;
            } else {
                return 10 + grief;
            }
        } else {
            if (grief <= 2) {
                return 10 + grief;
            } else {
                return 11 + grief;
            }
        }
    }

    private void clickSlot(HandledScreen<?> screen, int slotId) {
        mc.interactionManager.clickSlot(
                screen.getScreenHandler().syncId,
                slotId,
                0,
                SlotActionType.PICKUP,
                mc.player
        );
        actionCooldown = ACTION_DELAY_TICKS;
    }
}