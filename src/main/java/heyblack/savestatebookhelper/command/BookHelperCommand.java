package heyblack.savestatebookhelper.command;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import heyblack.savestatebookhelper.task.BookTaskManager;

//? if <=1.18.2 {
import net.fabricmc.fabric.api.client.command.v1.ClientCommandManager;
import net.fabricmc.fabric.api.client.command.v1.FabricClientCommandSource;
//?} else {
/*import net.fabricmc.fabric.api.client.command.v2.ClientCommandManager;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;*/
//?}

/**
 * Registers the client-side {@code /bookhelper} command tree.
 */
public final class BookHelperCommand {
    private BookHelperCommand() {
    }

    public static void register() {
        //? if <=1.18.2 {
        registerTree(ClientCommandManager.DISPATCHER);
        //?} else {
        /*ClientCommandRegistrationCallback.EVENT.register((dispatcher, registryAccess) -> registerTree(dispatcher));*/
        //?}
    }

    private static void registerTree(CommandDispatcher<FabricClientCommandSource> dispatcher) {
        LiteralArgumentBuilder<FabricClientCommandSource> root = ClientCommandManager.literal("bookhelper")
                .then(ClientCommandManager.literal("run")
                        .then(ClientCommandManager.argument("seed", StringArgumentType.string())
                                .executes(ctx -> {
                                    String seed = StringArgumentType.getString(ctx, "seed");
                                    BookTaskManager.getInstance().runSingle(seed);
                                    return 1;
                                })
                                .then(ClientCommandManager.argument("count", IntegerArgumentType.integer(1))
                                        .executes(ctx -> {
                                            String seed = StringArgumentType.getString(ctx, "seed");
                                            int count = IntegerArgumentType.getInteger(ctx, "count");
                                            BookTaskManager.getInstance().startBatch(seed, count);
                                            return 1;
                                        })
                                )
                        )
                )
                .then(ClientCommandManager.literal("cancel")
                        .executes(ctx -> {
                            BookTaskManager.getInstance().cancel();
                            return 1;
                        })
                )
                .then(ClientCommandManager.literal("status")
                        .executes(ctx -> {
                            BookTaskManager.getInstance().status();
                            return 1;
                        })
                );

        dispatcher.register(root);
    }
}
