package ksu.chat.command;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import ksu.chat.KsuChatMod;
import ksu.chat.net.NetworkHandler;
import ksu.chat.net.PhotoPacket;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

import java.util.UUID;

/** Кликабельная команда /ksu_photo &lt;uuid&gt;, открывающая фотографию из кэша. */
public final class CommandKsuPhoto {
    private CommandKsuPhoto() {
    }

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("ksu_photo")
                .then(Commands.argument("id", StringArgumentType.string())
                        .executes(CommandKsuPhoto::execute)));
    }

    private static int execute(CommandContext<CommandSourceStack> ctx) {
        CommandSourceStack source = ctx.getSource();
        ServerPlayer player;
        try {
            player = source.getPlayerOrException();
        } catch (Exception e) {
            source.sendFailure(Component.literal("Команда доступна только игроку"));
            return 0;
        }

        String arg = StringArgumentType.getString(ctx, "id");
        UUID id;
        try {
            id = UUID.fromString(arg);
        } catch (IllegalArgumentException e) {
            source.sendFailure(Component.literal("Некорректный UUID фотографии"));
            return 0;
        }

        byte[] data = KsuChatMod.getCachedPhoto(id);
        if (data == null) {
            source.sendFailure(Component.literal("Фото не найдено или истекло"));
            return 0;
        }
        if (!NetworkHandler.hasMod(player)) {
            source.sendFailure(Component.literal("Для просмотра фото установите мод KsuChat на клиент"));
            return 0;
        }

        int total = Math.max(1, (data.length + KsuChatMod.PHOTO_CHUNK_SIZE - 1) / KsuChatMod.PHOTO_CHUNK_SIZE);
        for (int i = 0; i < total; i++) {
            int from = i * KsuChatMod.PHOTO_CHUNK_SIZE;
            int to = Math.min(data.length, from + KsuChatMod.PHOTO_CHUNK_SIZE);
            byte[] chunk = new byte[to - from];
            System.arraycopy(data, from, chunk, 0, chunk.length);
            NetworkHandler.sendTo(player, new PhotoPacket(id, i, total, chunk));
        }

        player.sendSystemMessage(Component.literal("Открываю фото... (для просмотра нужен мод KsuChat)"));
        return 1;
    }
}
