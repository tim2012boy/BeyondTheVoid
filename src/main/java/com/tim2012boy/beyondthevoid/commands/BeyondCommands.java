package com.tim2012boy.beyondthevoid.commands;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.UUID;

@Mod.EventBusSubscriber(modid = "beyondthevoid")
public final class BeyondCommands {
    private static final String ROOT = "BeyondTheVoid";
    private static final String INVITES = "invited_players";
    private static final String VISIT_OWNER = "visit_owner";

    private BeyondCommands() {}

    @SubscribeEvent
    public static void register(RegisterCommandsEvent event) {
        CommandDispatcher<CommandSourceStack> dispatcher = event.getDispatcher();
        dispatcher.register(Commands.literal("beyond")
            .then(Commands.literal("invite")
                .then(Commands.argument("player", EntityArgument.player())
                    .executes(ctx -> invite(ctx.getSource(), EntityArgument.getPlayer(ctx, "player")))))
            .then(Commands.literal("revoke")
                .then(Commands.argument("player", EntityArgument.player())
                    .executes(ctx -> revoke(ctx.getSource(), EntityArgument.getPlayer(ctx, "player")))))
            .then(Commands.literal("guests")
                .executes(ctx -> guests(ctx.getSource())))
            .then(Commands.literal("visit")
                .then(Commands.argument("owner", EntityArgument.player())
                    .executes(ctx -> visit(ctx.getSource(), EntityArgument.getPlayer(ctx, "owner")))))
            .then(Commands.literal("stopvisit")
                .executes(ctx -> stopVisit(ctx.getSource())))
        );
    }

    private static int invite(CommandSourceStack source, ServerPlayer target) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer owner = source.getPlayerOrException();
        if (owner.getUUID().equals(target.getUUID())) {
            source.sendFailure(Component.literal("Нельзя приглашать самого себя."));
            return 0;
        }
        ListTag list = inviteList(owner);
        String id = target.getUUID().toString();
        if (contains(list, id)) {
            source.sendFailure(Component.literal(target.getGameProfile().getName() + " уже приглашён."));
            return 0;
        }
        list.add(StringTag.valueOf(id));
        owner.getPersistentData().getCompound(ROOT).put(INVITES, list);
        source.sendSuccess(() -> Component.literal("Игрок " + target.getGameProfile().getName() + " приглашён на твой остров."), false);
        target.sendSystemMessage(Component.literal("Тебя пригласили на остров игрока " + owner.getGameProfile().getName() + ". Используй /beyond visit " + owner.getGameProfile().getName() + "."));
        return 1;
    }

    private static int revoke(CommandSourceStack source, ServerPlayer target) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer owner = source.getPlayerOrException();
        ListTag list = inviteList(owner);
        String id = target.getUUID().toString();
        boolean removed = false;
        for (int i = list.size() - 1; i >= 0; i--) {
            if (list.getString(i).equals(id)) {
                list.remove(i);
                removed = true;
            }
        }
        owner.getPersistentData().getCompound(ROOT).put(INVITES, list);
        if (!removed) {
            source.sendFailure(Component.literal("Этот игрок не приглашён."));
            return 0;
        }
        CompoundTag targetData = target.getPersistentData().getCompound(ROOT);
        if (targetData.getString(VISIT_OWNER).equals(owner.getUUID().toString())) {
            targetData.remove(VISIT_OWNER);
            targetData.remove("island_owner");
            target.getPersistentData().put(ROOT, targetData);
        }
        target.sendSystemMessage(Component.literal("Твой доступ к острову " + owner.getGameProfile().getName() + " отозван."));
        source.sendSuccess(() -> Component.literal("Приглашение игрока " + target.getGameProfile().getName() + " отменено."), false);
        return 1;
    }

    private static int guests(CommandSourceStack source) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer owner = source.getPlayerOrException();
        ListTag list = inviteList(owner);
        if (list.isEmpty()) {
            source.sendSuccess(() -> Component.literal("У тебя пока нет приглашённых игроков."), false);
            return 1;
        }
        source.sendSuccess(() -> Component.literal("Приглашённые игроки (" + list.size() + "):"), false);
        for (int i = 0; i < list.size(); i++) {
            UUID id;
            try { id = UUID.fromString(list.getString(i)); }
            catch (IllegalArgumentException ignored) { continue; }
            ServerPlayer online = owner.server.getPlayerList().getPlayer(id);
            String name = online == null ? id.toString() : online.getGameProfile().getName();
            source.sendSuccess(() -> Component.literal(" • " + name), false);
        }
        return list.size();
    }

    private static int visit(CommandSourceStack source, ServerPlayer owner) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer guest = source.getPlayerOrException();
        if (guest.getUUID().equals(owner.getUUID())) {
            source.sendFailure(Component.literal("Это твой собственный остров."));
            return 0;
        }
        if (!contains(inviteList(owner), guest.getUUID().toString())) {
            source.sendFailure(Component.literal("Владелец не приглашал тебя на свой остров."));
            return 0;
        }
        guest.getPersistentData().getCompound(ROOT).putString(VISIT_OWNER, owner.getUUID().toString());
        source.sendSuccess(() -> Component.literal("Выбрана цель посещения: остров " + owner.getGameProfile().getName() + ". Теперь войди в свой портал."), false);
        return 1;
    }

    private static int stopVisit(CommandSourceStack source) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer guest = source.getPlayerOrException();
        CompoundTag data = guest.getPersistentData().getCompound(ROOT);
        data.remove(VISIT_OWNER);
        source.sendSuccess(() -> Component.literal("Выбран собственный остров."), false);
        return 1;
    }

    private static ListTag inviteList(ServerPlayer owner) {
        CompoundTag data = owner.getPersistentData().getCompound(ROOT);
        ListTag list = data.getList(INVITES, 8);
        data.put(INVITES, list);
        owner.getPersistentData().put(ROOT, data);
        return list;
    }

    private static boolean contains(ListTag list, String value) {
        for (int i = 0; i < list.size(); i++) if (list.getString(i).equals(value)) return true;
        return false;
    }
}
