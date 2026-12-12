package com.sacredarts.core.rules;

import com.sacredarts.core.model.AdvancementEffect;
import com.sacredarts.core.model.Artist;
import com.sacredarts.core.model.BeastContract;
import com.sacredarts.core.model.IronBody;
import com.sacredarts.core.model.MadraType;
import com.sacredarts.core.model.Path;
import com.sacredarts.core.model.PathRegistry;
import com.sacredarts.core.model.SacredBeast;
import com.sacredarts.core.model.Stage;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

/**
 * The Iron -&gt; Jade advancement state machine (DESIGN.md, Iron -&gt; Jade).
 *
 * Three methods, one shared shape: a 20-second internal cycle while the
 * core spirals into itself, with nausea / darkness / blindness / slowness
 * during the spiral and night vision for 2 minutes on completion.
 * Jade grants Jade Sight and a spiraling core; the pool grows 60 -&gt; 80
 * and the level cap 20 -&gt; 25 (from Stage, never hardcoded here).
 *
 * Rules decided Dec 5, 2026 (Kaleb; DESIGN.md is canon):
 *  - if the pill's 1-minute window runs out before the 20s of cycling
 *    are done, the pill WEARS OFF: the attempt fails, no advancement,
 *    and retrying needs another pill;
 *  - the Purge gate does NOT block an early pill taken below level 20:
 *    taking the pill with a Basic Iron Body advances you to Jade WITH
 *    Basic (stuck, Truegold cap) — the Purge rule's consequence applies
 *    to the pill, it just isn't enforced as a block (see
 *    PURGE_GATE_BLOCKS_EARLY_PILL);
 *  - a pathless artist bonding a beast whose aura is shared by several
 *    Paths gets to CHOOSE which Path (see contractBlockReason).
 */
public final class IronToJade {

    public enum Method { CONDENSE, PILL, CONTRACT }

    public enum State { IDLE, CYCLING, COMPLETE, PILL_WINDOW_EXPIRED, BLOCKED }

    /** Seconds of internal cycling while the core spirals — all three methods. */
    public static final double CYCLE_SECONDS_REQUIRED = 20.0;

    /** Green potion particles last 1 minute after taking the pill. */
    public static final double PILL_WINDOW_SECONDS = 60.0;

    /** Jade pill recipe (DESIGN.md): 1 Remnant Core (Jade+ Remnant) + 4 scales + 2 lime green dye. */
    public static final int PILL_SCALES_REQUIRED = 4;
    public static final int PILL_LIME_GREEN_DYE_REQUIRED = 2;

    /**
     * Does the Purge gate BLOCK an early pill taken below level 20?
     * Decided Dec 5, 2026 (Kaleb; DESIGN.md: "this holds for an early
     * pill too — taking the Jade pill with a Basic body leaves you stuck
     * with Basic and its Truegold cap. Purge before the pill if you want
     * a Perfect body.").
     *
     * Read carefully: the Purge RULE applies to the pill — its
     * consequence (stuck with Basic, Truegold cap) is what the pill
     * leaves you with — but it is NOT enforced as a block. Taking the
     * pill with a Basic body is allowed and advances you to Jade WITH
     * Basic. The earlier draft assumed the gate blocked the pill
     * (PURGE_GATE_APPLIES_TO_EARLY_PILL = true); that made Kaleb's
     * decided outcome impossible, so the flag was renamed to say what
     * it actually controls and set to false.
     */
    public static final boolean PURGE_GATE_BLOCKS_EARLY_PILL = false;

    private IronToJade() {}

    // -- gates ----------------------------------------------------------

    /**
     * The Purge gate: Purge to Perfect Iron Body must happen before
     * advancing to Jade. Advancing with Basic leaves you stuck with Basic
     * (and its Truegold cap).
     */
    public static Optional<String> purgeGateReason(Artist artist) {
        if (artist.getIronBody() == IronBody.BASIC) {
            return Optional.of("Purge to Perfect Iron Body must happen before advancing to Jade; "
                    + "advancing with Basic leaves you stuck with Basic (Truegold cap).");
        }
        return Optional.empty();
    }

    /** Condense (free, solo): max Iron level 20, madra full, then 20s internal cycle. */
    public static Optional<String> condenseBlockReason(Artist artist) {
        if (artist.getStage() != Stage.IRON) {
            return Optional.of("Condense requires Iron stage (currently " + artist.getStage().getId() + ").");
        }
        Optional<String> purge = purgeGateReason(artist);
        if (purge.isPresent()) return purge;
        if (artist.getLevel() < Stage.IRON.getMaxLevel()) {
            return Optional.of("Condense requires max Iron, level 20 (currently " + artist.getLevel() + ").");
        }
        if (!artist.isMadraFull()) {
            return Optional.of("Condense requires a full madra core.");
        }
        return Optional.empty();
    }

    /**
     * Pill: can be taken even below max Iron level 20; it changes stage
     * only, not level. No level or madra-full requirement — and no Purge
     * block: a Basic-body artist may take the pill and advances to Jade
     * WITH Basic (stuck, Truegold cap) — decided Dec 5, 2026, see
     * PURGE_GATE_BLOCKS_EARLY_PILL.
     */
    public static Optional<String> pillBlockReason(Artist artist) {
        if (artist.getStage() != Stage.IRON) {
            return Optional.of("The Jade pill requires Iron stage (currently " + artist.getStage().getId() + ").");
        }
        if (PURGE_GATE_BLOCKS_EARLY_PILL) {
            Optional<String> purge = purgeGateReason(artist);
            if (purge.isPresent()) return purge;
        }
        return Optional.empty();
    }

    /** Jade pill recipe validation: 1 Jade+ Remnant Core + 4 matching scales + 2 lime green dye. */
    public static Optional<String> pillRecipeBlockReason(Stage remnantCoreStage, List<MadraType> scaleTypes,
                                                          MadraType artistMadra, int limeGreenDye) {
        if (remnantCoreStage == null || !remnantCoreStage.atLeast(Stage.JADE)) {
            return Optional.of("Jade pill needs a Remnant Core from a Jade-or-higher Remnant.");
        }
        if (!ScaleDrops.scalesSatisfyPill(scaleTypes, artistMadra)) {
            return Optional.of("Jade pill needs 4 scales matching your madra type "
                    + "(pure scales work for any madra type).");
        }
        if (limeGreenDye < PILL_LIME_GREEN_DYE_REQUIRED) {
            return Optional.of("Jade pill needs 2 lime green dye.");
        }
        return Optional.empty();
    }

    /**
     * Does this beast's aura match this artist's Path? A pure-madra beast
     * (Sylvan River Seed) matches an artist whose madra type is pure —
     * it is for staying on a pure Path. A pathless artist has no Path to
     * match against; that case is resolved by candidatePathsForBeast.
     */
    public static boolean auraMatches(Artist artist, SacredBeast beast) {
        if (beast.isPure()) {
            return artist.getMadraType() == MadraType.PURE;
        }
        Path path = artist.getPath();
        if (path == null) return false;
        return path.hasAffinity(beast.getAura());
    }

    /**
     * Paths whose affinities include the beast's aura — the candidates a
     * pathless artist could take by bonding this beast. Empty for a
     * pure-madra beast.
     */
    public static List<Path> candidatePathsForBeast(SacredBeast beast) {
        if (beast.isPure()) return Collections.emptyList();
        return PathRegistry.pathsForAura(beast.getAura());
    }

    /**
     * Contract: beast must be Jade+, aura must match the artist's Path.
     * Exception: a pathless artist with pure madra takes the Path matching
     * the beast's aura; a Sylvan River Seed keeps them on a pure Path.
     * No level requirement is stated in DESIGN.md for the contract.
     */
    public static Optional<String> contractBlockReason(Artist artist, SacredBeast beast, Path chosenPath) {
        if (artist.getStage() != Stage.IRON) {
            return Optional.of("Contract advancement requires Iron stage (currently " + artist.getStage().getId() + ").");
        }
        Optional<String> purge = purgeGateReason(artist);
        if (purge.isPresent()) return purge;
        if (artist.hasActiveContract()) {
            return Optional.of("One active contract at a time; end the current contract first.");
        }
        if (!BeastStages.canAdvancePlayer(beast.getStage())) {
            return Optional.of("The contracted beast must be Jade or higher (this one is "
                    + beast.getStage().getId() + ").");
        }
        if (artist.getPath() == null) {
            if (beast.isPure()) {
                return Optional.empty(); // Sylvan River Seed: stays pure, no Path assigned
            }
            List<Path> candidates = candidatePathsForBeast(beast);
            if (chosenPath == null) {
                if (candidates.size() == 1) return Optional.empty();
                // Decided Dec 5, 2026 (Kaleb): when several Paths share the
                // beast's aura (e.g. Water: Raging Sky, Frozen Blade; Earth:
                // Steel Guardian, Mountain's Heart), the pathless artist
                // CHOOSES which Path. The adapter must pass an explicit
                // chosenPath when there is more than one candidate.
                return Optional.of("Pathless artist bonding a " + beast.getAura().getId()
                        + " beast: more than one Path matches that aura ("
                        + pathNames(candidates) + ") — choose one explicitly.");
            }
            if (!candidates.contains(chosenPath)) {
                return Optional.of("Chosen Path " + chosenPath.getName()
                        + " does not match the beast's " + beast.getAura().getId() + " aura.");
            }
            return Optional.empty();
        }
        if (!auraMatches(artist, beast)) {
            return Optional.of("The beast's aura must match your Path (" + artist.getPath().getName() + ").");
        }
        return Optional.empty();
    }

    private static String pathNames(List<Path> paths) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < paths.size(); i++) {
            if (i > 0) sb.append(", ");
            sb.append(paths.get(i).getName());
        }
        return sb.toString();
    }

    // -- effects ----------------------------------------------------------

    /** During the spiral (all three methods): nausea, darkness, blindness, slowness. */
    public static List<AdvancementEffect> spiralEffects() {
        return Arrays.asList(
                AdvancementEffect.NAUSEA,
                AdvancementEffect.DARKNESS,
                AdvancementEffect.BLINDNESS,
                AdvancementEffect.SLOWNESS);
    }

    /** On completion (all three methods): night vision for 2 minutes. */
    public static List<AdvancementEffect> completionEffects() {
        return Collections.singletonList(AdvancementEffect.NIGHT_VISION);
    }

    // -- sessions ---------------------------------------------------------

    public static Session beginCondense(Artist artist) {
        Optional<String> block = condenseBlockReason(artist);
        if (block.isPresent()) throw new IllegalStateException(block.get());
        return new Session(Method.CONDENSE, artist, null, null);
    }

    public static Session beginPill(Artist artist) {
        Optional<String> block = pillBlockReason(artist);
        if (block.isPresent()) throw new IllegalStateException(block.get());
        return new Session(Method.PILL, artist, null, null);
    }

    public static Session beginContract(Artist artist, SacredBeast beast, Path chosenPath) {
        Optional<String> block = contractBlockReason(artist, beast, chosenPath);
        if (block.isPresent()) throw new IllegalStateException(block.get());
        Path assign = null;
        if (artist.getPath() == null && !beast.isPure()) {
            if (chosenPath != null) {
                assign = chosenPath;
            } else {
                List<Path> candidates = candidatePathsForBeast(beast);
                if (candidates.size() == 1) assign = candidates.get(0);
            }
        }
        return new Session(Method.CONTRACT, artist, beast, assign);
    }

    // -- beast death ------------------------------------------------------

    /**
     * What happens when a bonded beast dies (DESIGN.md): the player keeps
     * Jade, the beast drops a Remnant Core, the contract ends, and the
     * player may re-bond.
     */
    public static BeastDeathOutcome onContractBeastDeath(Artist artist) {
        boolean hadContract = artist.hasActiveContract();
        if (hadContract) artist.endContract();
        return new BeastDeathOutcome(hadContract, hadContract);
    }

    public static final class BeastDeathOutcome {
        private final boolean contractEnded;
        private final boolean dropsRemnantCore;

        public BeastDeathOutcome(boolean contractEnded, boolean dropsRemnantCore) {
            this.contractEnded = contractEnded;
            this.dropsRemnantCore = dropsRemnantCore;
        }

        /** The player keeps Jade even if the beast dies. Always true. */
        public boolean keepsJade() {
            return true;
        }

        public boolean contractEnded() {
            return contractEnded;
        }

        public boolean dropsRemnantCore() {
            return dropsRemnantCore;
        }
    }

    // -- session ----------------------------------------------------------

    /**
     * One in-progress Iron -&gt; Jade advancement. The adapter drives it:
     * call {@link #cycle(double)} as the artist internal-cycles, and
     * {@link #tick(double)} with wall-clock time (the pill's 1-minute
     * window only advances on wall clock). When the 20 seconds of cycling
     * are done, the session completes and the advancement is applied.
     */
    public static final class Session {
        private final Method method;
        private final Artist artist;
        private final SacredBeast beast; // CONTRACT only, null otherwise
        private final Path pathToAssign; // CONTRACT + pathless artist only
        private State state = State.CYCLING;
        private double secondsCycled;
        private double secondsElapsed; // wall clock; only the pill window uses it

        private Session(Method method, Artist artist, SacredBeast beast, Path pathToAssign) {
            this.method = method;
            this.artist = artist;
            this.beast = beast;
            this.pathToAssign = pathToAssign;
        }

        public Method getMethod() {
            return method;
        }

        public State getState() {
            return state;
        }

        public double getSecondsCycled() {
            return secondsCycled;
        }

        public double getSecondsElapsed() {
            return secondsElapsed;
        }

        /** Seconds left in the pill's 1-minute window (0 for other methods). */
        public double getPillSecondsRemaining() {
            if (method != Method.PILL) return 0;
            return Math.max(0, PILL_WINDOW_SECONDS - secondsElapsed);
        }

        /** Advance the internal cycle by the given seconds. */
        public State cycle(double seconds) {
            if (state != State.CYCLING) return state;
            if (seconds < 0) throw new IllegalArgumentException("cycle seconds must not be negative");
            if (method == Method.PILL && secondsElapsed > PILL_WINDOW_SECONDS) {
                expirePillWindow();
                return state;
            }
            secondsCycled += seconds;
            if (secondsCycled >= CYCLE_SECONDS_REQUIRED) {
                complete();
            }
            return state;
        }

        /** Advance wall-clock time (the pill's 1-minute window). */
        public State tick(double seconds) {
            if (state != State.CYCLING) return state;
            if (seconds < 0) throw new IllegalArgumentException("tick seconds must not be negative");
            secondsElapsed += seconds;
            if (method == Method.PILL
                    && secondsElapsed > PILL_WINDOW_SECONDS
                    && secondsCycled < CYCLE_SECONDS_REQUIRED) {
                expirePillWindow();
            }
            return state;
        }

        private void expirePillWindow() {
            // Decided Dec 5, 2026 (Kaleb): the pill WEARS OFF. Expiry is a
            // failed attempt: the state is recorded distinctly
            // (PILL_WINDOW_EXPIRED) and NO advancement is applied.
            // Retrying needs another pill (a fresh session).
            state = State.PILL_WINDOW_EXPIRED;
        }

        private void complete() {
            artist.advanceToJade();
            if (method == Method.CONTRACT) {
                if (pathToAssign != null) artist.setPath(pathToAssign);
                artist.setActiveContract(new BeastContract(beast));
            }
            state = State.COMPLETE;
        }
    }
}
