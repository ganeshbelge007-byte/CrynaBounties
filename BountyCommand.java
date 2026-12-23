package dev.cryna.bounty;

import net.milkbowl.vault.economy.Economy;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.command.*;
import org.bukkit.entity.Player;

import java.util.*;

public final class BountyCommand implements CommandExecutor, TabCompleter {
    private final CrynaBounty plugin;
    public BountyCommand(CrynaBounty plugin) { this.plugin = plugin; }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (args.length == 0 || args[0].equalsIgnoreCase("menu")) {
            if (!(sender instanceof Player p)) { plugin.messages().send(sender, "players-only"); return true; }
            if (!p.hasPermission("crynabounty.use")) { plugin.messages().send(p, "no-permission"); return true; }
            plugin.menus().openBoard(p, 0); return true;
        }
        String sub = args[0].toLowerCase(Locale.ROOT);
        if (sub.equals("help")) { plugin.messages().send(sender, "help"); return true; }
        if (sub.equals("add")) {
            if (!(sender instanceof Player p)) { plugin.messages().send(sender, "players-only"); return true; }
            if (!p.hasPermission("crynabounty.place")) { plugin.messages().send(p, "no-permission"); return true; }
            if (args.length != 3) { plugin.messages().send(p, "usage"); return true; }
            OfflinePlayer target = Bukkit.getOfflinePlayer(args[1]);
            if (target.getName() == null) { plugin.messages().send(p, "player-not-found"); return true; }
            Double amount = parse(args[2]);
            if (amount == null) { plugin.messages().send(p, "invalid-amount"); return true; }
            if (!validate(p, target, amount)) return true;
            plugin.menus().openConfirm(p, target.getUniqueId(), target.getName(), amount);
            return true;
        }
        if (sub.equals("set") || sub.equals("remove") || sub.equals("admin") || sub.equals("reload")) {
            if (!sender.hasPermission("crynabounty.admin")) { plugin.messages().send(sender, "no-permission"); return true; }
            if (sub.equals("admin")) {
                if (sender instanceof Player p) plugin.menus().openAdmin(p); else plugin.messages().send(sender, "players-only");
                return true;
            }
            if (sub.equals("reload")) { plugin.reloadPlugin(); plugin.messages().send(sender, "reload"); return true; }
            if (sub.equals("set") && args.length == 3) {
                OfflinePlayer target = Bukkit.getOfflinePlayer(args[1]); Double amount = parse(args[2]);
                if (target.getName() == null) { plugin.messages().send(sender, "player-not-found"); return true; }
                if (amount == null || amount <= 0) { plugin.messages().send(sender, "invalid-amount"); return true; }
                plugin.storage().set(target.getUniqueId(), target.getName(), amount,
                    sender instanceof Player p ? p.getUniqueId() : null, sender.getName());
                plugin.messages().send(sender, "bounty-updated", "target", target.getName(), "amount", plugin.menus().money(amount));
                Player online = target.getPlayer();
                if (online != null) plugin.messages().title(online, "titles.received", "amount", plugin.menus().money(amount), "target", target.getName());
                return true;
            }
            if (sub.equals("remove") && args.length == 2) {
                OfflinePlayer target = Bukkit.getOfflinePlayer(args[1]);
                if (target.getName() == null) { plugin.messages().send(sender, "player-not-found"); return true; }
                if (plugin.storage().remove(target.getUniqueId(), target.getName(), sender.getName()))
                    plugin.messages().send(sender, "bounty-removed", "target", target.getName());
                else plugin.messages().send(sender, "no-bounty");
                return true;
            }
            plugin.messages().send(sender, "usage"); return true;
        }
        if (sub.equals("top")) {
            List<BountyStorage.Bounty> all = plugin.storage().all();
            if (all.isEmpty()) { plugin.messages().send(sender, "top-empty"); return true; }
            sender.sendMessage(plugin.messages().component("<gold><bold>Top Bounties</bold>"));
            int rank = 1;
            for (BountyStorage.Bounty b : all.subList(0, Math.min(10, all.size())))
                sender.sendMessage(plugin.messages().component("<yellow>" + rank++ + ". <white>" + b.targetName() + " <gray>- <green>" + plugin.menus().money(b.amount())));
            return true;
        }
        if (sub.equals("history")) {
            if (sender instanceof Player p) plugin.menus().openHistory(p);
            else for (BountyStorage.History h : plugin.storage().history(10))
                sender.sendMessage(h.action() + " " + h.targetName() + " " + h.amount() + " by " + h.actorName());
            return true;
        }
        if (sub.equals("search") && args.length == 2) {
            String q = args[1].toLowerCase(Locale.ROOT);
            List<BountyStorage.Bounty> matches = plugin.storage().all().stream()
                .filter(b -> b.targetName().toLowerCase(Locale.ROOT).contains(q)).toList();
            if (matches.isEmpty()) sender.sendMessage(plugin.messages().component("<gray>No matching bounties."));
            else for (BountyStorage.Bounty b : matches) sender.sendMessage(plugin.messages().component("<yellow>" + b.targetName() + " <gray>- <green>" + plugin.menus().money(b.amount())));
            return true;
        }
        if (sub.equals("sort")) {
            if (sender instanceof Player p) plugin.menus().openBoard(p, 0);
            return true;
        }
        plugin.messages().send(sender, "help");
        return true;
    }

    private boolean validate(Player p, OfflinePlayer target, double amount) {
        if (plugin.getConfig().getBoolean("settings.prevent-self-bounty", true) && target.getUniqueId().equals(p.getUniqueId())) {
            plugin.messages().send(p, "self"); return false;
        }
        double min = plugin.getConfig().getDouble("settings.minimum-bounty", 10);
        double max = plugin.getConfig().getDouble("settings.maximum-bounty", 1000000);
        if (amount < min) { plugin.messages().send(p, "minimum", "amount", plugin.menus().money(min)); return false; }
        if (amount > max) { plugin.messages().send(p, "maximum", "amount", plugin.menus().money(max)); return false; }
        if (plugin.economy() == null) { plugin.messages().send(p, "economy-missing"); return false; }
        if (!plugin.economy().has(p, amount)) { plugin.messages().send(p, "not-enough-money"); return false; }
        return true;
    }

    static void placeFromMenu(CrynaBounty plugin, Player player, UUID targetId, double amount) {
        if (targetId == null) return;
        OfflinePlayer target = Bukkit.getOfflinePlayer(targetId);
        if (target.getName() == null || plugin.economy() == null) { plugin.messages().send(player, "player-not-found"); return; }
        if (plugin.getConfig().getBoolean("settings.prevent-self-bounty", true) && targetId.equals(player.getUniqueId())) {
            plugin.messages().send(player, "self"); return;
        }
        if (!plugin.economy().has(player, amount)) { plugin.messages().send(player, "not-enough-money"); return; }
        Economy economy = plugin.economy();
        economy.withdrawPlayer(player, amount);
        plugin.storage().add(targetId, target.getName(), amount, player.getUniqueId(), player.getName());
        plugin.messages().send(player, "bounty-added", "amount", plugin.menus().money(amount), "target", target.getName());
        plugin.messages().title(player, "titles.placed", "amount", plugin.menus().money(amount), "target", target.getName());
        if (target.getPlayer() != null) plugin.messages().title(target.getPlayer(), "titles.received",
            "amount", plugin.menus().money(amount), "target", target.getName());
        if (plugin.getConfig().getBoolean("sounds.enabled", true)) {
            try { player.playSound(player.getLocation(), org.bukkit.Sound.valueOf(plugin.getConfig().getString("sounds.placed", "ENTITY_EXPERIENCE_ORB_PICKUP")), 1f, 1f); }
            catch (IllegalArgumentException ignored) {}
        }
    }

    private Double parse(String input) {
        try { double d = Double.parseDouble(input); return Double.isFinite(d) && d > 0 ? d : null; }
        catch (NumberFormatException ex) { return null; }
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (args.length == 1) return Arrays.asList("menu", "add", "top", "history", "search", "sort", "set", "remove", "admin", "reload", "help")
            .stream().filter(s -> s.startsWith(args[0].toLowerCase(Locale.ROOT))).toList();
        if (args.length == 2 && (args[0].equalsIgnoreCase("add") || args[0].equalsIgnoreCase("set") || args[0].equalsIgnoreCase("remove")))
            return Bukkit.getOnlinePlayers().stream().map(Player::getName).filter(n -> n.toLowerCase(Locale.ROOT).startsWith(args[1].toLowerCase(Locale.ROOT))).toList();
        return Collections.emptyList();
    }
}
