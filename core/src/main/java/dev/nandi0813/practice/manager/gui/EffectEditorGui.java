package dev.nandi0813.practice.manager.gui;

import dev.nandi0813.practice.ZonePractice;
import dev.nandi0813.practice.manager.backend.GUIFile;
import dev.nandi0813.practice.manager.ladder.abstraction.Ladder;
import dev.nandi0813.practice.util.InventoryUtil;
import dev.nandi0813.practice.util.ItemCreateUtil;
import dev.nandi0813.practice.util.StringUtil;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import lombok.Getter;
import org.apache.commons.lang3.StringUtils;
import org.bukkit.Bukkit;
import org.bukkit.Color;
import org.bukkit.Registry;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.PotionMeta;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;

public abstract class EffectEditorGui extends GUI {

    private static final String PATH = "GUIS.EFFECT-EDITOR";
    public static final int STEP_TICKS = 30 * 20;
    public static final int MAX_AMPLIFIER = 254;
    private static final String[] ROMAN = {"I", "II", "III", "IV", "V", "VI", "VII", "VIII", "IX", "X"};

    protected final Ladder ladder;

    // shortcut: one page, holds 45 effects; add paging if the game ever has more.
    @Getter
    private final List<PotionEffectType> types = Registry.EFFECT.stream()
            .sorted(Comparator.comparing(t -> t.getKey().getKey()))
            .limit(45)
            .toList();

    protected EffectEditorGui(GUIType type, Ladder ladder, String kitName) {
        super(type);
        this.gui.put(
                1,
                InventoryUtil.createInventory(GUIFile.getString(PATH + ".TITLE").replace("%kit%", kitName), 6));
        this.ladder = ladder;

        build();
    }

    /** False blocks the click; the subclass sends the reason. */
    protected abstract boolean canEdit(Player player);

    /** Leads back to the screen that opened this editor. */
    protected abstract void back(Player player);

    /** Called after an effect was changed. */
    protected void onChange() {}

    @Override
    public void build() {
        for (int i = 46; i < 54; i++) gui.get(1).setItem(i, GUIManager.getFILLER_ITEM());

        gui.get(1).setItem(45, GUIFile.getGuiItem(PATH + ".ICONS.GO-BACK").get());

        update();
    }

    @Override
    public void update() {
        if (!Bukkit.isPrimaryThread()) {
            Bukkit.getScheduler().runTask(ZonePractice.getInstance(), () -> update());
            return;
        }

        for (int i = 0; i < types.size(); i++) gui.get(1).setItem(i, icon(types.get(i)));

        updatePlayers();
    }

    @Override
    public void handleClickEvent(InventoryClickEvent e) {
        e.setCancelled(true);

        if (e.getRawSlot() >= e.getView().getTopInventory().getSize()) return;

        Player player = (Player) e.getWhoClicked();
        int slot = e.getRawSlot();

        if (slot == 45) {
            back(player);
            return;
        }

        if (slot >= types.size()) return;

        if (!canEdit(player)) return;

        ladder.getKitData().setEffects(applyClick(ladder.getKitData().getEffects(), types.get(slot), e.getClick()));
        update();
        onChange();
    }

    @Override
    public void handleDragEvent(InventoryDragEvent e) {
        e.setCancelled(true);
    }

    private ItemStack icon(PotionEffectType type) {
        PotionEffect effect = ladder.getKitData().getEffects().stream()
                .filter(e -> e.getType().equals(type))
                .findFirst()
                .orElse(null);

        if (effect == null)
            return GUIFile.getGuiItem(PATH + ".ICONS.INACTIVE")
                    .replace("%effect%", effectName(type))
                    .get();

        ItemStack item = GUIFile.getGuiItem(PATH + ".ICONS.ACTIVE")
                .replace("%effect%", effectName(type))
                .replace("%level%", level(effect))
                .replace("%time%", effectTime(effect))
                .get();

        tint(item, type.getColor(), true);
        return item;
    }

    public static String effectName(PotionEffectType type) {
        return StringUtils.capitalize(type.getKey().getKey().replace("_", " ").toLowerCase());
    }

    public static String effectTime(PotionEffect effect) {
        return effect.isInfinite()
                ? GUIFile.getString(PATH + ".INFINITE")
                : StringUtil.formatMillisecondsToMinutes((effect.getDuration() / 20) * 1000L);
    }

    public static String level(PotionEffect effect) {
        int amplifier = effect.getAmplifier();
        return amplifier >= 0 && amplifier < ROMAN.length ? ROMAN[amplifier] : String.valueOf(amplifier + 1);
    }

    public static List<String> effectLore(
            List<String> lore, String format, String noneLine, List<PotionEffect> effects) {
        List<String> result = new ArrayList<>();
        for (String line : lore) {
            if (!line.contains("%effects%")) {
                result.add(line);
            } else if (effects.isEmpty()) {
                if (noneLine != null) result.add(noneLine);
            } else {
                for (PotionEffect effect : effects)
                    result.add(format.replace("%name%", effectName(effect.getType()))
                            .replace("%amplifier%", level(effect))
                            .replace("%time%", effectTime(effect)));
            }
        }
        return result;
    }

    /** Lore for a kit or player summary: unlike effectLore, levels are numbers and infinite effects show as 0. */
    public static List<String> summaryLore(List<String> lore, String format, Collection<PotionEffect> effects) {
        List<String> result = new ArrayList<>();
        for (String line : lore) {
            if (!line.contains("%effects%")) {
                result.add(line);
                continue;
            }
            for (PotionEffect effect : effects)
                result.add(format.replace("%name%", effectName(effect.getType()))
                        .replace("%amplifier%", String.valueOf(effect.getAmplifier() + 1))
                        .replace(
                                "%time%", StringUtil.formatMillisecondsToMinutes((effect.getDuration() / 20) * 1000L)));
        }
        return result;
    }

    public static void tint(ItemStack item, Color color, boolean glint) {
        if (item.getItemMeta() instanceof PotionMeta meta && color != null) {
            meta.setColor(color);
            meta.setEnchantmentGlintOverride(glint ? Boolean.TRUE : null);
            item.setItemMeta(meta);
        }
        ItemCreateUtil.hidePotionContents(item);
    }

    public static List<PotionEffect> applyClick(List<PotionEffect> effects, PotionEffectType type, ClickType click) {
        List<PotionEffect> result = new ArrayList<>(effects);

        int index = -1;
        for (int i = 0; i < result.size(); i++) {
            if (result.get(i).getType().equals(type)) {
                index = i;
                break;
            }
        }

        if (index == -1) {
            if (click == ClickType.LEFT) result.add(new PotionEffect(type, PotionEffect.INFINITE_DURATION, 0));
            return result;
        }

        PotionEffect effect = result.get(index);
        switch (click) {
            case LEFT -> result.set(index, effect.withAmplifier(Math.min(effect.getAmplifier() + 1, MAX_AMPLIFIER)));
            case RIGHT -> {
                if (effect.getAmplifier() == 0) result.remove(index);
                else result.set(index, effect.withAmplifier(effect.getAmplifier() - 1));
            }
            case SHIFT_LEFT ->
                result.set(
                        index,
                        effect.withDuration(effect.isInfinite() ? STEP_TICKS : effect.getDuration() + STEP_TICKS));
            case SHIFT_RIGHT -> {
                if (!effect.isInfinite()) {
                    int duration = effect.getDuration() - STEP_TICKS;
                    result.set(index, effect.withDuration(duration <= 0 ? PotionEffect.INFINITE_DURATION : duration));
                }
            }
            default -> {}
        }
        return result;
    }
}
