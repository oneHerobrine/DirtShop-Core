package dev.onelili.dirtshop.command;

import cn.jason31416.planetlib.command.ChildCommand;
import cn.jason31416.planetlib.command.ICommandContext;
import cn.jason31416.planetlib.command.IParentCommand;
import cn.jason31416.planetlib.message.Message;
import cn.jason31416.planetlib.wrapper.SimpleLocation;
import cn.jason31416.planetlib.wrapper.SimpleWorld;
import dev.onelili.dirtshop.DirtShopCore;
import dev.onelili.dirtshop.world.WorldManager;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;

public class RejoinCommand extends ChildCommand {
    public RejoinCommand(@NotNull IParentCommand parent) {
        super("rejoin", parent);
    }

    @Override
    public @Nullable Message execute(@NotNull ICommandContext ctx) {
        if(ctx.getPlayer() == null)
            return null;
        if(WorldManager.getLastWorldMap().containsKey(ctx.getPlayer())) {
            String name = WorldManager.getLastWorldMap().get(ctx.getPlayer());
            SimpleWorld world = WorldManager.getWorldMap().get(name);
            if(world != null) {
                WorldManager.getLastWorldMap().remove(ctx.getPlayer());
                ctx.getPlayer().teleport(SimpleLocation.of(world.getBukkitWorld().getSpawnLocation()));
                return DirtShopCore.getLang().getMessage("world.rejoin-successfully", "missing lang");
            } else {
                return DirtShopCore.getLang().getMessage("world.world-is-reloading", "missing lang");
            }
        } else
            return DirtShopCore.getLang().getMessage("world.no-world-to-rejoin", "missing lang");
    }

    @Override
    public List<String> tabComplete(@NotNull ICommandContext ctx) {
        return List.of();
    }
}
