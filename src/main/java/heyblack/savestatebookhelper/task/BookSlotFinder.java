package heyblack.savestatebookhelper.task;

import heyblack.savestatebookhelper.compat.McCompat;
import net.minecraft.entity.player.PlayerEntity;

import java.util.function.IntPredicate;

/**
 * Locates a blank writable book in the player's hotbar (slots 0-8) or offhand (slot 40).
 * Main inventory slots (9-35) are never scanned.
 */
public final class BookSlotFinder {
    public static final int HOTBAR_SIZE = 9;
    public static final int OFFHAND_SLOT = 40;
    public static final int NO_SLOT = -1;

    private BookSlotFinder() {
    }

    /**
     * Searches for the first slot satisfying {@code isBlankBookAtSlot} in priority order:
     * <ol>
     *   <li>{@code selectedHotbarSlot} (if in {@code [0, 8]})</li>
     *   <li>{@link #OFFHAND_SLOT} ({@code 40})</li>
     *   <li>Remaining hotbar slots {@code 0..8} in ascending order</li>
     * </ol>
     *
     * @return the matching slot index, or {@link #NO_SLOT} ({@code -1}) if none found
     */
    public static int findBlankBookSlot(int selectedHotbarSlot, IntPredicate isBlankBookAtSlot) {
        if (selectedHotbarSlot >= 0 && selectedHotbarSlot < HOTBAR_SIZE) {
            if (isBlankBookAtSlot.test(selectedHotbarSlot)) {
                return selectedHotbarSlot;
            }
        }
        if (isBlankBookAtSlot.test(OFFHAND_SLOT)) {
            return OFFHAND_SLOT;
        }
        for (int slot = 0; slot < HOTBAR_SIZE; slot++) {
            if (slot != selectedHotbarSlot && isBlankBookAtSlot.test(slot)) {
                return slot;
            }
        }
        return NO_SLOT;
    }

    public static int findBlankBookSlot(PlayerEntity player) {
        if (player == null) {
            return NO_SLOT;
        }
        int selected = McCompat.getSelectedHotbarSlot(player);
        return findBlankBookSlot(selected, slot -> McCompat.isBlankWritableBook(McCompat.getInventoryStack(player, slot)));
    }
}
