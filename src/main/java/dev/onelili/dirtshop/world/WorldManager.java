package dev.onelili.dirtshop.world;

import cn.jason31416.planetlib.PlanetLib;
import cn.jason31416.planetlib.wrapper.SimpleLocation;
import cn.jason31416.planetlib.wrapper.SimplePlayer;
import cn.jason31416.planetlib.wrapper.SimpleWorld;
import dev.onelili.dirtshop.DirtShopCore;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.SneakyThrows;
import ltd.rymc.folialib.FoliaLib;
import org.bukkit.*;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.io.File;
import java.io.IOException;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Stream;

@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class WorldManager {
    @Getter
    private static FoliaLib ryLib;
    @Getter
    private static final Map<SimplePlayer, String> lastWorldMap = new ConcurrentHashMap<>();
    @Getter
    private static final Map<String, SimpleWorld> worldMap = new ConcurrentHashMap<>();
    @Getter
    private static SimpleLocation lobbyLocation;

    @SneakyThrows
    public static void initialize() {
        if(PlanetLib.foliaLib.isFolia()) {
            if (Stream.of("1.20.1", "1.20.2", "1.20.4", "1.20.6", "1.21.1", "1.21.3", "1.21.4").anyMatch(ver -> Bukkit.getBukkitVersion().startsWith(ver)))
                ryLib = new FoliaLib(PlanetLib.instance);
            else {
                PlanetLib.instance.getLogger().severe("Unsupported version, please use 1.20.1/1.20.2/1.20.4/1.20.6/1.21.1/1.21.3/1.21.4 or non-folia server.");
                PlanetLib.disable();
                Bukkit.getPluginManager().disablePlugin(PlanetLib.instance);
            }
        }
        FileConfiguration conf = DirtShopCore.getConfigurations().get("worlds.yml");
        for(String name : conf.getKeys(false)) {
            World world = Bukkit.getWorld(name);
            if(world != null) {
                worldMap.put(name, SimpleWorld.of(world));
                for(String rule : Objects.requireNonNull(conf.getConfigurationSection(name + ".gamerules")).getKeys(false))
                    setGameRule(world, rule, Objects.requireNonNull(conf.getString(name + ".gamerules." + rule)));
                if(conf.getBoolean(name + ".as-lobby")) {
                    if(lobbyLocation == null)
                        lobbyLocation = SimpleLocation.of(world.getSpawnLocation());
                    else
                        throw new RuntimeException("Lobby already set");
                }
            } else if(conf.getBoolean(name + ".respawn-options.enabled")) {
                String generator = Objects.requireNonNull(conf.getString(name + ".respawn-options.creator.generator"));
                WorldCreator creator = new WorldCreator(name)
                        .environment(World.Environment.valueOf(conf.getString(name + ".respawn-options.creator.environment")))
                        .generator(generator.isEmpty() ? null : generator)
                        .type(WorldType.valueOf(conf.getString(name + ".respawn-options.creator.type")))
                        .generateStructures(conf.getBoolean(name + ".respawn-options.creator.generate-structures"));
                create(creator).thenAccept(spawned -> {
                    worldMap.put(name, SimpleWorld.of(spawned));
                    if(conf.getBoolean(name + ".respawn-options.enabled")) {
                        long resetTime = System.currentTimeMillis();
                        DirtShopCore.getConfigurations().get("data").set(name + ".last-reset-time", resetTime);
                        try {
                            DirtShopCore.getConfigurations().get("data").save(new File(PlanetLib.instance.getDataFolder(), "data"));
                        } catch(IOException ignored) {}
                    }
                    for(String rule : Objects.requireNonNull(conf.getConfigurationSection(name + ".gamerules")).getKeys(false))
                        setGameRule(spawned, rule, Objects.requireNonNull(conf.getString(name + ".gamerules." + rule)));

                    long resetTime = System.currentTimeMillis();

                    DirtShopCore.getConfigurations().get("data").set(name + ".last-reset-time", resetTime);
                    try {
                        DirtShopCore.getConfigurations().get("data").save(new File(PlanetLib.instance.getDataFolder(), "data"));
                    } catch (IOException e) {
                        throw new RuntimeException(e);
                    }
                });
            }
        }
        PlanetLib.getScheduler().runTimerAsync(task -> {
            for(String name : worldMap.keySet()) {
                if(conf.getBoolean(name + ".respawn-options.enabled") && System.currentTimeMillis() > DirtShopCore.getConfigurations().get("data").getLong(name + ".last-reset-time") + conf.getLong(name + ".respawn-options.time-millisec")) {
                    World world = Bukkit.getWorld(name);
                    String generator = Objects.requireNonNull(conf.getString(name + ".respawn-options.creator.generator"));
                    WorldCreator creator = new WorldCreator(name)
                            .environment(World.Environment.valueOf(conf.getString(name + ".respawn-options.creator.environment")))
                            .generator(generator.isEmpty() ? null : generator)
                            .type(WorldType.valueOf(conf.getString(name + ".respawn-options.creator.type")))
                            .generateStructures(conf.getBoolean(name + ".respawn-options.creator.generate-structures"));
                    long resetTime = System.currentTimeMillis();
                    DirtShopCore.getConfigurations().get("data").set(name + ".last-reset-time", resetTime);
                    try {
                        DirtShopCore.getConfigurations().get("data").save(new File(PlanetLib.instance.getDataFolder(), "data"));
                    } catch (IOException ignored) {}
                    if(world != null) {
                        reset(world, creator).thenAccept(spawned -> {
                            for (String rule : Objects.requireNonNull(conf.getConfigurationSection(name + ".gamerules")).getKeys(false))
                                setGameRule(spawned, rule, Objects.requireNonNull(conf.getString(name + ".gamerules." + rule)));
                        });
                    } else {
                        create(creator).thenAccept(spawned -> {
                            for (String rule : Objects.requireNonNull(conf.getConfigurationSection(name + ".gamerules")).getKeys(false))
                                setGameRule(spawned, rule, Objects.requireNonNull(conf.getString(name + ".gamerules." + rule)));
                        });
                    }
                }
            }
        }, 20L, 20L);
    }

    public static @NotNull CompletableFuture<World> create(@NotNull WorldCreator creator) {
        PlanetLib.instance.getLogger().info("Creating world \"" + creator.name() + "\"");
        CompletableFuture<World> ret = new CompletableFuture<>();
        if(PlanetLib.foliaLib.isFolia()) {
            if(ryLib != null)
                PlanetLib.getScheduler().runNextTick(task -> {
                    ret.complete(ryLib.experimental().worldManager().createWorld(creator));
                    PlanetLib.instance.getLogger().info("World \"" + creator.name() + "\" created");
                });
            else
                ret.complete(null);
        } else {
            PlanetLib.getScheduler().runNextTick(task -> ret.complete(Bukkit.createWorld(creator)));
        }
        return ret;
    }

    public static @NotNull CompletableFuture<Void> unload(@NotNull World world, boolean save) {
        PlanetLib.instance.getLogger().info("Unloading world \"" + world.getName() + "\"");
        CompletableFuture<Void> ret = new CompletableFuture<>();
        for(Player player : world.getPlayers()) {
            SimplePlayer.of(player).teleport(lobbyLocation)
                    .thenAccept(ignored -> {
                        lastWorldMap.put(SimplePlayer.of(player), world.getName());
                        DirtShopCore.getLang().getMessage("world.world-reseting", "missing lang").send(player);
                        PlanetLib.instance.getLogger().info("World \"" + world.getName() + "\" unloaded");
                        // TODO:代码位置#1
                    });
        }
        while(!world.getPlayers().isEmpty())
            Thread.onSpinWait();
        if(PlanetLib.foliaLib.isFolia() && ryLib != null)
            PlanetLib.getScheduler().runNextTick(task -> {
                ryLib.experimental().worldManager().unloadWorld(world, save);
                ret.complete(null);
            });
        else
            PlanetLib.getScheduler().runNextTick(task -> {
                Bukkit.unloadWorld(world, save);
                ret.complete(null);
            });
        return ret;
    }

    @SneakyThrows
    public static @NotNull CompletableFuture<Void> delete(@NotNull World world) {
        PlanetLib.instance.getLogger().info("Deleting world \"" + world.getName() + "\"");
        CompletableFuture<Void> ret = new CompletableFuture<>();
        File folder = world.getWorldFolder();
        unload(world, false).thenAccept(ignored -> {
            removeFolder(folder);
            ret.complete(null);
            PlanetLib.instance.getLogger().info("World \"" + world.getName() + "\" deleted");
        });
        return ret;
    }

    @SneakyThrows
    public static @NotNull CompletableFuture<World> reset(@NotNull World world, @NotNull WorldCreator creator) {
        PlanetLib.instance.getLogger().info("Reseting world \"" + world.getName() + "\"");
        CompletableFuture<World> ret = new CompletableFuture<>();
        String name = world.getName();
        worldMap.remove(name);
        delete(world).thenAccept(ignored -> create(creator).thenAccept(spawned -> {
            worldMap.put(name, SimpleWorld.of(spawned));
            ret.complete(spawned);
            PlanetLib.instance.getLogger().info("World \"" + world.getName() + "\" reseted");
        }));
        return ret;
    }

    @SuppressWarnings("unchecked")
    @SneakyThrows
    public static void setGameRule(@NotNull World world, @NotNull String gameRuleKey, @NotNull String value) {
        if (value.equalsIgnoreCase("true") || value.equalsIgnoreCase("false"))
            PlanetLib.getScheduler().runNextTick(task -> world.setGameRule(Objects.requireNonNull((GameRule<Boolean>) GameRule.getByName(gameRuleKey)), value.equalsIgnoreCase("true")));
        else
            PlanetLib.getScheduler().runNextTick(task -> world.setGameRule(Objects.requireNonNull((GameRule<Integer>) GameRule.getByName(gameRuleKey)), Integer.parseInt(value)));
    }

    @SuppressWarnings("ResultOfMethodCallIgnored")
    private static void removeFolder(@Nullable File folder) {
        if(folder == null)
            return;
        if(folder.isFile())
            folder.delete();
        else {
            File[] files = folder.listFiles();
            if(files != null) {
                for(File file : files)
                    removeFolder(file);
            } else
                folder.delete();
        }
    }
}
