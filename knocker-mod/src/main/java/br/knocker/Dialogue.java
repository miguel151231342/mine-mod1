package br.knocker;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.player.Player;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Objects;

public class Dialogue {
    private static final String[][][] PAGES = {
        {{"whoAreYou", "¿Quién eres?"}, {"areYouWatching", "¿Me estás vigilando?"}, {"areYouReal", "¿Eres real?"}, {"whyMe", "¿Por qué yo?"}, {"howLong", "¿Cuánto tiempo llevas allí?"}, {"whatDoYouWant", "¿Qué quieres?"}, {"doYouSleep", "¿Acaso no duermes?"}, {"areYouFollowing", "¿Me estás siguiendo?"}},
        {{"goAway", "Vete"}, {"notScared", "No te tengo miedo"}, {"iKnow", "Sé que estás aquí"}, {"iLoveYou", "Te amo"}, {"dontGo", "No te vayas"}, {"sorry", "Lo siento"}, {"goodbye", "Adiós"}, {"youreNotReal", "No eres real"}},
        {{"silence", "..."}, {"pleaseLeave", "Por favor déjame en paz"}, {"iCanHearYou", "Puedo oír tu respiración"}, {"stopWatching", "Deja de vigilarme"}, {"comeCloser", "Acércate"}, {"iSeeYou", "Te veo"}, {"beenThinking", "He estado pensando en ti"}, {"findMe", "Encuéntrame"}, {"help", "Ayuda"}},
        {{"missedYou", "Te extraño"}, {"stayWithMe", "Quédate conmigo"}, {"notYours", "No soy tuyo"}, {"youScareMe", "Me asustaste"}, {"whatAreYou", "¿Qué eres?"}, {"doneBefore", "¿Has hecho esto antes?"}, {"caughtYou", "Te atrapé"}, {"pathetic", "Eres algo patético"}, {"whereDay", "¿A dónde vas durante el día?"}, {"tellTrue", "Dime algo de verdad"}},
        {{"wereYouHuman", "¿Alguna vez fuiste humano?"}, {"whatDidTheyDo", "¿Qué te hicieron?"}, {"whyChooseYou", "¿Sabes por qué te eligieron?"}, {"whatHappenedAfter", "¿Qué pasó después?"}}
    };
    private static final String[] COLORS = {"§7", "§6", "§d", "§4"};
    private static JsonObject lines;

    private static JsonObject lines() {
        if (lines == null) {
            try (Reader r = new InputStreamReader(Objects.requireNonNull(
                    Dialogue.class.getResourceAsStream("/knocker_dialogos.json")), StandardCharsets.UTF_8)) {
                lines = JsonParser.parseReader(r).getAsJsonObject();
            } catch (Exception e) {
                throw new IllegalStateException(e);
            }
        }
        return lines;
    }

    public static CompoundTag data(Player p) {
        CompoundTag root = p.getPersistentData();
        if (!root.contains(Player.PERSISTED_NBT_TAG)) root.put(Player.PERSISTED_NBT_TAG, new CompoundTag());
        return root.getCompound(Player.PERSISTED_NBT_TAG);
    }

    public static int bond(Player p) { return data(p).getInt("knockerBond"); }
    public static int tier(Player p) { int b = bond(p); return b >= 400 ? 3 : b >= 250 ? 2 : b >= 100 ? 1 : 0; }
    public static boolean pacifist(Player p) { return data(p).getBoolean("knockerPacifist"); }
    public static void addBond(Player p, int n) { data(p).putInt("knockerBond", Math.min(500, bond(p) + n)); }

    private static MutableComponent button(String label, String command) {
        return Component.literal("[" + label + "]").withStyle(s -> s.withColor(ChatFormatting.GRAY)
                .withClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, command)));
    }

    public static void menu(ServerPlayer p, int page) {
        if (page < 1 || page > PAGES.length) page = 1;
        p.sendSystemMessage(Component.literal("§8--- The Knocker (" + page + "/" + PAGES.length + ") ---"));
        for (String[] option : PAGES[page - 1]) p.sendSystemMessage(button(option[1], "/knocker say " + option[0]));
        p.sendSystemMessage(button("Página siguiente", "/knocker menu " + (page % PAGES.length + 1))
                .append(" ").append(button("Relación", "/knocker bond"))
                .append(" ").append(button(pacifist(p) ? "Combate: OFF" : "Combate: ON", "/knocker pacifist")));
    }

    public static void speak(ServerPlayer p, String category) {
        if (!lines().has(category)) return;
        JsonArray pool = lines().getAsJsonArray(category).get(tier(p)).getAsJsonArray();
        JsonElement line = pool.get(p.getRandom().nextInt(pool.size()));
        String color = COLORS[tier(p)];
        List<JsonElement> parts = line.isJsonArray() ? line.getAsJsonArray().asList() : List.of(line);
        for (JsonElement part : parts) {
            String text = part.getAsString().replace("{name}", p.getGameProfile().getName());
            p.sendSystemMessage(Component.literal("§8[ The Knocker ]  " + color + text));
        }
    }

    public static void say(ServerPlayer p, String category) {
        if (category.equals("threats") || category.startsWith("remember") || category.equals("ambient")
                || !lines().has(category)) return;
        CompoundTag d = data(p);
        long now = p.serverLevel().getGameTime();
        if (now - d.getLong("knockerLast") < 20) return;
        d.putLong("knockerLast", now);

        if (category.equals("findMe") || category.equals("help")) bring(p);

        String reply = category;
        boolean leaving = category.equals("goAway") || category.equals("pleaseLeave");
        if (d.getBoolean("knockerGoAway") && !leaving && !category.equals("sorry")) {
            d.remove("knockerGoAway");
            reply = "rememberGoAway";
        } else if (d.getBoolean("knockerLove") && !category.equals("iLoveYou")) {
            d.remove("knockerLove");
            if (p.getRandom().nextFloat() < 0.4f) reply = "rememberILoveYou";
        }
        if (leaving) d.putBoolean("knockerGoAway", true);
        if (category.equals("iLoveYou")) d.putBoolean("knockerLove", true);

        speak(p, reply);
        int gain = leaving ? 0 : (category.equals("iLoveYou") || category.equals("missedYou")) ? 2 : 1;
        addBond(p, gain);
    }

    private static void bring(ServerPlayer p) {
        ServerLevel level = p.serverLevel();
        var found = level.getEntities(KnockerMod.KNOCKER.get(), e -> true);
        if (found.isEmpty()) {
            Knocker k = KnockerMod.KNOCKER.get().spawn(level, p.blockPosition().offset(3, 0, 3), MobSpawnType.MOB_SUMMONED);
            if (k != null) k.summoned = true;
        } else {
            found.get(0).summoned = true;
            found.get(0).teleportTo(p.getX() + 3, p.getY(), p.getZ() + 3);
        }
    }
}
