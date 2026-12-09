
package com.devyanshgaming.vanillaplusmobs;

import org.bukkit.Bukkit;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.World;
import org.bukkit.attribute.Attribute;
import org.bukkit.entity.Creeper;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Monster;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.CreatureSpawnEvent;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.event.world.ChunkLoadEvent;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.NamespacedKey;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitRunnable;

import java.util.concurrent.ThreadLocalRandom;

public class VanillaPlusMobs extends JavaPlugin implements Listener {

    private NamespacedKey enhancedKey;

    @Override
    public void onEnable() {
        saveDefaultConfig();

        enhancedKey = new NamespacedKey(this, "enhanced_mob");

        getServer().getPluginManager().registerEvents(this, this);

        // Remove any old glowing outline from previously enhanced mobs.
        for (World world : Bukkit.getWorlds()) {
            for (LivingEntity mob : world.getLivingEntities()) {
                if (isEnhanced(mob)) {
                    mob.setGlowing(false);
                }
            }
        }

        startParticleAura();

        getLogger().info("VanillaPlusMobsV2 enabled!");
    }

    private boolean isEligible(Entity entity) {
        return entity instanceof org.bukkit.entity.Zombie
                || entity instanceof org.bukkit.entity.Skeleton
                || entity instanceof Creeper
                || entity instanceof org.bukkit.entity.Spider
                || entity instanceof org.bukkit.entity.Enderman;
    }

    private boolean isEnhanced(LivingEntity mob) {
        return mob.getPersistentDataContainer()
                .has(enhancedKey, PersistentDataType.BYTE);
    }

    @EventHandler
    public void onMobSpawn(CreatureSpawnEvent event) {
        LivingEntity mob = event.getEntity();

        if (!isEligible(mob)) return;
        if (event.getSpawnReason() != CreatureSpawnEvent.SpawnReason.NATURAL) return;

        double chance = getConfig().getDouble("enhanced-spawn-chance", 0.30);

        if (ThreadLocalRandom.current().nextDouble() >= chance) return;

        enhanceMob(mob);
    }

    private void enhanceMob(LivingEntity mob) {
        mob.getPersistentDataContainer().set(
                enhancedKey,
                PersistentDataType.BYTE,
                (byte) 1
        );

        double healthMultiplier =
                getConfig().getDouble("health-multiplier", 2.0);

        double damageMultiplier =
                getConfig().getDouble("damage-multiplier", 1.5);

        if (mob.getAttribute(Attribute.MAX_HEALTH) != null) {
            var health = mob.getAttribute(Attribute.MAX_HEALTH);

            double newMaxHealth =
                    health.getBaseValue() * healthMultiplier;

            health.setBaseValue(newMaxHealth);
            mob.setHealth(newMaxHealth);
        }

        if (mob.getAttribute(Attribute.ATTACK_DAMAGE) != null) {
            var damage = mob.getAttribute(Attribute.ATTACK_DAMAGE);

            damage.setBaseValue(
                    damage.getBaseValue() * damageMultiplier
            );
        }

        mob.setGlowing(false);
    }

    @EventHandler
    public void onChunkLoad(ChunkLoadEvent event) {
        for (Entity entity : event.getChunk().getEntities()) {
            if (entity instanceof LivingEntity mob && isEnhanced(mob)) {
                mob.setGlowing(false);
            }
        }
    }

    @EventHandler
    public void onMobDeath(EntityDeathEvent event) {
        LivingEntity mob = event.getEntity();

        if (!isEnhanced(mob)) return;

        var drops = event.getDrops();

        switch (mob.getType()) {
            case ZOMBIE:
                drops.add(new org.bukkit.inventory.ItemStack(
                        Material.ROTTEN_FLESH,
                        getConfig().getInt("bonus-drops.ZOMBIE.rotten-flesh", 2)
                ));

                double ironChance =
                        getConfig().getDouble(
                                "bonus-drops.ZOMBIE.iron-ingot-chance",
                                0.05
                        );

                if (Math.random() < ironChance) {
                    drops.add(new org.bukkit.inventory.ItemStack(
                            Material.IRON_INGOT
                    ));
                }
                break;

            case SKELETON:
                drops.add(new org.bukkit.inventory.ItemStack(
                        Material.BONE,
                        getConfig().getInt("bonus-drops.SKELETON.bone", 2)
                ));

                drops.add(new org.bukkit.inventory.ItemStack(
                        Material.ARROW,
                        getConfig().getInt("bonus-drops.SKELETON.arrow", 2)
                ));
                break;

            case CREEPER:
                drops.add(new org.bukkit.inventory.ItemStack(
                        Material.GUNPOWDER,
                        getConfig().getInt("bonus-drops.CREEPER.gunpowder", 2)
                ));
                break;

            case SPIDER:
                drops.add(new org.bukkit.inventory.ItemStack(
                        Material.STRING,
                        getConfig().getInt("bonus-drops.SPIDER.string", 2)
                ));
                break;

            case ENDERMAN:
                drops.add(new org.bukkit.inventory.ItemStack(
                        Material.ENDER_PEARL,
                        getConfig().getInt("bonus-drops.ENDERMAN.ender-pearl", 1)
                ));
                break;

            default:
                break;
        }
    }

    private void startParticleAura() {
        new BukkitRunnable() {
            @Override
            public void run() {
                if (!getConfig().getBoolean("red-glow", true)) return;

                for (World world : Bukkit.getWorlds()) {
                    for (LivingEntity mob : world.getLivingEntities()) {
                        if (!isEnhanced(mob)) continue;
                        if (!mob.isValid() || mob.isDead()) continue;

                        Location center = mob.getLocation().add(
                                0,
                                mob.getHeight() * 0.5,
                                0
                        );

                        world.spawnParticle(
                                Particle.DUST,
                                center,
                                5,
                                0.35,
                                Math.max(0.2, mob.getHeight() * 0.35),
                                0.35,
                                0,
                                new Particle.DustOptions(
                                        Color.fromRGB(220, 25, 35),
                                        1.15f
                                )
                        );
                    }
                }
            }
        }.runTaskTimer(this, 0L, 10L);
    }
}
