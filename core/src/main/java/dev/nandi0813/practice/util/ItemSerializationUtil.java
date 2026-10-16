package dev.nandi0813.practice.util;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataOutputStream;
import java.nio.ByteBuffer;
import java.util.Base64;
import java.util.zip.GZIPInputStream;
import java.util.zip.GZIPOutputStream;
import org.bukkit.Bukkit;
import org.bukkit.inventory.ItemStack;
import org.bukkit.util.io.BukkitObjectInputStream;
import org.jetbrains.annotations.Nullable;

public final class ItemSerializationUtil {

    // NBT TAG_Int (0x03) + name length (0x000B) + "DataVersion"
    private static final byte[] DATA_VERSION_TAG = {
        0x03, 0x00, 0x0B, 'D', 'a', 't', 'a', 'V', 'e', 'r', 's', 'i', 'o', 'n'
    };

    private ItemSerializationUtil() {}

    @Nullable
    public static String itemStackArrayToBase64(ItemStack[] items) {
        if (items == null) return null;

        try {
            return Base64.getEncoder().encodeToString(ItemStack.serializeItemsAsBytes(items));
        } catch (Exception e) {
            Common.sendConsoleMMMessage("<red>Error encoding base 64 itemstack.");
        }
        return null;
    }

    public static ItemStack[] itemStackArrayFromBase64(String data) {
        if (data == null) {
            return new ItemStack[0];
        }

        byte[] bytes;
        try {
            bytes = Base64.getMimeDecoder().decode(data);
        } catch (IllegalArgumentException e) {
            return readLegacy(data);
        }

        try {
            return ItemStack.deserializeItemsFromBytes(bytes);
        } catch (Exception e) {
            ItemStack[] downgraded = readNewerVersion(bytes);
            return downgraded != null ? downgraded : readLegacy(data);
        }
    }

    /**
     * Migration for data saved before the switch to NBT, which is not byte compatible with it.
     * Reads it so it can be rewritten in the current format by onDisable. Delete when unused.
     */
    @SuppressWarnings("deprecation")
    private static ItemStack[] readLegacy(String data) {
        try (BukkitObjectInputStream dataInput = new BukkitObjectInputStream(
                new ByteArrayInputStream(Base64.getMimeDecoder().decode(data)))) {
            ItemStack[] items = new ItemStack[dataInput.readInt()];

            for (int i = 0; i < items.length; i++) {
                items[i] = (ItemStack) dataInput.readObject();
            }

            return items;
        } catch (Exception e) {
            Common.sendConsoleMMMessage("<red>Error decoding base 64 itemstack: " + e.getMessage());
            return null;
        }
    }

    /**
     * Loads item data saved on a newer Minecraft version by lowering each item's DataVersion to the server's.
     */
    @SuppressWarnings("deprecation")
    @Nullable
    private static ItemStack[] readNewerVersion(byte[] bytes) {
        try {
            int serverVersion = Bukkit.getUnsafe().getDataVersion();
            ByteBuffer buffer = ByteBuffer.wrap(bytes);

            byte version = buffer.get();
            int count = buffer.getInt();

            ByteArrayOutputStream rebuiltBytes = new ByteArrayOutputStream();
            DataOutputStream dataOutput = new DataOutputStream(rebuiltBytes);
            dataOutput.writeByte(version);
            dataOutput.writeInt(count);

            int newest = -1;
            for (int i = 0; i < count; i++) {
                int length = buffer.getInt();
                byte[] item = new byte[length];
                buffer.get(item);

                if (length > 0) {
                    byte[] nbt;
                    try (GZIPInputStream gzipInput = new GZIPInputStream(new ByteArrayInputStream(item))) {
                        nbt = gzipInput.readAllBytes();
                    }

                    int index = indexOf(nbt, DATA_VERSION_TAG);
                    if (index != -1) {
                        int valueIndex = index + DATA_VERSION_TAG.length;
                        int originalVersion =
                                ByteBuffer.wrap(nbt, valueIndex, 4).getInt();

                        if (originalVersion > serverVersion) {
                            newest = Math.max(newest, originalVersion);
                            ByteBuffer.wrap(nbt, valueIndex, 4).putInt(serverVersion);

                            ByteArrayOutputStream gzipped = new ByteArrayOutputStream();
                            try (GZIPOutputStream gzipOutput = new GZIPOutputStream(gzipped)) {
                                gzipOutput.write(nbt);
                            }
                            item = gzipped.toByteArray();
                        }
                    }
                }

                dataOutput.writeInt(item.length);
                dataOutput.write(item);
            }

            if (newest == -1) return null;

            ItemStack[] items = ItemStack.deserializeItemsFromBytes(rebuiltBytes.toByteArray());
            Common.sendConsoleMMMessage("<yellow>Loaded items saved on a newer Minecraft version (data version "
                    + newest + ", server " + serverVersion + "). Save them again on this server to convert them.");
            return items;
        } catch (Exception e) {
            Common.sendConsoleMMMessage(
                    "<red>Error decoding item data saved on a newer Minecraft version: " + e.getMessage());
            return null;
        }
    }

    private static int indexOf(byte[] haystack, byte[] needle) {
        for (int i = 0; i <= haystack.length - needle.length; i++) {
            boolean match = true;
            for (int j = 0; j < needle.length && match; j++) {
                match = haystack[i + j] == needle[j];
            }
            if (match) return i;
        }
        return -1;
    }
}
