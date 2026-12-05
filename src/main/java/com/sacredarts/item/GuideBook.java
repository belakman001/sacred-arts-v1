package com.sacredarts.item;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.items.ItemHandlerHelper;

/**
 * "Welcome to Sacred Arts" — the guide book every player spawns with.
 * Updated for v0.15.0: Pure Foundation start, internal cycling & Copper ritual,
 * Path Manual at Copper..Jade, aura matching, and earned Iron Bodies.
 */
public final class GuideBook {
    public static final String TITLE = "Welcome to Sacred Arts";
    public static final String AUTHOR = "Sacred Arts";
    private static final String GIVEN_TAG = "sacredarts_guide_given";

    private static final String[] PAGES = {
        "Welcome to Sacred Arts\nThe Way opens before you. You begin at Foundation with pure madra and a diffuse core. Grow your core, ascend to Copper, choose your Path, and forge your Iron Body.",
        "Foundation & Cycling\nThere is no pure aura in the world. At Foundation, holding C performs internal cycling: it drains your madra to slowly expand your core's capacity. Stop to let passive regen refill.",
        "Reaching Copper\nAt Foundation level 5, a blue outline rings your core. Fill your madra to 100%, then hold Sneak + C to condense your core past empty down to half health. You awaken Copper Sight and Regeneration II.",
        "Choosing Your Path\nFind a Path Manual in an Abandoned Shrine's chiseled bookshelf (or craft one). From Copper until Gold, use it to choose one of the six Paths. A Remnant Core can reroll your Path later.",
        "The Six Paths\nBlack Flame - Fire, Destruction. Twin Stars - Light, Force. Endless Sword - Sword, Force. Hollow King - Shadow, Force. White Fox - Light, Dream. Sandviper - Blood, Life.",
        "Aura Matching\nOnce you walk a Path, ambient aura matters while cycling. Cycling in aura matching your Path refills your core faster and gathers vital aura. Cycling in mismatched aura hurts your channels.",
        "Forging an Iron Body\nAt Copper level 10, earn your Iron Body through hardship:\n- Bloodforged: bitten by a Sandviper, drink its Blood Vial, cycle 10s.\n- Raindrop: dodge 15 arrows while cycling.",
        "Iron Bodies II\n- Steelborn: stand on magma to half a heart, then crouch + cycle 20s.\n- Skyhunter: eat 5 golden carrots while cycling.\n- Mountainroot: mine 15 iron ore while cycling.\n- Basic: fill to 100% and Sneak + C.",
        "The Purge Ritual\nA Basic Iron Body grants +5 hearts but caps at Truegold. Before advancing to Jade, fill madra to 100% and Sneak + C to purge your limits to half a heart, forging a Perfect Body (+10 hearts, no cap).",
        "Jade and Gold\nIron: 25 mastery to reach Jade. Jade: 50 mastery, 5,000 madra cycled, and a chosen Path to reach Lowgold and manifest your Goldsign. Lowgold: 100 mastery to Highgold. Highgold: 150 to Truegold.",
        "Sight and Sense\nCopper Sight (G) reveals drifting aura motes, ore veins below, and nearby hostiles. Jade Sense (J) reveals all living things color-coded by threat; look at a creature to scan its spirit.",
        "Aura Colors\nFire is orange (deserts, badlands, Nether). Water is blue (oceans, rivers, swamps, snow). Earth is brown (mountains, deep dark, below Y 0). Wind is pale (mountains, snow, beaches, plains).",
        "Aura Colors II\nLife is green (jungles, forests, plains). Shadow is purple (deep dark, below Y 0, Nether, End). Blood is dark red (swamps). Force is violet (mountains, End). Dream is pink. Light is gold.",
        "Aura in the Moment\nAura answers to events too. Blood rises after you strike a foe. Dream gathers in villages at night. Wind lives above Y 120. Destruction flares at explosions. Swords breathe Sword aura.",
        "Keys of the Way\nV, B, N, M: techniques. Sneak + M: ultimate. Hold C: cycle. Sneak + C: condense/purge ritual. K: Sacred Arts menu. G: Copper Sight. J: Jade Sense. Walk the Way well."
    };

    private GuideBook() {
    }

    public static String[] getPages() {
        return PAGES;
    }

    public static boolean isGuideBook(ItemStack stack) {
        if (stack.isEmpty() || !stack.is(Items.WRITTEN_BOOK)) return false;
        CompoundTag tag = stack.getTag();
        return tag != null && TITLE.equals(tag.getString("title")) && AUTHOR.equals(tag.getString("author"));
    }

    public static ItemStack create() {
        ItemStack book = new ItemStack(Items.WRITTEN_BOOK);
        CompoundTag tag = new CompoundTag();
        tag.putString("title", TITLE);
        tag.putString("author", AUTHOR);
        ListTag pages = new ListTag();
        for (String page : PAGES) {
            pages.add(StringTag.valueOf(Component.Serializer.toJson(Component.literal(page))));
        }
        tag.put("pages", pages);
        book.setTag(tag);
        return book;
    }

    public static void giveIfFirstLogin(ServerPlayer player) {
        CompoundTag data = player.getPersistentData();
        if (data.getBoolean(GIVEN_TAG)) return;
        data.putBoolean(GIVEN_TAG, true);
        ItemHandlerHelper.giveItemToPlayer(player, create());
    }
}
