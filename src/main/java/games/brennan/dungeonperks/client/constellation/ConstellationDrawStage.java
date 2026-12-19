package games.brennan.dungeonperks.client.constellation;

/**
 * When in the frame the constellation patch is drawn. Pure, so it is unit-tested.
 *
 * <p>While a shader pack renders the level, Iris swaps vanilla's programs for the pack's own and binds the
 * pack's framebuffer under every draw. The patch sits at the far plane, so a pack's distance fog turns its
 * night and stars wholly into sky colour, and the tear's mask would be painted into the scene. The main
 * frame keeps the level's depth and stencil through the pack's final pass, so waiting for that loses
 * nothing.</p>
 */
enum ConstellationDrawStage {
    /** {@code AFTER_WEATHER}, the last level stage: under the hand, with vanilla's renderer. */
    WEATHER(true),
    /** {@code AFTER_LEVEL}: the level is finished, and any shader pack's final pass with it. */
    LEVEL_DONE(false);

    /** Does a shader pack, when one is on, still own the frame at this stage? */
    final boolean insidePackFrame;

    ConstellationDrawStage(boolean insidePackFrame) {
        this.insidePackFrame = insidePackFrame;
    }

    static ConstellationDrawStage pick(boolean shadersActive) {
        return shadersActive ? LEVEL_DONE : WEATHER;
    }
}
