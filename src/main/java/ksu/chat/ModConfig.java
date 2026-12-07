package ksu.chat;

import com.mojang.logging.LogUtils;
import net.minecraftforge.fml.loading.FMLPaths;
import org.slf4j.Logger;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * Простой конфиг в формате key = value (файл config/ksuchat.toml).
 * Оставлены только настройки пересылки сообщений, админов и прокси.
 */
public class ModConfig {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final Path CONFIG_PATH = resolvePath();

    private static Path resolvePath() {
        try {
            return FMLPaths.CONFIGDIR.get().resolve("ksuchat.toml");
        } catch (Exception e) {
            return Path.of("config", "ksuchat.toml");
        }
    }

    private String botToken = "";
    private long chatId = 0L;
    private final List<Long> telegramAdmins = new ArrayList<>();

    private boolean forwardChat = true;
    private String chatFormat = "<%s> %s";

    private String proxyType = "";
    private String proxyHost = "";
    private int proxyPort = 1080;

    public void reload() {
        try {
            Path parent = CONFIG_PATH.getParent();
            if (parent != null) {
                Files.createDirectories(parent);
            }
            if (Files.exists(CONFIG_PATH)) {
                load();
            } else {
                save();
            }
        } catch (IOException e) {
            LOGGER.error("[KsuChat] Ошибка загрузки конфигурации", e);
        }
    }

    private static String cleanValue(String value) {
        value = value.trim();
        if (value.length() >= 2 && value.startsWith("\"") && value.endsWith("\"")) {
            value = value.substring(1, value.length() - 1);
        }
        return value;
    }

    private void load() throws IOException {
        List<String> lines = Files.readAllLines(CONFIG_PATH, StandardCharsets.UTF_8);
        telegramAdmins.clear();

        for (String raw : lines) {
            String line = raw.trim();
            if (line.isEmpty() || line.startsWith("#")) {
                continue;
            }
            int eq = line.indexOf('=');
            if (eq < 0) {
                continue;
            }
            String key = line.substring(0, eq).trim();
            String value = cleanValue(line.substring(eq + 1).trim());

            if ("botToken".equals(key)) {
                botToken = value;
            } else if ("chatId".equals(key)) {
                try {
                    chatId = Long.parseLong(value);
                } catch (NumberFormatException e) {
                    LOGGER.error("[KsuChat] Неверное значение chatId: '{}'", value);
                }
            } else if ("telegramAdmins".equals(key)) {
                value = value.replace("[", "").replace("]", "").trim();
                if (!value.isEmpty()) {
                    for (String part : value.split(",")) {
                        part = cleanValue(part);
                        if (part.isEmpty()) {
                            continue;
                        }
                        try {
                            telegramAdmins.add(Long.parseLong(part));
                        } catch (NumberFormatException e) {
                            LOGGER.error("[KsuChat] Неверный ID админа: '{}'", part);
                        }
                    }
                }
            } else if ("forwardChat".equals(key)) {
                forwardChat = Boolean.parseBoolean(value);
            } else if ("chatFormat".equals(key)) {
                chatFormat = value;
            } else if ("proxyType".equals(key)) {
                proxyType = value;
            } else if ("proxyHost".equals(key)) {
                proxyHost = value;
            } else if ("proxyPort".equals(key)) {
                try {
                    proxyPort = Integer.parseInt(value);
                } catch (NumberFormatException e) {
                    LOGGER.error("[KsuChat] Неверное значение proxyPort: '{}'", value);
                }
            }
        }
        LOGGER.info("[KsuChat] Конфигурация загружена.");
    }

    private void save() throws IOException {
        StringBuilder c = new StringBuilder();
        c.append("# ============================================\n");
        c.append("# Конфигурация KsuChat\n");
        c.append("# ============================================\n\n");
        c.append("# Токен Telegram Bot API от @BotFather\n");
        c.append("botToken = \"\"\n\n");
        c.append("# ID чата Telegram, куда будут отправляться сообщения\n");
        c.append("chatId = 0\n\n");
        c.append("# Список Telegram ID пользователей с доступом админа\n");
        c.append("# Узнать свой ID можно командой /myid в боте\n");
        c.append("# Пример: telegramAdmins = [123456789, 987654321]\n");
        c.append("telegramAdmins = []\n\n");
        c.append("# ---- Пересылка сообщений ----\n");
        c.append("# Minecraft -> Telegram\n");
        c.append("forwardChat = true\n");
        c.append("chatFormat = \"<%s> %s\"\n\n");
        c.append("# ---- Настройки прокси ----\n");
        c.append("# Если Telegram заблокирован, установите proxyType в \"socks\" или \"http\"\n");
        c.append("# Оставьте пустым для прямого подключения\n");
        c.append("proxyType = \"\"\n");
        c.append("proxyHost = \"\"\n");
        c.append("proxyPort = 1080\n");

        Files.write(CONFIG_PATH, c.toString().getBytes(StandardCharsets.UTF_8));
        LOGGER.info("[KsuChat] Конфигурация по умолчанию создана в {}", CONFIG_PATH);
    }

    public String getBotToken() {
        return botToken;
    }

    public long getChatId() {
        return chatId;
    }

    public List<Long> getTelegramAdmins() {
        return telegramAdmins;
    }

    public boolean isAdmin(long id) {
        return telegramAdmins.contains(id);
    }

    public boolean isForwardChat() {
        return forwardChat;
    }

    public String getChatFormat() {
        return chatFormat;
    }

    public String getProxyType() {
        return proxyType;
    }

    public String getProxyHost() {
        return proxyHost;
    }

    private boolean forwardJoinLeave = true;
    private String joinFormat = "[+] %s зашёл на сервер";
    private String leaveFormat = "[-] %s вышел с сервера";
    private boolean forwardDeaths = true;
    private String deathFormat = "[Смерть] %s";
    private String serverStartMessage = "Сервер запущен!";

    public boolean isForwardJoinLeave() { return forwardJoinLeave; }
    public String getJoinFormat() { return joinFormat; }
    public String getLeaveFormat() { return leaveFormat; }
    public boolean isForwardDeaths() { return forwardDeaths; }
    public String getDeathFormat() { return deathFormat; }
    public String getServerStartMessage() { return serverStartMessage; }

    public int getProxyPort() {
        return proxyPort;
    }

    public boolean isConfigured() {
        return botToken != null && !botToken.isEmpty() && chatId != 0L;
    }
}
