package heyblack.savestatebookhelper.ui;

import heyblack.savestatebookhelper.compat.McCompat;
import net.minecraft.client.MinecraftClient;
import net.minecraft.text.MutableText;
import net.minecraft.util.Formatting;

/**
 * Sends uniformly prefixed local chat messages for BookHelper status and errors.
 * Never uses the action bar.
 */
public final class ChatFeedback {
    private static final String PREFIX = "[BookHelper] ";

    public interface Sink {
        void sendInfo(String translationKey, Object... args);

        void sendSuccess(String translationKey, Object... args);

        void sendError(String translationKey, Object... args);
    }

    private ChatFeedback() {
    }

    public static Sink clientSink(MinecraftClient client) {
        return new Sink() {
            @Override
            public void sendInfo(String translationKey, Object... args) {
                send(client, Formatting.AQUA, Formatting.WHITE, translationKey, args);
            }

            @Override
            public void sendSuccess(String translationKey, Object... args) {
                send(client, Formatting.GREEN, Formatting.WHITE, translationKey, args);
            }

            @Override
            public void sendError(String translationKey, Object... args) {
                send(client, Formatting.RED, Formatting.RED, translationKey, args);
            }
        };
    }

    private static void send(
            MinecraftClient client,
            Formatting prefixColor,
            Formatting bodyColor,
            String translationKey,
            Object... args
    ) {
        MutableText message = McCompat.literal(PREFIX).formatted(prefixColor)
                .append(McCompat.translatable(translationKey, args).formatted(bodyColor));
        McCompat.sendChatMessage(client, message);
    }
}
