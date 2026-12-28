package com.kragnoth.bloodforge.golem;

import com.leclowndu93150.thaumaturge.api.golems.seals.SealSetting;

/** The seals' switches, kept apart so they exist without Cog & Cultivar. */
final class FarmSettings {
    static final SealSetting WEED = new SealSetting("weed", "gui.bloodforge.seal.weed", true);
    static final SealSetting FERTILIZE = new SealSetting("fertilize", "gui.bloodforge.seal.fertilize", true);
    static final SealSetting PLANT = new SealSetting("plant", "gui.bloodforge.seal.plant", true);
    static final SealSetting ASSAY = new SealSetting("assay", "gui.bloodforge.seal.assay", true);
    static final SealSetting TRIALS = new SealSetting("trials", "gui.bloodforge.seal.trials", true);
    static final SealSetting BREED = new SealSetting("breed", "gui.bloodforge.seal.breed", true);

    static final SealSetting[] GARDENER = {WEED, FERTILIZE, PLANT};
    static final SealSetting[] BREEDER = {ASSAY, TRIALS, BREED};

    private FarmSettings() {}
}
