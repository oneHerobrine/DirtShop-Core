package dev.onelili.dirtshop.listener;

import dev.onelili.dirtshop.DirtShopCore;
import dev.onelili.dirtshop.world.WorldManager;
import lombok.AccessLevel;
import lombok.NoArgsConstructor;
import org.bukkit.World;
import org.bukkit.WorldCreator;
import org.bukkit.WorldType;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.world.WorldLoadEvent;
import org.jetbrains.annotations.NotNull;

import java.util.Objects;

@NoArgsConstructor(access = AccessLevel.PRIVATE)
public class EventListener implements Listener {
    public static final Listener INSTANCE = new EventListener();

    @EventHandler
    public void onWorldLoad(@NotNull WorldLoadEvent event) {
        String name = event.getWorld().getName();
        FileConfiguration conf = DirtShopCore.getConfigurations().get("worlds.yml");
        if(System.currentTimeMillis() > DirtShopCore.getConfigurations().get("data").getLong(name + ".last-reset-time") + conf.getLong(name + ".respawn-options.time-millisec")) {
            String generator = Objects.requireNonNull(conf.getString(name + ".respawn-options.creator.generator"));
            WorldCreator creator = new WorldCreator(name)
                    .environment(World.Environment.valueOf(conf.getString(name + ".respawn-options.creator.environment")))
                    .generator(generator.isEmpty() ? null : generator)
                    .type(WorldType.valueOf(conf.getString(name + ".respawn-options.creator.type")))
                    .generateStructures(conf.getBoolean(name + ".respawn-options.creator.generate-structures"));
            WorldManager.reset(event.getWorld(), creator).thenAccept(spawned -> {
                for(String rule : Objects.requireNonNull(conf.getConfigurationSection(name + ".gamerules")).getKeys(false))
                    WorldManager.setGameRule(spawned, rule, Objects.requireNonNull(conf.getString(name + ".gamerules." + rule)));
            });
        }
    }
}
