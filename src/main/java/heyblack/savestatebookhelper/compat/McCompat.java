package heyblack.savestatebookhelper.compat;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.ingame.CreativeInventoryScreen;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.network.packet.c2s.play.BookUpdateC2SPacket;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.screen.slot.Slot;
import net.minecraft.screen.slot.SlotActionType;
import net.minecraft.text.Text;

import java.util.List;

//? if <=1.18.2 {
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtList;
import net.minecraft.nbt.NbtString;
import net.minecraft.text.LiteralText;
import net.minecraft.text.MutableText;
import net.minecraft.text.TranslatableText;
//?} else {
/*import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.WritableBookContentComponent;
import net.minecraft.text.MutableText;
import net.minecraft.text.RawFilteredPair;
import java.util.ArrayList;
import java.util.Optional;*/
//?}

//? if >1.16.5 {
/*import net.minecraft.inventory.Inventory;*/
//?}

//? if =1.18.2 {
/*import java.util.Optional;*/
//?}

/**
 * Version-specific Minecraft API adapter managed via Stonecutter comments.
 */
public final class McCompat {
    private static final int HOTBAR_SIZE = 9;
    private static final int OFFHAND_INVENTORY_SLOT = 40;
    private static final int PLAYER_HANDLER_HOTBAR_START = 36;
    private static final int PLAYER_HANDLER_OFFHAND_SLOT = 45;

    private McCompat() {
    }

    public static MutableText literal(String text) {
        //? if <=1.18.2 {
        return new LiteralText(text);
        //?} else {
        /*return Text.literal(text);*/
        //?}
    }

    public static MutableText translatable(String key, Object... args) {
        //? if <=1.18.2 {
        return new TranslatableText(key, args);
        //?} else {
        /*return Text.translatable(key, args);*/
        //?}
    }

    public static int getSelectedHotbarSlot(PlayerEntity player) {
        //? if =1.16.5 {
        return player.inventory.selectedSlot;
        //?} else {
        /*return player.getInventory().selectedSlot;*/
        //?}
    }

    public static ItemStack getInventoryStack(PlayerEntity player, int slot) {
        //? if =1.16.5 {
        return player.inventory.getStack(slot);
        //?} else {
        /*return player.getInventory().getStack(slot);*/
        //?}
    }

    /**
     * Returns {@code true} only if {@code stack} is a writable book (Book and Quill)
     * with no existing page content.
     */
    public static boolean isBlankWritableBook(ItemStack stack) {
        if (stack == null || stack.isEmpty() || stack.getItem() != Items.WRITABLE_BOOK) {
            return false;
        }
        //? if =1.16.5 {
        NbtCompound tag = stack.getTag();
        if (tag == null || !tag.contains("pages", 9)) {
            return true;
        }
        return tag.getList("pages", 8).isEmpty();
        //?} else if =1.18.2 {
        /*NbtCompound nbt = stack.getNbt();
        if (nbt == null || !nbt.contains("pages", 9)) {
            return true;
        }
        return nbt.getList("pages", 8).isEmpty();*/
        //?} else {
        /*WritableBookContentComponent content = stack.get(DataComponentTypes.WRITABLE_BOOK_CONTENT);
        return content == null || content.pages().isEmpty();*/
        //?}
    }

    /**
     * Sends a vanilla book update (and optional sign) packet for the given slot.
     */
    public static void sendBookUpdate(
            MinecraftClient client,
            int slot,
            ItemStack stack,
            List<String> pages,
            boolean sign,
            String title
    ) {
        if (client == null || client.player == null || client.getNetworkHandler() == null) {
            return;
        }
        //? if =1.16.5 {
        NbtList pageList = new NbtList();
        for (String page : pages) {
            pageList.add(NbtString.of(page));
        }
        stack.putSubTag("pages", pageList);
        if (sign) {
            stack.putSubTag("author", NbtString.of(client.player.getGameProfile().getName()));
            stack.putSubTag("title", NbtString.of(title));
        }
        client.getNetworkHandler().sendPacket(new BookUpdateC2SPacket(stack, sign, slot));
        //?} else if =1.18.2 {
        /*NbtList pageList = new NbtList();
        for (String page : pages) {
            pageList.add(NbtString.of(page));
        }
        stack.setSubNbt("pages", pageList);
        if (sign) {
            stack.setSubNbt("author", NbtString.of(client.player.getGameProfile().getName()));
            stack.setSubNbt("title", NbtString.of(title));
        }
        client.getNetworkHandler().sendPacket(
                new BookUpdateC2SPacket(slot, pages, sign ? Optional.of(title) : Optional.empty())
        );*/
        //?} else {
        /*List<RawFilteredPair<String>> rawPages = new ArrayList<RawFilteredPair<String>>(pages.size());
        for (String page : pages) {
            rawPages.add(RawFilteredPair.of(page));
        }
        stack.set(DataComponentTypes.WRITABLE_BOOK_CONTENT, new WritableBookContentComponent(rawPages));
        client.getNetworkHandler().sendPacket(
                new BookUpdateC2SPacket(slot, pages, sign ? Optional.of(title) : Optional.empty())
        );*/
        //?}
    }

    /**
     * Drops the item in the given player inventory slot ({@code 0..8} hotbar or {@code 40} offhand)
     * via a vanilla {@code THROW} container slot click.
     */
    public static void dropBookFromSlot(MinecraftClient client, int inventorySlot) {
        if (client == null || client.player == null || client.interactionManager == null) {
            return;
        }
        ScreenHandler activeHandler = client.player.currentScreenHandler;
        // CreativeScreenHandler is client-only; server actions target playerScreenHandler (syncId 0).
        if (activeHandler == null || activeHandler instanceof CreativeInventoryScreen.CreativeScreenHandler) {
            activeHandler = client.player.playerScreenHandler;
        }
        if (activeHandler == null || !isCursorStackEmpty(client.player, activeHandler)) {
            return;
        }
        int handlerSlotId = resolveHandlerSlotId(client.player, activeHandler, inventorySlot);
        if (handlerSlotId < 0) {
            return;
        }
        client.interactionManager.clickSlot(
                activeHandler.syncId,
                handlerSlotId,
                1,
                SlotActionType.THROW,
                client.player
        );
    }

    private static boolean isCursorStackEmpty(PlayerEntity player, ScreenHandler handler) {
        //? if =1.16.5 {
        return player.inventory.getCursorStack().isEmpty();
        //?} else {
        /*return handler.getCursorStack().isEmpty();*/
        //?}
    }

    private static int resolveHandlerSlotId(PlayerEntity player, ScreenHandler handler, int inventorySlot) {
        if (handler == player.playerScreenHandler) {
            if (inventorySlot >= 0 && inventorySlot < HOTBAR_SIZE) {
                return PLAYER_HANDLER_HOTBAR_START + inventorySlot;
            }
            if (inventorySlot == OFFHAND_INVENTORY_SLOT) {
                return PLAYER_HANDLER_OFFHAND_SLOT;
            }
            return -1;
        }
        //? if =1.16.5 {
        ItemStack targetStack = player.inventory.getStack(inventorySlot);
        if (targetStack.isEmpty()) {
            return -1;
        }
        for (Slot slot : handler.slots) {
            if (slot.inventory == player.inventory && slot.getStack() == targetStack) {
                return slot.id;
            }
        }
        //?} else {
        /*Inventory playerInventory = player.getInventory();
        for (Slot slot : handler.slots) {
            if (slot.inventory == playerInventory && slot.getIndex() == inventorySlot) {
                return slot.id;
            }
        }*/
        //?}
        return -1;
    }

    public static void sendChatMessage(MinecraftClient client, Text message) {
        if (client != null && client.player != null) {
            client.player.sendMessage(message, false);
        }
    }
}
