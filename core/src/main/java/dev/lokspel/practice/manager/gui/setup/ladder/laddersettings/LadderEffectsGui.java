package dev.lokspel.practice.manager.gui.setup.ladder.laddersettings;

import dev.lokspel.practice.config.PracticeConfig;
import dev.lokspel.practice.manager.gui.EffectEditorGui;
import dev.lokspel.practice.manager.gui.GuiType;
import dev.lokspel.practice.manager.gui.setup.ladder.LadderSetupManager;
import dev.lokspel.practice.manager.ladder.abstraction.normal.NormalLadder;
import dev.lokspel.practice.util.Common;
import org.bukkit.entity.Player;

public class LadderEffectsGui extends EffectEditorGui {

  public LadderEffectsGui(NormalLadder ladder) {
    super(GuiType.Ladder_Effects, ladder, ladder.getName());
  }

  @Override
  protected boolean canEdit(Player player) {
    if (!ladder.isEnabled()) {
      return true;
    }

    Common.sendMmMessage(
        player, PracticeConfig.language().getCommand().getSetup().getLadder().getCantEditEnabled());
    return false;
  }

  @Override
  protected void back(Player player) {
    LadderSetupManager.getInstance()
        .getLadderSetupGuis()
        .get(ladder)
        .get(GuiType.Ladder_Inventory)
        .open(player);
  }

  @Override
  protected void onChange() {
    LadderSetupManager.getInstance()
        .getLadderSetupGuis()
        .get(ladder)
        .get(GuiType.Ladder_Inventory)
        .update();
  }
}
