package dev.cryna.bounty;

import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.OfflinePlayer;
import org.bukkit.entity.Player;
import org.bukkit.event.*;
import org.bukkit.event.inventory.*;
import org.bukkit.inventory.*;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.SkullMeta;

import java.util.*;

public final class BountyMenus implements Listener {
    private final CrynaBounty plugin;
    public BountyMenus(CrynaBounty plugin) { this.plugin = plugin; }

    private ItemStack item(Material material, String name, String... lore) {
        ItemStack stack = new ItemStack(material);
        ItemMeta meta = stack.getItemMeta();
        meta.displayName(plugin.messages().component(name));
        List<Component> lines = new ArrayList<>();
        for (String line : lore) lines.add(plugin.messages().component(line));
        meta.lore(lines); stack.setItemMeta(meta); return stack;
    }

    public void openBoard(Player player, int page) {
        int size = plugin.getConfig().getInt("menus.bounty.size", 54);
        MenuHolder holder = new MenuHolder(MenuHolder.Type.BOARD, null, 0, page);
        Inventory inv = Bukkit.createInventory(holder, size, plugin.messages().component(plugin.messages().raw("menus.bounty.title")));
        holder.inventory(inv);
        Material filler = Material.matchMaterial(plugin.getConfig().getString("menus.bounty.filler", "BLACK_STAINED_GLASS_PANE"));
        if (filler == null) filler = Material.BLACK_STAINED_GLASS_PANE;
        ItemStack pane = item(filler, "<dark_gray> ");
        for (int i = 0; i < size; i++) inv.setItem(i, pane);
        List<BountyStorage.Bounty> all = plugin.storage().all();
        int start = page * 28;
        for (int i = start; i < Math.min(start + 28, all.size()); i++) {
            BountyStorage.Bounty b = all.get(i);
            ItemStack head = new ItemStack(Material.PLAYER_HEAD);
            SkullMeta meta = (SkullMeta) head.getItemMeta();
            OfflinePlayer target = Bukkit.getOfflinePlayer(b.target());
            meta.setOwningPlayer(target);
            meta.displayName(plugin.messages().component("<gold><bold>" + b.targetName() + "</bold>"));
            meta.lore(List.of(
                plugin.messages().component("<gray>Bounty: <green>" + money(b.amount())),
                plugin.messages().component("<yellow>Click to view bounty details"),
                plugin.messages().component("<dark_gray>Target UUID: " + b.target())
            ));
            head.setItemMeta(meta);
            int slot = 10 + (i - start) + ((i - start) / 7) * 2;
            if (slot < size - 9) inv.setItem(slot, head);
        }
        inv.setItem(plugin.getConfig().getInt("menus.bounty.previous-slot", 45),
            item(Material.ARROW, "<yellow>Previous page"));
        inv.setItem(plugin.getConfig().getInt("menus.bounty.next-slot", 53),
            item(Material.ARROW, "<yellow>Next page"));
        inv.setItem(plugin.getConfig().getInt("menus.bounty.info-slot", 49),
            item(Material.BOOK, "<aqua>Bounty Board", "<gray>Active targets: <white>" + all.size(),
                "<gray>Use <yellow>/bounty add <player> <amount>"));
        player.openInventory(inv);
    }

    public void openConfirm(Player player, UUID target, String name, double amount) {
        MenuHolder holder = new MenuHolder(MenuHolder.Type.CONFIRM, target, amount, 0);
        Inventory inv = Bukkit.createInventory(holder, 27,
            plugin.messages().component(plugin.messages().raw("menus.confirm.title")));
        holder.inventory(inv);
        for (int i = 0; i < 27; i++) inv.setItem(i, item(Material.GRAY_STAINED_GLASS_PANE, "<dark_gray> "));
        inv.setItem(13, item(Material.WRITABLE_BOOK, "<gold><bold>Confirm Bounty",
            "<gray>Target: <yellow>" + name, "<gray>Amount: <green>" + money(amount)));
        inv.setItem(plugin.getConfig().getInt("menus.confirm.confirm-slot", 11),
            item(Material.LIME_CONCRETE, "<green><bold>CONFIRM", "<gray>Place this bounty"));
        inv.setItem(plugin.getConfig().getInt("menus.confirm.cancel-slot", 15),
            item(Material.RED_CONCRETE, "<red><bold>CANCEL"));
        player.openInventory(inv);
    }

    public void openAdmin(Player player) {
        MenuHolder holder = new MenuHolder(MenuHolder.Type.ADMIN, null, 0, 0);
        Inventory inv = Bukkit.createInventory(holder, 27,
            plugin.messages().component(plugin.messages().raw("menus.admin.title")));
        holder.inventory(inv);
        inv.setItem(11, item(Material.BOOK, "<gold>Active Bounties", "<gray>Open bounty board"));
        inv.setItem(13, item(Material.WRITABLE_BOOK, "<yellow>Recent History", "<gray>View latest changes"));
        inv.setItem(15, item(Material.COMPARATOR, "<aqua>Reload Config", "<gray>Run /bounty reload"));
        player.openInventory(inv);
    }

    public void openHistory(Player player) {
        MenuHolder holder = new MenuHolder(MenuHolder.Type.HISTORY, null, 0, 0);
        Inventory inv = Bukkit.createInventory(holder, 54, plugin.messages().component("<dark_gray><bold>Bounty History"));
        holder.inventory(inv);
        int slot = 0;
        for (BountyStorage.History h : plugin.storage().history(plugin.getConfig().getInt("settings.history-limit", 10))) {
            inv.setItem(slot++, item(Material.PAPER, "<yellow>" + h.action() + " <gray>- <white>" + h.targetName(),
                "<gray>By: <white>" + h.actorName(), "<gray>Amount: <green>" + money(h.amount()),
                "<dark_gray>" + new Date(h.createdAt())));
        }
        if (slot == 0) inv.setItem(22, item(Material.BARRIER, "<red>No history yet"));
        player.openInventory(inv);
    }

    @EventHandler
    public void onClick(InventoryClickEvent event) {
        if (!(event.getView().getTopInventory().getHolder(false) instanceof MenuHolder holder)) return;
        event.setCancelled(true);
        if (!(event.getWhoClicked() instanceof Player player)) return;
        int slot = event.getRawSlot();
        if (slot < 0 || slot >= event.getView().getTopInventory().getSize()) return;
        switch (holder.type()) {
            case BOARD -> {
                if (slot == plugin.getConfig().getInt("menus.bounty.previous-slot", 45)) openBoard(player, Math.max(0, holder.page() - 1));
                else if (slot == plugin.getConfig().getInt("menus.bounty.next-slot", 53)) openBoard(player, holder.page() + 1);
                else {
                    ItemStack clicked = event.getCurrentItem();
                    if (clicked != null && clicked.getType() == Material.PLAYER_HEAD && clicked.getItemMeta() instanceof SkullMeta sm) {
                        String name = sm.getOwningPlayer() == null ? null : sm.getOwningPlayer().getName();
                        if (name != null) {
                            BountyStorage.Bounty b = plugin.storage().all().stream().filter(x -> x.targetName().equalsIgnoreCase(name)).findFirst().orElse(null);
                            if (b != null) player.sendMessage(plugin.messages().component("<gold>" + b.targetName() + " <gray>has a bounty of <green>" + money(b.amount())));
                        }
                    }
                }
            }
            case CONFIRM -> {
                if (slot == plugin.getConfig().getInt("menus.confirm.confirm-slot", 11)) {
                    player.closeInventory();
                    BountyCommand.placeFromMenu(plugin, player, holder.target(), holder.amount());
                } else if (slot == plugin.getConfig().getInt("menus.confirm.cancel-slot", 15)) {
                    player.closeInventory(); plugin.messages().send(player, "cancelled");
                }
            }
            case ADMIN -> {
                if (slot == 11) openBoard(player, 0);
                else if (slot == 13) openHistory(player);
                else if (slot == 15) { player.closeInventory(); plugin.reloadPlugin(); plugin.messages().send(player, "reload"); }
            }
            case HISTORY -> { }
        }
    }

    @EventHandler
    public void onDrag(InventoryDragEvent event) {
        if (event.getView().getTopInventory().getHolder(false) instanceof MenuHolder) event.setCancelled(true);
    }

    public String money(double amount) {
        return plugin.getConfig().getString("settings.currency-symbol", "$") + String.format(Locale.US, "%,.2f", amount);
    }
}
