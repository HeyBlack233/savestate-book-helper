package heyblack.savestatebookhelper.compat;

import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.network.packet.c2s.play.BookUpdateC2SPacket;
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

//? if =1.18.2 {
/*import java.util.Optional;*/
//?}

/**
 * Version-specific Minecraft API adapter managed via Stonecutter comments.
 */
public final class McCompat {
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

    public static void sendChatMessage(MinecraftClient client, Text message) {
        if (client != null && client.player != null) {
            client.player.sendMessage(message, false);
        }
    }
}
