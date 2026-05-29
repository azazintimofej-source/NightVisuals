package fun.nightvisuals.servers;

import fun.nightvisuals.module.Module;
import fun.nightvisuals.servers.ips.FunTimeIPS;
import fun.nightvisuals.servers.ips.HolyWorldIPS;
import fun.nightvisuals.servers.ips.ReallyWorldIPS;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ServerInfo;

import java.util.Arrays;
import java.util.List;

public class ServerManager {

    private static final List<String> FT_MODULES = Arrays.asList(
            "Predictions", "FastSwap", "FTHelper", "ItemScroller", "AutoSprint", "ElytraSwap", "AutoSwap"
    );

    private static final List<String> RW_MODULES = Arrays.asList(
            "RWHelper", "RWJoiner"
    );

    private static final List<String> HW_MODULES = Arrays.asList(
            "HWHelper"
    );

    public static boolean shouldHide(Module module) {
        MinecraftClient mc = MinecraftClient.getInstance();
        String currentIp = getCurrentIp();

        if (mc.isInSingleplayer() || currentIp.isEmpty()) {
            return false;
        }

        String name = module.getName();

        if (FT_MODULES.contains(name)) {
            boolean isFT = FunTimeIPS.HOSTS.stream().anyMatch(currentIp::contains);
            return handleModuleState(module, isFT);
        }

        if (RW_MODULES.contains(name)) {
            boolean isRW = ReallyWorldIPS.HOSTS.stream().anyMatch(currentIp::contains);
            return handleModuleState(module, isRW);
        }

        if (HW_MODULES.contains(name)) {
            boolean isHW = HolyWorldIPS.HOSTS.stream().anyMatch(currentIp::contains);
            return handleModuleState(module, isHW);
        }

        return false;
    }

    private static boolean handleModuleState(Module module, boolean onCorrectServer) {
        if (!onCorrectServer && module.isEnabled()) {
            module.setRuntimeEnabled(false);
        } else if (onCorrectServer && module.isPersistedEnabled() && !module.isEnabled()) {
            module.setRuntimeEnabled(true);
        }
        return !onCorrectServer;
    }

    private static String getCurrentIp() {
        ServerInfo data = MinecraftClient.getInstance().getCurrentServerEntry();
        return (data != null) ? data.address.toLowerCase() : "";
    }
}
