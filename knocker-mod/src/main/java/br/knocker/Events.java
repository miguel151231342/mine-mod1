package br.knocker;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnPlacements;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.ServerChatEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = KnockerMod.ID)
public class Events {
    @SubscribeEvent
    public static void commands(RegisterCommandsEvent e) {
        e.getDispatcher().register(Commands.literal("knocker")
                .then(Commands.literal("menu").then(Commands.argument("page", IntegerArgumentType.integer(1))
                        .executes(c -> { Dialogue.menu(c.getSource().getPlayerOrException(), IntegerArgumentType.getInteger(c, "page")); return 1; })))
                .then(Commands.literal("say").then(Commands.argument("category", StringArgumentType.word())
                        .executes(c -> { Dialogue.say(c.getSource().getPlayerOrException(), StringArgumentType.getString(c, "category")); return 1; })))
                .then(Commands.literal("order").then(Commands.argument("order", StringArgumentType.word())
                        .executes(c -> {
                            ServerPlayer p = c.getSource().getPlayerOrException();
                            String o = StringArgumentType.getString(c, "order");
                            if (o.equals("gift")) Dialogue.gift(p); else Dialogue.order(p, o);
                            return 1;
                        })))
                .then(Commands.literal("bond").executes(c -> {
                    ServerPlayer p = c.getSource().getPlayerOrException();
                    p.sendSystemMessage(Component.literal("§8[ Knocker ] §7Vínculo: " + Dialogue.bond(p) + "/500"));
                    return 1;
                }))
                .then(Commands.literal("pacifist").executes(c -> {
                    ServerPlayer p = c.getSource().getPlayerOrException();
                    boolean on = !Dialogue.pacifist(p);
                    Dialogue.data(p).putBoolean("knockerPacifist", on);
                    p.sendSystemMessage(Component.literal(on ? "§8[ Knocker ] §7Combate desativado. Ele só vai ameaçar."
                            : "§8[ Knocker ] §cCombate ativado."));
                    return 1;
                })));
    }

    @SubscribeEvent
    public static void chat(ServerChatEvent e) {
        ServerPlayer p = e.getPlayer();
        String text = e.getRawText();
        p.server.execute(() -> Dialogue.chat(p, text));
    }

    @SubscribeEvent
    public static void login(PlayerEvent.PlayerLoggedInEvent e) {
        var p = e.getEntity();
        if (!p.getInventory().contains(new ItemStack(KnockerMod.WHISPER.get())))
            p.getInventory().add(new ItemStack(KnockerMod.WHISPER.get()));
    }

    /** Aparece a partir do 3o dia, a noite, longe do jogador. */
    @SubscribeEvent
    public static void spawn(TickEvent.LevelTickEvent e) {
        if (e.phase != TickEvent.Phase.END || !(e.level instanceof ServerLevel level)) return;
        if (level.dimension() != Level.OVERWORLD || level.getGameTime() % 200 != 0) return;
        if (level.getDayTime() < 48000 || level.isDay() || level.getDifficulty() == Difficulty.PEACEFUL) return;
        if (level.players().isEmpty() || !level.getEntities(KnockerMod.KNOCKER.get(), k -> true).isEmpty()) return;
        RandomSource r = level.random;
        if (r.nextInt(5) != 0) return;
        ServerPlayer p = level.players().get(r.nextInt(level.players().size()));
        double angle = r.nextDouble() * Math.PI * 2;
        int dist = 24 + r.nextInt(24);
        BlockPos at = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                p.blockPosition().offset((int) (Math.cos(angle) * dist), 0, (int) (Math.sin(angle) * dist)));
        if (!level.isLoaded(at) || !level.getBlockState(at.below()).isSolidRender(level, at.below())) return;
        if (KnockerMod.KNOCKER.get().spawn(level, at, MobSpawnType.EVENT) != null)
            level.playSound(null, at, KnockerMod.SPAWN.get(), net.minecraft.sounds.SoundSource.HOSTILE, 3f, 1f);
    }
}
