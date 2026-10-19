package space.gorogoro.frameguard;

import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.command.BlockCommandSender;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Entity;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Hanging;
import org.bukkit.entity.Player;
import org.bukkit.entity.minecart.CommandMinecart;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockBurnEvent;
import org.bukkit.event.block.BlockFadeEvent;
import org.bukkit.event.block.BlockPistonExtendEvent;
import org.bukkit.event.block.BlockPistonRetractEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityRemoveEvent;
import org.bukkit.event.hanging.HangingBreakByEntityEvent;
import org.bukkit.event.hanging.HangingBreakEvent;
import org.bukkit.event.hanging.HangingPlaceEvent;
import org.bukkit.event.player.PlayerCommandPreprocessEvent;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.event.server.RemoteServerCommandEvent;
import org.bukkit.event.server.ServerCommandEvent;
import org.bukkit.inventory.ItemStack;

/*
 * FrameGuardListener
 * @license    LGPLv3
 * @copyright  Copyright gorogoro.space 2026
 * @author     kubotan
 * @see        <a href="https://github.com/gorogoro-space/FrameGuard">FrameGuard on GitHub</a>
 */
public class FrameGuardListener implements Listener{
  private FrameGuard frameguard;
  private boolean DEBUG;
  // /execute の中の kill(execute ... run kill ...)
  private static final Pattern EXECUTE_RUN_KILL = Pattern.compile("(^|\\s)run\\s+(minecraft:)?kill(\\s|$)");

  /**
   * Constructor of FrameGuardListener.
   */
  public FrameGuardListener(FrameGuard frameGuard) {
    try{
      this.frameguard = frameGuard;
      this.DEBUG = frameguard.getConfig().getBoolean("setting-debug-mode");
    } catch (Exception e){
      FrameGuardUtility.logStackTrace(e);
    }
  }
  
  /**
   * On block break
   * @param BlockBreakEvent BlockBreakEvent
   */
  @EventHandler(priority=EventPriority.HIGHEST)
  public void onBlockBreak(BlockBreakEvent event) {
    if(DEBUG) {
      frameguard.getLogger().info("Called: onBlockBreak");
    }
    
    Block block = event.getBlock();
    Location loc = block.getLocation();
    
    if(frameguard.getFgDatabase().isLocked(loc)){
      FrameGuardUtility.sendMessage(event.getPlayer(), frameguard.getConfig().getString("message-block-is-locked"));
      event.setCancelled(true);
      return;
    }
    
    if(frameguard.getFgDatabase().isAttached(loc)){
      FrameGuardUtility.sendMessage(event.getPlayer(), frameguard.getConfig().getString("message-block-has-locked-wall-hanging"));
      event.setCancelled(true);
      return;
    }
  }
  
  /**
   * On block burn
   * @param BlockBurnEvent BlockBurnEvent
   */
  @EventHandler(priority=EventPriority.HIGHEST)
  public void onBlockBurn(BlockBurnEvent event) {
    if(DEBUG) {
      frameguard.getLogger().info("Called: BlockBurn");
    }
    
    Block block = event.getBlock();
    Location loc = block.getLocation();
    if(frameguard.getFgDatabase().isLocked(loc) || frameguard.getFgDatabase().isAttached(loc)){
      event.setCancelled(true);
      return;
    }
  }

  /**
   * On block fade
   * @param BlockFadeEvent BlockFadeEvent
   */
  @EventHandler(priority=EventPriority.HIGHEST)
  public void onBlockFade(BlockFadeEvent event) {
    if(DEBUG) {
      frameguard.getLogger().info("Called: onBlockFade");
    }
    
    Block block = event.getBlock();
    Location loc = block.getLocation();
    if(frameguard.getFgDatabase().isLocked(loc) || frameguard.getFgDatabase().isAttached(loc)){
      event.setCancelled(true);
      return;
    }
  }
  
  /**
   * On block pistion extend
   * @param BlockPistonExtendEvent BlockPistonExtendEvent
   */
  @EventHandler(priority=EventPriority.HIGHEST)
  public void onBlockPistonExtend(BlockPistonExtendEvent event) {
    if(DEBUG) {
      frameguard.getLogger().info("Called: onBlockPistonExtend");
    }
    
    // Cancel the event if the piston has stretched and there is a lock at the end
    Location extLoc = event.getBlock().getRelative(event.getDirection()).getLocation();
    if (  frameguard.getFgDatabase().isLocked(extLoc) ) {
        event.setCancelled(true);
        return;
    }
    for ( Block block : event.getBlocks() ) {
      if(isMovingLockedBlock(block, event.getDirection())){
        event.setCancelled(true);
        return;
      }
    }
  }

  /**
   * Determine whether the block moved by the piston touches the lock.
   * @param Block Moving block
   * @param BlockFace Direction of the piston
   * @return boolean true:Touches the lock false:No lock
   */
  private boolean isMovingLockedBlock(Block block, BlockFace direction) {
    FrameGuardDatabase db = frameguard.getFgDatabase();
    // ロックした額縁の位置か、取り付け先(上下を含む 6 方向)か
    Location loc = block.getLocation();
    if(db.isLocked(loc) || db.isAttached(loc)){
      return true;
    }
    // 移動先(伸びと縮みで向きの扱いが違うので両側を見る)
    if(db.isLocked(block.getRelative(direction).getLocation()) || db.isLocked(block.getRelative(direction.getOppositeFace()).getLocation())){
      return true;
    }
    // Confirm lock of moving block
    for ( BlockFace blockFace : new BlockFace[]{BlockFace.NORTH, BlockFace.EAST, BlockFace.SOUTH, BlockFace.WEST} ) {
      if(db.isLocked(block.getRelative(blockFace).getLocation())){
        return true;
      }
    }
    return false;
  }
  
  /**
   * On block piston retract
   * @param BlockPistonRetractEvent BlockPistonRetractEvent
   */
  @EventHandler(priority=EventPriority.HIGHEST)
  public void onBlockPistonRetract(BlockPistonRetractEvent event) {
    if(DEBUG) {
      frameguard.getLogger().info("Called: onBlockPistonRetract");
    }
    
    // 粘着ピストンで引かれるブロック(スライムブロックでつながったものを含む)
    for ( Block moving : event.getBlocks() ) {
      if(isMovingLockedBlock(moving, event.getDirection())){
        event.setCancelled(true);
        return;
      }
    }

    Block block = event.getBlock().getRelative(event.getDirection());
    if ( block == null || block.isEmpty() || block.isLiquid() ) {
      return;
    }
    for ( BlockFace blockFace : new BlockFace[]{BlockFace.NORTH, BlockFace.EAST, BlockFace.SOUTH, BlockFace.WEST} ) {
      if(frameguard.getFgDatabase().isLocked(block.getRelative(blockFace).getLocation())){
        event.setCancelled(true);
        return;
      }
    }
  }
  
  /**
   * On block place
   * @param BlockPlaceEvent BlockPlaceEvent
   */
  @EventHandler(priority=EventPriority.HIGHEST)
  public void onBlockPlace(BlockPlaceEvent event){
    if(DEBUG) {
      frameguard.getLogger().info("Called: onBlockPlace");
    }
    
    Block block = event.getBlock();
    if(frameguard.getFgDatabase().isLocked(block.getLocation())){
      event.setCancelled(true);
      return;
    }
  }
  
  /**
   * On entity damage by entity
   * @param EntityDamageByEntityEvent EntityDamageByEntityEvent
   */
  @EventHandler(priority=EventPriority.HIGHEST)
  public void onEntityDamageByEntity(EntityDamageByEntityEvent event) {
    if(DEBUG) {
      frameguard.getLogger().info("Called: onEntityDamageByEntity");
    }
    
    Entity entity = event.getEntity();
    if(!FrameGuardUtility.isContinue(entity)){
      return;
    }
    
    Location loc = entity.getLocation();
    if(frameguard.getFgDatabase().isLocked(loc)){
      if(event.getDamager().getType() == EntityType.PLAYER){
        Player damager = (Player)event.getDamager();
        
        if (FrameGuardUtility.isInPunch(damager)){
          event.setCancelled(true);
          frameguard.getFgDatabase().finishPunch(damager, event.getEntity());
          return;
        }
        
        if(!frameguard.getFgDatabase().isLockedOwner(loc, damager)){
          // Cancel if broken by non-owner
          frameguard.getFgDatabase().informationLockData(damager, entity);
          event.setCancelled(true);
          return;
        }
      } else {
        // Cancel if broken by arrow
        event.setCancelled(true);
      }
    } else {
      if(event.getDamager().getType() == EntityType.PLAYER){
        Player damager = (Player)event.getDamager();
        
        if (FrameGuardUtility.isInPunch(damager)){
          event.setCancelled(true);
          frameguard.getFgDatabase().finishPunch(damager, event.getEntity());
          return;
        }
      }
    }
  }
  
  /**
   * On entity remove
   * @param EntityRemoveEvent EntityRemoveEvent
   */
  @EventHandler(priority=EventPriority.MONITOR)
  public void onEntityRemove(EntityRemoveEvent event) {
    if(DEBUG) {
      frameguard.getLogger().info("Called: onEntityRemove");
    }

    Entity entity = event.getEntity();
    if(!FrameGuardUtility.isContinue(entity)){
      return;
    }

    // Keep the lock when the chunk is only unloaded
    if(event.getCause() == EntityRemoveEvent.Cause.UNLOAD){
      return;
    }

    // Remove the lock left behind when the wall hanging disappeared
    Hanging hanging = (Hanging)entity;
    if(!frameguard.getFgDatabase().isLocked(hanging.getLocation())){
      return;
    }
    // 同じ位置・同じ向きの額縁がまだ残っていれば(重複したエンティティの削除など)、ロックを残す
    if(FrameGuardUtility.hasSameHanging(hanging)){
      return;
    }
    if(frameguard.getFgDatabase().removeLockDataByRemovedHanging(hanging)){
      Location loc = hanging.getLocation();
      frameguard.getLogger().info("Removed the lock because the wall hanging disappeared: "
        + loc.getWorld().getName() + " " + loc.getBlockX() + " " + loc.getBlockY() + " " + loc.getBlockZ()
        + " (" + entity.getType().name() + ", cause: " + event.getCause().name() + ")");
    }
  }

  /**
   * On hanging break
   * @param HangingBreakEvent HangingBreakEvent
   */
  @EventHandler(priority=EventPriority.HIGHEST)
  public void onHangingBreak(HangingBreakEvent event) {
    if(DEBUG) {
      frameguard.getLogger().info("Called: onHangingBreak");
    }
    
    Hanging hanging = event.getEntity();
    if(!FrameGuardUtility.isContinue(hanging)){
      return;
    }
    
    if( frameguard.getFgDatabase().isLocked(hanging.getLocation()) ){
      
      if(hanging.getLocation().getBlock().getType() != Material.AIR){
        if(!hanging.getLocation().getBlock().isLiquid()) {
          for (ItemStack drop : hanging.getLocation().getBlock().getDrops() ) {
            // Drop the block of the locked place
            hanging.getWorld().dropItemNaturally(hanging.getLocation(), drop);
          }
          // Replace AIR
          hanging.getLocation().getBlock().setType(Material.AIR);
        } else {
          hanging.getLocation().getBlock().setType(Material.AIR);
        }
      }
      
      Location loc = frameguard.getFgDatabase().getAttachedLocation(hanging.getLocation());
      Material attachedMaterial = frameguard.getFgDatabase().getAttachedMaterial(hanging.getLocation());
      Block restoredBlock = loc.getBlock();
      if(restoredBlock.getType() != attachedMaterial) {
        restoredBlock.setType(attachedMaterial);
      }
      
      String blockFace = frameguard.getFgDatabase().getBlockFace(hanging.getLocation());
      if(blockFace.equals(hanging.getFacing().name())) {
        event.setCancelled(true);
      }
    }
  }
  
  /**
   * On hanging break by entity
   * @param HangingBreakByEntityEvent HangingBreakByEntityEvent
   */
  @EventHandler(priority=EventPriority.HIGHEST)
  public void onHangingBreakByEntity(HangingBreakByEntityEvent event) {
    if(DEBUG) {
      frameguard.getLogger().info("Called: onHangingBreakByEntity");
    }
    
    Hanging hanging = event.getEntity();
    if(!FrameGuardUtility.isContinue(hanging)){
      return;
    }
    
    if ( event.getRemover().getType() == EntityType.PLAYER ) {
      Player damager = (Player)event.getRemover();
      if (FrameGuardUtility.isInPunch(damager)){
        event.setCancelled(true);
        frameguard.getFgDatabase().finishPunch(damager, event.getEntity());
        return;
      }
    }
    
    if( frameguard.getFgDatabase().isLocked(hanging.getLocation()) ){
      event.setCancelled(true);
      if ( event.getRemover().getType() == EntityType.PLAYER ) {
        Player damager = (Player)event.getRemover();
        frameguard.getFgDatabase().informationLockData(damager, hanging);
      }
    }
  }
  
  /**
   * On hanging place
   * @param HangingPlaceEvent HangingPlaceEvent
   */
  @EventHandler(priority=EventPriority.HIGHEST)
  public void onHangingPlace(HangingPlaceEvent event) {
    if(DEBUG) {
      frameguard.getLogger().info("Called: onHangingPlace");
    }
    
    Hanging hanging = event.getEntity();
    if(!FrameGuardUtility.isContinue(hanging)){
      return;
    }
    
    if(frameguard.getFgDatabase().isLocked(hanging.getLocation())){
      if(!frameguard.getFgDatabase().isLockedOwner(hanging.getLocation(), event.getPlayer())){
        FrameGuardUtility.sendMessage(event.getPlayer(), frameguard.getConfig().getString("message-block-is-locked"));
        event.setCancelled(true);
      }
      return;
    }else{
      Player player = event.getPlayer();
      if (FrameGuardUtility.isInPunch(player)){
        event.setCancelled(true);
        frameguard.getFgDatabase().finishPunch(player, event.getEntity());
        return;
      }
    }
  }
  
  /**
   * On player command preprocess
   * @param PlayerCommandPreprocessEvent PlayerCommandPreprocessEvent
   */
  @EventHandler(priority=EventPriority.HIGHEST, ignoreCancelled=true)
  public void onPlayerCommandPreprocess(PlayerCommandPreprocessEvent event) {
    if(confirmKill(event.getPlayer(), event.getMessage())){
      event.setCancelled(true);
    }
  }

  /**
   * On server command
   * @param ServerCommandEvent ServerCommandEvent
   */
  @EventHandler(priority=EventPriority.HIGHEST, ignoreCancelled=true)
  public void onServerCommand(ServerCommandEvent event) {
    confirmServerCommand(event);
  }

  /**
   * On remote server command
   * RCON のイベントは別の HandlerList を持つので、ServerCommandEvent とは別に受け取る
   * @param RemoteServerCommandEvent RemoteServerCommandEvent
   */
  @EventHandler(priority=EventPriority.HIGHEST, ignoreCancelled=true)
  public void onRemoteServerCommand(RemoteServerCommandEvent event) {
    confirmServerCommand(event);
  }

  /**
   * Ask for confirmation of the command by a non-player.
   * @param ServerCommandEvent ServerCommandEvent
   */
  private void confirmServerCommand(ServerCommandEvent event) {
    // コマンドブロックは確認に返事ができないので、そのまま実行させる
    CommandSender sender = event.getSender();
    if(sender instanceof BlockCommandSender || sender instanceof CommandMinecart){
      return;
    }
    if(confirmKill(sender, event.getCommand())){
      event.setCancelled(true);
    }
  }

  /**
   * Ask for confirmation if the kill command may remove locked wall hangings.
   * @param CommandSender sender
   * @param String commandLine Command line
   * @return boolean true:Waiting for confirmation (cancel the command) false:Execute as it is
   */
  private boolean confirmKill(CommandSender sender, String commandLine) {
    String line = commandLine.trim();
    if(line.startsWith("/")){
      line = line.substring(1);
    }
    int space = line.indexOf(' ');
    String label = (space < 0 ? line : line.substring(0, space)).toLowerCase(Locale.ROOT);
    String args = space < 0 ? "" : line.substring(space + 1).trim();

    String message;
    if(label.equals("kill") || label.equals("minecraft:kill")){
      // 引数なしの kill は実行した人だけが対象
      if(args.isEmpty() || !sender.hasPermission("minecraft.command.kill") || frameguard.getFgCommand().isContinuing()){
        return false;
      }
      int count = countLockedHangings(sender, args);
      if(count < 1){
        return false;
      }
      message = frameguard.getConfig().getString("message-kill-confirm").replace("__COUNT__", String.valueOf(count));
    }else if(label.equals("execute") || label.equals("minecraft:execute")){
      // execute の中の kill は対象を調べられないので、常に確認する
      if(!EXECUTE_RUN_KILL.matcher(args).find() || !sender.hasPermission("minecraft.command.execute") || frameguard.getFgCommand().isContinuing()){
        return false;
      }
      message = frameguard.getConfig().getString("message-kill-confirm-execute");
    }else{
      return false;
    }

    if(DEBUG) {
      frameguard.getLogger().info("Called: confirmKill " + line);
    }
    frameguard.getFgCommand().setPendingCommand(sender, line);
    FrameGuardUtility.sendMessage(sender, message);
    return true;
  }

  /**
   * Count locked wall hangings selected by the selector.
   * @param CommandSender sender
   * @param String selector
   * @return int Number of locked wall hangings
   */
  private int countLockedHangings(CommandSender sender, String selector) {
    List<Entity> entities;
    try {
      entities = Bukkit.selectEntities(sender, selector);
    } catch (IllegalArgumentException e) {
      // 正しくないセレクターは、そのまま実行させてバニラのエラーを出す
      return 0;
    }
    int count = 0;
    for(Entity entity : entities){
      if(FrameGuardUtility.isContinue(entity) && frameguard.getFgDatabase().isLocked(entity.getLocation())){
        count++;
      }
    }
    return count;
  }

  /**
   * On player interact entity
   * @param PlayerInteractEntityEvent PlayerInteractEntityEvent
   */
  @EventHandler(priority=EventPriority.HIGHEST)
  public void onPlayerInteractEntity(PlayerInteractEntityEvent event) {
    if(DEBUG) {
      frameguard.getLogger().info("Called: onPlayerInteractEntity");
    }
    
    Entity entity = event.getRightClicked();
    if(!FrameGuardUtility.isContinue(entity)){
      return;
    }
    
    if(frameguard.getFgDatabase().isLocked(entity.getLocation())){
      if(!frameguard.getFgDatabase().isLockedOwner(entity.getLocation(), event.getPlayer())){
        FrameGuardUtility.sendMessage(event.getPlayer(), frameguard.getConfig().getString("message-block-is-locked"));
        event.setCancelled(true);
      }
      return;
    }
  }
  
}