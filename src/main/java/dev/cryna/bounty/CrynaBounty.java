package dev.cryna.bounty;

import net.milkbowl.vault.economy.Economy;
import org.bukkit.Bukkit;
import org.bukkit.plugin.RegisteredServiceProvider;
import org.bukkit.plugin.java.JavaPlugin;

public final class CrynaBounty extends JavaPlugin {
    private BountyStorage storage;
    private Economy economy;
    private BountyMenus menus;
    private MessageService messages;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        messages = new MessageService(this);
        storage = new BountyStorage(this);
        if (!storage.open()) {
            getLogger().severe("Could not open SQLite database. Disabling CrynaBounty.");
            Bukkit.getPluginManager().disablePlugin(this);
            return;
        }
        setupEconomy();
        menus = new BountyMenus(this);
        BountyCommand command = new BountyCommand(this);
        getCommand("bounty").setExecutor(command);
        getCommand("bounty").setTabCompleter(command);
        Bukkit.getPluginManager().registerEvents(menus, this);
        Bukkit.getPluginManager().registerEvents(new BountyListener(this), this);

        if (Bukkit.getPluginManager().getPlugin("PlaceholderAPI") != null) {
            new BountyExpansion(this).register();
            getLogger().info("PlaceholderAPI hooked.");
        }
        getLogger().info("CrynaBounty enabled. Economy: " + (economy != null ? "Vault" : "not hooked"));
    }

    private void setupEconomy() {
        if (Bukkit.getPluginManager().getPlugin("Vault") == null) return;
        RegisteredServiceProvider<Economy> rsp = getServer().getServicesManager().getRegistration(Economy.class);
        if (rsp != null) economy = rsp.getProvider();
    }

    @Override
    public void onDisable() {
        if (storage != null) storage.close();
    }

    public void reloadPlugin() {
        reloadConfig();
        messages = new MessageService(this);
        setupEconomy();
    }

    public BountyStorage storage() { return storage; }
    public Economy economy() { return economy; }
    public BountyMenus menus() { return menus; }
    public MessageService messages() { return messages; }
}
