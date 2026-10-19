package space.gorogoro.frameguard;

import java.util.HashMap;
import java.util.Map;

import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.metadata.FixedMetadataValue;

/*
 * FrameGuardCommand
 * @license    LGPLv3
 * @copyright  Copyright gorogoro.space 2026
 * @author     kubotan
 * @see        <a href="https://github.com/gorogoro-space/FrameGuard">FrameGuard on GitHub</a>
 */
public class FrameGuardCommand {
  private FrameGuard frameguard;
  protected static final String META_LOCK = "frameguard.fglock";
  protected static final String META_UNLOCK = "frameguard.fgunlock";
  protected static final String META_INFO = "frameguard.fginfo";
  // kill の確認の期限(ミリ秒)
  private static final long CONFIRM_TIMEOUT = 30 * 1000L;
  // 確認待ちの kill(実行した人ごとに 1 つ)
  private Map<String, PendingCommand> pendingCommands = new HashMap<String, PendingCommand>();
  // /fgcontinue で実行している間は、確認を出さない
  private boolean continuing = false;

  /**
   * Command waiting for confirmation.
   */
  private record PendingCommand(String command, long time) {}

  /**
   * Constructor of FrameGuardCommand.
   * @param FrameGuard FrameGuard
   */
  public FrameGuardCommand(FrameGuard frameGuard) {
    try{
      this.frameguard = frameGuard;
    } catch (Exception e){
      FrameGuardUtility.logStackTrace(e);
    }
  }

  /**
   * Processing of command fglock.
   * @return boolean true:Success false:Display the usage dialog set in plugin.yml
   */
  public boolean fglock(CommandSender sender, String[] args) {
    if(!(sender instanceof Player)) {
      sender.sendMessage(frameguard.getConfig().getString("message-execute-commands-from-chat"));
      return true;
    }
    
    // Set metadata to player.
    Player player = (Player)sender;
    FrameGuardUtility.removeAllPunch(player, frameguard);
    player.setMetadata(META_LOCK, new FixedMetadataValue(frameguard, false));
    sender.sendMessage(frameguard.getConfig().getString("message-please-punch-the-target"));
    return true;
  }
  
  /**
   * Processing of command fgunlock.
   * @return boolean true:Success false:Display the usage dialog set in plugin.yml
   */
  public boolean fgunlock(CommandSender sender, String[] args) {
    if(!(sender instanceof Player)) {
      sender.sendMessage(frameguard.getConfig().getString("message-execute-commands-from-chat"));
      return true;
    }
    
    // Set metadata to player.
    Player player = (Player)sender;
    FrameGuardUtility.removeAllPunch(player, frameguard);
    player.setMetadata(META_UNLOCK, new FixedMetadataValue(frameguard, false));
    sender.sendMessage(frameguard.getConfig().getString("message-please-punch-the-target"));
    return true;
  }

  /**
   * Processing of command fginfo.
   * @return boolean true:Success false:Display the usage dialog set in plugin.yml
   */
  public boolean fginfo(CommandSender sender, String[] args) {
    if(!(sender instanceof Player)) {
      sender.sendMessage(frameguard.getConfig().getString("message-execute-commands-from-chat"));
      return true;
    }
    
    // Set metadata to player.
    Player player = (Player)sender;
    FrameGuardUtility.removeAllPunch(player, frameguard);
    player.setMetadata(META_INFO, new FixedMetadataValue(frameguard, false));
    sender.sendMessage(frameguard.getConfig().getString("message-please-punch-the-target"));
    return true;
  }

  
  /**
   * Processing of command fgpurge.
   * @return boolean true:Success false:Display the usage dialog set in plugin.yml
   */
  public boolean fgpurge(CommandSender sender, String[] args) {
    if(args.length == 1){
      Integer days = Integer.parseInt(args[0]);
      frameguard.getFgDatabase().purgeData(String.valueOf(days));
      sender.sendMessage(frameguard.getConfig().getString("message-purge-the-data").replace("__DAYS__", String.valueOf(days)));
      return true;
    }
    return false;
  }

  /**
   * Processing of command fgreload.
   * @return boolean true:Success false:Display the usage dialog set in plugin.yml
   */
  public boolean fgreload(CommandSender sender, String[] args) {
    frameguard.reloadConfig();
    // DB を直接編集したときなどのために、ロックの一覧も読み直す
    frameguard.getFgDatabase().reloadLockCache();
    FrameGuardUtility.sendMessage(sender, frameguard.getConfig().getString("message-command-reload"));
    return true;
  }

  /**
   * Processing of command fgenable.
   * @return boolean true:Success false:Display the usage dialog set in plugin.yml
   */
  public boolean fgenable(CommandSender sender, String[] args) {
    frameguard.onEnable();
    FrameGuardUtility.sendMessage(sender, frameguard.getConfig().getString("message-command-enable"));
    return true;
  }

  /**
   * Processing of command fgdisable.
   * @return boolean true:Success false:Display the usage dialog set in plugin.yml
   */
  public boolean fgdisable(CommandSender sender, String[] args) {
    frameguard.onDisable();
    FrameGuardUtility.sendMessage(sender, frameguard.getConfig().getString("message-command-disable"));
    return true;
  }

  /**
   * Get key of command sender.
   * @param CommandSender sender
   * @return String key
   */
  private static String getSenderKey(CommandSender sender) {
    if(sender instanceof Player) {
      return ((Player)sender).getUniqueId().toString();
    }
    return "#" + sender.getName();
  }

  /**
   * Determine whether the command is being executed by fgcontinue.
   * @return boolean true:Continuing false:Not continuing
   */
  public boolean isContinuing() {
    return continuing;
  }

  /**
   * Keep the command waiting for confirmation.
   * @param CommandSender sender
   * @param String command Command without slash
   */
  public void setPendingCommand(CommandSender sender, String command) {
    pendingCommands.put(getSenderKey(sender), new PendingCommand(command, System.currentTimeMillis()));
  }

  /**
   * Processing of command fgcontinue.
   * @return boolean true:Success false:Display the usage dialog set in plugin.yml
   */
  public boolean fgcontinue(CommandSender sender, String[] args) {
    PendingCommand pending = pendingCommands.remove(getSenderKey(sender));
    if(pending == null) {
      FrameGuardUtility.sendMessage(sender, frameguard.getConfig().getString("message-continue-nothing"));
      return true;
    }
    if(System.currentTimeMillis() - pending.time() > CONFIRM_TIMEOUT) {
      FrameGuardUtility.sendMessage(sender, frameguard.getConfig().getString("message-continue-expired"));
      return true;
    }
    continuing = true;
    try {
      Bukkit.dispatchCommand(sender, pending.command());
    } finally {
      continuing = false;
    }
    return true;
  }
}