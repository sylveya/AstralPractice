package dev.lokspel.practice.manager.fight.match.util;

import static dev.lokspel.practice.manager.fight.match.util.TeamUtil.replaceTeamNames;

import dev.lokspel.practice.AstralPractice;
import dev.lokspel.practice.config.language.LadderSpecificMessages;
import dev.lokspel.practice.config.language.MatchTypeMessages;
import dev.lokspel.practice.manager.fight.match.Match;
import dev.lokspel.practice.manager.fight.match.Round;
import dev.lokspel.practice.manager.fight.match.enums.TeamEnum;
import dev.lokspel.practice.manager.fight.match.interfaces.Team;
import dev.lokspel.practice.manager.fight.util.PlayerUtil;
import dev.lokspel.practice.manager.ladder.abstraction.interfaces.RespawnableLadder;
import dev.lokspel.practice.util.Common;
import dev.lokspel.practice.util.StringUtil;
import lombok.Getter;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitRunnable;

public class TempKillPlayer extends BukkitRunnable {

  @Getter private boolean running = false;

  private final Match match;
  private final Round round;

  @Getter private final Player player;
  private final TeamEnum playerTeam;
  private int respawnTime;

  public TempKillPlayer(final Round round, final Player player, final int respawnTime) {
    this.round = round;
    this.match = round.getMatch();

    this.player = player;
    this.respawnTime = respawnTime;

    if (match instanceof Team) {
      playerTeam = ((Team) match).getTeam(player);
    } else {
      playerTeam = TeamEnum.TEAM1;
    }

    this.begin();
  }

  /**
   * Resolves the respawn messages from the ladder. Uses the RespawnableLadder interface. Resolved
   * on each call so a language reload applies.
   */
  private LadderSpecificMessages getMessages() {
    if (!(match.getLadder() instanceof RespawnableLadder respawnableLadder)) {
      return null;
    }

    MatchTypeMessages matchTypeMessages = match.getType().messages();
    MatchTypeMessages.LadderSpecific ladderSpecific = matchTypeMessages.getLadderSpecific();
    return ladderSpecific != null ? respawnableLadder.getRespawnMessages(ladderSpecific) : null;
  }

  public void begin() {
    if (round.getTempKill(player) != null) {
      return;
    }
    if (running) {
      return;
    }

    /*
     * Battle rush remove blocks so the players don't get them unnecessarily
     */
    for (var entry : match.getFightChange().getBlocks().values()) {
      if (entry.getTempData() != null && entry.getTempData().getPlayer().equals(player)) {
        entry.getTempData().setReturnItem(false);
      }
    }

    round.getTempDead().add(this);
    player.setGameMode(GameMode.SPECTATOR);
    player.setAllowFlight(true);
    player.setFlying(true);

    running = true;
    this.runTaskTimer(AstralPractice.getInstance(), 0, 20L);
  }

  public void cancel(boolean setPlayer) {
    if (!running) {
      return;
    }

    Bukkit.getScheduler().cancelTask(this.getTaskId());
    running = false;

    round.getTempDead().remove(this);

    if (!setPlayer) {
      return;
    }
    if (!match.getPlayers().contains(player)) {
      return;
    }

    LadderSpecificMessages messages = getMessages();
    if (messages != null && respawnTime > 0) {
      match.sendMessage(replaceTeamNames(messages.getPlayerRespawned(), player, playerTeam), true);
    }

    // Clear spectator remnants immediately so damage/projectile listeners no longer treat the
    // player as protected.
    player.setGameMode(GameMode.SURVIVAL);
    player.setAllowFlight(false);
    player.setFlying(false);
    PlayerUtil.setCollidesWithEntities(player, true);

    match.teleportPlayer(player);
    dev.lokspel.practice.util.playerutil.PlayerUtil.setFightPlayer(player, match.getLadder());
    match.getMatchPlayers().get(player).setKitChooserOrKit(playerTeam);
    round.applyKitEffectsLater(player);
  }

  @Override
  public void run() {
    if (respawnTime == 0) {
      cancel(true);
      return;
    }

    LadderSpecificMessages messages = getMessages();
    if (messages != null) {
      Common.sendMmMessage(
          player,
          StringUtil.replaceSecondString(
              replaceTeamNames(messages.getRespawn(), player, playerTeam), respawnTime));
    }

    respawnTime--;
  }
}
