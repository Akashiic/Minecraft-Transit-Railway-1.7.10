package org.mtr.mapping.registry;

import com.mojang.brigadier.arguments.ArgumentType;
import com.mojang.brigadier.arguments.BoolArgumentType;
import com.mojang.brigadier.arguments.DoubleArgumentType;
import com.mojang.brigadier.arguments.FloatArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.LongArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.ArgumentBuilder;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import net.minecraft.command.ICommandSender;
import net.minecraft.command.server.CommandBlockLogic;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.network.rcon.RConConsoleSource;
import net.minecraft.util.ChatComponentTranslation;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.IChatComponent;
import org.mtr.mapping.holder.MinecraftServer;
import org.mtr.mapping.holder.ServerPlayerEntity;
import org.mtr.mapping.holder.World;
import org.mtr.mapping.impl.TextData;
import org.mtr.mapping.tool.DummyClass;

import javax.annotation.Nullable;
import java.util.function.Consumer;
import java.util.function.ToIntFunction;

public final class CommandBuilder<T extends ArgumentBuilder<ICommandSender, T>> extends DummyClass {

	T argumentBuilder;
	private final String rootCommand;

	CommandBuilder(T argumentBuilder, String rootCommand) {
		this.argumentBuilder = argumentBuilder;
		this.rootCommand = rootCommand;
	}

	public void permissionLevel(int permissionLevel) {
		argumentBuilder = argumentBuilder.requires(commandSender -> commandSender.canCommandSenderUseCommand(permissionLevel, rootCommand));
	}

	public <U> void then(String argumentName, ArgumentType<U> argumentType, Consumer<CommandBuilder<?>> consumer) {
		final CommandBuilder<RequiredArgumentBuilder<ICommandSender, U>> commandBuilder = new CommandBuilder<>(RequiredArgumentBuilder.argument(argumentName, argumentType), rootCommand);
		consumer.accept(commandBuilder);
		argumentBuilder = argumentBuilder.then(commandBuilder.argumentBuilder);
	}

	public void then(String commandName, Consumer<CommandBuilder<?>> consumer) {
		final CommandBuilder<LiteralArgumentBuilder<ICommandSender>> commandBuilder = new CommandBuilder<>(LiteralArgumentBuilder.literal(commandName), rootCommand);
		consumer.accept(commandBuilder);
		argumentBuilder = argumentBuilder.then(commandBuilder.argumentBuilder);
	}

	public void executes(ToIntFunction<ContextHandler> execute) {
		argumentBuilder = argumentBuilder.executes(context -> execute.applyAsInt(new ContextHandler(context)));
	}

	public static class ContextHandler {

		private final CommandContext<ICommandSender> context;

		private ContextHandler(CommandContext<ICommandSender> context) {
			this.context = context;
		}

		public boolean getBoolean(String argumentName) {
			return BoolArgumentType.getBool(context, argumentName);
		}

		public double getDouble(String argumentName) {
			return DoubleArgumentType.getDouble(context, argumentName);
		}

		public float getFloat(String argumentName) {
			return FloatArgumentType.getFloat(context, argumentName);
		}

		public int getInteger(String argumentName) {
			return IntegerArgumentType.getInteger(context, argumentName);
		}

		public long getLong(String argumentName) {
			return LongArgumentType.getLong(context, argumentName);
		}

		public String getString(String argumentName) {
			return StringArgumentType.getString(context, argumentName);
		}

		/**
		 * Operators are informed under the same conditions as for the commands of Minecraft.
		 */
		public void sendSuccess(String message, boolean broadcastToOps, Object... translatableArguments) {
			final ICommandSender commandSender = context.getSource();
			final TextData text = TextData.translatable(message, translatableArguments);
			commandSender.addChatMessage(text.toChatComponent());

			if (broadcastToOps) {
				final net.minecraft.server.MinecraftServer minecraftServer = net.minecraft.server.MinecraftServer.getServer();
				final IChatComponent broadcast = new ChatComponentTranslation("chat.type.admin", commandSender.getCommandSenderName(), text.toChatComponent());
				broadcast.getChatStyle().setColor(EnumChatFormatting.GRAY).setItalic(true);
				final boolean canBroadcast = commandSender instanceof CommandBlockLogic ? minecraftServer.worldServers[0].getGameRules().getGameRuleBooleanValue("commandBlockOutput") : !(commandSender instanceof RConConsoleSource) || minecraftServer.func_152363_m();
				if (canBroadcast) {
					for (final Object player : minecraftServer.getConfigurationManager().playerEntityList) {
						if (player != commandSender && player instanceof EntityPlayerMP playerMP && minecraftServer.getConfigurationManager().func_152596_g(playerMP.getGameProfile())) {
							playerMP.addChatMessage(broadcast);
						}
					}
				}
				if (commandSender != minecraftServer) {
					minecraftServer.addChatMessage(broadcast);
				}
			}
		}

		public void sendFailure(String message, Object... translatableArguments) {
			final IChatComponent chatComponent = TextData.translatable(message, translatableArguments).toChatComponent();
			chatComponent.getChatStyle().setColor(EnumChatFormatting.RED);
			context.getSource().addChatMessage(chatComponent);
		}

		public MinecraftServer getServer() {
			return new MinecraftServer(net.minecraft.server.MinecraftServer.getServer());
		}

		public World getWorld() {
			return new World(context.getSource().getEntityWorld());
		}

		@Nullable
		public ServerPlayerEntity getServerPlayer() {
			return context.getSource() instanceof EntityPlayerMP player ? new ServerPlayerEntity(player) : null;
		}
	}
}
