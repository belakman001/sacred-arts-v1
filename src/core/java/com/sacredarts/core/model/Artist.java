package com.sacredarts.core.model;

/**
 * The minimal artist state the Iron -&gt; Jade rules need: stage, level,
 * current madra, Path (null until chosen), madra type, Iron Body, and the
 * active beast contract (null if none).
 *
 * The adapter owns the full player state (mastery, techniques, effects);
 * this class is deliberately small so the rules stay testable headless.
 * Stage numbers (madra pools, level caps) come from Stage — never
 * hardcoded here.
 */
public final class Artist {
    private Stage stage;
    private int level;
    private double madra;
    private Path path; // null until a Path is chosen (Copper -> Jade window)
    private MadraType madraType;
    private IronBody ironBody;
    private BeastContract activeContract; // null if none
    private boolean jadeSight;
    private boolean spiralingCore;

    public Artist(Stage stage, int level, IronBody ironBody) {
        this.stage = stage;
        this.level = level;
        this.ironBody = ironBody;
        this.madraType = MadraType.PURE;
        this.madra = 0;
    }

    public Stage getStage() {
        return stage;
    }

    public int getLevel() {
        return level;
    }

    public void setLevel(int level) {
        this.level = level;
    }

    public double getMadra() {
        return madra;
    }

    /** Current madra, clamped to [0, max madra for the current stage]. */
    public void setMadra(double madra) {
        this.madra = Math.max(0, Math.min(madra, getMaxMadra()));
    }

    public double getMaxMadra() {
        return stage.getMaxMadra();
    }

    public boolean isMadraFull() {
        return madra >= getMaxMadra();
    }

    public Path getPath() {
        return path;
    }

    public boolean hasPath() {
        return path != null;
    }

    /** Choosing a Path also sets the madra type to the Path's. */
    public void setPath(Path path) {
        this.path = path;
        if (path != null) {
            this.madraType = path.getMadraType();
        }
    }

    public MadraType getMadraType() {
        return madraType;
    }

    /** True while the artist has no Path yet and still has pure madra. */
    public boolean isPathlessPure() {
        return path == null && madraType == MadraType.PURE;
    }

    public IronBody getIronBody() {
        return ironBody;
    }

    public void setIronBody(IronBody ironBody) {
        this.ironBody = ironBody;
    }

    public BeastContract getActiveContract() {
        return activeContract;
    }

    public boolean hasActiveContract() {
        return activeContract != null && activeContract.isActive();
    }

    public void setActiveContract(BeastContract contract) {
        this.activeContract = contract;
    }

    public void endContract() {
        if (activeContract != null) {
            activeContract.end();
            activeContract = null;
        }
    }

    /** Jade Sight (spiritual sense) — granted on reaching Jade. */
    public boolean isJadeSight() {
        return jadeSight;
    }

    /** The core spirals once you reach Jade. */
    public boolean isSpiralingCore() {
        return spiralingCore;
    }

    /**
     * Advance Iron -&gt; Jade. Changes stage only, NOT level (the pill rule
     * in DESIGN.md; condense and contract likewise keep the level).
     * Grants Jade Sight and a spiraling core. The madra pool grows per
     * Stage (Iron 60 -&gt; Jade 80); current madra is kept, clamped to the
     * new max.
     */
    public void advanceToJade() {
        if (stage != Stage.IRON) {
            throw new IllegalStateException("advanceToJade requires Iron stage, was " + stage.getId());
        }
        stage = Stage.JADE;
        jadeSight = true;
        spiralingCore = true;
        if (madra > stage.getMaxMadra()) {
            madra = stage.getMaxMadra();
        }
    }
}
