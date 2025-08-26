package dev.onelili.dirtshop;

import cn.jason31416.planetlib.PlanetLib;
import cn.jason31416.planetlib.Required;
import cn.jason31416.planetlib.message.InternalPlaceholder;
import cn.jason31416.planetlib.message.MessageLoader;
import dev.onelili.dirtshop.command.DirtShopCommand;
import dev.onelili.dirtshop.listener.EventListener;
import dev.onelili.dirtshop.utils.LangWrapper;
import dev.onelili.dirtshop.world.WorldManager;
import lombok.Getter;
import lombok.SneakyThrows;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.java.JavaPlugin;
import org.jetbrains.annotations.NotNull;

import java.io.File;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;


public final class DirtShopCore extends JavaPlugin {
    @Getter
    private static final Map<String, FileConfiguration> configurations = new HashMap<>();

    private void outputFile(@NotNull String name) {
        if(!new File(getDataFolder(), name).exists())
            saveResource(name, false);
    }

    @Override
    @SneakyThrows
    public void onLoad() {
        List<String> conf = List.of("settings.yml", "data", "worlds.yml", "items.yml");
        for(String name : conf) {
            outputFile(name);
            YamlConfiguration yaml = new YamlConfiguration();
            yaml.load(new File(getDataFolder(), name));
            configurations.put(name, yaml);
        }
        outputFile("messages.yml");
        LangWrapper lw = new LangWrapper(new File(getDataFolder(), "messages.yml"));
        configurations.put("messages.yml", lw);
    }

    @Override
    public void onEnable() {
        PlanetLib.initialize(this, Required.NBT);

        WorldManager.initialize();
        getServer().getPluginManager().registerEvents(EventListener.INSTANCE, this);
        InternalPlaceholder.registerPlaceholderHandler((st, player) -> {
            final String[] ret = {st};
            Pattern pattern = Pattern.compile("\\{([^}]+)}");
            Matcher matcher = pattern.matcher(st);
            matcher.results()
                    .map(match -> match.group(1))
                    .forEach(content -> ret[0] = ret[0].replace("{" + content + "}", getLang().getMessage(content, "invalid placeholder").toFormatted()));
            return ret[0];
        });
        new DirtShopCommand().register();
    }

    @Override
    public void onDisable() {
        PlanetLib.disable();
    }

    @Override
    public @NotNull FileConfiguration getConfig() {
        return configurations.get("settings.yml");
    }

    public static @NotNull MessageLoader getLang() {
        return ((LangWrapper) configurations.get("messages.yml")).getLoader();
    }
}
