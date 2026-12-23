package dev.cryna.bounty;

import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import java.util.UUID;

public final class MenuHolder implements InventoryHolder {
    public enum Type { BOARD, CONFIRM, ADMIN, HISTORY }
    private final Type type;
    private final UUID target;
    private final double amount;
    private final int page;
    private Inventory inventory;

    public MenuHolder(Type type, UUID target, double amount, int page) {
        this.type = type; this.target = target; this.amount = amount; this.page = page;
    }
    public Type type() { return type; }
    public UUID target() { return target; }
    public double amount() { return amount; }
    public int page() { return page; }
    public void inventory(Inventory inventory) { this.inventory = inventory; }
    @Override public Inventory getInventory() { return inventory; }
}
