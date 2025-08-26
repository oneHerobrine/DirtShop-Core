package dev.onelili.dirtshop.command;

import cn.jason31416.planetlib.command.ChildCommand;
import cn.jason31416.planetlib.command.ICommandContext;
import cn.jason31416.planetlib.command.IParentCommand;
import cn.jason31416.planetlib.message.Message;
import cn.jason31416.planetlib.message.StringMessage;
import cn.jason31416.planetlib.wrapper.SimpleLocation;
import cn.jason31416.planetlib.wrapper.SimpleWorld;
import dev.onelili.dirtshop.DirtShopCore;
import dev.onelili.dirtshop.world.WorldManager;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Objects;

public class TeleportCommand extends ChildCommand {
    public TeleportCommand(@NotNull IParentCommand parent) {
        super(List.of("teleport", "tp"), parent);
    }

    @Override
    public @Nullable Message execute(@NotNull ICommandContext ctx) {
        if(ctx.args().size() != 1 && ctx.args().size() != 4) {
            return DirtShopCore.getLang().getMessage("invaild-args", "missing lang")
                    .add("example", "/dirtshop tp <World> [x y z]");
        }
        String name = ctx.args().getFirst();
        SimpleWorld world = WorldManager.getWorldMap().get(name);
        if(world != null) {
            try {
                ctx.getPlayer().teleport(ctx.args().size() == 1 ?
                        SimpleLocation.of(world.getBukkitWorld().getSpawnLocation()) :
                        new SimpleLocation(
                                Integer.parseInt(ctx.args().get(1)),
                                Integer.parseInt(ctx.args().get(2)),
                                Integer.parseInt(ctx.args().get(3)),
                                world
                        )
                ).thenAccept(ignored -> DirtShopCore.getLang().getMessage("command.teleported", "missing lang")
                        .add("world", new StringMessage(Objects.requireNonNull(DirtShopCore.getConfigurations().get("worlds.yml").getString(world.getName() + ".title"))).toFormatted())
                        .send(ctx.getPlayer())
                );
                return null;
            } catch(NumberFormatException ignored) {
                return DirtShopCore.getLang().getMessage("invaild-args", "missing lang")
                        .add("example", "/dirtshop tp <World> [x y z]");
            }
        } else {
            return DirtShopCore.getLang().getMessage("world.invaild-world", "missing lang");
        }
    }

    @Override
    public List<String> tabComplete(@NotNull ICommandContext ctx) {
        return List.of();
    }
}
