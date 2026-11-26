package dev.nandi0813.practice.manager.profile.cosmetics.preset;

import dev.nandi0813.practice.manager.profile.cosmetics.shield.ShieldLayout;

public record ShieldPreset(String id, String name, ShieldLayout layout) {

    public String permission() {
        return "zpp.cosmetics.preset.shield." + id;
    }
}
