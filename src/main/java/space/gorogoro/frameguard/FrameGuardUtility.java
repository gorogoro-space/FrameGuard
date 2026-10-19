package space.gorogoro.frameguard;

import java.io.PrintWriter;
import java.io.StringWriter;
import java.util.logging.Level;

import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Location;
import org.bukkit.block.Block;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Entity;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Hanging;
import org.bukkit.entity.Player;

/*
 * FrameGuardUtility
 * @license    LGPLv3
 * @copyright  Copyright gorogoro.space 2026
 * @author     kubotan
 * @see        <a href="https://github.com/gorogoro-space/FrameGuard">FrameGuard on GitHub</a>
 */
public class FrameGuardUtility {
  
  /**
   * Output stack trace to log file.
   * @param Exception Exception
   */
  public static void logStackTrace(Exception e){
      StringWriter sw = new StringWriter();
      PrintWriter pw = new PrintWriter(sw);
      e.printStackTrace(pw);
      pw.flush();
      Bukkit.getLogger().log(Level.WARNING, sw.toString());
  }
  
  /**
   * Determine whether processing can be continued.
   * @param Hanging Hanging
   * @return boolean true:Continue false:Stop
   */
  public static boolean isContinue(Hanging hanging){
    if(hanging.getType() == EntityType.ITEM_FRAME){
      return true;
    }else if(hanging.getType() == EntityType.GLOW_ITEM_FRAME){
      return true;
    }else if(hanging.getType() == EntityType.PAINTING){
      return true;
    }
    return false;
  }
  
  /**
   * Determine whether processing can be continued.
   * @param Entity Entity
   * @return boolean true:Continue false:Stop
   */
  public static boolean isContinue(Entity entity){
    if ( entity.getType() == EntityType.ITEM_FRAME) {
      return true;
    }else if ( entity.getType() == EntityType.GLOW_ITEM_FRAME ) {
      return true;
    }else if ( entity.getType() == EntityType.PAINTING ) {
      return true;
    }
    return false;
  }
  
  /**
   * Determine whether punch is being processed.
   * @param Player Player
   * @return boolean true:That's right false:That's not it
   */
  public static boolean isInPunch(Player player){
    if( player.hasMetadata(FrameGuardCommand.META_LOCK)){
      return true;
    }else if( player.hasMetadata(FrameGuardCommand.META_UNLOCK)){
      return true;
    }else if( player.hasMetadata(FrameGuardCommand.META_INFO)){
      return true;
    }
    return false;
  }
  
  /**
   * Remove punch processing.
   * @param Player Player
   * @param FrameGuard FrameGuard
   */
  public static void removeAllPunch(Player player, FrameGuard frameguard){
    player.removeMetadata(FrameGuardCommand.META_LOCK, frameguard);
    player.removeMetadata(FrameGuardCommand.META_UNLOCK, frameguard);
    player.removeMetadata(FrameGuardCommand.META_INFO, frameguard);
  }
  
  /**
   * Send message to player
   * @param CommandSender CommandSender
   * @param String message
   */
  public static void sendMessage(CommandSender sender, String message){
    sender.sendMessage((Object)ChatColor.DARK_RED + "[FrameGuard]" + " " + (Object)ChatColor.RED + message);
  }
  
  /**
   * Get attached block by hanging
   * @param Hanging Hanging
   * @return Block Attached block
   */
  public static Block getAttachedBlockByHanging(Hanging hanging){
    // Calculate the position of the wall hanging block
    Location attachedLocation = new Location(
      hanging.getLocation().getWorld(),
      hanging.getLocation().getX() + hanging.getAttachedFace().getModX(),
      hanging.getLocation().getY() + hanging.getAttachedFace().getModY(),
      hanging.getLocation().getZ() + hanging.getAttachedFace().getModZ()
    );
    return attachedLocation.getBlock();
  }
  
  /**
   * Determine whether another wall hanging remains at the same block and facing.
   * @param Hanging Removed hanging
   * @return boolean true:Remains false:None
   */
  public static boolean hasSameHanging(Hanging hanging) {
    Location loc = hanging.getLocation();
    for (Entity e : loc.getChunk().getEntities()){
      // 重複した UUID のこともあるので、エンティティ ID で自分を除く
      if (e.getEntityId() == hanging.getEntityId() || e.isDead() || !isContinue(e)) {
        continue;
      }
      Location eLoc = e.getLocation();
      if (eLoc.getBlockX() == loc.getBlockX() && eLoc.getBlockY() == loc.getBlockY() && eLoc.getBlockZ() == loc.getBlockZ()
          && ((Hanging) e).getFacing() == hanging.getFacing()) {
        return true;
      }
    }
    return false;
  }

}