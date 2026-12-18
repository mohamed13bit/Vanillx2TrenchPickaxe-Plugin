package it.vanillx2.trench;

import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Sound;
import org.bukkit.Tag;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabExecutor;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.Damageable;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.util.RayTraceResult;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;
import java.util.UUID;

public class Vanillx2TrenchPickaxe extends JavaPlugin implements Listener, TabExecutor {

    private static final String PREFIX = "§8[§6Vanillx2Trench§8] §7";
    private static final int[] SIZES = {3, 4, 5, 6, 7};
    private static final int[] SLOTS = {10, 11, 12, 13, 14};
    private static final Material[] ICONS = {
            Material.LIME_CONCRETE, Material.YELLOW_CONCRETE, Material.ORANGE_CONCRETE,
            Material.RED_CONCRETE, Material.PURPLE_CONCRETE
    };

    private NamespacedKey keyTrench;
    private NamespacedKey keySize;
    private final Set<UUID> processing = new HashSet<>();
    private final Random random = new Random();
    private final Set<String> blacklist = new HashSet<>();

    // ---------------------------------------------------------------- enable

    @Override
    public void onEnable() {
        saveDefaultConfig();
        keyTrench = new NamespacedKey(this, "trench_pickaxe");
        keySize = new NamespacedKey(this, "trench_size");
        loadSettings();

        getCommand("vtp").setExecutor(this);
        getCommand("vtp").setTabCompleter(this);
        Bukkit.getPluginManager().registerEvents(this, this);
        getLogger().info("Vanillx2TrenchPickaxe attivato!");
    }

    private void loadSettings() {
        blacklist.clear();
        for (String s : getConfig().getStringList("blacklist")) blacklist.add(s.toUpperCase());
    }

    // ------------------------------------------------------------------ item

    private ItemStack createPickaxe() {
        int size = clamp(getConfig().getInt("default-size", 3));
        ItemStack it = new ItemStack(Material.NETHERITE_PICKAXE);
        ItemMeta meta = it.getItemMeta();
        meta.setDisplayName("§6§lTrench Pickaxe");
        meta.getPersistentDataContainer().set(keyTrench, PersistentDataType.BYTE, (byte) 1);
        meta.getPersistentDataContainer().set(keySize, PersistentDataType.INTEGER, size);
        meta.setUnbreakable(getConfig().getBoolean("unbreakable", false));

        ConfigurationSection sec = getConfig().getConfigurationSection("enchantments");
        if (sec != null) {
            for (String key : sec.getKeys(false)) {
                Enchantment e = Enchantment.getByKey(NamespacedKey.minecraft(key.toLowerCase()));
                if (e != null) meta.addEnchant(e, sec.getInt(key, 1), true);
            }
        }
        applyLore(meta, size);
        it.setItemMeta(meta);
        return it;
    }

    private void applyLore(ItemMeta meta, int size) {
        List<String> lore = new ArrayList<>();
        lore.add("§7Area di scavo: §e" + size + "x" + size);
        lore.add("");
        lore.add("§8Usa §e/vtp menu §8per cambiarla");
        meta.setLore(lore);
    }

    private boolean isTrench(ItemStack it) {
        if (it == null || !it.hasItemMeta()) return false;
        return it.getItemMeta().getPersistentDataContainer().has(keyTrench, PersistentDataType.BYTE);
    }

    private int getSize(ItemStack it) {
        Integer s = it.getItemMeta().getPersistentDataContainer().get(keySize, PersistentDataType.INTEGER);
        return s == null ? 3 : clamp(s);
    }

    private int clamp(int n) {
        return Math.max(3, Math.min(7, n));
    }

    private void setSize(ItemStack it, int size) {
        ItemMeta meta = it.getItemMeta();
        meta.getPersistentDataContainer().set(keySize, PersistentDataType.INTEGER, size);
        applyLore(meta, size);
        it.setItemMeta(meta);
    }

    // ------------------------------------------------------------------ menu

    private static class MenuHolder implements InventoryHolder {
        private Inventory inv;

        @Override
        public Inventory getInventory() {
            return inv;
        }
    }

    private void openMenu(Player p) {
        ItemStack hand = p.getInventory().getItemInMainHand();
        if (!isTrench(hand)) {
            p.sendMessage(PREFIX + "§cDevi tenere in mano il Trench Pickaxe.");
            return;
        }
        MenuHolder holder = new MenuHolder();
        Inventory inv = Bukkit.createInventory(holder, 27, "§6Trench Pickaxe §8- Area di scavo");
        holder.inv = inv;
        fillMenu(inv, getSize(hand));
        p.openInventory(inv);
    }

    private void fillMenu(Inventory inv, int selected) {
        ItemStack pane = new ItemStack(Material.GRAY_STAINED_GLASS_PANE);
        ItemMeta pm = pane.getItemMeta();
        pm.setDisplayName(" ");
        pane.setItemMeta(pm);
        for (int i = 0; i < inv.getSize(); i++) inv.setItem(i, pane);

        for (int i = 0; i < SIZES.length; i++) {
            int n = SIZES[i];
            ItemStack it = new ItemStack(ICONS[i]);
            ItemMeta m = it.getItemMeta();
            m.setDisplayName("§e§l" + n + "x" + n);
            List<String> lore = new ArrayList<>();
            lore.add("§7Scava un'area di §e" + n + "x" + n + " §7blocchi.");
            lore.add("");
            if (n == selected) {
                lore.add("§a✔ Selezionato");
                m.setEnchantmentGlintOverride(true);
            } else {
                lore.add("§aClicca per selezionare");
            }
            m.setLore(lore);
            it.setItemMeta(m);
            inv.setItem(SLOTS[i], it);
        }

        ItemStack close = new ItemStack(Material.BARRIER);
        ItemMeta cm = close.getItemMeta();
        cm.setDisplayName("§cChiudi");
        close.setItemMeta(cm);
        inv.setItem(22, close);
    }

    @EventHandler
    public void onClick(InventoryClickEvent e) {
        if (!(e.getView().getTopInventory().getHolder() instanceof MenuHolder)) return;
        e.setCancelled(true);
        if (!(e.getWhoClicked() instanceof Player p)) return;
        if (e.getClickedInventory() == null || e.getClickedInventory() != e.getView().getTopInventory()) return;

        int slot = e.getRawSlot();
        if (slot == 22) {
            p.closeInventory();
            return;
        }
        for (int i = 0; i < SLOTS.length; i++) {
            if (SLOTS[i] != slot) continue;
            ItemStack hand = p.getInventory().getItemInMainHand();
            if (!isTrench(hand)) {
                p.closeInventory();
                p.sendMessage(PREFIX + "§cDevi tenere in mano il Trench Pickaxe.");
                return;
            }
            int n = SIZES[i];
            setSize(hand, n);
            p.getInventory().setItemInMainHand(hand);
            fillMenu(e.getView().getTopInventory(), n);
            p.playSound(p.getLocation(), Sound.UI_BUTTON_CLICK, 1f, 1.2f);
            p.sendMessage(PREFIX + "Area di scavo impostata su §e" + n + "x" + n + "§7.");
            return;
        }
    }

    @EventHandler
    public void onDrag(InventoryDragEvent e) {
        if (e.getView().getTopInventory().getHolder() instanceof MenuHolder) e.setCancelled(true);
    }

    // ------------------------------------------------------------- scavo

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onBreak(BlockBreakEvent e) {
        Player p = e.getPlayer();
        if (processing.contains(p.getUniqueId())) return;
        if (p.getGameMode() == GameMode.CREATIVE || p.getGameMode() == GameMode.SPECTATOR) return;

        ItemStack tool = p.getInventory().getItemInMainHand();
        if (!isTrench(tool)) return;
        if (getConfig().getBoolean("sneak-to-disable", true) && p.isSneaking()) return;

        int size = getSize(tool);
        Block origin = e.getBlock();
        BlockFace face = faceOf(p, origin);
        List<Block> area = area(origin, face, size);
        boolean consume = getConfig().getBoolean("consume-durability", true);

        processing.add(p.getUniqueId());
        try {
            for (Block b : area) {
                if (!canBreak(b)) continue;

                // rispetta WorldGuard, claim, ecc.
                BlockBreakEvent ev = new BlockBreakEvent(b, p);
                Bukkit.getPluginManager().callEvent(ev);
                if (ev.isCancelled()) continue;

                if (consume && !useDurability(tool)) {
                    p.sendMessage(PREFIX + "§cIl piccone sta per rompersi, ripara il Trench Pickaxe!");
                    break;
                }

                if (ev.isDropItems()) b.breakNaturally(tool);
                else b.setType(Material.AIR);
            }
        } finally {
            processing.remove(p.getUniqueId());
        }
        p.getInventory().setItemInMainHand(tool);
    }

    private BlockFace faceOf(Player p, Block b) {
        RayTraceResult r = p.rayTraceBlocks(8.0);
        if (r != null && r.getHitBlock() != null && r.getHitBlockFace() != null) {
            Block hit = r.getHitBlock();
            if (hit.getX() == b.getX() && hit.getY() == b.getY() && hit.getZ() == b.getZ()) {
                return r.getHitBlockFace();
            }
        }
        float pitch = p.getLocation().getPitch();
        if (pitch > 45) return BlockFace.UP;
        if (pitch < -45) return BlockFace.DOWN;
        return p.getFacing().getOppositeFace();
    }

    /** Blocchi del piano n x n attorno al blocco rotto (escluso il blocco rotto). */
    private List<Block> area(Block origin, BlockFace face, int n) {
        int lo = -((n - 1) / 2);
        int hi = n / 2;
        List<Block> out = new ArrayList<>();
        for (int a = lo; a <= hi; a++) {
            for (int c = lo; c <= hi; c++) {
                if (a == 0 && c == 0) continue;
                int dx = 0, dy = 0, dz = 0;
                switch (face) {
                    case UP, DOWN -> {
                        dx = a;
                        dz = c;
                    }
                    case NORTH, SOUTH -> {
                        dx = a;
                        dy = c;
                    }
                    default -> {
                        dz = a;
                        dy = c;
                    }
                }
                out.add(origin.getRelative(dx, dy, dz));
            }
        }
        return out;
    }

    private boolean canBreak(Block b) {
        Material m = b.getType();
        if (m.isAir() || b.isLiquid()) return false;
        if (m.getHardness() < 0) return false;
        if (blacklist.contains(m.name())) return false;
        if (getConfig().getBoolean("only-pickaxe-blocks", false) && !Tag.MINEABLE_PICKAXE.isTagged(m)) return false;
        return true;
    }

    /** Consuma 1 durabilità (rispettando Unbreaking). false = il piccone non regge altri blocchi. */
    private boolean useDurability(ItemStack item) {
        ItemMeta meta = item.getItemMeta();
        if (!(meta instanceof Damageable d) || meta.isUnbreakable()) return true;

        int unbreaking = item.getEnchantmentLevel(Enchantment.UNBREAKING);
        if (unbreaking > 0 && random.nextInt(unbreaking + 1) != 0) return true;

        int max = item.getType().getMaxDurability();
        if (d.getDamage() >= max - 1) return false;
        d.setDamage(d.getDamage() + 1);
        item.setItemMeta(meta);
        return true;
    }

    // --------------------------------------------------------------- comandi

    @Override
    public boolean onCommand(CommandSender sender, Command cmd, String label, String[] args) {
        if (args.length == 0 || args[0].equalsIgnoreCase("help")) {
            sendHelp(sender);
            return true;
        }

        switch (args[0].toLowerCase()) {
            case "give": {
                if (!sender.hasPermission("vanillx2trench.give")) {
                    sender.sendMessage(PREFIX + "§cNon hai il permesso.");
                    return true;
                }
                if (args.length < 2 || !args[1].equalsIgnoreCase("trench_pickaxe")) {
                    sender.sendMessage(PREFIX + "§cUso: §e/vtp give trench_pickaxe [giocatore]");
                    return true;
                }
                Player target;
                if (args.length >= 3) {
                    target = Bukkit.getPlayerExact(args[2]);
                    if (target == null) {
                        sender.sendMessage(PREFIX + "§cGiocatore non trovato.");
                        return true;
                    }
                } else if (sender instanceof Player p) {
                    target = p;
                } else {
                    sender.sendMessage(PREFIX + "§cDa console indica il giocatore: /vtp give trench_pickaxe <giocatore>");
                    return true;
                }
                ItemStack item = createPickaxe();
                target.getInventory().addItem(item).values()
                        .forEach(left -> target.getWorld().dropItemNaturally(target.getLocation(), left));
                target.sendMessage(PREFIX + "Hai ricevuto il §6Trench Pickaxe§7! Usa §e/vtp menu §7per scegliere l'area.");
                if (target != sender) sender.sendMessage(PREFIX + "Trench Pickaxe dato a §e" + target.getName() + "§7.");
                return true;
            }
            case "menu": {
                if (!(sender instanceof Player p)) {
                    sender.sendMessage("Solo in gioco.");
                    return true;
                }
                if (!p.hasPermission("vanillx2trench.use")) {
                    p.sendMessage(PREFIX + "§cNon hai il permesso.");
                    return true;
                }
                openMenu(p);
                return true;
            }
            case "reload": {
                if (!sender.hasPermission("vanillx2trench.reload")) {
                    sender.sendMessage(PREFIX + "§cNon hai il permesso.");
                    return true;
                }
                reloadConfig();
                loadSettings();
                sender.sendMessage(PREFIX + "§aConfigurazione ricaricata.");
                return true;
            }
            default:
                sendHelp(sender);
                return true;
        }
    }

    private void sendHelp(CommandSender s) {
        s.sendMessage("§8§m----------------§r §6§lVanillx2TrenchPickaxe §8§m----------------");
        s.sendMessage("§e/vtp menu §7- Scegli l'area di scavo (3x3 fino a 7x7)");
        if (s.hasPermission("vanillx2trench.give"))
            s.sendMessage("§e/vtp give trench_pickaxe [giocatore] §7- Dà il Trench Pickaxe");
        if (s.hasPermission("vanillx2trench.reload"))
            s.sendMessage("§e/vtp reload §7- Ricarica la config");
        s.sendMessage("§7Tieni premuto §eSHIFT §7per scavare un solo blocco.");
        s.sendMessage("§8§m------------------------------------------------");
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command cmd, String label, String[] args) {
        List<String> out = new ArrayList<>();
        if (args.length == 1) {
            List<String> all = new ArrayList<>(List.of("menu", "help"));
            if (sender.hasPermission("vanillx2trench.give")) all.add("give");
            if (sender.hasPermission("vanillx2trench.reload")) all.add("reload");
            for (String s : all) if (s.startsWith(args[0].toLowerCase())) out.add(s);
        } else if (args.length == 2 && args[0].equalsIgnoreCase("give") && sender.hasPermission("vanillx2trench.give")) {
            if ("trench_pickaxe".startsWith(args[1].toLowerCase())) out.add("trench_pickaxe");
        } else if (args.length == 3 && args[0].equalsIgnoreCase("give") && sender.hasPermission("vanillx2trench.give")) {
            for (Player p : Bukkit.getOnlinePlayers())
                if (p.getName().toLowerCase().startsWith(args[2].toLowerCase())) out.add(p.getName());
        }
        return out;
    }
}
