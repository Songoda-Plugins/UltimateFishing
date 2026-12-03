package com.songoda.ultimatefishing.bait;

import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.io.ByteArrayInputStream;
import java.io.DataInputStream;
import java.io.IOException;
import java.util.HashMap;
import java.util.Map;
import java.util.zip.GZIPInputStream;

/**
 * Reads the legacy item tags without depending on a particular server's NMS classes.
 */
final class LegacyBaitMetadata {
    private LegacyBaitMetadata() {
    }

    static Metadata read(ItemStack item) {
        byte[] bytes = item.serializeAsBytes();
        try {
            if (bytes.length > 1 && bytes[0] == (byte) 0x1f && bytes[1] == (byte) 0x8b) {
                try (GZIPInputStream compressed = new GZIPInputStream(new ByteArrayInputStream(bytes))) {
                    bytes = compressed.readNBytes(2_000_001);
                }
            }
            if (bytes.length <= 2_000_000) {
                try (DataInputStream input = new DataInputStream(new ByteArrayInputStream(bytes))) {
                    int type = input.readUnsignedByte();
                    input.readUTF();
                    if (readTag(input, type, 0) instanceof Map<?, ?> root) {
                        Object data = root.get("tag");
                        if (root.get("components") instanceof Map<?, ?> components) {
                            data = components.get("minecraft:custom_data");
                        }
                        if (data instanceof Map<?, ?> tags && tags.get("bait") instanceof String bait) {
                            int used = tags.get("uses") instanceof Number number ? number.intValue() : 0;
                            int maximum = tags.get("max") instanceof Number number ? number.intValue() : 0;
                            return new Metadata(bait, used, maximum, false);
                        }
                    }
                }
            }
        } catch (IOException exception) {
            // Old invisible lore remains a supported fallback for items without custom tags.
        }
        ItemMeta meta = item.getItemMeta();
        if (meta == null) {
            return null;
        }
        boolean rod = item.getType() == org.bukkit.Material.FISHING_ROD;
        String hidden = rod && meta.hasLore() && !meta.getLore().isEmpty() ? meta.getLore().get(0)
                : !rod && meta.hasDisplayName() ? meta.getDisplayName() : null;
        if (hidden == null || !hidden.contains("\u00a7")) {
            return null;
        }
        String[] values = hidden.replace("\u00a7;\u00a7", "").replace("\u00a7", "").split(":", -1);
        try {
            if (rod && values.length == 3) {
                return new Metadata(values[0], Integer.parseInt(values[1]), Integer.parseInt(values[2]), true);
            }
            if (!rod) {
                return new Metadata(values[0], 0, 0, false);
            }
        } catch (NumberFormatException exception) {
            return null;
        }
        return null;
    }

    private static Object readTag(DataInputStream input, int type, int depth) throws IOException {
        if (depth > 32) {
            throw new IOException("Item NBT nesting exceeds the supported limit");
        }
        return switch (type) {
            case 1 -> input.readByte();
            case 2 -> input.readShort();
            case 3 -> input.readInt();
            case 4 -> input.readLong();
            case 5 -> input.readFloat();
            case 6 -> input.readDouble();
            case 7, 11, 12 -> {
                int length = readLength(input);
                int width = type == 7 ? 1 : type == 11 ? 4 : 8;
                input.skipNBytes((long) length * width);
                yield null;
            }
            case 8 -> input.readUTF();
            case 9 -> {
                int elementType = input.readUnsignedByte();
                int length = readLength(input);
                for (int i = 0; i < length; i++) {
                    readTag(input, elementType, depth + 1);
                }
                yield null;
            }
            case 10 -> {
                Map<String, Object> values = new HashMap<>();
                int childType;
                while ((childType = input.readUnsignedByte()) != 0) {
                    String name = input.readUTF();
                    values.put(name, readTag(input, childType, depth + 1));
                }
                yield values;
            }
            default -> throw new IOException("Unsupported item NBT tag: " + type);
        };
    }

    private static int readLength(DataInputStream input) throws IOException {
        int length = input.readInt();
        if (length < 0 || length > 2_000_000) {
            throw new IOException("Invalid item NBT collection length");
        }
        return length;
    }

    record Metadata(String bait, int used, int maximum, boolean hiddenRodLore) {
    }
}
