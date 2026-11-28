# Sacred Arts — Design Document (v1 draft, 2026-10-21)

A Cradle-inspired cultivation mod for Minecraft 1.20.1 (Forge). Format modeled on
**The Awakening** mod: crisis/trigger enrollment → themed power kit → stamina-gated
abilities → dual progression (power mastery + character stats) → in-game goals menu.

> **IP posture:** Unofficial fan work. "Cradle" appears nowhere in the project title,
> logo, or textures. Description carries: "Unofficial fan work inspired by the
> Cradle series by Will Wight. Not affiliated with or endorsed by Will Wight or
> Hidden Gnome Publishing." No book text, no official art — all original assets.

## Core loop

1. **Enroll:** At Foundation, use a **Foundation Manual** (craftable: book + copper).
   The Path chooses you — one is assigned at random from the launch pool, weighted
   evenly. (Mirrors The Awakening's "the power chooses you.")
2. **Cycle & fight:** Abilities cost **madra** (no cooldowns — if you can pay, you can
   cast). Hold the **Cycle key** to draw in vital aura and refill madra faster.
3. **Master your Path:** Fighting with techniques raises **Path Mastery**, unlocking
   and strengthening techniques.
4. **Advance:** Hit the mastery threshold, then complete an **advancement trial**
   (mob-kill quota or mini-boss) to rise to the next stage.
5. **Reroll:** A craftable **Remnant Core** lets you abandon your Path and be
   re-assigned (The Awakening's Catalyst equivalent).

## Madra

- Every player has a **madra pool** (max grows each stage) shown as a HUD bar.
- Passive regen is slow; **cycling** (sneak + Cycle key, standing still) refills fast
  but leaves you vulnerable — the core risk/reward beat.
- All numbers data-driven via server config.

## Cycling techniques (designed 2026-11-25, not yet built)

Everyone starts with the **same** cycling technique — Lindon's own self-created one,
clunky and inefficient, but it works. It carries you up through **Jade**. You **cannot
advance to Lowgold or higher** unless you find a better cycling technique.

**The three better techniques (more may be added later):**
1. **Heaven and Earth Purification Wheel** — harder and slower, but it refines the
   madra instead of just moving it faster. Over time it grows the core's capacity
   (bigger madra pool). The capacity technique.
2. **(Placeholder name)** — the opposite. It does not really grow the madra pool,
   but it makes **passive regeneration faster**. The regen technique.
3. **(Placeholder name)** — a **balance** between the two: some capacity growth,
   some faster regen. The balanced technique.

**Aura matching (applies to active cycling):**
- Cycling in aura that is **not** part of your Path **hurts you**.
- Cycling in an area rich in your Path's vital aura **refills your core faster**.

**Natural treasures:** every aura type has a natural treasure that gives off its aura
the way swords give off sword aura when held or lying on the ground. **3 tiers** of
each treasure — like better swords, higher tiers produce better / more aura.

**Answers (2026-11-25):**
- **Learning a better technique:** found in a **new structure like the shrine** (a
  technique structure). Possibly also a **wandering teacher** — to be worked on later.
- **Mismatched aura hurt:** **health damage** while actively cycling mismatched aura;
  it damages your **channels** — the channel-damage mechanic needs further development.
- **Natural treasures:** **items you carry**, found in **structure loot tables**,
  **can be placed**, covering **all 12 aura types**.

## Advancement ladder

| Stage | Trial to advance | Unlock |
|---|---|---|
| Foundation | — (start) | Madra pool, Path assignment |
| Copper | Cycle 500 madra total | **Copper Sight** — living entities glow through walls (short range) |
| Iron | Mastery 25 + defeat 20 hostile mobs | **Choose an Iron Body** (permanent, 1 of 3): Bloodforged (regen), Raindrop (speed/dodge), Oakheart (+max health) |
| Jade | Mastery 50 + cycle 2,500 madra | Perfect cycling (2× regen), spiritual sense (longer radar) |
| Lowgold | Defeat a Gold-rank Remnant | Adopt the Remnant → **Goldsign** (Path-themed cosmetic + small perk) |
| Highgold | Mastery 100 + advancement trial | Technique power tier II |
| Truegold | Defeat the Remnant Tyrant | Technique power tier III, prestige title |
| Underlord → Monarch | **v2** | Soulfire, revelations, Icons/Authority (Sage), body-spirit merge (Herald), Monarch |

v1 MVP caps playable advancement at **Truegold**; the Lord realm and beyond ship in v2
(data structures built to support them from day one).

## Stage-by-stage redesign (2026-11-25, in progress)

### Foundation → Copper
- **Path choice moves to Copper — a free pick.** You do NOT choose a Path at Foundation.
  You start **pure** (pure madra only) and choose your Path freely among the available
  Paths. More Paths will be added later, so there will be more choices.
- **Correction (2026-11-25):** you can choose your Path **at any time from Copper
  until Jade**, as long as you have a **Path Manual** — the Foundation Manual, renamed.
  The Path Manual is consumed when you choose. The choice is NOT locked to the Copper
  advancement moment. To advance from **Jade to Gold you need a Path**. (Open edge
  case: what if you reach Jade without a Path — can you still choose, or are you
  stuck? To resolve when designing Jade → Gold.)
- **No pure madra in the world.** There is no pure vital aura ambiently. At Foundation
  all cycling is **internal** (the mod already has no pure ambient aura type).
- **Internal cycling (Foundation):** the starter method — Lindon's clunky self-made
  technique. It **drains your madra while you cycle**, but the return is that your
  **madra pool slowly grows**. The Foundation loop: passive regen fills your small pool,
  internal cycling spends it to grow max, repeat until you are ready for Copper.
  **When your pool is empty, cycling stops** until passive regen brings it back to at
  least **5%** of max.
- **Advancement ritual (Copper):** when you reach **max Foundation level**, a **blue
  outline** appears around your hazy core. Let your madra fill to **100%**, then
  **sneak (shift) while cycling** to condense your core. Cycling past empty does a
  little damage; you watch the core shrink and solidify. When it becomes a ball, you
  are at **half health** — then you get **Regeneration II for 5 seconds**, your
  **Copper Sight activates for the first time** (you see lots of aura for **3 seconds**),
  and the **big achievement sound** (challenge-complete toast) plays.
- **HUD — Core orb:** replaces the madra bar + numbers. An image of your core on the
  **side of the screen**, with **glowing liquid inside showing how full your core is**.
  Liquid color follows your Path (pale at Foundation/pure). **Core appearance:** at
  Foundation the core looks **wispy and diffuse as it grows**; at Copper it **shrinks
  again but is more defined**.

### Copper → Iron
- **Prerequisite:** be at **max level Copper** (level 10) before you can start getting
  your Iron Body. Getting the Iron Body is the **last step** in advancement to Iron.
- **The body is earned, not picked.** No more selection screen — the Iron Body you get
  is the one whose forging you complete. First forging completed locks it in; the body
  is permanent — **except** you can use the **Purge ritual** to upgrade from the
  **Basic Iron Body to the Perfect Iron Body** before advancing to Jade. Purge to Perfect
  is the **only** upgrade — you cannot complete a forging after reaching Iron.
- **The Purge ritual (Basic → Perfect):** like the Copper ritual but harsher — fill your
  madra to 100%, then shift+cycle to purge the Basic body's limitations. It drops you
  to half a heart and you reforge as Perfect. Must be done **before advancing to Jade**
  — if you advance to Jade with Basic, you are **stuck with Basic** (and its Truegold cap).
- **Universal Iron advancement beats:** **+5 hearts** max health; **shedding of
  impurities** — black slime particles coming off you; the **big advancement sound**;
  your **core condenses down again** like it did at Copper.
- **The Iron Bodies (8):**
  - **Bloodforged (Advanced Perfect):** bit by a **sandviper** (entity to be built) —
    Poison III until you die or complete the transformation. Consume a **blood vial**
    (a drop from the sandviper) and instead of killing you it brings you to **half a
    heart**; then **cycle ~10s** until the transformation completes. Gives **poison
    resistance**; while missing hearts you get **Regeneration II** until full, at the
    cost of madra (no madra = no regen). The madra cost should be **steep** — exact rate
    TBD via playtesting.
  - **Raindrop (Advanced Perfect):** **dodge 15 arrows while cycling.** Gives **step
    height 1** and **speed comparable to Speed II**. (Tracking: near-miss detection —
    an arrow entering ~2 blocks that then misses counts. Cycling allows movement — the
    code does not force stillness.)
  - **Steelborn (Advanced Perfect):** **stand on a magma block until half a heart**,
    then **crouch and cycle ~20s** until you advance. (Crouching prevents magma damage,
    so the channel is safe.) Gives **Strength I** at Iron, then **Str II at Lowgold,
    Str III at Truegold, Str IV at Overlord, Str V at Sage/Herald**.
  - **Puppeteer's (Advanced Perfect):** **complete a parkour course while cycling**
    (course to be built later). Gives **Jump II** and **Speed I**.
  - **Skyhunter (Perfect):** **eat 5 golden carrots while cycling.** Gives **night
    vision, always on**.
  - **Mountainroot (Perfect):** **mine 15 iron while cycling.** Gives **full knockback
    immunity** and **extra knockback comparable to Knockback II**.
  - **Perfect (Perfect):** via the **Purge ritual** from Basic (before Lowgold). No stage
    cap (unlike Basic) and **+5 additional hearts** on top of the universal +5 (total
    +10 hearts). No unique perk — the extra health and the removed cap are the benefit.
  - **Basic (Basic):** same ritual as Foundation → Copper (fill, shift+cycle to
    condense). Gives the universal **+5 hearts** (no extra); advancement **caps at
    Truegold** (can never become Underlord).
- **Hearts rule:** only the generic Perfect gets **+10 hearts** (universal +5, extra +5)
  and no special ability. Every other body with a special ability gets the universal
  **+5 hearts** plus its ability. Basic gets +5 hearts, no ability, and caps at Truegold.
- **Oakheart is retired** (not in the new roster).

### Iron → Jade
- **Three options** to advance from Iron to Jade (choose one):
  1. **Contract with a sacred beast** — like Lindon and Orthos in *Blackflame* (book 3). The beast shares its power and pushes your core to Jade. The contracted beast must be **Jade or higher**. This plugs into the beast contract system (fox, serpent, crane, tortoise — the tortoise contract is the Orthos story).
  2. **Condense it yourself** — the solo road. Cycle until your core exceeds its capacity and you form the **spiral** in your core on your own. Slower, no beast needed, all you.
  3. **The Jade pill** — the expensive shortcut. A **Soul Smithed** pill (rare ingredients) that forces the advancement when consumed. No beast to find, no long grind — but the rarity/cost is the price.
- **What Jade gives:** a **spiritual sense** (Jade senses — feel madra and other people's madra). The core **spirals**, condensing madra quality, speeding recovery, increasing control. (In the books: 'Iron had come with a new body, and Jade with a new soul.')
- **Jade → Gold requires a Path** (see Foundation → Copper). Open edge case: what if you reach Jade without a Path — can you still choose, or are you stuck? To resolve when designing Jade → Gold.

## Soul Smithing (designed 2026-11-25, not yet built)
- **What it is:** the craft of forging items from spirit and madra. A Soul Smith takes **bindings** (the heart of a dead Remnant — the colored Remnant Cores are bindings) and forges them into weapons, constructs, and pills. (In the books: 'We work with these like a blacksmith works with iron.' — Fisher Gesha, *Soulsmith*.)
- **The bench (designed 2026-11-26):** the **Soulsmithing Bench**, a slim **2×1 or 3×1** bench (Kaleb is designing the model in Blockbench) with the **Goldsteel anvil in the middle**. Built early — as soon as you have halfsilver + goldsteel. Upgrades to the **Soulforge** later for soul matter + wintersteel.
- **The process — not a crafting grid:** you **place the materials physically on the bench** (binding, scales, chips, other parts), then **use the tools in a specific order** — a **script** — to forge the construct or weapon. Each recipe has its own script to learn (in the books, Soulsmiths memorize scripts).
- **The three Goldsteel tools:** **Hook** — holds materials in place and **slices/cuts the dead matter** to shape (mostly for the dead material, not the binding itself); **Tongs** — hold the binding/core steady; **Hammer** — final shaping on the anvil. The standard sequence is **hook → tongs → hammer**.
- **The drudge (designed 2026-11-26):** a construct assistant — a **floating toolbox, crab-like** (brass body, little tool arms, hovers by the bench). In the books: a Soulsmith's toolbox/encyclopedia that **scans Remnants for bindings**. You **build it yourself** as one of your early Soul Smithed constructs. **Recipe:** a **remnant core (binding)** + a **halfsilver body** + **goldsteel outside and appendages** (not wintersteel — Kaleb corrected this). The **binding's type decides the drudge's shape** — e.g. a fire binding gives a bird, a water binding gives a floating turtle. **Role:** scans a binding to **reveal its script** before you forge, and holds tricky pieces steady while you work. **When you need one:** simple **melee weapons with a simple binding** can be made with just the Goldsteel tools, no drudge; **launcher constructs and more complicated things** need the drudge. Progression: bench → simple weapons on your own → build the drudge → complicated constructs. **Later:** a **mind spirit** (like Dross) that serves the same purpose as a drudge and can do even more.
- **Materials / currency:** **madra scales** (gems of physical, compressed madra) and **halfsilver chips** (small pieces of halfsilver). These are the currency for Soul Smithing trades.
- **The Jade pill:** a Soul Smithed consumable that forces advancement from Iron to Jade. Made from rare ingredients (including a binding). The rarity/cost is the price of the shortcut.
- **Villagers as sacred artists:** some villagers can become sacred artists with jobs:
  - **Soul Smith:** the forger. Takes bindings, with either some scales or halfsilver chips, and gives **weapons and constructs** in return.
  - **Refiner:** takes raw materials and scales or halfsilver chips and trades **elixirs or pills** in return.
  - **Cleaner:** a street sweeper that keeps the village clean (like the cleaning crews in Blackflame city / Serpent's Grave). A flavor/ambience role.
- **Bindings:** the colored Remnant Cores (black, gold, red, blue, light green) are bindings — the Soul Smithing material. The cores are in-game as plain items for now, awaiting the Soul Smithing implementation.

## New ores (designed 2026-11-25, mechanics + vanilla tiers added 2026-11-26, not yet built)
- **Four exotic metals** from the books, in tier order (rarest at the top): Halfsilver → Goldsteel → Wintersteel → Soulmetal. These are the badge metals for the Lord realm and above (the full badge order is Copper, Iron, Jade, Gold, Halfsilver, Goldsteel, Wintersteel, Soulmetal).
- **Halfsilver** — bright silver with glittering sparks like stars. Inherently **disrupts madra**: proximity makes cycling difficult, and closed loops (chains, cuffs) can hobble the spirit. Mined on Mount Venture (Sacred Valley); in the mod, found **high up in mountains**. Uses: weapons, Soulsmithing tools (tongs), parasite rings, prison cuffs. Poisonous. Badge metal for the Lord realm.
  - **Mechanics:** cuffs **restrict the wearer's spirit a little**; weapons **disrupt the madra of the person being attacked** on hit. The wielder gets faint feedback — can feel when the target's madra stutters. Whether the disruption scales with the wielder's level is open.
  - **Vanilla tier:** slightly **above iron**, below diamond.
- **Goldsteel** — gold in color, reflects a vibrant white. Ideal for **soulsmithing tools** — capable of interacting physically with virtually all madra. Mined on Mount Venture. The Golden Sword School's Path is named for the goldsteel swords they use. In the mod, found **deeper underground** than halfsilver.
  - **Mechanics:** the **Soulsmithing metal** — Gesha's tools are all goldsteel. Used for the tools, anvils, and implements that handle madra without cracking. **Gatekeeper:** only Goldsteel tools can work Wintersteel and Soulmetal.
  - **Vanilla tier:** **iron-level durability, but acts like gold** — fast, enchants beautifully, built for precision work.
- **Wintersteel** — rare, mined at Sky's Edge (west of Sacred Valley). Forms in the ground when **sword madra and earth aura** interact. A blade made from it feels like a combination of **ice and sword madra** to spiritual senses. Historically the **symbol of a true Sage**. In the mod, found **deep in frozen caves**; cold blue-white, brittle to work.
  - **Mechanics:** weapons **store a charge of cold madra** — one big hit that **slows or briefly numbs the target's madra flow**. Swinging too much without letting it rest **stresses the weapon**, which then needs repair. **Shaped by willpower** — working it takes focus/willpower (the exact willpower source and mechanic are deferred to the Underlord → Monarch design, where willpower lives).
  - **Vanilla tier:** slightly **above diamond**.
- **Soulmetal** — the eighth badge metal, the top of the ladder. The rarest of the four and the endgame-tier material. In the mod, found in **deep dark veins** that hum, where the world feels thin.
  - **Mechanics:** **soul-bound** — only someone with real advancement can even **hold it without it hurting**. Anything made from it **remembers the person who made it**: it stores a fragment of the maker's madra signature, so it works better for its maker than for anyone else. Needs the Goldsteel setup plus a lot of willpower (not yet defined).
  - **Vanilla tier:** **above netherite**.
- **In the mod:** these are new ores to mine in the world (worldgen), used in Soul Smithing and crafting. Halfsilver and goldsteel share a source (Mount Venture flavor); wintersteel is the rare one from further out; soulmetal is the rarest. Mining spread: climb high for Halfsilver, dig deep for Goldsteel, go deep and cold for Wintersteel, and find the dark humming veins for Soulmetal.

## Launch Paths (6)

Each Path grants 4 techniques (one per type) + an ultimate at high mastery.

1. **Path of Black Flame** — fire + destruction. Goldsign: draconic traits.
   - Striker: *Dragon's Breath* — piercing beam that withers as much as burns
   - Enforcer: *Burning Cloak* — speed + fire aura that ignites attackers
   - Ruler: *Void Dragon's Dance* — ring of hungry flame around the caster
   - Forger: *Cinder Claws* — forged claws, bonus melee damage
   - Ultimate: *The Dragon Descends* — colossal forged dragon strike
2. **Path of Twin Stars** — pure. Goldsign: starfield eyes.
   - Striker: *Empty Palm* — palm strike that weakens/slows (disrupts madra)
   - Enforcer: *Soul Cloak* — heightened reflexes, brief dodge chance
   - Ruler: *Hollow Domain* — field that suppresses enemy abilities
   - Forger: *Twin Barrier* — orbiting pure-madra shields
   - Ultimate: *Twin Stars Collision* — dual-core detonation
3. **Path of the Endless Sword** — sword. Goldsign: silver-streaked hair.
   - Striker: *Rippling Sword* — crescent wave of sword madra
   - Enforcer: *Flowing Sword* — flowing footwork, attack speed up
   - Ruler: *Sword Aura Field* — zone of cutting intent (damage over time)
   - Forger: *Hidden Sword* — invisible blade, next hits crit
   - Ultimate: *Final Sword* — single devastating slash
4. **Path of the Hollow King** — pure. Goldsign: faint crown shimmer.
   - Striker: *Hollow Bolt* — pure madra projectile, bonus vs. "magical" mobs
   - Enforcer: *Hollow King's Armor* — nullifies incoming ability damage
   - Ruler: *Still Air* — calms a zone, slowing projectiles/mobs
   - Forger: *Hollow King's Crown* — forged spirit-stars, homing projectiles
   - Ultimate: *Hollow King Manifest* — full nullification field + starfall
5. **Path of the White Fox** — light + dream (illusion). Goldsign: fox ears/tail shimmer.
   - Striker: *Fox Fire* — illusory flames that terrify (fear effect, low damage)
   - Enforcer: *Fox Tail* — desync: brief untargetability
   - Ruler: *Fox Dream* — confuses mobs in an area (they fight each other)
   - Forger: *Fox Mirror* — illusory double that taunts enemies
   - Ultimate: *Grand Illusion* — battlefield-wide phantasm
6. **Path of the Sandviper** — poison. Goldsign: serpent-marked arm.
   - Striker: *Venom Spit* — arcing poison glob
   - Enforcer: *Serpent's Swiftness* — speed + poison immunity
   - Ruler: *Miasma Cloud* — lingering toxic zone
   - Forger: *Venom Needles* — fan of forged poison darts
   - Ultimate: *Venom Tide* — wave of corrosive venom

Future Paths (v2+): Grasping Sky, Stellar Spear, Dawn Oath, Frozen Blade, Heart of
Twin Stars as an advanced dual-core mechanic.

## Iconic weapons & items

| Item | Acquisition | Effect |
|---|---|---|
| **Penance** | Dreadgod drop (v2), single use | One strike kills *anything* (config-toggleable) |
| **Folding Scissors** | Mid-game craft/quest | Shapeshifting dagger, damage scales with stage |
| **Suriel's Razor** | Late-game | Transforming blade: sealed (melee) / unsealed (extended reach + healing on kill) |
| **Ozriel's Scythe** | Endgame (v2) | Corruption-cleaving, massive AoE |
| **Eclipse** | Quest chain | Cane ↔ shadow bow; bow fires forged shadow arrows; sneak-use glides |
| **Wintersteel Blade** | Smithing | High-tier sword, bonus vs. armored |
| **Hunger Arm** | Remnant Tyrant drop (offhand) | Melee hits drain life + madra |
| **Dross** | Quest companion | Floating companion: highlights ores/danger, small combat buffs |
| **Thousand-Mile Cloud** | Late craft | Flying mount (slow, fragile) |
| **Eight-Man Empire Armor** | Dungeon loot | 4-piece set bonus: technique cost reduction |
| **Scripted Warhammer** | Craft | Huge slow hammer with rune shockwave |

## Mobs & bosses

- **Wild Remnants** (tiered: Copper/Iron/Jade/Gold) — ambient madra spirits; Gold-rank
  Remnant required for the Lowgold trial.
- **Remnant Tyrant** — v1 final boss gating Truegold.
- **The four Dreadgods** (Bleeding Phoenix, Weeping Dragon, Silent King, Wandering
  Titan) — v2 endgame raid bosses.
- Elites: hungry remnants, Dreadgod cultists (ambush squads).

## Structures

- **Abandoned Shrine** (built by Kaleb, 7x8x8, mossy stone brick/cobble) — spawns in
  forests (random spread, spacing 18, separation 6). A chiseled bookshelf holds the
  Foundation Manual (written in by a structure processor at generation — the Structure
  Block save kept only the "slot occupied" flag, not the placeholder book's item data),
  and a chest rolls the shrine loot table (Madra Pills, Remnant Core, Aura Vial,
  glow berries, amethyst, gold, books). Open idea: taking the manual triggers something
  via the bookshelf's redstone signal (light the rune circle, hidden compartment,
  guardian Remnant).
- **Ruined shrines** (loot: manuals, pills), **Ninecloud-style vault** (rare loot),
  **Labyrinth entrance** (v2 dungeon).

## Guide & UI

- **Sacred Arts menu** (keybind, like The Awakening's Main Menu): Path info,
  advancement progress bar, goals & rotating trials with HUD tracker.
- HUD: madra bar, technique icons with madra costs, advancement toast on stage-up.
- Keybinds: 4 technique slots + Cycle key + menu key. Fully rebindable.

## Items (consumables/systems)

- Foundation Manual (enroll), Remnant Core (reroll Path), Madra Pills (restore madra /
  boost cycling), Iron Body Reset? — **no** (Iron Body is permanent by design).
- **Soul Smithing** — see the Soul Smithing section (designed 2026-11-25). Colored Remnant Cores are bindings, the crafting material.

## Multiplayer

- Teams / friendly-fire toggle, optional unique-Path-per-player limit (server config).

## Build status (2026-10-21)

MVP core systems implemented and committed (35 Java files, zero syntax errors):
- Player capability: stage, Path, mastery, madra pool, Iron Body, Goldsign, cycling
- Madra: passive regen + hold-to-cycle, HUD bar overlay
- 6 Paths x 4 techniques + ultimate (30 total), keybind cast (V/B/N/M, sneak+M = ultimate)
- Advancement Foundation -> Truegold with trials; Copper Sight, Iron Body choice screen, Goldsign
- Items: Foundation Manual (opens Path selection menu — choose your Path, consumes the manual), Remnant Core (Path switch), Madra Pill
- Sacred Arts menu (K): Path, stage, madra/mastery/kills, Iron Body, Goldsign, advancement requirement, technique list with lock states
- Server→client data sync (login, on change, every 2s); item textures via vanilla placeholders; /sacredarts status|enroll debug commands
- Recipes, full en_us lang, server config, GitHub Actions cloud build
- Not yet in: Remnant mobs / Tyrant boss, Dreadgods, iconic weapons, Dross, Thousand-Mile Cloud,
  structures, in-game guide menu, Curios trinket integration

Next milestones: (1) playtest v0.2 (Path menu, stats menu, sync) and fix what's actually broken, (2) Remnant mob family +
Remnant Tyrant boss, (3) iconic weapons batch 1 (scissors, Wintersteel blade, hunger arm, Eclipse).

v0.2 changes (2026-10-21): enrollment changed from random Path assignment to player choice via selection menu (playtest feedback); working jar v0.1.0 delivered to Kaleb and first cloud build compiled clean after 1.20.1 API fixes.

v0.3 changes (2026-10-21): FIXED root cause of silent enrollment failure — capability attach listener used Player.class filter but Forge fires AttachCapabilitiesEvent with Entity's base class as generic type, so it never matched (verified against Forge source); now Entity.class + instanceof. HUD rewritten to read synced ClientData (client capability copy never enrolls). Manual gets enchantment glint. UI click sound on Path buttons.

v0.4 changes (2026-10-21): level system — level 1-100, XP from cycling/kills/casts (config-tunable), stage caps (Foundation 5, Copper 10, Iron 20, Jade 25, Lowgold 35, Highgold 60, Truegold 100). All techniques unlocked from enrollment; power scales with level (1 + (level-1) * powerPerLevel). K toggles the stats menu. Stats menu redesigned with Stats/Techniques tabs, level XP bar, advancement progress, and per-technique descriptions. Fox Fire reworked: sprays ender-dragon fire (cone) instead of fireballs. New commands: /sacredarts setlevel, /sacredarts setstage.

v0.5 changes (2026-10-21): Copper Sight toggle (G keybind + server packet, persisted in NBT, shown in stats menu). Fixed K not closing the menu: IN_GAME keybinds don't fire while a screen is open, so StatsScreen now handles its own close key via keyPressed.

v0.6 changes (2026-10-21): Black Flame flavor rework — Striker (Dragon's Breath) now charges a growing black ball in the hand (~1.25s) then fires a black beam (aim at fire time); Enforcer (Burning Cloak) wreathed in black/orange flames for the full speed-boost duration; Forger (Cinder Claws) reworked into a Forged Wisp entity that builds overhead for 2s (black/orange particles, hand flames on caster) then hunts the caster's look target and detonates; Ultimate (The Dragon Descends) erupts in black/orange flame. Done button removed from stats menu (K/ESC close it).

v0.7 changes (2026-10-21): Wisp moved to Void Dragon's Dance (Ruler) with a longer 3s build-up (was on Cinder Claws by mistake). Cinder Claws (Forger) is now a charging fire fist that shoots forward as a particle projectile. Striker beam reworked into a thick black beacon-beam (denser core, wider); charge-up particles made smaller. The Dragon Descends gets far more particles. Endless Sword: Striker (Rippling Sword) now throws 3 flying iron-sword blades; Enforcer (Flowing Sword) has a silver glint for its whole duration; Ruler (Sword Aura Field) is now a 10s aura — slice marks in the air, ringing steel sound, and every weapon within 20 blocks (ground or held) damages entities within 3 blocks of it.

v0.8 changes (2026-10-21): Black Flame striker beam made MUCH denser black (was mostly flame); Cinder Claw particles reduced. Sword Aura Field renamed to The Endless Sword (aura ring made louder). Rippling Sword now requires a held sword and fires crescent slash waves (invisible, sweep-trail) matching The Endless Sword's style. Hollow Bolt renamed to The Hollow Spear — glowing white trident projectiles. Hollow King's Armor now shows spectral white armor (particle shell) for its duration. Still Air renamed to The Hollow Domain (20 blocks): slows+weakens, clears active techniques/entities, silences casting for 5s. Sandviper grants poison immunity. Venom Spit/Needles now fire bright toxic-green needle projectiles.

v0.9 changes (2026-10-21): The Endless Sword ring is now a true bell (BELL_RESONATE). Twin Stars Hollow Domain now matches the Hollow King's (20-block clear + 5s silence) with white area particles (ground ring + drifting motes). The Hollow Spear is now a white beacon-beam (no more trident items). Hollow King's Armor uses faint WHITE_ASH for a translucent spectral look. Sandviper poison immunity is now event-based (bulletproof — poison can never be applied); poison clouds now target the nearest mob in the look direction instead of always landing at max range.

v0.9 hotfix (2026-10-21): MobEffectEvent.Added is NOT cancellable in 1.20.1 — the event-based poison immunity crashed the Sandviper ultimate. Removed the handler; poison immunity is tick-based removeEffect only.

v0.10 changes (2026-11-23): Copper Sight reveals the hidden world — vital aura motes drift in the air, colored by the biome's aura (12 aura types: Fire, Water, Earth, Wind, Life, Shadow, Sword, Blood, Force, Dream, Light, Destruction), streaming into the caster while cycling; ore veins are marked by their aura type. Jade Sense (J key, Jade stage+): every living thing within 32 blocks glows through walls, color-coded — hostile red, passive green, other players white — via scoreboard teams + glowing effect. Spirit Scan: look at a target with Jade Sense on to read its Path/stage/level (players) or health/spirit strength (mobs) in a readout near the crosshair. Jade Sense state synced and shown in the stats menu.

v0.11 changes (2026-11-23): Iron Body actives (F key). Bloodforged Blood Surge: 15 madra, heal 6, 15s cooldown. Raindrop Rain Step: 10 madra, forward dash + Speed II, 8s cooldown. Oakheart Deep Roots: 10 madra, 6s knockback immunity (LivingKnockBackEvent cancel) + Resistance II, 15s cooldown. Oakheart's +2 hearts of max health is now actually applied (permanent MAX_HEALTH attribute modifier — it was described but never implemented). Iron Body active shown in the stats menu with an (F) hint.

v0.12 changes (2026-11-23): Vital aura is now a real resource (0-100, gold bar under the madra bar, shown in the stats menu). Cycling in a biome that breathes your Path's aura types draws it in (+2/s, small madra trickle, motes streaming into the caster). Path affinities: Black Flame Fire+Destruction, Twin Stars Light+Force, Endless Sword Sword+Force, Hollow King Shadow+Force, White Fox Light+Dream, Sandviper Blood+Life. Aura Vial (glass bottle + amethyst shard): bottle 25 stored aura; Filled Aura Vial drinks back +25 aura and +20 madra, returns the empty vial. Remnants: slain hostile mobs have a 40% chance to leave a ghostly spirit that drifts where it died for ~60s (colored by mob type, attackable, 20 HP). Cycling near one absorbs it: +10 madra, +2 mastery, +5 XP. Foundations for Gold+ are now in place: aura feeds soulfire, Remnants feed advancement and binding.

v0.14.1 changes (2026-11-25): Launch crash fix. The fox spawn egg called .get() on the fox entity type while items were registering — but items register before entity types, so the game crashed ("Registry Object not present: sacredarts:sacred_fox"). The egg now uses ForgeSpawnEggItem, which holds the fox as a lazy Supplier and only resolves it when the egg is used.

v0.14.5 changes (2026-11-25): **SHRINE ROOT CAUSE FOUND AND FIXED.** The 0.14.4 block count proved it: /sacredarts shrine placed 0 blocks. Kaleb then ran vanilla `/place template sacredarts:abandoned_shrine` — the shrine appeared, so the template file was fine and the bug was in my code. I decompiled the real 1.20.1 StructureTemplate.placeInWorld (CFR + official mappings) and found it: processBlock gets TWO block infos — blockInfo is template-LOCAL, relativeBlockInfo carries the WORLD position — and placeInWorld uses the RETURNED info's pos() directly as the world position for setBlock. My processor returned blockInfo (local pos) for every block, so all 98 blocks were silently placed at world coords 0..6, 0..7, 0..7 (near the origin, underground) instead of at the shrine. The processor now returns relativeBlockInfo (and builds the bookshelf/chest infos from its pos/state). This also explains the worldgen absence — jigsaw uses the same placeInWorld path, so generated shrines were landing at the origin too, while /locate pointed at the empty intended spot. The vanilla /place template test also showed the bookshelf had only the placeholder book and the chest was empty (no processor ran) — with this fix the bookshelf gets the real Foundation Manual and the chest gets its loot table. Retest: /sacredarts shrine should now report ~98 blocks and the shrine should be standing right there; a FRESH world should also generate shrines naturally. Build went GREEN (run 45638801549, artifact id 15034202976). **Jar delivered Nov 25: sacredarts-0.14.5.jar (230,604 bytes), link expires Nov 27. CONFIRMED IN-GAME Nov 25: Kaleb found 2 naturally generated shrines, both with the Foundation Manual in the bookshelf and loot in the chest — worldgen + processor both working.**

v0.14.4 changes (2026-11-25): Shrine hunt, round 3 — the debug command now proves it. Read the actual .nbt: the shrine is a LOW ruin (98 solid blocks, only 5 layers tall, mostly 1–3 high — a mossy platform with low walls, bookshelves, chest, lantern), not an 8-tall building, so from the air it blends into the forest floor. The template file itself matches vanilla's format exactly (checked against pillager_outpost/base_plate.nbt). /sacredarts shrine now counts the solid blocks it just placed (expect ~98) and teleports you to the ground just outside the shrine, so there's no hunting: if the count is ~98 and you still can't see it, the placement itself is broken and we'll know for sure. Build went GREEN (run 45634403138, artifact id 15031349495). **Jar delivered Nov 25: sacredarts-0.14.4.jar (230,602 bytes), link expires Nov 27.**

v0.14.3 changes (2026-11-25): Shrine hunt, round 2. Verified the whole worldgen chain against the real vanilla files (pillager_outpost): our structure JSON, template pool, processor list and processor type are all correctly formed — the shrine's absence is not a config error. The likeliest cause: "test 4" is an old world, and chunks generated Nov 24 with the old jar keep the old (canopy-height) placement; plus the debug command used to place the shrine at the player's altitude, so flying at y=99 left a shrine floating in the sky. /sacredarts shrine now lands the shrine on the ground (OCEAN_FLOOR heightmap at your x/z, the same ground worldgen uses) and prints the exact coordinates it placed at. Also fixed: the fox spawn egg had no item model (missing-texture in the inventory) — it now uses the vanilla spawn-egg template, white with purple spots. Build went GREEN (run 45630967745, artifact id 15031505270). **Jar delivered Nov 25: sacredarts-0.14.3.jar (230,192 bytes), link expires Nov 27.**

v0.14.2 changes (2026-11-25): The 9 Sav-textured items are flat again. Kaleb didn't like the 3D boxes — reverted to item/generated sprites, exactly as they were before. Build went GREEN (run 45629282179, artifact id 15029928958). **Jar delivered Nov 25: sacredarts-0.14.2.jar (229,730 bytes), link expires Nov 27.**

v0.14 changes (2026-11-24): The "Welcome to Sacred Arts" guide book — a vanilla written book (15 pages: the six Paths and their auras, how to start, the advancement ladder with exact requirements, what each stage grants, madra and level caps, Copper Sight and Jade Sense, every aura's color and where it lives, and the keybinds). Every player spawns with it: given once on first login (persistent flag; existing players get it on next login). Contextual aura: aura now answers to what happens around you, layered over the biome's own auras — Blood for 5 seconds after you strike a foe, Dream on a night in a village (villagers within 32 blocks), Wind above Y 120, Sword near a blade in hand or on the ground (weighted by tier: wood 1, stone 2, iron 3, diamond 4, netherite 5 — a better sword breathes more Sword aura and feeds an Endless Sword artist more while cycling), Destruction for 10 seconds after an explosion (with a Destruction-colored burst at the blast). Cycling gains from any matching ambient aura, not just the biome's.

v0.13 changes (2026-11-24): The Sacred White Fox is in the game — Kaleb's Blockbench model (white with lavender-purple markings, three tails fanning out), with a walk animation, leg swings, and a tail wag. It wanders snowy forests as a passive mob (spawn egg in the creative tab for now; natural spawning + the cycle-to-bond contract come later). Also: /sacredarts shrine places the Abandoned Shrine at your feet for testing. Shrine worldgen fix: the structure JSON now carries use_expansion_hack (missing it crashed world create/load with "Failed to load registries"); loot-table set_count now uses the proper uniform number format. Shrine canopy fix: project_start_to_heightmap changed from WORLD_SURFACE_WG (measures from the leaf tops in a forest) to OCEAN_FLOOR_WG (solid ground), so the shrine lands on the forest floor instead of in the trees. Shrine size fix: jigsaw size 1 → 7 — surveyed all 9 vanilla jigsaw structures, sizes are 6-7, ours was the only one below 6. Items are 3D now: Sav's 9 textures moved from flat generated sprites to thin boxes (manual + vials 4 thick, pill + 5 cores 6 thick) — the flat models' 1px edge washed out against Sav's light-edged art, so dropped items read as flat pictures spinning; the boxes read as solid objects.

Unreleased (2026-11-24): Abandoned Shrine — Kaleb's own build (7x8x8, mossy stone brick/cobble, moss carpet, lantern, bookshelves), now generating in forests. A structure processor puts a real Foundation Manual into slot 1 of the chiseled bookshelf at generation and attaches the shrine loot table to the chest. Sacred Beast contracts are beast-specific (Fox: cycle near until accepted; Serpent: duel; Crane: catch and feed; Tortoise: Orthos-like Black Flame, horse-sized and rideable — cycle beside him to a threshold, then ride and tame). Remnant strength is now relative to the player (same level: Weak/passive; player stronger: it flees; Remnant stronger: Strong/hostile); Sacred Beasts and Wandering Sacred Artists always leave a Remnant at Jade+. Vanilla mobs will be replaced gradually by dread beasts and Wandering Sacred Artists.

## Technical notes (Forge 1.20.1)

- Player data via Forge capabilities (stage, Path, mastery, madra, iron body, goldsign).
- Curios API optional integration for relic/belt trinket slots (Forge-only — one more
  reason Forge was the right loader pick).
- Server-authoritative ability logic; config-driven numbers; datagen for loot/recipes.
- CI: GitHub Actions builds the jar on every push (see `.github/workflows/build.yml`).
