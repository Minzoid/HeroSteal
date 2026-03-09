package org.aero.heroSteal;

import org.aero.heroSteal.gui.SpinWheelGUI;
import org.aero.heroSteal.listener.PlayerDeathListener;
import org.aero.heroSteal.listener.PlayerJoinListener;
import org.aero.heroSteal.listener.TokenInteractListener;
import org.aero.heroSteal.manager.AbilityManager;
import org.aero.heroSteal.manager.BossManager;
import org.aero.heroSteal.manager.DataManager;
import org.aero.heroSteal.manager.DungeonManager;
import org.aero.heroSteal.manager.LifeManager;
import org.aero.heroSteal.manager.SkinManager;
import org.aero.heroSteal.manager.StoryManager;
import org.aero.heroSteal.manager.TokenManager;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitRunnable;

public class HeroSteal extends JavaPlugin {

    // Core managers
    private DataManager dataManager;
    private SkinManager skinManager;
    private LifeManager lifeManager;
    private TokenManager tokenManager;
    private AbilityManager abilityManager;
    private StoryManager storyManager;
    private BossManager bossManager;
    private DungeonManager dungeonManager;
    private SpinWheelGUI spinWheelGUI;

    @Override
    public void onEnable() {
        // Save default config if it doesn't exist
        saveDefaultConfig();

        getLogger().info("========================================");
        getLogger().info("   Anime SMP Plugin - Starting...");
        getLogger().info("========================================");

        // Initialize managers in dependency order
        getLogger().info("Initializing managers...");
        dataManager = new DataManager(this);
        skinManager = new SkinManager(this);
        lifeManager = new LifeManager(this, dataManager);
        tokenManager = new TokenManager(this, dataManager, skinManager);
        abilityManager = new AbilityManager(this, dataManager, tokenManager);
        storyManager = new StoryManager(this, dataManager);
        bossManager = new BossManager(this);
        dungeonManager = new DungeonManager(this);

        // Initialize GUI
        spinWheelGUI = new SpinWheelGUI(this, tokenManager);

        // Initialize ability registry
        getLogger().info("Registering hero abilities...");
        org.aero.heroSteal.ability.AbilityRegistry.registerAbilities();

        // Register event listeners
        getLogger().info("Registering event listeners...");
        getServer().getPluginManager().registerEvents(
                new PlayerJoinListener(this, dataManager, lifeManager, tokenManager, spinWheelGUI), this);
        getServer().getPluginManager().registerEvents(
                new PlayerDeathListener(this, abilityManager, tokenManager, storyManager), this);
        getServer().getPluginManager().registerEvents(
                new TokenInteractListener(this, dataManager, tokenManager, abilityManager), this);

        // Register Ability Listeners (for item-based abilities)
        getServer().getPluginManager().registerEvents(new HeroCharacter.KamehamehaListener(), this);
        getServer().getPluginManager().registerEvents(new HeroCharacter.RasenganListener(), this);

        // Register Ultra Instinct dodge listener
        getServer().getPluginManager().registerEvents(new org.bukkit.event.Listener() {
            @org.bukkit.event.EventHandler
            public void onPlayerDamage(org.bukkit.event.entity.EntityDamageByEntityEvent event) {
                if (event.getEntity() instanceof org.bukkit.entity.Player) {
                    org.bukkit.entity.Player player = (org.bukkit.entity.Player) event.getEntity();
                    if (org.aero.heroSteal.ability.goku.UltraInstinctAbility.shouldDodge(player.getUniqueId())) {
                        event.setCancelled(true);
                        player.sendMessage("§f✦ Ultra Instinct: Dodged!");
                        player.getWorld().spawnParticle(org.bukkit.Particle.FIREWORK, player.getLocation().add(0, 1, 0),
                                10);
                    }
                }
            }
        }, this);

        // Start survival time tracker (updates every minute)
        startSurvivalTimeTracker();

        // Schedule auto-backup (if enabled)
        int backupInterval = getConfig().getInt("storage.backup-interval-minutes", 60);
        if (backupInterval > 0) {
            new BukkitRunnable() {
                @Override
                public void run() {
                    dataManager.createBackup();
                }
            }.runTaskTimerAsynchronously(this, 20L * 60 * backupInterval, 20L * 60 * backupInterval);
            getLogger().info("Auto-backup enabled (" + backupInterval + " minutes)");
        }

        getLogger().info("========================================");
        getLogger().info("   Anime SMP Plugin - Enabled!");
        getLogger().info("========================================");
    }

    @Override
    public void onDisable() {
        getLogger().info("Saving all player data...");

        // Save all player data
        if (dataManager != null) {
            dataManager.saveAll();
        }

        getLogger().info("Anime SMP Plugin Disabled!");
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!command.getName().equalsIgnoreCase("herosteal")) {
            return false;
        }

        // /herosteal - Help
        if (args.length == 0) {
            if (!(sender instanceof Player)) {
                sender.sendMessage("§cOnly players can use this command!");
                return true;
            }

            Player player = (Player) sender;
            player.sendMessage("§eHeroSteal Plugin Commands:");
            player.sendMessage("§7/herosteal lives §f- Check your lives");
            player.sendMessage("§7/herosteal abilities §f- View abilities");

            player.sendMessage("§7/herosteal token list §f- List your tokens");
            player.sendMessage("§7/herosteal token withdraw §f- Withdraw active token");
            return true;
        }

        String subCommand = args[0].toLowerCase();

        // /herosteal reload - Reload configs
        if (subCommand.equals("reload")) {
            if (!sender.hasPermission("herosteal.admin.reload")) {
                sender.sendMessage("§cYou don't have permission!");
                return true;
            }

            reloadConfig();
            tokenManager.loadTokens();
            storyManager.loadChapters();
            if (bossManager != null) {
                bossManager.reloadBossConfig();
            }
            if (dungeonManager != null) {
                dungeonManager.loadDungeons();
            }
            sender.sendMessage("§a✓ Configuration reloaded!");
            return true;
        }

        // /herosteal lives - Check lives
        if (subCommand.equals("lives")) {
            if (!(sender instanceof Player)) {
                sender.sendMessage("§cOnly players can check lives!");
                return true;
            }

            Player player = (Player) sender;
            int lives = lifeManager.getLives(player.getUniqueId());
            boolean soulLocked = lifeManager.isSoulLocked(player.getUniqueId());

            if (soulLocked) {
                player.sendMessage("§c§lYou are SOUL LOCKED! You have no lives remaining.");
            } else {
                player.sendMessage("§aYou have §c" + lives + " lives §aremaining.");
            }
            return true;
        }

        // /herosteal abilities - View abilities
        if (subCommand.equals("abilities")) {
            if (!(sender instanceof Player)) {
                sender.sendMessage("§cOnly players can view abilities!");
                return true;
            }

            Player player = (Player) sender;
            var abilities = abilityManager.getAvailableAbilities(player.getUniqueId());

            if (abilities.isEmpty()) {
                player.sendMessage("§cYou need to activate a Hero Token to use abilities!");
                return true;
            }

            player.sendMessage("§8§m                                                    ");
            player.sendMessage("§6§lYour Abilities:");
            player.sendMessage("");

            for (var ability : abilities) {
                int cooldown = abilityManager.getRemainingCooldown(player.getUniqueId(), ability.getId());
                String cooldownStr = cooldown > 0 ? "§c(" + cooldown + "s)" : "§a✓";
                player.sendMessage("§e" + ability.getName() + " §7[Tier " + ability.getTier() + "] " + cooldownStr);
                player.sendMessage("  §7" + ability.getDescription());
            }

            player.sendMessage("§8§m                                                    ");
            return true;
        }

        // /herosteal token <subcommand>
        if (subCommand.equals("token")) {
            if (!(sender instanceof Player)) {
                sender.sendMessage("§cOnly players can manage tokens!");
                return true;
            }

            if (args.length < 2) {
                sender.sendMessage("§cUsage: /herosteal token <list|activate|withdraw>");
                return true;
            }

            return handleTokenCommand((Player) sender, args);
        }

        // /herosteal dungeon <subcommand>
        if (subCommand.equals("dungeon")) {
            if (!(sender instanceof Player)) {
                sender.sendMessage("§cOnly players can use dungeons!");
                return true;
            }

            if (args.length < 3 || !args[1].equalsIgnoreCase("enter")) {
                sender.sendMessage("§cUsage: /herosteal dungeon enter <dungeon_id>");
                return true;
            }

            dungeonManager.enterDungeon((Player) sender, args[2]);
            return true;
        }

        // /herosteal admin <subcommand>
        if (subCommand.equals("admin")) {
            if (!sender.hasPermission("herosteal.admin")) {
                sender.sendMessage("§cYou don't have permission!");
                return true;
            }

            if (args.length < 2) {
                sender.sendMessage("§cUsage: /herosteal admin <giveLives|giveToken|giveTokenItem|setChapter>");
                return true;
            }

            return handleAdminCommand(sender, args);
        }

        sender.sendMessage("§cUnknown command. Use /herosteal for help.");
        return true;
    }

    private boolean handleTokenCommand(Player player, String[] args) {
        String tokenSubCmd = args[1].toLowerCase();

        // /herosteal token list
        if (tokenSubCmd.equals("list")) {
            var data = dataManager.getPlayerData(player.getUniqueId());
            var tokens = data.getOwnedTokens();

            if (tokens.isEmpty()) {
                player.sendMessage("§cYou don't own any Hero Tokens yet!");
                return true;
            }

            player.sendMessage("§8§m                                                    ");
            player.sendMessage("§6§lYour Hero Tokens:");
            player.sendMessage("");

            for (var token : tokens) {
                var heroToken = tokenManager.getToken(token.getTokenId());
                if (heroToken != null) {
                    String active = token.getTokenId().equals(data.getActiveToken()) ? "§a[ACTIVE]" : "";
                    player.sendMessage("§e" + heroToken.getName() + " §7(" + token.getTokenId() + ") " + active);
                }
            }

            player.sendMessage("§8§m                                                    ");
            return true;
        }

        // /herosteal token activate <token_id> - REMOVED (Use item interaction)
        /*
         * if (tokenSubCmd.equals("activate")) {
         * if (args.length < 3) {
         * player.sendMessage("§cUsage: /herosteal token activate <token_id>");
         * return true;
         * }
         * 
         * String tokenId = args[2];
         * tokenManager.activateToken(player.getUniqueId(), tokenId);
         * return true;
         * }
         */
        // /herosteal token withdraw
        if (tokenSubCmd.equals("withdraw")) {
            tokenManager.withdrawActiveToken(player);
            return true;
        }

        // /herosteal token trade (placeholder)
        if (tokenSubCmd.equals("trade")) {
            player.sendMessage("§cToken trading GUI coming soon!");
            return true;
        }

        return false;
    }

    private boolean handleAdminCommand(CommandSender sender, String[] args) {
        String adminSubCmd = args[1].toLowerCase();

        // /herosteal admin giveLives <player> <amount>
        if (adminSubCmd.equals("givelives")) {
            if (args.length < 4) {
                sender.sendMessage("§cUsage: /herosteal admin giveLives <player> <amount>");
                return true;
            }

            Player target = Bukkit.getPlayer(args[2]);
            if (target == null) {
                sender.sendMessage("§cPlayer not found!");
                return true;
            }

            try {
                int amount = Integer.parseInt(args[3]);
                lifeManager.addLives(target.getUniqueId(), amount);
                sender.sendMessage("§aGave " + amount + " lives to " + target.getName());
                target.sendMessage("§aYou received " + amount + " lives!");
            } catch (NumberFormatException e) {
                sender.sendMessage("§cInvalid amount!");
            }

            return true;
        }

        // /herosteal admin giveToken <player> <token_id>
        // This gives ownership and auto-activates the token
        if (adminSubCmd.equals("givetoken")) {
            if (args.length < 4) {
                sender.sendMessage("§cUsage: /herosteal admin giveToken <player> <token_id>");
                return true;
            }

            Player target = Bukkit.getPlayer(args[2]);
            if (target == null) {
                sender.sendMessage("§cPlayer not found!");
                return true;
            }

            String tokenId = args[3];

            // Check if token exists
            if (tokenManager.getToken(tokenId) == null) {
                sender.sendMessage("§cInvalid token ID: " + tokenId);
                sender.sendMessage("§7Available tokens: gojo, naruto, sukuna, goku, luffy");
                return true;
            }

            // Give ownership
            tokenManager.giveToken(target.getUniqueId(), tokenId, "admin");

            // Auto-activate the token
            tokenManager.activateToken(target.getUniqueId(), tokenId);

            sender.sendMessage("§aGave and activated token '" + tokenId + "' for " + target.getName());
            target.sendMessage("§aYour token has been activated! Use /herosteal abilities to see your powers.");

            return true;
        }

        // /herosteal admin giveTokenItem <player> <token_id>
        // This gives a physical token item (not ownership)
        if (adminSubCmd.equals("givetokenitem")) {
            if (args.length < 4) {
                sender.sendMessage("§cUsage: /herosteal admin giveTokenItem <player> <token_id>");
                return true;
            }

            Player target = Bukkit.getPlayer(args[2]);
            if (target == null) {
                sender.sendMessage("§cPlayer not found!");
                return true;
            }

            String tokenId = args[3];

            // Check if token exists
            if (tokenManager.getToken(tokenId) == null) {
                sender.sendMessage("§cInvalid token ID: " + tokenId);
                sender.sendMessage("§7Available tokens: gojo, naruto, sukuna, goku, luffy");
                return true;
            }

            // Get token item
            org.bukkit.inventory.ItemStack tokenItem = tokenManager.getTokenItem(tokenId);
            if (tokenItem == null) {
                sender.sendMessage("§cFailed to create token item!");
                return true;
            }

            // Give item to player
            if (target.getInventory().firstEmpty() == -1) {
                sender.sendMessage("§cPlayer's inventory is full!");
                return true;
            }

            target.getInventory().addItem(tokenItem);
            sender.sendMessage("§aGave token item '" + tokenId + "' to " + target.getName());
            target.sendMessage("§aYou received a Hero Token! Right-click to activate it.");

            return true;
        }

        // /herosteal admin setChapter <chapter_id>
        if (adminSubCmd.equals("setchapter")) {
            if (args.length < 3) {
                sender.sendMessage("§cUsage: /herosteal admin setChapter <chapter_id>");
                return true;
            }

            String chapterId = args[2];
            if (storyManager.setChapter(chapterId)) {
                sender.sendMessage("§aChapter changed to: " + chapterId);
            } else {
                sender.sendMessage("§cChapter not found: " + chapterId);
            }

            return true;
        }

        return false;
    }

    /**
     * Start a task to track survival time for all online players
     */
    private void startSurvivalTimeTracker() {
        new BukkitRunnable() {
            @Override
            public void run() {
                for (Player player : Bukkit.getOnlinePlayers()) {
                    if (!lifeManager.isSoulLocked(player.getUniqueId())) {
                        abilityManager.updateSurvivalTime(player.getUniqueId(), 60); // 60 seconds
                    }
                }
            }
        }.runTaskTimer(this, 20L * 60, 20L * 60); // Every minute
    }

    // Getters for managers (for use by other classes)
    public DataManager getDataManager() {
        return dataManager;
    }

    public LifeManager getLifeManager() {
        return lifeManager;
    }

    public TokenManager getTokenManager() {
        return tokenManager;
    }

    public AbilityManager getAbilityManager() {
        return abilityManager;
    }

    public StoryManager getStoryManager() {
        return storyManager;
    }

    public SkinManager getSkinManager() {
        return skinManager;
    }

    public BossManager getBossManager() {
        return bossManager;
    }

    public DungeonManager getDungeonManager() {
        return dungeonManager;
    }
}
