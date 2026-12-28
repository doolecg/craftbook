package dev.doolemc.craftbook.core;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.List;

/** What a recipe asks for in one place: one item, or any of a group such as all planks. */
public record Ingredient(List<String> options) {
    public Ingredient {
        options = options.stream().distinct().sorted().toList();
        if (options.isEmpty()) {
            throw new IllegalArgumentException("An ingredient needs an item");
        }
    }

    public static Ingredient of(String... options) {
        return new Ingredient(List.of(options));
    }

    /** A short name that stays the same between sessions, so that a book can remember a line. */
    public String id() {
        try {
            byte[] hash = MessageDigest.getInstance("SHA-1").digest(String.join("\n", options).getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hash, 0, 8);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
