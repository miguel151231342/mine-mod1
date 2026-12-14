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
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.registries.ForgeRegistries;
import java.text.Normalizer;
import java.util.Locale;
import java.util.regex.Pattern;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Objects;

public class Dialogue {
    private static final String[][][] PAGES = {
        {{"whoAreYou", "Quem é você?"}, {"areYouWatching", "Você está me observando?"}, {"areYouReal", "Você é real?"}, {"whyMe", "Por que eu?"}, {"howLong", "Há quanto tempo está aqui?"}, {"whatDoYouWant", "O que você quer?"}, {"findMe", "Me encontre"}, {"help", "Ajuda"}},
        {{"goAway", "Vá embora"}, {"notScared", "Não tenho medo de você"}, {"iKnow", "Sei que você está aqui"}, {"iLoveYou", "Eu te amo"}, {"dontGo", "Não vá embora"}, {"sorry", "Desculpe"}, {"hello", "Oi"}, {"goodbye", "Tchau"}, {"youreNotReal", "Você não é real"}, {"doYouSleep", "Você alguma vez dorme?"}, {"areYouFollowing", "Você está me seguindo?"}, {"thankYou", "Obrigado"}, {"yes", "Sim"}, {"no", "Não"}, {"iMissYou", "Sinto sua falta"}, {"proveIt", "Prove que gosta de mim"}},
        {{"silence", "..."}, {"pleaseLeave", "Me deixe em paz"}, {"iCanHearYou", "Ouço a sua respiração"}, {"stopWatching", "Pare de me observar"}, {"comeCloser", "Aproxime-se"}, {"iSeeYou", "Eu te vejo"}, {"beenThinking", "Pensei em você"}, {"needFood", "Preciso encontrar comida"}, {"goingMining", "Vou à mina"}, {"builtHouse", "Construí uma casa"}, {"findVillage", "Preciso achar uma aldeia"}, {"findCave", "Vou procurar uma caverna"}},
        {{"missedYou", "Senti sua falta"}, {"stayWithMe", "Fique comigo"}, {"notYours", "Não sou sua"}, {"youScareMe", "Você me assusta"}, {"whatAreYou", "O que é você?"}, {"doneBefore", "Já fez isso antes?"}, {"caughtYou", "Te peguei"}, {"pathetic", "Você é um pouco patético"}, {"whereDay", "Aonde você vai de dia?"}, {"tellTrue", "Me diga algo verdadeiro"}},
        {{"wereYouHuman", "Você já foi humano?"}, {"whatDidTheyDo", "O que fizeram com você?"}, {"whyChooseYou", "Por que te escolheram?"}, {"whatHappenedAfter", "O que aconteceu depois?"}, {"rememberLooks", "Como você era antes?"}, {"rememberName", "Lembra do seu nome?"}},
        {{"thinkOfMe", "O que pensa de mim?"}, {"afraidOf", "Tem medo de algo?"}, {"whenNotHere", "O que faz quando não estou?"}, {"secret", "Me conte um segredo"}, {"goodNight", "Boa noite"}, {"goodMorning", "Bom dia"}, {"doYouRemember", "Você se lembra de mim?"}, {"beFriends", "Quer ser meu amigo?"}, {"imSad", "Estou triste"}, {"whatDoYouLike", "Do que você gosta?"}, {"romantic", "Algo romântico"}, {"compliment", "Um elogio"}, {"poem", "Um poema"}, {"doYouLoveMe", "Você me ama?"}, {"howMuch", "Quanto você me ama?"}}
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
        p.sendSystemMessage(button("Sente-se", "/knocker order sit").append(" ").append(button("Levante-se", "/knocker order stand"))
                .append(" ").append(button("Me siga", "/knocker order follow")).append(" ").append(button("Não me siga", "/knocker order unfollow"))
                .append(" ").append(button("Presente", "/knocker order gift")));
        p.sendSystemMessage(button("Próxima página", "/knocker menu " + (page % PAGES.length + 1))
                .append(" ").append(button("Vínculo", "/knocker bond"))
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
            p.sendSystemMessage(Component.literal("§8[ Knocker ]  " + color + text));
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

    private static JsonElement resource(String path) {
        try (Reader r = new InputStreamReader(Objects.requireNonNull(
                Dialogue.class.getResourceAsStream(path)), StandardCharsets.UTF_8)) {
            return JsonParser.parseReader(r);
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }

    private static Knocker near(ServerPlayer p, double range) {
        for (Knocker k : p.serverLevel().getEntities(KnockerMod.KNOCKER.get(), e -> true))
            if (k.distanceTo(p) <= range) return k;
        return null;
    }

    public static void order(ServerPlayer p, String order) {
        if (order.equals("follow") || order.equals("unfollow")) {
            boolean follow = order.equals("follow");
            data(p).putBoolean("knockerNoFollow", !follow);
            speak(p, follow ? "followOn" : "followOff");
            return;
        }
        Knocker k = near(p, 24);
        if (k == null) return;
        boolean sit = order.equals("sit");
        float[] chance = {0f, 0.10f, 0.30f, 0.55f};
        if (sit && p.getRandom().nextFloat() >= chance[tier(p)]) {
            speak(p, "sitRefuse");
            return;
        }
        k.setSitting(sit);
        speak(p, sit ? "sitObey" : "standUp");
    }

    public static void gift(ServerPlayer p) {
        if (bond(p) < 500) {
            p.sendSystemMessage(Component.literal("§8[ Knocker ]  §7Ainda não. Quando você me amar de verdade, terei algo para você."));
            return;
        }
        long now = p.serverLevel().getGameTime();
        if (now < data(p).getLong("knockerGiftNext")) return;
        data(p).putLong("knockerGiftNext", now + 6000);
        JsonArray pool = resource("/knocker_presentes.json").getAsJsonArray();
        int total = 0;
        for (JsonElement g : pool) total += g.getAsJsonArray().get(3).getAsInt();
        int roll = p.getRandom().nextInt(total);
        for (JsonElement element : pool) {
            JsonArray g = element.getAsJsonArray();
            roll -= g.get(3).getAsInt();
            if (roll >= 0) continue;
            int min = g.get(1).getAsInt(), max = g.get(2).getAsInt();
            ItemStack stack = new ItemStack(ForgeRegistries.ITEMS.getValue(new ResourceLocation(g.get(0).getAsString())),
                    min + p.getRandom().nextInt(max - min + 1));
            give(p, stack);
            speak(p, "GIFT_LINES");
            p.sendSystemMessage(Component.literal("§8[ Knocker ]  §4" + g.get(4).getAsString()));
            return;
        }
    }

    private static void give(ServerPlayer p, ItemStack stack) {
        p.getInventory().add(stack);
        if (!stack.isEmpty()) p.drop(stack, false);
    }

    public static void book(ServerPlayer p) {
        if (bond(p) < 300 || data(p).getBoolean("knockerBook") || near(p, 16) == null) return;
        data(p).putBoolean("knockerBook", true);
        ItemStack book = new ItemStack(Items.WRITTEN_BOOK);
        ListTag pages = new ListTag();
        pages.add(StringTag.valueOf(Component.Serializer.toJson(Component.literal("gosto muito que você não cuide das suas coisas, esteja sempre distraíd• e não perceba que te observo aliás obrigado pelo pão que você deixa nos baús está delicioso :D"))));
        book.getOrCreateTag().putString("title", "Livro do Knocker");
        book.getOrCreateTag().putString("author", "Knocker");
        book.getOrCreateTag().put("pages", pages);
        give(p, book);
        speak(p, "BOOK_GIFT_LINES");
    }

    public static void chat(ServerPlayer p, String message) {
        String text = Normalizer.normalize(message.toLowerCase(Locale.ROOT), Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "").replaceAll("[?!.,;:()\"'*_~-]", " ").replaceAll("\\s+", " ").trim();
        if (text.isEmpty()) return;
        String action = null;
        boolean anywhere = false;
        if (text.matches("sim|claro|aham|com certeza|ok|ta bem|esta bem|certo|pode ser")) action = "q_yes";
        else if (text.matches("nao|nop|nope|de jeito nenhum|de forma alguma|nem pensar")) action = "q_no";
        else for (JsonElement element : resource("/knocker_chat.json").getAsJsonArray()) {
            JsonArray t = element.getAsJsonArray();
            if (Pattern.compile(t.get(0).getAsString()).matcher(text).find()) {
                action = t.get(1).getAsString();
                anywhere = t.get(2).getAsBoolean();
                break;
            }
        }
        if (!anywhere && near(p, 24) == null) return;
        if (action == null) {
            if (p.getRandom().nextBoolean()) speak(p, "CHAT_FALLBACK");
        } else if (action.equals("!gift")) gift(p);
        else if (action.startsWith("!")) order(p, action.substring(1));
        else if (action.startsWith("BOOK") || action.startsWith("BREAD")) speak(p, action);
        else say(p, action);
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
