package dev.cryna.bounty;

import me.clip.placeholderapi.expansion.PlaceholderExpansion;
import org.bukkit.OfflinePlayer;

public final class BountyExpansion extends PlaceholderExpansion {
    private final CrynaBounty plugin;
    public BountyExpansion(CrynaBounty plugin) { this.plugin = plugin; }
    @Override public String getIdentifier() { return "crynabounty"; }
    @Override public String getAuthor() { return "CrynaDev"; }
    @Override public String getVersion() { return plugin.getDescription().getVersion(); }
    @Override public boolean persist() { return true; }

    @Override
    public String onRequest(OfflinePlayer player, String params) {
        if (params.equalsIgnoreCase("amount")) {
            if (player == null) return "0";
            BountyStorage.Bounty bounty = plugin.storage().get(player.getUniqueId());
            return bounty == null ? "0" : String.format(java.util.Locale.US, "%.2f", bounty.amount());
        }
        if (params.equalsIgnoreCase("target")) {
            if (player == null) return "";
            BountyStorage.Bounty bounty = plugin.storage().get(player.getUniqueId());
            return bounty == null ? "" : bounty.targetName();
        }
        if (params.equalsIgnoreCase("count")) return String.valueOf(plugin.storage().all().size());
        if (params.equalsIgnoreCase("top_name")) {
            var all = plugin.storage().all();
            return all.isEmpty() ? "" : all.get(0).targetName();
        }
        if (params.equalsIgnoreCase("top_amount")) {
            var all = plugin.storage().all();
            return all.isEmpty() ? "0" : String.format(java.util.Locale.US, "%.2f", all.get(0).amount());
        }
        return null;
    }
}
