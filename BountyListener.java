package dev.cryna.bounty;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.PlayerDeathEvent;

public final class BountyListener implements Listener {
    private final CrynaBounty plugin;
    public BountyListener(CrynaBounty plugin) { this.plugin = plugin; }

    @EventHandler
    public void onDeath(PlayerDeathEvent event) {
        if (!plugin.getConfig().getBoolean("settings.claim-on-player-kill", true)) return;
        Player target = event.getEntity();
        Player killer = target.getKiller();
        if (killer == null || killer.getUniqueId().equals(target.getUniqueId())) return;
        if (plugin.economy() == null) {
            plugin.getLogger().warning("A bounty target was killed, but Vault economy is unavailable; bounty was left active.");
            return;
        }
        BountyStorage.Bounty bounty = plugin.storage().claim(target.getUniqueId(), killer.getName());
        if (bounty == null) return;
        if (plugin.economy() != null) plugin.economy().depositPlayer(killer, bounty.amount());
        plugin.messages().send(killer, "bounty-claimed", "amount", plugin.menus().money(bounty.amount()), "target", target.getName());
        plugin.messages().send(target, "target-killed", "killer", killer.getName());
        if (plugin.getConfig().getBoolean("sounds.enabled", true)) {
            try { killer.playSound(killer.getLocation(), org.bukkit.Sound.valueOf(plugin.getConfig().getString("sounds.claimed", "ENTITY_PLAYER_LEVELUP")), 1f, 1f); }
            catch (IllegalArgumentException ignored) {}
        }
    }
}
