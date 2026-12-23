package dev.cryna.bounty;

import java.io.File;
import java.sql.*;
import java.util.*;

public final class BountyStorage {
    public record Bounty(UUID target, String targetName, double amount, UUID lastSetter, long createdAt) {}
    public record History(String action, String targetName, String actorName, double amount, long createdAt) {}
    private final CrynaBounty plugin;
    private Connection connection;

    public BountyStorage(CrynaBounty plugin) { this.plugin = plugin; }

    public boolean open() {
        try {
            File file = new File(plugin.getDataFolder(), "bounties.db");
            if (!plugin.getDataFolder().exists()) plugin.getDataFolder().mkdirs();
            connection = DriverManager.getConnection("jdbc:sqlite:" + file.getAbsolutePath());
            try (Statement st = connection.createStatement()) {
                st.executeUpdate("CREATE TABLE IF NOT EXISTS bounties (target_uuid TEXT PRIMARY KEY, target_name TEXT NOT NULL, amount REAL NOT NULL, last_setter TEXT, created_at INTEGER NOT NULL)");
                st.executeUpdate("CREATE TABLE IF NOT EXISTS bounty_history (id INTEGER PRIMARY KEY AUTOINCREMENT, action TEXT NOT NULL, target_name TEXT NOT NULL, actor_name TEXT NOT NULL, amount REAL NOT NULL, created_at INTEGER NOT NULL)");
            }
            return true;
        } catch (SQLException ex) {
            plugin.getLogger().severe("SQLite error: " + ex.getMessage());
            return false;
        }
    }

    public synchronized Bounty get(UUID target) {
        try (PreparedStatement ps = connection.prepareStatement("SELECT * FROM bounties WHERE target_uuid=?")) {
            ps.setString(1, target.toString());
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) return null;
                String setter = rs.getString("last_setter");
                return new Bounty(target, rs.getString("target_name"), rs.getDouble("amount"),
                    setter == null ? null : UUID.fromString(setter), rs.getLong("created_at"));
            }
        } catch (SQLException ex) { plugin.getLogger().warning(ex.getMessage()); return null; }
    }

    public synchronized void add(UUID target, String name, double amount, UUID setter, String actor) {
        Bounty old = get(target);
        double total = amount + (old == null ? 0 : old.amount());
        long created = old == null ? System.currentTimeMillis() : old.createdAt();
        try (PreparedStatement ps = connection.prepareStatement(
            "INSERT INTO bounties(target_uuid,target_name,amount,last_setter,created_at) VALUES(?,?,?,?,?) " +
            "ON CONFLICT(target_uuid) DO UPDATE SET target_name=excluded.target_name, amount=excluded.amount, last_setter=excluded.last_setter")) {
            ps.setString(1, target.toString()); ps.setString(2, name); ps.setDouble(3, total);
            ps.setString(4, setter == null ? null : setter.toString()); ps.setLong(5, created); ps.executeUpdate();
            history("ADD", name, actor, amount);
        } catch (SQLException ex) { plugin.getLogger().warning(ex.getMessage()); }
    }

    public synchronized void set(UUID target, String name, double amount, UUID setter, String actor) {
        try (PreparedStatement ps = connection.prepareStatement(
            "INSERT INTO bounties(target_uuid,target_name,amount,last_setter,created_at) VALUES(?,?,?,?,?) " +
            "ON CONFLICT(target_uuid) DO UPDATE SET target_name=excluded.target_name, amount=excluded.amount, last_setter=excluded.last_setter, created_at=excluded.created_at")) {
            ps.setString(1, target.toString()); ps.setString(2, name); ps.setDouble(3, amount);
            ps.setString(4, setter == null ? null : setter.toString()); ps.setLong(5, System.currentTimeMillis()); ps.executeUpdate();
            history("SET", name, actor, amount);
        } catch (SQLException ex) { plugin.getLogger().warning(ex.getMessage()); }
    }

    public synchronized boolean remove(UUID target, String name, String actor) {
        Bounty old = get(target);
        if (old == null) return false;
        try (PreparedStatement ps = connection.prepareStatement("DELETE FROM bounties WHERE target_uuid=?")) {
            ps.setString(1, target.toString()); ps.executeUpdate(); history("REMOVE", name, actor, old.amount()); return true;
        } catch (SQLException ex) { plugin.getLogger().warning(ex.getMessage()); return false; }
    }

    public synchronized Bounty claim(UUID target, String actor) {
        Bounty old = get(target);
        if (old == null) return null;
        try (PreparedStatement ps = connection.prepareStatement("DELETE FROM bounties WHERE target_uuid=?")) {
            ps.setString(1, target.toString()); ps.executeUpdate(); history("CLAIM", old.targetName(), actor, old.amount()); return old;
        } catch (SQLException ex) { plugin.getLogger().warning(ex.getMessage()); return null; }
    }

    public synchronized List<Bounty> all() {
        List<Bounty> list = new ArrayList<>();
        try (PreparedStatement ps = connection.prepareStatement("SELECT * FROM bounties ORDER BY amount DESC");
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) list.add(new Bounty(UUID.fromString(rs.getString("target_uuid")),
                rs.getString("target_name"), rs.getDouble("amount"),
                rs.getString("last_setter") == null ? null : UUID.fromString(rs.getString("last_setter")),
                rs.getLong("created_at")));
        } catch (SQLException ex) { plugin.getLogger().warning(ex.getMessage()); }
        return list;
    }

    public synchronized List<History> history(int limit) {
        List<History> list = new ArrayList<>();
        try (PreparedStatement ps = connection.prepareStatement("SELECT * FROM bounty_history ORDER BY id DESC LIMIT ?")) {
            ps.setInt(1, limit);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) list.add(new History(rs.getString("action"), rs.getString("target_name"),
                    rs.getString("actor_name"), rs.getDouble("amount"), rs.getLong("created_at")));
            }
        } catch (SQLException ex) { plugin.getLogger().warning(ex.getMessage()); }
        return list;
    }

    private void history(String action, String target, String actor, double amount) {
        try (PreparedStatement ps = connection.prepareStatement(
            "INSERT INTO bounty_history(action,target_name,actor_name,amount,created_at) VALUES(?,?,?,?,?)")) {
            ps.setString(1, action); ps.setString(2, target); ps.setString(3, actor);
            ps.setDouble(4, amount); ps.setLong(5, System.currentTimeMillis()); ps.executeUpdate();
        } catch (SQLException ex) { plugin.getLogger().warning(ex.getMessage()); }
    }

    public void close() {
        try { if (connection != null && !connection.isClosed()) connection.close(); }
        catch (SQLException ex) { plugin.getLogger().warning(ex.getMessage()); }
    }
}
