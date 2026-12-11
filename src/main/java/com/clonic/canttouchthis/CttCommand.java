package com.clonic.canttouchthis;

import com.clonic.canttouchthis.config.GroupConfig;
import com.clonic.canttouchthis.data.GroupMembership;
import com.clonic.canttouchthis.network.RestrictionSync;
import com.mojang.authlib.GameProfile;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.GameProfileArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.Collection;
import java.util.List;
import java.util.Set;

/**
 * /ctt group add|remove &lt;players&gt; &lt;group&gt;
 * /ctt group list &lt;players&gt;
 * /ctt groups
 * /ctt reload
 */
@Mod.EventBusSubscriber(modid = CantTouchThis.MODID)
public final class CttCommand {

    private static final SuggestionProvider<CommandSourceStack> GROUP_SUGGESTIONS =
            (ctx, builder) -> SharedSuggestionProvider.suggest(GroupConfig.groups().keySet(), builder);

    private CttCommand() {}

    @SubscribeEvent
    public static void register(RegisterCommandsEvent event) {
        CommandDispatcher<CommandSourceStack> dispatcher = event.getDispatcher();
        dispatcher.register(Commands.literal("ctt")
                .requires(src -> src.hasPermission(2))
                .then(Commands.literal("group")
                        .then(Commands.literal("add")
                                .then(Commands.argument("players", GameProfileArgument.gameProfile())
                                        .then(Commands.argument("group", StringArgumentType.word())
                                                .suggests(GROUP_SUGGESTIONS)
                                                .executes(ctx -> change(ctx, true)))))
                        .then(Commands.literal("remove")
                                .then(Commands.argument("players", GameProfileArgument.gameProfile())
                                        .then(Commands.argument("group", StringArgumentType.word())
                                                .suggests(GROUP_SUGGESTIONS)
                                                .executes(ctx -> change(ctx, false)))))
                        .then(Commands.literal("list")
                                .then(Commands.argument("players", GameProfileArgument.gameProfile())
                                        .executes(CttCommand::list))))
                .then(Commands.literal("groups").executes(CttCommand::groups))
                .then(Commands.literal("reload").executes(CttCommand::reload)));
    }

    private static int change(CommandContext<CommandSourceStack> ctx, boolean add) throws CommandSyntaxException {
        CommandSourceStack src = ctx.getSource();
        Collection<GameProfile> profiles = GameProfileArgument.getGameProfiles(ctx, "players");
        String group = StringArgumentType.getString(ctx, "group");
        if (add && !GroupConfig.groups().containsKey(group)) {
            src.sendFailure(Component.literal("Unknown group '" + group + "'. Defined groups: " + String.join(", ", GroupConfig.groups().keySet())));
            return 0;
        }
        GroupMembership data = GroupMembership.get(src.getServer());
        int changed = 0;
        for (GameProfile profile : profiles) {
            boolean ok = add ? data.add(profile.getId(), group) : data.remove(profile.getId(), group);
            if (ok) {
                changed++;
                ServerPlayer online = src.getServer().getPlayerList().getPlayer(profile.getId());
                if (online != null) {
                    RestrictionSync.sync(online);
                }
                src.sendSuccess(() -> Component.literal((add ? "Added " : "Removed ") + profile.getName()
                        + (add ? " to " : " from ") + "group '" + group + "'"), true);
            } else {
                src.sendFailure(Component.literal(profile.getName() + (add ? " is already in" : " is not in")
                        + " group '" + group + "'"));
            }
        }
        return changed;
    }

    private static int list(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        CommandSourceStack src = ctx.getSource();
        GroupMembership data = GroupMembership.get(src.getServer());
        for (GameProfile profile : GameProfileArgument.getGameProfiles(ctx, "players")) {
            Set<String> groups = data.groupsOf(profile.getId());
            if (groups.isEmpty()) {
                src.sendSuccess(() -> Component.literal(profile.getName() + " is in no groups"), false);
                continue;
            }
            List<String> shown = groups.stream()
                    .map(g -> GroupConfig.groups().containsKey(g) ? g : g + " (not in groups.json)")
                    .toList();
            src.sendSuccess(() -> Component.literal(profile.getName() + ": " + String.join(", ", shown)), false);
        }
        return 1;
    }

    private static int groups(CommandContext<CommandSourceStack> ctx) {
        Set<String> names = GroupConfig.groups().keySet();
        ctx.getSource().sendSuccess(() -> Component.literal(names.isEmpty()
                ? "No groups defined in " + GroupConfig.file()
                : "Groups: " + String.join(", ", names)), false);
        List<String> defaults = GroupConfig.defaultGroups();
        ctx.getSource().sendSuccess(() -> Component.literal("New players get: "
                + (defaults.isEmpty() ? "(nothing)" : String.join(", ", defaults))), false);
        return names.size();
    }

    private static int reload(CommandContext<CommandSourceStack> ctx) {
        CommandSourceStack src = ctx.getSource();
        try {
            List<String> warnings = GroupConfig.load();
            RestrictionSync.syncAll(src.getServer());
            src.sendSuccess(() -> Component.literal("Reloaded " + GroupConfig.groups().size() + " group(s)"), true);
            warnings.forEach(w -> src.sendSuccess(() -> Component.literal(w).withStyle(ChatFormatting.YELLOW), false));
            return 1;
        } catch (Exception e) {
            src.sendFailure(Component.literal("Reload failed, keeping the old groups: " + e.getMessage()));
            return 0;
        }
    }
}
