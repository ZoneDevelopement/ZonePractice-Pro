package dev.nandi0813.practice.manager.gui.guis.cosmetics;

import java.util.List;

final class CosmeticsHubLoreUtil {

    private CosmeticsHubLoreUtil() {}

    static void addOptionalLoreLine(List<String> lines, String template, String placeholder, String value) {
        if (template == null || template.isBlank() || value == null || value.isBlank()) {
            return;
        }

        String rendered = template.replace(placeholder, value);

        if (!rendered.isBlank()) {
            lines.add(rendered);
        }
    }

    static void appendOptionalLore(List<String> lore, List<String> optionalLines) {
        if (optionalLines.isEmpty()) {
            return;
        }

        if (!lore.isEmpty() && !lore.get(lore.size() - 1).isBlank()) {
            lore.add("");
        }

        lore.addAll(optionalLines);
    }
}
