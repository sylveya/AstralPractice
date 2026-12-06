package dev.lokspel.practice.manager.playerkit.guis;

import dev.lokspel.practice.manager.gui.EffectEditorGui;
import dev.lokspel.practice.manager.gui.GuiType;
import dev.lokspel.practice.manager.ladder.abstraction.playercustom.CustomLadder;
import dev.lokspel.practice.manager.playerkit.PlayerKitEditing;
import dev.lokspel.practice.manager.playerkit.PlayerKitManager;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryCloseEvent;

public class KitEffectsGui extends EffectEditorGui {

  private final MainGui mainGui;

  public KitEffectsGui(CustomLadder customLadder, MainGui mainGui) {
    super(GuiType.PlayerCustom_Effects, customLadder, customLadder.getDisplayName());
    this.mainGui = mainGui;
  }

  @Override
  protected boolean canEdit(Player player) {
    return true;
  }

  @Override
  protected void back(Player player) {
    if (mainGui != null) {
      mainGui.open(player);
    } else {
      player.closeInventory();
    }
  }

  @Override
  protected void onChange() {
    if (mainGui != null) {
      mainGui.update();
    }
  }

  @Override
  public void handleCloseEvent(InventoryCloseEvent e) {
    Player player = (Player) e.getPlayer();
    PlayerKitEditing editing = PlayerKitManager.getInstance().getEditing().get(player);
    if (editing != null) {
      editing.scheduleReturnToMainEditor(player);
    }
  }
}
