package dev.lokspel.practice.manager.gui;

import dev.lokspel.practice.config.PracticeConfig;
import dev.lokspel.practice.config.gui.Guis;
import dev.lokspel.practice.manager.backend.BackendUtil;
import dev.lokspel.practice.manager.ladder.abstraction.Ladder;
import dev.lokspel.practice.util.InventoryUtil;
import dev.lokspel.practice.util.TimeUtil;
import dev.lokspel.practice.util.items.ItemCreateUtil;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import lombok.Getter;
import org.apache.commons.lang3.StringUtils;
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

public abstract class EffectEditorGui extends Gui {

  public static final int STEP_TICKS = 30 * 20;
  public static final int MAX_AMPLIFIER = 254;
  private static final int MAX_EFFECTS = 45;
  private static final String[] ROMAN = {
    "I", "II", "III", "IV", "V", "VI", "VII", "VIII", "IX", "X"
  };

  protected final Ladder ladder;

  // One page holds 45 effects; add paging if the game ever has more.
  @Getter
  private final List<PotionEffectType> types =
      Registry.EFFECT.stream()
          .sorted(Comparator.comparing(type -> type.getKey().getKey()))
          .limit(MAX_EFFECTS)
          .toList();

  protected EffectEditorGui(GuiType type, Ladder ladder, String kitName) {
    super(type);
    this.ladder = ladder;
    this.gui.put(
        1,
        InventoryUtil.createInventory(
            PracticeConfig.guis().getGuis().getEffectEditor().getTitle().replace("%kit%", kitName),
            6));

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
    for (int i = 46; i < 54; i++) {
      gui.get(1).setItem(i, GuiManager.fillerItem());
    }

    gui.get(1)
        .setItem(
            45,
            BackendUtil.getGuiItem(
                    PracticeConfig.guis().getGuis().getEffectEditor().getIcons().getGoBack())
                .get());

    update();
  }

  @Override
  public void update() {
    for (int i = 0; i < types.size(); i++) {
      gui.get(1).setItem(i, icon(types.get(i)));
    }

    updatePlayers();
  }

  @Override
  public void handleClickEvent(InventoryClickEvent e) {
    e.setCancelled(true);

    if (e.getRawSlot() >= e.getView().getTopInventory().getSize()) {
      return;
    }

    Player player = (Player) e.getWhoClicked();
    int slot = e.getRawSlot();

    // Clicking outside the window reports -999.
    if (slot < 0) {
      return;
    }

    if (slot == 45) {
      back(player);
      return;
    }

    if (slot >= types.size() || !canEdit(player)) {
      return;
    }

    ladder
        .getKitData()
        .setEffects(applyClick(ladder.getKitData().getEffects(), types.get(slot), e.getClick()));
    update();
    onChange();
  }

  @Override
  public void handleDragEvent(InventoryDragEvent e) {
    e.setCancelled(true);
  }

  private ItemStack icon(PotionEffectType type) {
    Guis.EffectEditor.Icons icons = PracticeConfig.guis().getGuis().getEffectEditor().getIcons();
    PotionEffect effect =
        ladder.getKitData().getEffects().stream()
            .filter(candidate -> candidate.getType().equals(type))
            .findFirst()
            .orElse(null);

    if (effect == null) {
      return BackendUtil.getGuiItem(icons.getInactive())
          .replace("%effect%", effectName(type))
          .get();
    }

    ItemStack item =
        BackendUtil.getGuiItem(icons.getActive())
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
        ? PracticeConfig.guis().getGuis().getEffectEditor().getInfinite()
        : TimeUtil.formatDuration((effect.getDuration() / 20) * 1000L);
  }

  public static String level(PotionEffect effect) {
    int amplifier = effect.getAmplifier();
    return amplifier >= 0 && amplifier < ROMAN.length
        ? ROMAN[amplifier]
        : String.valueOf(amplifier + 1);
  }

  public static List<String> effectLore(
      List<String> lore, String format, String noneLine, List<PotionEffect> effects) {
    List<String> result = new ArrayList<>();
    for (String line : lore) {
      if (!line.contains("%effects%")) {
        result.add(line);
      } else if (effects.isEmpty()) {
        if (noneLine != null) {
          result.add(noneLine);
        }
      } else {
        for (PotionEffect effect : effects) {
          result.add(
              format
                  .replace("%name%", effectName(effect.getType()))
                  .replace("%amplifier%", level(effect))
                  .replace("%time%", effectTime(effect)));
        }
      }
    }

    return result;
  }

  public static void tint(ItemStack item, Color color, boolean glint) {
    if (item != null && color != null && item.getItemMeta() instanceof PotionMeta meta) {
      meta.setColor(color);
      meta.setEnchantmentGlintOverride(glint ? Boolean.TRUE : null);
      item.setItemMeta(meta);
    }

    ItemCreateUtil.hidePotionContents(item);
  }

  public static List<PotionEffect> applyClick(
      List<PotionEffect> effects, PotionEffectType type, ClickType click) {
    List<PotionEffect> result = new ArrayList<>(effects);

    int index = -1;
    for (int i = 0; i < result.size(); i++) {
      if (result.get(i).getType().equals(type)) {
        index = i;
        break;
      }
    }

    if (index == -1) {
      if (click == ClickType.LEFT) {
        result.add(new PotionEffect(type, PotionEffect.INFINITE_DURATION, 0));
      }
      return result;
    }

    PotionEffect effect = result.get(index);
    switch (click) {
      case LEFT ->
          result.set(
              index, effect.withAmplifier(Math.min(effect.getAmplifier() + 1, MAX_AMPLIFIER)));
      case RIGHT -> {
        if (effect.getAmplifier() == 0) {
          result.remove(index);
        } else {
          result.set(index, effect.withAmplifier(effect.getAmplifier() - 1));
        }
      }
      case SHIFT_LEFT ->
          result.set(
              index,
              effect.withDuration(
                  effect.isInfinite() ? STEP_TICKS : effect.getDuration() + STEP_TICKS));
      case SHIFT_RIGHT -> {
        if (!effect.isInfinite()) {
          int duration = effect.getDuration() - STEP_TICKS;
          result.set(
              index,
              effect.withDuration(duration <= 0 ? PotionEffect.INFINITE_DURATION : duration));
        }
      }
      default -> {}
    }

    return result;
  }
}
