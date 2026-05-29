package fun.nightvisuals.integration.discordrpc;

import club.minnced.discord.rpc.DiscordEventHandlers;
import club.minnced.discord.rpc.DiscordRPC;
import club.minnced.discord.rpc.DiscordRichPresence;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ServerInfo;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

public final class DiscordRPCManager {
    private static final Logger LOGGER = LoggerFactory.getLogger("NightVisuals-RPC");
    private static final String APPLICATION_ID = "1498016521119731812";
    private static final String LARGE_IMAGE_KEY = "nightvisuals_moon";
    private static final String LARGE_IMAGE_TEXT = "NightVisuals";
    private static final long START_TIMESTAMP = System.currentTimeMillis() / 1000L;

    private static boolean initialized = false;
    private static ScheduledExecutorService executor;
    private static long lastUpdate = 0L;

    private DiscordRPCManager() {}

    public static void init() {
        if (initialized) return;
        try {
            DiscordRPC lib = DiscordRPC.INSTANCE;
            DiscordEventHandlers handlers = new DiscordEventHandlers();
            handlers.ready = user -> LOGGER.info("Discord RPC ready for user: {}", user.username);
            handlers.errored = (code, msg) -> LOGGER.error("Discord RPC error: {} (code: {})", msg, code);

            lib.Discord_Initialize(APPLICATION_ID, handlers, true, null);

            executor = Executors.newSingleThreadScheduledExecutor(r -> {
                Thread thread = new Thread(r, "RPC-Handler");
                thread.setDaemon(true);
                return thread;
            });

            executor.scheduleAtFixedRate(lib::Discord_RunCallbacks, 0, 2, TimeUnit.SECONDS);

            initialized = true;
        } catch (Throwable t) {
            LOGGER.error("Failed to initialize Discord RPC", t);
        }
    }

    public static void tick() {
        if (!initialized) return;
        long now = System.currentTimeMillis();
        if (now - lastUpdate > 5000L) {
            forceUpdate();
            lastUpdate = now;
        }
    }

    public static void forceUpdate() {
        if (!initialized) return;
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc == null) return;

        String details = "В главном меню";
        String state = "Visual Client";

        if (mc.player != null) {
            if (mc.isInSingleplayer()) {
                details = "Одиночная игра";
            } else {
                ServerInfo server = mc.getCurrentServerEntry();
                details = "Сервер: " + (server != null ? server.address : "Неизвестно");
            }
            state = "Ник: " + mc.player.getName().getString();
        }

        DiscordRichPresence presence = new DiscordRichPresence();
        presence.details = details;
        presence.state = state;
        presence.startTimestamp = START_TIMESTAMP;
        presence.largeImageKey = LARGE_IMAGE_KEY;
        presence.largeImageText = LARGE_IMAGE_TEXT;
        DiscordRPC.INSTANCE.Discord_UpdatePresence(presence);
    }

    public static void shutdown() {
        if (!initialized) return;
        try {
            if (executor != null) {
                executor.shutdownNow();
                executor = null;
            }
            DiscordRPC.INSTANCE.Discord_ClearPresence();
            DiscordRPC.INSTANCE.Discord_Shutdown();
        } finally {
            initialized = false;
        }
    }
}