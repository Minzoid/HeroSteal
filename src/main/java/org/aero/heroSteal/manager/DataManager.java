package org.aero.heroSteal.manager;

import org.aero.heroSteal.HeroSteal;
import org.aero.heroSteal.model.PlayerData;
import org.aero.heroSteal.model.PlayerData.AbilityProgress;
import org.aero.heroSteal.model.PlayerData.OwnedToken;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.io.IOException;
import java.sql.*;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Manages all persistent data storage using SQLite
 */
public class DataManager {

    private final HeroSteal plugin;
    private final File serverDataFile;
    private final Map<UUID, PlayerData> cache;

    private Connection connection;
    private final String dbUrl;

    public DataManager(HeroSteal plugin) {
        this.plugin = plugin;
        this.cache = new ConcurrentHashMap<>();

        // Setup SQLite file
        File dbFile = new File(plugin.getDataFolder(), "database.db");
        this.dbUrl = "jdbc:sqlite:" + dbFile.getAbsolutePath();

        // Initialize Database
        initializeDatabase();

        this.serverDataFile = new File(plugin.getDataFolder(), "serverdata.yml");
        if (!serverDataFile.exists()) {
            try {
                serverDataFile.createNewFile();
                // Initialize with default chapter
                FileConfiguration config = YamlConfiguration.loadConfiguration(serverDataFile);
                config.set("current-chapter", "chapter1");
                config.set("chapter-history", new ArrayList<>());
                config.save(serverDataFile);
            } catch (IOException e) {
                plugin.getLogger().severe("Failed to create serverdata.yml: " + e.getMessage());
            }
        }

        plugin.getLogger().info("DataManager initialized with SQLite storage");
    }

    private void initializeDatabase() {
        try {
            // Ensure connection works and create tables
            try (Connection conn = getConnection();
                    Statement stmt = conn.createStatement()) {

                // Create players table
                stmt.execute("CREATE TABLE IF NOT EXISTS players (" +
                        "uuid VARCHAR(36) PRIMARY KEY, " +
                        "name VARCHAR(16), " +
                        "lives INTEGER DEFAULT 10, " +
                        "soul_locked BOOLEAN DEFAULT 0, " +
                        "first_join BIGINT, " +
                        "last_seen BIGINT, " +
                        "active_token VARCHAR(64), " +
                        "owned_tokens TEXT, " + // JSON string
                        "ability_progress TEXT, " + // JSON string
                        "stats_kills INTEGER DEFAULT 0, " +
                        "stats_deaths INTEGER DEFAULT 0, " +
                        "stats_survival_time BIGINT DEFAULT 0, " +
                        "stats_tokens_obtained INTEGER DEFAULT 0" +
                        ")");
            }
        } catch (SQLException e) {
            plugin.getLogger().severe("Failed to initialize SQLite database: " + e.getMessage());
            e.printStackTrace();
        }
    }

    private Connection getConnection() throws SQLException {
        if (connection == null || connection.isClosed()) {
            connection = DriverManager.getConnection(dbUrl);
        }
        return connection;
    }

    /**
     * Get player data from cache or load from database
     */
    public PlayerData getPlayerData(UUID uuid) {
        return cache.computeIfAbsent(uuid, this::loadPlayerData);
    }

    /**
     * Load player data from SQLite
     */
    private PlayerData loadPlayerData(UUID uuid) {
        String query = "SELECT * FROM players WHERE uuid = ?";

        try (Connection conn = getConnection();
                PreparedStatement ps = conn.prepareStatement(query)) {

            ps.setString(1, uuid.toString());
            ResultSet rs = ps.executeQuery();

            if (rs.next()) {
                PlayerData data = new PlayerData(uuid, rs.getString("name"));
                data.setLives(rs.getInt("lives"));
                data.setSoulLocked(rs.getBoolean("soul_locked"));
                data.setFirstJoin(rs.getLong("first_join"));
                data.setLastSeen(rs.getLong("last_seen"));
                data.setActiveToken(rs.getString("active_token"));

                // Parse JSON/String data for tokens and abilities
                parseOwnedTokens(data, rs.getString("owned_tokens"));
                parseAbilityProgress(data, rs.getString("ability_progress"));

                // Stats
                data.setTotalKills(rs.getInt("stats_kills"));
                data.setTotalDeaths(rs.getInt("stats_deaths"));
                data.setTotalSurvivalTime(rs.getLong("stats_survival_time"));
                data.setTokensObtained(rs.getInt("stats_tokens_obtained"));

                return data;
            } else {
                // New player
                PlayerData data = new PlayerData(uuid, "Unknown");
                data.setFirstJoin(0); // Will be set on first join logic
                return data;
            }

        } catch (SQLException e) {
            plugin.getLogger().severe("Failed to load player data from DB for " + uuid + ": " + e.getMessage());
            e.printStackTrace();
            return new PlayerData(uuid, "Unknown");
        }
    }

    /**
     * Save player data to SQLite (async)
     */
    public void savePlayerData(UUID uuid, PlayerData data) {
        plugin.getServer().getScheduler().runTaskAsynchronously(plugin, () -> savePlayerDataSync(uuid, data));
    }

    /**
     * Save player data synchronously
     */
    private void savePlayerDataSync(UUID uuid, PlayerData data) {
        String query = "INSERT OR REPLACE INTO players (" +
                "uuid, name, lives, soul_locked, first_join, last_seen, active_token, " +
                "owned_tokens, ability_progress, stats_kills, stats_deaths, stats_survival_time, stats_tokens_obtained"
                +
                ") VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";

        try (Connection conn = getConnection();
                PreparedStatement ps = conn.prepareStatement(query)) {

            ps.setString(1, uuid.toString());
            ps.setString(2, data.getName());
            ps.setInt(3, data.getLives());
            ps.setBoolean(4, data.isSoulLocked());
            ps.setLong(5, data.getFirstJoin());
            ps.setLong(6, data.getLastSeen());
            ps.setString(7, data.getActiveToken());
            ps.setString(8, serializeOwnedTokens(data));
            ps.setString(9, serializeAbilityProgress(data));
            ps.setInt(10, data.getTotalKills());
            ps.setInt(11, data.getTotalDeaths());
            ps.setLong(12, data.getTotalSurvivalTime());
            ps.setInt(13, data.getTokensObtained());

            ps.executeUpdate();

        } catch (SQLException e) {
            plugin.getLogger().severe("Failed to save player data to DB for " + uuid + ": " + e.getMessage());
            e.printStackTrace();
        }
    }

    // Helper to serialize owned tokens to simple CSV-like format or JSON
    // Format: id:date:from|id:date:from
    private String serializeOwnedTokens(PlayerData data) {
        StringBuilder sb = new StringBuilder();
        for (OwnedToken token : data.getOwnedTokens()) {
            if (sb.length() > 0)
                sb.append("|");
            sb.append(token.getTokenId()).append(":")
                    .append(token.getObtainedDate()).append(":")
                    .append(token.getObtainedFrom());
        }
        return sb.toString();
    }

    private void parseOwnedTokens(PlayerData data, String raw) {
        if (raw == null || raw.isEmpty())
            return;
        String[] parts = raw.split("\\|");
        for (String part : parts) {
            String[] fields = part.split(":");
            if (fields.length >= 3) {
                String id = fields[0];
                long date = Long.parseLong(fields[1]);
                String from = fields[2];
                data.addToken(new OwnedToken(id, date, from));
            }
        }
    }

    // Helper for Ability Progress
    // Format: id:tier:date:kills:time|...
    private String serializeAbilityProgress(PlayerData data) {
        StringBuilder sb = new StringBuilder();
        for (Map.Entry<String, AbilityProgress> entry : data.getAbilityProgress().entrySet()) {
            if (sb.length() > 0)
                sb.append("|");
            AbilityProgress p = entry.getValue();
            sb.append(entry.getKey()).append(":")
                    .append(p.getTier()).append(":")
                    .append(p.getUnlockDate()).append(":")
                    .append(p.getKillsWhileActive()).append(":")
                    .append(p.getSurvivalTime());
        }
        return sb.toString();
    }

    private void parseAbilityProgress(PlayerData data, String raw) {
        if (raw == null || raw.isEmpty())
            return;
        String[] parts = raw.split("\\|");
        for (String part : parts) {
            String[] fields = part.split(":");
            if (fields.length >= 5) {
                String id = fields[0];
                AbilityProgress p = new AbilityProgress();
                p.setTier(Integer.parseInt(fields[1]));
                p.setUnlockDate(Long.parseLong(fields[2]));
                p.setKillsWhileActive(Integer.parseInt(fields[3]));
                p.setSurvivalTime(Long.parseLong(fields[4]));
                data.setAbilityProgress(id, p);
            }
        }
    }

    /**
     * Save all cached player data
     */
    public void saveAll() {
        for (Map.Entry<UUID, PlayerData> entry : cache.entrySet()) {
            savePlayerDataSync(entry.getKey(), entry.getValue());
        }
        plugin.getLogger().info("Saved " + cache.size() + " players to database");

        // Close connection on shutdown
        try {
            if (connection != null && !connection.isClosed()) {
                connection.close();
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    /**
     * Remove player from cache (call on logout)
     */
    public void unloadPlayer(UUID uuid) {
        PlayerData data = cache.remove(uuid);
        if (data != null) {
            savePlayerDataSync(uuid, data);
        }
    }

    /**
     * Create backup of all player data
     */
    public void createBackup() {
        // With SQLite, backup is just copying the .db file
        File dbFile = new File(plugin.getDataFolder(), "database.db");
        if (!dbFile.exists())
            return;

        File backupFolder = new File(plugin.getDataFolder(), "backups");
        if (!backupFolder.exists())
            backupFolder.mkdirs();

        String timestamp = new java.text.SimpleDateFormat("yyyy-MM-dd_HH-mm-ss").format(new java.util.Date());
        File target = new File(backupFolder, "database_backup_" + timestamp + ".db");

        try {
            java.nio.file.Files.copy(dbFile.toPath(), target.toPath(),
                    java.nio.file.StandardCopyOption.REPLACE_EXISTING);
            plugin.getLogger().info("Database backup created: " + target.getName());
        } catch (IOException e) {
            plugin.getLogger().warning("Failed to backup database: " + e.getMessage());
        }
    }

    /**
     * Get current chapter
     */
    public String getCurrentChapter() {
        try {
            FileConfiguration config = YamlConfiguration.loadConfiguration(serverDataFile);
            return config.getString("current-chapter", "chapter1");
        } catch (Exception e) {
            plugin.getLogger().warning("Failed to load current chapter: " + e.getMessage());
            return "chapter1";
        }
    }

    /**
     * Set current chapter
     */
    public void setCurrentChapter(String chapter) {
        try {
            FileConfiguration config = YamlConfiguration.loadConfiguration(serverDataFile);
            config.set("current-chapter", chapter);

            // Add to history
            List<Map<String, Object>> history = (List<Map<String, Object>>) config.getList("chapter-history",
                    new ArrayList<>());
            Map<String, Object> entry = new HashMap<>();
            entry.put("chapter", chapter);
            entry.put("start-date", System.currentTimeMillis());
            history.add(entry);
            config.set("chapter-history", history);

            config.save(serverDataFile);
            plugin.getLogger().info("Chapter changed to: " + chapter);
        } catch (Exception e) {
            plugin.getLogger().severe("Failed to set current chapter: " + e.getMessage());
            e.printStackTrace();
        }
    }
}
