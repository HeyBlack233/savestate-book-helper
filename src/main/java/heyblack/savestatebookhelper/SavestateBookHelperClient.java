package heyblack.savestatebookhelper;

import heyblack.savestatebookhelper.command.BookHelperCommand;
import heyblack.savestatebookhelper.config.ConfigManager;
import heyblack.savestatebookhelper.task.BookTaskManager;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;

/**
 * Client-only Fabric entrypoint for Savestate Book Helper.
 */
public final class SavestateBookHelperClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        ConfigManager.getInstance();
        BookHelperCommand.register();

        ClientTickEvents.END_CLIENT_TICK.register(client ->
                BookTaskManager.getInstance().onClientTick(client)
        );
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) ->
                BookTaskManager.getInstance().onDisconnect()
        );
    }
}
