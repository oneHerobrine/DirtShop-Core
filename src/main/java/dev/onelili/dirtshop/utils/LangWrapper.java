package dev.onelili.dirtshop.utils;

import cn.jason31416.planetlib.message.MessageLoader;
import lombok.Getter;
import org.bukkit.configuration.file.YamlConfiguration;
import org.jetbrains.annotations.NotNull;

import java.io.File;

public class LangWrapper extends YamlConfiguration {
    @Getter
    private final MessageLoader loader;
    public LangWrapper(@NotNull File file) {
        loader = new MessageLoader(file);
    }
}
