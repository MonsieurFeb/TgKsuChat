package ksu.chat;

import com.google.common.cache.Cache;
import com.google.common.cache.CacheBuilder;
import com.mojang.logging.LogUtils;
import ksu.chat.command.CommandKsuPhoto;
import ksu.chat.net.NetworkHandler;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.server.ServerStartingEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.simple.SimpleChannel;
import org.slf4j.Logger;

import java.util.UUID;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;

@Mod(KsuChatMod.MODID)
public class KsuChatMod {
    public static final String MODID = "ksuchat";
    public static final String NAME = "KsuChat";
    public static final String VERSION = "1.0.3";
    public static final Logger LOGGER = LogUtils.getLogger();

    public static final int PHOTO_CHUNK_SIZE = 262144;
    private static final String PROTOCOL_VERSION = "1";

    public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            ResourceLocation.fromNamespaceAndPath(MODID, "main"),
            () -> PROTOCOL_VERSION,
            version -> true,
            version -> true);

    private static TelegramBot telegramBot;
    private static ModConfig config;
    private static MinecraftServer server;

    private static final Cache<UUID, byte[]> photoCache = CacheBuilder.newBuilder()
            .maximumSize(100)
            .expireAfterWrite(5, TimeUnit.MINUTES)
            .expireAfterAccess(2, TimeUnit.MINUTES)
            .build();

    private static final Cache<UUID, byte[][]> photoChunks = CacheBuilder.newBuilder()
            .maximumSize(100)
            .expireAfterWrite(5, TimeUnit.MINUTES)
            .expireAfterAccess(2, TimeUnit.MINUTES)
            .build();

    public KsuChatMod() {
        config = new ModConfig();
        config.reload();
        net.minecraftforge.common.MinecraftForge.EVENT_BUS.register(this);
        NetworkHandler.init();
        LOGGER.info("[KsuChat] Мод загружен (Minecraft 1.20.1).");
    }

    @SubscribeEvent
    public void onServerStarting(ServerStartingEvent event) {
        server = event.getServer();
        config.reload();
        telegramBot = new TelegramBot(config);
        telegramBot.setServer(server);
        telegramBot.start();
        telegramBot.sendMessage(config.getServerStartMessage());
    }

    @SubscribeEvent
    public void onRegisterCommands(RegisterCommandsEvent event) {
        CommandKsuPhoto.register(event.getDispatcher());
    }

    @SubscribeEvent
    public void onServerStopping(ServerStoppingEvent event) {
        LOGGER.info("[KsuChat] Сервер останавливается, отключение Telegram-бота...");
        if (telegramBot != null) {
            telegramBot.stop();
            telegramBot = null;
        }
        server = null;
    }

    public static UUID cachePhoto(byte[] data) {
        UUID id = UUID.randomUUID();
        photoCache.put(id, data);
        return id;
    }

    public static byte[] getCachedPhoto(UUID id) {
        return id == null ? null : photoCache.getIfPresent(id);
    }

    public static byte[][] getPhotoChunks(UUID id, int total) throws ExecutionException {
        return photoChunks.get(id, () -> new byte[total][]);
    }

    public static void invalidatePhotoChunks(UUID id) {
        photoChunks.invalidate(id);
    }

    public static TelegramBot getTelegramBot() {
        return telegramBot;
    }

    public static ModConfig getConfig() {
        return config;
    }

    public static MinecraftServer getServer() {
        return server;
    }
}
