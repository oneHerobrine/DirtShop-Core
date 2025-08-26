package dev.onelili.dirtshop.command;

import cn.jason31416.planetlib.command.ICommandContext;
import cn.jason31416.planetlib.command.RootCommand;
import cn.jason31416.planetlib.message.Message;
import org.jetbrains.annotations.Nullable;

import java.util.List;

public class DirtShopCommand extends RootCommand {
    public DirtShopCommand() {
        super("dirtshop");

        new RejoinCommand(this);
        new TeleportCommand(this);
    }

    @Override
    public @Nullable Message execute(ICommandContext iCommandContext) {
        return null;
    }

    @Override
    public @Nullable List<String> tabComplete(ICommandContext ctx) {
        return List.of();
    }
}
