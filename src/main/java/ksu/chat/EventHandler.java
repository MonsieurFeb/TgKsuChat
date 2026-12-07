package ksu.chat;

import com.mojang.logging.LogUtils;
import net.minecraftforge.event.ServerChatEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.slf4j.Logger;

/** Пересылает сообщения из игрового чата в Telegram, не меняя ванильный чат. */
@Mod.EventBusSubscriber(modid = KsuChatMod.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public class EventHandler {
    private static final Logger LOGGER = LogUtils.getLogger();

    @SubscribeEvent
    public static void onChatMessage(ServerChatEvent event) {
        ModConfig config = KsuChatMod.getConfig();
        TelegramBot bot = KsuChatMod.getTelegramBot();
        if (config == null || bot == null || !config.isForwardChat()) {
            return;
        }

        String message = event.getRawText();
        if (message == null || message.trim().isEmpty()) {
            return;
        }

        String playerName = event.getPlayer().getName().getString();
        bot.sendMessage(String.format(config.getChatFormat(), playerName, message));
        LOGGER.info("[KsuChat] МК->ТГ {}: {}", playerName, message);
    }
}
