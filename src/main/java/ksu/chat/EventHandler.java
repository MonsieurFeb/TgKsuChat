package ksu.chat;

import com.mojang.logging.LogUtils;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.ServerChatEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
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

    @SubscribeEvent
    public static void onPlayerJoin(PlayerEvent.PlayerLoggedInEvent event) {
        try {
            ModConfig config = KsuChatMod.getConfig();
            TelegramBot bot = KsuChatMod.getTelegramBot();
            if (config == null || bot == null) return;
            if (!config.isForwardJoinLeave()) return;

            String playerName = event.getEntity().getName().getString();
            String formatted = String.format(config.getJoinFormat(), playerName);
            bot.sendMessage(formatted);
            LOGGER.info("[KsuChat] Игрок зашёл: {}", playerName);
        } catch (Exception e) {
            LOGGER.error("[KsuChat] Ошибка обработки события входа", e);
        }
    }

    @SubscribeEvent
    public static void onPlayerLeave(PlayerEvent.PlayerLoggedOutEvent event) {
        try {
            ModConfig config = KsuChatMod.getConfig();
            TelegramBot bot = KsuChatMod.getTelegramBot();
            if (config == null || bot == null) return;
            if (!config.isForwardJoinLeave()) return;

            String playerName = event.getEntity().getName().getString();
            String formatted = String.format(config.getLeaveFormat(), playerName);
            bot.sendMessage(formatted);
            LOGGER.info("[KsuChat] Игрок вышел: {}", playerName);
        } catch (Exception e) {
            LOGGER.error("[KsuChat] Ошибка обработки события выхода", e);
        }
    }

    @SubscribeEvent
    public static void onPlayerDeath(LivingDeathEvent event) {
        try {
            ModConfig config = KsuChatMod.getConfig();
            TelegramBot bot = KsuChatMod.getTelegramBot();
            if (config == null || bot == null) return;
            if (!config.isForwardDeaths()) return;
            if (!(event.getEntity() instanceof ServerPlayer player)) return;

            Component deathMessage = player.getCombatTracker().getDeathMessage();
            String deathText = deathMessage.getString();

            String formatted = String.format(config.getDeathFormat(), deathText);
            bot.sendMessage(formatted);
            LOGGER.info("[KsuChat] Смерть игрока: {}", formatted);
        } catch (Exception e) {
            LOGGER.error("[KsuChat] Ошибка обработки события смерти", e);
        }
    }

//    @SubscribeEvent
//    public void onAdvancement(AdvancementEvent.AdvancementEarnEvent event) {
//        try {
//            ModConfig config = KsuChatMod.getConfig();
//            TelegramBot bot = KsuChatMod.getTelegramBot();
//            if (config == null || bot == null) return;
//            if (!config.isForwardAdvancements()) return;
//
//            if (!(event.getEntity() instanceof ServerPlayer player)) return;
//            String playerName = player.getName().getString();
//
//            AdvancementHolder advancement = event.getAdvancement();
//            String advName = advancement.value().display()
//                    .map(d -> d.getTitle().getString())
//                    .orElseGet(() -> advancement.id().toString());
//
//            String formatted = String.format(config.getAdvancementFormat(), playerName, advName);
//            bot.sendMessage(formatted);
//            LOGGER.info("[KsuChat] Достижение: {}", formatted);
//        } catch (Exception e) {
//            LOGGER.error("[KsuChat] Ошибка обработки достижения", e);
//        }
//    }
}
