package dev.nandi0813.practice.manager.api;

import java.util.regex.Pattern;

enum RegistryIds {
    ;

    private static final Pattern ID_PATTERN = Pattern.compile("[a-z0-9_-]+");

    static void validate(String id) {
        if (id == null || !ID_PATTERN.matcher(id).matches()) {
            throw new IllegalArgumentException("Invalid id '" + id + "': use lowercase [a-z0-9_-]");
        }
    }
}
