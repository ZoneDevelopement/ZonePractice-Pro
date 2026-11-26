package dev.nandi0813.practice.util;

import java.util.ArrayList;
import java.util.List;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.ObjectComponent;
import net.kyori.adventure.text.TextComponent;
import net.kyori.adventure.text.TextReplacementConfig;
import net.kyori.adventure.text.format.Style;
import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;

public final class TextCenterUtil {

    private static final String CENTER_TAG = "<center>";
    private static final int SPACE_WIDTH = 4;
    private static final int HEAD_WIDTH = 9;
    private static final int TITLE_WIDTH = 160; // Chest title area in pixels

    private static final TextReplacementConfig REMOVE_CENTER_TAG = TextReplacementConfig.builder()
            .matchLiteral(CENTER_TAG)
            .replacement(Component.empty())
            .build();

    private TextCenterUtil() {}

    public static List<Component> center(List<Component> lines) {
        List<Component> result = new ArrayList<>(lines.size());
        boolean[] centered = new boolean[lines.size()];
        int[] widths = new int[lines.size()];
        int maxWidth = 0;

        for (int i = 0; i < lines.size(); i++) {
            Component line = lines.get(i);
            if (hasCenterTag(line)) {
                line = line.replaceText(REMOVE_CENTER_TAG);
                centered[i] = true;
            }

            widths[i] = getWidth(line, Style.empty());
            maxWidth = Math.max(maxWidth, widths[i]);
            result.add(line);
        }

        for (int i = 0; i < result.size(); i++) {
            if (!centered[i]) continue;

            int spaces = Math.round((maxWidth - widths[i]) / 2f / SPACE_WIDTH);
            if (spaces > 0) {
                result.set(i, Component.textOfChildren(Component.text(" ".repeat(spaces)), result.get(i)));
            }
        }

        return result;
    }

    public static boolean hasCenterTag(Component component) {
        return PlainTextComponentSerializer.plainText().serialize(component).contains(CENTER_TAG);
    }

    /** Centers an inventory title that contains the center tag across the chest title area. */
    public static Component centerTitle(Component title) {
        if (!hasCenterTag(title)) return title;

        Component line = title.replaceText(REMOVE_CENTER_TAG);
        int spaces = Math.round((TITLE_WIDTH - getWidth(line, Style.empty())) / 2f / SPACE_WIDTH);
        return spaces > 0 ? Component.textOfChildren(Component.text(" ".repeat(spaces)), line) : line;
    }

    private static int getWidth(Component component, Style parentStyle) {
        Style style = component.style().merge(parentStyle, Style.Merge.Strategy.IF_ABSENT_ON_TARGET);
        int width = 0;

        if (component instanceof TextComponent textComponent) {
            boolean bold = style.decoration(TextDecoration.BOLD) == TextDecoration.State.TRUE;
            String content = textComponent.content();
            for (int i = 0; i < content.length(); i++) {
                width += getCharWidth(content.charAt(i)) + (bold ? 1 : 0);
            }
        } else if (component instanceof ObjectComponent) {
            width += HEAD_WIDTH;
        }

        for (Component child : component.children()) {
            width += getWidth(child, style);
        }

        return width;
    }

    private static int getCharWidth(char c) {
        return switch (c) {
            case 'i', '!', '.', ',', ':', ';', '|', '\'' -> 2;
            case 'l', '`' -> 3;
            case 'I', 't', '[', ']', ' ', '"' -> 4;
            case 'f', 'k', '<', '>', '(', ')', '{', '}', '*' -> 5;
            case '@', '~' -> 7;
            default -> 6;
        };
    }
}
