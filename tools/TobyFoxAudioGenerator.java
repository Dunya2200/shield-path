import java.io.*;
import java.util.*;

/**
 * Complete Toby Fox-inspired OST & SFX Overhaul Generator for "Путь Щитоносца" (Shield Path).
 *
 * Generates:
 *  - 24 crisp, tactile 44.1kHz mono WAV SFX (all 20 existing + 4 new: door_open, prism_ping, glide_open, crumble_break)
 *  - 8 full multi-section 24kHz stereo seamless-loop OST tracks linked by shared Leitmotifs:
 *      1. bgm_menu.wav    — "Путь Щитоносца (Sunlit Overture)"      (G maj, 108 BPM, 24 bars)
 *      2. bgm_forest.wav  — "Солнечная опушка (Sunlit Meadow)"       (G maj, 128 BPM, 32 bars)
 *      3. bgm_quarry.wav  — "Рыжая каменоломня (Canyon Stride)"      (D Mixolydian, 134 BPM, 32 bars)
 *      4. bgm_falls.wav   — "Бирюзовые водопады (Crystal Cascade)"   (F maj / Dm, 120 BPM, 32 bars)
 *      5. bgm_wind.wav    — "Ветреный перевал (Gale Glider)"         (A maj / F#m, 142 BPM, 32 bars)
 *      6. bgm_tower.wav   — "Вершина Башни (Citadel of the Sun)"     (Dm -> F -> D, 138 BPM, 32 bars)
 *      7. bgm_boss.wav    — "Страж Затмения (Duel of the Sun Shield)"(Em -> G -> Em, 156 BPM, 40 bars)
 *      8. bgm_victory.wav — "Фонарь Возвращён! (Dawn Over Kingdom)"  (G maj, 116 BPM, 24 bars)
 */
public class TobyFoxAudioGenerator {

    private static final File SFX_DIR = new File("assets/sfx");
    private static final int SFX_SR = 44100;
    private static final int BGM_SR = 24000;

    public static void main(String[] args) throws Exception {
        SFX_DIR.mkdirs();
        long t0 = System.currentTimeMillis();

        boolean onlySfx = args.length > 0 && "sfx".equalsIgnoreCase(args[0]);
        String filter = (args.length > 0 && !onlySfx) ? args[0].toLowerCase(Locale.ROOT) : null;

        if (filter == null || onlySfx) {
            System.out.println("=== Generating 24 Tactile Indie-Retro SFX (44.1 kHz Mono) ===");
            generateAllSfx();
        }
        if (!onlySfx) {
            System.out.println("=== Generating 8 Toby Fox-Style Multi-Section OST Tracks (24 kHz Stereo) ===");
            if (filter == null || filter.contains("menu"))    renderTrack("bgm_menu.wav",    composeMenu(),    0.34, 0.14);
            if (filter == null || filter.contains("forest"))  renderTrack("bgm_forest.wav",  composeForest(),  0.28, 0.12);
            if (filter == null || filter.contains("quarry"))  renderTrack("bgm_quarry.wav",  composeQuarry(),  0.25, 0.10);
            if (filter == null || filter.contains("falls"))   renderTrack("bgm_falls.wav",   composeFalls(),   0.38, 0.18);
            if (filter == null || filter.contains("wind"))    renderTrack("bgm_wind.wav",    composeWind(),    0.30, 0.14);
            if (filter == null || filter.contains("tower"))   renderTrack("bgm_tower.wav",   composeTower(),   0.34, 0.14);
            if (filter == null || filter.contains("boss"))    renderTrack("bgm_boss.wav",    composeBoss(),    0.26, 0.12);
            if (filter == null || filter.contains("victory")) renderTrack("bgm_victory.wav", composeVictory(), 0.36, 0.16);
        }

        System.out.printf(Locale.US, "Done in %.2fs!%n", (System.currentTimeMillis() - t0) / 1000.0);
    }

    private static void renderTrack(String filename, TobySynthEngine.StereoTrack tr, double revMix, double delMix) throws Exception {
        long s0 = System.currentTimeMillis();
        short[] pcm = tr.renderMasterStereo(revMix, delMix);
        File out = new File(SFX_DIR, filename);
        TobySynthEngine.writeWavStereo(out, tr.sr, pcm);
        double sec = (double) tr.totalSamples / tr.sr;
        System.out.printf(Locale.US, "  %-18s | %2d bars @ %3.0f BPM | %4.1fs | %,d KB | rendered in %.2fs%n",
            filename, tr.totalBars, tr.bpm, sec, out.length() / 1024, (System.currentTimeMillis() - s0) / 1000.0);
    }

    // =========================================================================
    // PART 1: ALL 24 TACTILE RETRO-INDIE SFX (44.1 kHz MONO)
    // =========================================================================
    private static void generateAllSfx() throws Exception {
        // 1. jump.wav — Crisp, bouncy hero jump (warm 25% pulse glide + subtle foot pop)
        saveSfx("jump.wav", mix(
            sfxPitchGlide(0.115, 235, 590, 0.42, "pulse25", 0.55),
            sfxNoiseBurst(0.032, 0.16, 900, 2600, 11)
        ));

        // 2. wall_jump.wav — Tighter stone kick + higher agile harmonic bounce
        saveSfx("wall_jump.wav", mix(
            sfxPitchGlide(0.11, 320, 790, 0.38, "pulse25", 0.50),
            sfxNoiseBurst(0.045, 0.24, 550, 2200, 22),
            sfxTone(0.04, 155, 95, 0.28, "sine")
        ));

        // 3. land.wav — Soft grounded boot thump + tiny dust brush
        saveSfx("land.wav", mix(
            sfxTone(0.055, 138, 54, 0.36, "sine"),
            sfxNoiseBurst(0.048, 0.16, 180, 950, 33)
        ));

        // 4. block.wav — Heavy solid oak-and-steel shield THWACK-CLANK!
        saveSfx("block.wav", mix(
            sfxTone(0.11, 195, 78, 0.52, "triangle"),
            sfxMetallicRing(0.14, new double[]{520, 815, 1340}, new double[]{0.26, 0.18, 0.12}, 22.0),
            sfxNoiseBurst(0.055, 0.32, 400, 3200, 44)
        ));

        // 5. parry.wav — SIGNATURE DOPAMINE SOUND! Razor steel SHING + golden Major-9th chime + tight punch!
        saveSfx("parry.wav", synthParryGold());

        // 6. pogo.wav — Elastic metallic shield spring BOING-TING!
        saveSfx("pogo.wav", mix(
            sfxPitchGlide(0.17, 290, 920, 0.40, "pulse25", 0.48),
            sfxMetallicRing(0.19, new double[]{1174.7, 1760.0, 2637.0}, new double[]{0.24, 0.18, 0.12}, 15.0),
            sfxTone(0.06, 180, 340, 0.25, "sine")
        ));

        // 7. dash.wav — Aerodynamic shield-ram WHOOSH-ZING!
        saveSfx("dash.wav", mix(
            sfxNoiseSweep(0.18, 0.36, 700, 4200, 600, 55),
            sfxPitchGlide(0.15, 740, 260, 0.30, "pulse25", 0.65),
            sfxPitchGlide(0.12, 520, 1180, 0.18, "sine", 0.45)
        ));

        // 8. geyser.wav — Sparkling bubbly turquoise water launch!
        saveSfx("geyser.wav", synthGeyserSplash());

        // 9. wind_whoosh.wav — Sunlit golden Wind Ring boost (angelic chord ping + alpine breeze!)
        saveSfx("wind_whoosh.wav", mix(
            sfxNoiseSweep(0.29, 0.28, 450, 3400, 1100, 66),
            sfxSparkleChord(0.28, new double[]{587.33, 880.0, 1174.66, 1479.98}, 0.018, 0.24)
        ));

        // 10. boulder_hit.wav — Deep weighty canyon stone CRUNCH-THOOM!
        saveSfx("boulder_hit.wav", mix(
            sfxTone(0.18, 128, 38, 0.58, "sine"),
            sfxNoiseBurst(0.17, 0.42, 120, 1100, 77),
            sfxTone(0.08, 220, 75, 0.25, "square")
        ));

        // 11. ram_stun.wav — Heroic-comedic iron helmet BONK-CLANG + spinning dizzy trill!
        saveSfx("ram_stun.wav", synthRamBonk());

        // 12. arrow_shoot.wav — Crisp taut bowstring TWANG + feathered air zip!
        saveSfx("arrow_shoot.wav", mix(
            sfxPitchGlide(0.095, 420, 145, 0.34, "triangle", 0.50),
            sfxNoiseSweep(0.085, 0.24, 1800, 5200, 1400, 88),
            sfxMetallicRing(0.07, new double[]{690, 1080}, new double[]{0.14, 0.08}, 36.0)
        ));

        // 13. enemy_hit.wav — Punchy Undertale-style 16-bit POW-CRACK!
        saveSfx("enemy_hit.wav", mix(
            sfxPitchGlide(0.16, 480, 95, 0.44, "pulse25", 0.45),
            sfxNoiseBurst(0.11, 0.36, 400, 3600, 99),
            sfxTone(0.07, 170, 55, 0.34, "sine")
        ));

        // 14. boss_hit.wav — Massive armor-cracking GONG-SLAM + heroic triumphant bell overtone!
        saveSfx("boss_hit.wav", mix(
            sfxTone(0.28, 165, 44, 0.56, "sine"),
            sfxPitchGlide(0.20, 380, 110, 0.38, "pulse25", 0.50),
            sfxMetallicRing(0.36, new double[]{392.0, 587.33, 987.77, 1567.98}, new double[]{0.28, 0.22, 0.16, 0.10}, 9.5),
            sfxNoiseBurst(0.14, 0.36, 300, 3800, 101)
        ));

        // 15. boss_roar.wav — Intimidating brassy dark-knight HORN-ROAR with FM growl!
        saveSfx("boss_roar.wav", synthBossHorn());

        // 16. crystal_break.wav — Sparkling multi-shard crystalline CRASH-TINKLE!
        saveSfx("crystal_break.wav", synthCrystalCrash());

        // 17. button_hit.wav — Joyous Zelda/Undertale secret-chime trigger!
        saveSfx("button_hit.wav", mix(
            sfxTone(0.035, 320, 180, 0.26, "triangle"),
            sfxSparkleChord(0.34, new double[]{783.99, 987.77, 1174.66, 1567.98}, 0.036, 0.32)
        ));

        // 18. death.wav — Snappy, crisp 16-bit soul-crack drop (non-fatiguing for 0.26s instant retry!)
        saveSfx("death.wav", mix(
            sfxPitchGlide(0.20, 310, 72, 0.42, "pulse25", 0.62),
            sfxPitchGlide(0.18, 220, 55, 0.28, "triangle", 0.70),
            sfxNoiseBurst(0.15, 0.26, 260, 1800, 112)
        ));

        // 19. level_clear.wav — Joyous Shieldbearer Leitmotif Mini-Fanfare (D5-G5-A5-B5-D6!)
        saveSfx("level_clear.wav", synthLevelClearFanfare());

        // 20. ui_click.wav — Classic warm Toby Fox 25% pulse menu blip!
        saveSfx("ui_click.wav", sfxPitchGlide(0.048, 540, 780, 0.30, "pulse25", 0.55));

        // 21. door_open.wav — Heavy stone-and-gold gate rumbling open + sunlit unlock chord!
        saveSfx("door_open.wav", mix(
            sfxNoiseBurst(0.32, 0.26, 90, 520, 123),
            sfxTone(0.28, 92, 62, 0.34, "triangle"),
            sfxSparkleChord(0.38, new double[]{392.0, 493.88, 587.33, 783.99}, 0.045, 0.26)
        ));

        // 22. prism_ping.wav — Musical golden crystal-mirror PING!
        saveSfx("prism_ping.wav", sfxSparkleChord(0.24, new double[]{1174.66, 1760.0, 2349.32}, 0.014, 0.32));

        // 23. glide_open.wav — Subtle sunlit wing-snap & wind lift!
        saveSfx("glide_open.wav", mix(
            sfxNoiseSweep(0.16, 0.22, 600, 2800, 1200, 134),
            sfxPitchGlide(0.12, 440, 660, 0.16, "sine", 0.55)
        ));

        // 24. crumble_break.wav — Crisp cracking alpine stone fracture!
        saveSfx("crumble_break.wav", mix(
            sfxNoiseBurst(0.18, 0.34, 300, 2600, 145),
            sfxTone(0.13, 180, 65, 0.32, "triangle"),
            sfxMetallicRing(0.11, new double[]{410, 635}, new double[]{0.14, 0.10}, 28.0)
        ));

        System.out.println("  Generated all 24 SFX files cleanly.");
    }

    private static void saveSfx(String name, double[] samples) throws Exception {
        // Normalize gently so SFX are crisp and consistent
        double peak = 1e-6;
        for (double s : samples) peak = Math.max(peak, Math.abs(s));
        double scale = Math.min(1.4, 0.86 / peak);
        double[] out = new double[samples.length];
        for (int i = 0; i < samples.length; i++) out[i] = samples[i] * scale;
        TobySynthEngine.writeWavMono(new File(SFX_DIR, name), SFX_SR, out);
    }

    private static double[] synthParryGold() {
        int n = (int) (0.38 * SFX_SR);
        double[] out = new double[n];
        // Tight initial punch + razor metallic transient + radiant Gmaj9 chime (G5 D6 A6 B6 D7)
        double[] freqs = { 783.99, 1174.66, 1567.98, 1975.53, 2349.32, 3135.96 };
        double[] amps  = { 0.30,   0.28,    0.24,    0.20,    0.16,    0.11 };
        double[] decs  = { 8.5,    9.5,     11.0,    13.5,    16.0,    20.0 };
        double phPunch = 0.0;
        for (int i = 0; i < n; i++) {
            double t = (double) i / SFX_SR;
            double s = 0.0;
            // Sub-impact punch in first 45ms
            if (t < 0.055) {
                phPunch += 2.0 * Math.PI * (240.0 * Math.exp(-t * 32.0) + 68.0) / SFX_SR;
                s += Math.sin(phPunch) * Math.exp(-t * 44.0) * 0.48;
            }
            // Razor steel ring flash (first 25ms)
            if (t < 0.030) {
                s += Math.sin(2.0 * Math.PI * (3800 + 2400 * (t / 0.030)) * t) * Math.exp(-t * 95.0) * 0.28;
            }
            // Golden bell chord bloom
            double atk = Math.min(1.0, t / 0.0025);
            for (int k = 0; k < freqs.length; k++) {
                double delay = k * 0.006;
                if (t >= delay) {
                    double lt = t - delay;
                    s += Math.sin(2.0 * Math.PI * freqs[k] * lt) * amps[k] * Math.exp(-lt * decs[k]) * atk;
                }
            }
            out[i] = s;
        }
        return out;
    }

    private static double[] synthGeyserSplash() {
        int n = (int) (0.28 * SFX_SR);
        double[] out = sfxNoiseSweep(0.28, 0.24, 900, 3800, 1600, 707);
        double[] bubbles = { 340, 480, 620, 810, 1020 };
        for (int k = 0; k < bubbles.length; k++) {
            int st = (int) (k * 0.036 * SFX_SR);
            int len = (int) (0.07 * SFX_SR);
            double ph = 0.0;
            for (int i = 0; i < len && st + i < n; i++) {
                double t = (double) i / len;
                ph += 2.0 * Math.PI * (bubbles[k] * (1.0 + 0.65 * t)) / SFX_SR;
                double env = Math.sin(Math.PI * t) * 0.26;
                out[st + i] += Math.sin(ph) * env;
            }
        }
        return out;
    }

    private static double[] synthRamBonk() {
        int n = (int) (0.30 * SFX_SR);
        double[] out = new double[n];
        double ph1 = 0.0, ph2 = 0.0;
        for (int i = 0; i < n; i++) {
            double t = (double) i / SFX_SR;
            // Heavy iron helmet BONK
            ph1 += 2.0 * Math.PI * (260.0 * Math.exp(-t * 20.0) + 110.0) / SFX_SR;
            double bonk = (Math.sin(ph1) * 0.6 + TobySynthEngine.bandlimitedPulse(ph1 * 1.5, 0.25, 6) * 0.35)
                        * Math.exp(-t * 16.0);
            // Comedic dizzy wobble chirp after 35ms
            double dizzy = 0.0;
            if (t > 0.035) {
                double dt = t - 0.035;
                double f = 620.0 + 180.0 * Math.sin(2.0 * Math.PI * 19.0 * dt);
                ph2 += 2.0 * Math.PI * f / SFX_SR;
                dizzy = Math.sin(ph2) * Math.exp(-dt * 8.5) * 0.30;
            }
            out[i] = bonk * 0.55 + dizzy;
        }
        return out;
    }

    private static double[] synthBossHorn() {
        int n = (int) (0.48 * SFX_SR);
        double[] out = new double[n];
        double ph = 0.0, fm = 0.0, lp = 0.0;
        for (int i = 0; i < n; i++) {
            double t = (double) i / SFX_SR;
            double f = 146.8 * (1.0 - 0.18 * (t / 0.48)) * (1.0 + 0.015 * Math.sin(2.0 * Math.PI * 24.0 * t));
            ph += 2.0 * Math.PI * f / SFX_SR;
            fm += 2.0 * Math.PI * (f * 1.5) / SFX_SR;
            double env = Math.min(1.0, t / 0.035) * Math.exp(-t * 3.2);
            double raw = Math.sin(ph + 2.1 * Math.sin(fm)) * 0.55
                       + TobySynthEngine.bandlimitedSaw(ph, 12) * 0.45
                       + Math.sin(ph * 0.5) * 0.35;
            double alpha = Math.min(0.8, 2.0 * Math.PI * (450 + 1400 * env) / SFX_SR);
            lp += alpha * (raw - lp);
            out[i] = Math.tanh(lp * 1.45) * env * 0.72;
        }
        return out;
    }

    private static double[] synthCrystalCrash() {
        int n = (int) (0.34 * SFX_SR);
        double[] noise = sfxNoiseBurst(0.24, 0.28, 2200, 8500, 919);
        double[] out = new double[n];
        System.arraycopy(noise, 0, out, 0, Math.min(noise.length, n));
        double[] shards = { 1568, 2093, 2637, 3136, 3951, 4698 };
        for (int k = 0; k < shards.length; k++) {
            int st = (int) (k * 0.018 * SFX_SR);
            for (int i = st; i < n; i++) {
                double t = (double) (i - st) / SFX_SR;
                out[i] += Math.sin(2.0 * Math.PI * shards[k] * t) * 0.18 * Math.exp(-t * (13.0 + k * 2.2));
            }
        }
        return out;
    }

    private static double[] synthLevelClearFanfare() {
        // Mini Shieldbearer Leitmotif fanfare: D5 -> G5 -> A5 -> B5 -> D6! (bright pulse + brass + sparkle)
        int[] notes = { 74, 79, 81, 83, 86 };
        double[] starts = { 0.00, 0.085, 0.170, 0.255, 0.355 };
        double[] durs   = { 0.08, 0.080, 0.080, 0.095, 0.420 };
        int totalN = (int) (0.82 * SFX_SR);
        double[] out = new double[totalN];
        for (int k = 0; k < notes.length; k++) {
            int st = (int) (starts[k] * SFX_SR);
            int len = (int) (durs[k] * SFX_SR);
            double f = TobySynthEngine.midiToFreq(notes[k]);
            double f3 = TobySynthEngine.midiToFreq(notes[k] - (k == 4 ? 5 : 4)); // warm harmony underneath
            double ph = 0.0, ph2 = 0.0;
            for (int i = 0; i < len && st + i < totalN; i++) {
                double t = (double) i / SFX_SR;
                double u = (double) i / len;
                double env = Math.min(1.0, t / 0.005) * Math.exp(-t * (k == 4 ? 3.8 : 7.5)) * (1.0 - 0.4 * Math.pow(u, 4));
                double vib = (k == 4 && t > 0.08) ? (1.0 + 0.005 * Math.sin(2.0 * Math.PI * 5.8 * t)) : 1.0;
                ph += 2.0 * Math.PI * f * vib / SFX_SR;
                ph2 += 2.0 * Math.PI * f3 / SFX_SR;
                double lead = TobySynthEngine.bandlimitedPulse(ph, 0.25, 10) * 0.42
                            + Math.sin(ph) * 0.28
                            + Math.sin(2.0 * ph) * 0.16 * Math.exp(-t * 10.0);
                double harm = Math.sin(ph2) * 0.22;
                out[st + i] += (lead + harm) * env;
            }
        }
        return out;
    }

    private static double[] sfxPitchGlide(double dur, double f0, double f1, double vol, String type, double curve) {
        int n = (int) (dur * SFX_SR);
        double[] out = new double[n];
        double ph = 0.0;
        for (int i = 0; i < n; i++) {
            double u = (double) i / n;
            double f = f0 + (f1 - f0) * Math.pow(u, curve);
            ph += 2.0 * Math.PI * f / SFX_SR;
            double env = Math.min(1.0, i / 90.0) * Math.pow(1.0 - u, 1.35);
            double s;
            if ("pulse25".equals(type)) s = TobySynthEngine.bandlimitedPulse(ph, 0.25, 10);
            else if ("square".equals(type)) s = TobySynthEngine.bandlimitedPulse(ph, 0.5, 10);
            else if ("triangle".equals(type)) s = TobySynthEngine.triangle(ph);
            else s = Math.sin(ph);
            out[i] = s * env * vol;
        }
        return out;
    }

    private static double[] sfxTone(double dur, double f0, double f1, double vol, String wave) {
        return sfxPitchGlide(dur, f0, f1, vol, wave, 0.45);
    }

    private static double[] sfxMetallicRing(double dur, double[] freqs, double[] amps, double decay) {
        int n = (int) (dur * SFX_SR);
        double[] out = new double[n];
        for (int i = 0; i < n; i++) {
            double t = (double) i / SFX_SR;
            double atk = Math.min(1.0, t / 0.002);
            double s = 0.0;
            for (int k = 0; k < freqs.length; k++) {
                s += Math.sin(2.0 * Math.PI * freqs[k] * t) * amps[k] * Math.exp(-t * (decay + k * 4.5));
            }
            out[i] = s * atk;
        }
        return out;
    }

    private static double[] sfxSparkleChord(double dur, double[] freqs, double staggerSec, double vol) {
        int n = (int) (dur * SFX_SR);
        double[] out = new double[n];
        for (int k = 0; k < freqs.length; k++) {
            int st = (int) (k * staggerSec * SFX_SR);
            for (int i = st; i < n; i++) {
                double t = (double) (i - st) / SFX_SR;
                double env = Math.min(1.0, t / 0.003) * Math.exp(-t * 9.5);
                double ph = 2.0 * Math.PI * freqs[k] * t;
                out[i] += (Math.sin(ph) * 0.72 + Math.sin(2.0 * ph) * 0.22 + Math.sin(3.98 * ph) * 0.08 * Math.exp(-t * 25.0)) * env * vol;
            }
        }
        return out;
    }

    private static double[] sfxNoiseBurst(double dur, double vol, double hpHz, double lpHz, long seed) {
        int n = (int) (dur * SFX_SR);
        double[] out = new double[n];
        Random r = new Random(seed);
        double lp = 0.0, hp = 0.0, prev = 0.0;
        double aLp = Math.min(0.95, 2.0 * Math.PI * lpHz / SFX_SR);
        double aHp = Math.max(0.05, Math.min(0.98, 1.0 - 2.0 * Math.PI * hpHz / SFX_SR));
        for (int i = 0; i < n; i++) {
            double x = r.nextDouble() * 2.0 - 1.0;
            lp += aLp * (x - lp);
            hp = aHp * (hp + lp - prev);
            prev = lp;
            double env = Math.min(1.0, i / 60.0) * Math.pow(1.0 - (double) i / n, 1.8);
            out[i] = hp * env * vol;
        }
        return out;
    }

    private static double[] sfxNoiseSweep(double dur, double vol, double fStart, double fMid, double fEnd, long seed) {
        int n = (int) (dur * SFX_SR);
        double[] out = new double[n];
        Random r = new Random(seed);
        double lp = 0.0;
        for (int i = 0; i < n; i++) {
            double u = (double) i / n;
            double cutoff = (u < 0.45) ? (fStart + (fMid - fStart) * (u / 0.45)) : (fMid + (fEnd - fMid) * ((u - 0.45) / 0.55));
            double alpha = Math.min(0.95, 2.0 * Math.PI * cutoff / SFX_SR);
            lp += alpha * ((r.nextDouble() * 2.0 - 1.0) - lp);
            double env = Math.sin(Math.PI * Math.pow(u, 0.72));
            out[i] = lp * env * vol;
        }
        return out;
    }

    private static double[] mix(double[]... layers) {
        int max = 0;
        for (double[] a : layers) max = Math.max(max, a.length);
        double[] out = new double[max];
        for (double[] a : layers) {
            for (int i = 0; i < a.length; i++) out[i] += a[i];
        }
        return out;
    }

    // =========================================================================
    // PART 2: 8 FULL TOBY FOX-STYLE MULTI-SECTION OST TRACKS
    // =========================================================================

    // Common helper: standard rock/adventure drum patterns
    private static void addAdventureDrums(TobySynthEngine.StereoTrack tr, int bar, boolean busy, boolean fill) {
        double b = bar * 16.0;
        // Kick
        tr.drum(TobySynthEngine.Drum.KICK, b + 0, 0.95);
        tr.drum(TobySynthEngine.Drum.KICK, b + 6, busy ? 0.80 : 0.55);
        tr.drum(TobySynthEngine.Drum.KICK, b + 8, 0.90);
        if (busy) tr.drum(TobySynthEngine.Drum.KICK, b + 14, 0.78);
        // Snare
        tr.drum(TobySynthEngine.Drum.SNARE, b + 4, 0.90);
        if (!fill) {
            tr.drum(TobySynthEngine.Drum.SNARE, b + 12, 0.92);
        }
        // Hi-hat / shaker
        for (int s = 0; s < 16; s += 2) {
            boolean open = (s == 14 && !fill);
            tr.drum(open ? TobySynthEngine.Drum.HH_OPEN : TobySynthEngine.Drum.HH_CLOSED,
                b + s, (s % 4 == 0) ? 0.72 : 0.48);
            if (busy && s + 1 < 16) {
                tr.drum(TobySynthEngine.Drum.SHAKER, b + s + 1, 0.34);
            }
        }
        if (fill) {
            tr.drum(TobySynthEngine.Drum.SNARE,   b + 11, 0.72);
            tr.drum(TobySynthEngine.Drum.TOM_HI,  b + 12, 0.88);
            tr.drum(TobySynthEngine.Drum.TOM_MID, b + 13, 0.88);
            tr.drum(TobySynthEngine.Drum.TOM_MID, b + 14, 0.85);
            tr.drum(TobySynthEngine.Drum.TOM_LO,  b + 15, 0.95);
        }
    }

    private static void addDrivingBossDrums(TobySynthEngine.StereoTrack tr, int bar, boolean doubleTime, boolean fill) {
        double b = bar * 16.0;
        tr.drum(TobySynthEngine.Drum.KICK, b + 0, 1.05);
        tr.drum(TobySynthEngine.Drum.KICK, b + 3, 0.72);
        tr.drum(TobySynthEngine.Drum.KICK, b + 6, 0.85);
        tr.drum(TobySynthEngine.Drum.KICK, b + 8, 1.00);
        if (doubleTime) {
            tr.drum(TobySynthEngine.Drum.KICK, b + 10, 0.82);
            tr.drum(TobySynthEngine.Drum.KICK, b + 14, 0.88);
        } else {
            tr.drum(TobySynthEngine.Drum.KICK, b + 11, 0.75);
        }
        tr.drum(TobySynthEngine.Drum.SNARE, b + 4, 1.00);
        if (!fill) {
            tr.drum(TobySynthEngine.Drum.SNARE, b + 12, 1.02);
            if (doubleTime) tr.drum(TobySynthEngine.Drum.SNARE, b + 15, 0.65);
        }
        for (int s = 0; s < 16; s += (doubleTime ? 1 : 2)) {
            if (fill && s >= 12) break;
            boolean open = (s == 6 || s == 14);
            tr.drum(open ? TobySynthEngine.Drum.HH_OPEN : TobySynthEngine.Drum.HH_CLOSED,
                b + s, (s % 4 == 0) ? 0.78 : (s % 2 == 0 ? 0.56 : 0.36));
        }
        if (fill) {
            tr.drum(TobySynthEngine.Drum.SNARE,   b + 10, 0.85);
            tr.drum(TobySynthEngine.Drum.SNARE,   b + 11, 0.90);
            tr.drum(TobySynthEngine.Drum.TOM_HI,  b + 12, 0.95);
            tr.drum(TobySynthEngine.Drum.TOM_HI,  b + 13, 0.90);
            tr.drum(TobySynthEngine.Drum.TOM_MID, b + 14, 0.96);
            tr.drum(TobySynthEngine.Drum.TOM_LO,  b + 15, 1.02);
        }
    }

    private static int[] notes(String... names) {
        int[] m = new int[names.length];
        for (int i = 0; i < names.length; i++) m[i] = TobySynthEngine.parseMidi(names[i]);
        return m;
    }

    // -------------------------------------------------------------------------
    // TRACK 1: bgm_menu.wav — "Путь Щитоносца (Sunlit Overture)"
    // Style: "Once Upon a Time" + "My Castle Town" + "Field of Hopes and Dreams"
    // G Major, 108 BPM, 24 bars (~53s? Wait: 24*4 / 108 * 60 = 53.3s? No: 24*4=96 beats / 108 * 60 = 53.3s -> let's use 118 BPM, 24 bars = 48.8s or 16 bars? Let's use 120 BPM, 24 bars = 48.0s!)
    // Actually let's check: 24 bars @ 116 BPM = 49.6s (super lush, 3 distinct 8-bar evolutions!).
    // -------------------------------------------------------------------------
    private static TobySynthEngine.StereoTrack composeMenu() {
        TobySynthEngine.StereoTrack tr = new TobySynthEngine.StereoTrack(BGM_SR, 116.0, 24);

        // Chords over 8-bar Shieldbearer Leitmotif progression:
        // G  | D/F# | Em7 | C - D | G | Bm7 | C | Dsus4 - D
        int[][] chA = {
            notes("G3","B3","D4","G4"),
            notes("F#3","A3","D4","F#4"),
            notes("E3","G3","B3","D4"),
            notes("C3","E3","G3","C4"),
            notes("G3","B3","D4","G4"),
            notes("B2","F#3","B3","D4"),
            notes("C3","E3","G3","B3"),
            notes("D3","A3","D4","F#4")
        };
        int[] bassA = notes("G2","F#2","E2","C2","G2","B1","C2","D2");
        int[] arpUpDown = { 0, 1, 2, 3, 2, 1, 2, 3 };

        // Core Shieldbearer Leitmotif (8 bars = 128 16ths)
        String heroMotif =
            "D5:2 G5:2 A5:2 B5:3 A5:1 G5:2 E5:2 G5:2 | " +
            "A5:4 F#5:2 D5:2 E5:3 F#5:1 D5:4 | " +
            "E5:2 G5:2 B5:2 D6:3 C6:1 B5:2 A5:2 G5:2 | " +
            "A5:3 G5:1 E5:2 G5:2 A5:6 ~:2 | " +
            "D5:2 G5:2 B5:2 D6:3 C6:1 B5:2 A5:2 G5:2 | " +
            "F#5:3 G5:1 A5:2 B5:2 A5:2 F#5:2 D5:4 | " +
            "E5:2 G5:2 C6:2 B5:2 A5:2 G5:2 F#5:2 E5:2 | " +
            "D5:2 E5:2 F#5:2 A5:2 G5:6 ~:2";

        // --- SECTION 1 (Bars 0..7): Intimate Music Box + Shimmering Harp + Warm Piano ---
        tr.phrase(TobySynthEngine.Inst.MUSIC_BOX, 0, heroMotif, 0.88, -0.08);
        for (int b = 0; b < 8; b++) {
            tr.arp(TobySynthEngine.Inst.HARP_PLUCK, b, chA[b], arpUpDown, 2, 0.62, 0.25);
            tr.chord(TobySynthEngine.Inst.PIANO_GRAND, b * 16.0, 14.0, chA[b], 0.45, -0.25);
            tr.note(TobySynthEngine.Inst.PIANO_GRAND, b * 16.0, 14.0, bassA[b], 0.55, 0.0);
        }

        // --- SECTION 2 (Bars 8..15): Warm Flute + Grand Piano + Lush Strings + Gentle Pulse ---
        tr.phrase(TobySynthEngine.Inst.FLUTE_OCARINA, 8, heroMotif, 0.92, 0.05);
        tr.phrase(TobySynthEngine.Inst.MUSIC_BOX, 8, heroMotif, 0.40, -0.30, 12); // high octave sparkle!
        for (int b = 0; b < 8; b++) {
            int bar = 8 + b;
            tr.chord(TobySynthEngine.Inst.STRINGS_ENSEMBLE, bar * 16.0, 15.5, chA[b], 0.56, 0.0);
            tr.arp(TobySynthEngine.Inst.PIANO_GRAND, bar, chA[b], new int[]{0,2,1,3, 2,3,1,2}, 2, 0.64, -0.22);
            tr.note(TobySynthEngine.Inst.BASS_SLAP, bar * 16.0 + 0, 6, bassA[b], 0.68, 0.0);
            tr.note(TobySynthEngine.Inst.BASS_SLAP, bar * 16.0 + 8, 6, bassA[b] + 7, 0.56, 0.0);
            tr.drum(TobySynthEngine.Drum.KICK, bar * 16.0 + 0, 0.55);
            tr.drum(TobySynthEngine.Drum.SHAKER, bar * 16.0 + 4, 0.42);
            tr.drum(TobySynthEngine.Drum.KICK, bar * 16.0 + 8, 0.48);
            tr.drum(TobySynthEngine.Drum.SHAKER, bar * 16.0 + 12, 0.48);
            if (b == 7) {
                tr.drum(TobySynthEngine.Drum.SNARE, bar * 16.0 + 12, 0.62);
                tr.drum(TobySynthEngine.Drum.SNARE, bar * 16.0 + 14, 0.72);
            }
        }

        // --- SECTION 3 (Bars 16..23): Soaring Heroic Chorus (C -> D -> Bm -> Em -> Am -> D -> G) ---
        int[][] chB = {
            notes("C3","E3","G3","B3"),
            notes("D3","F#3","A3","D4"),
            notes("B2","D3","F#3","B3"),
            notes("E3","G3","B3","E4"),
            notes("A2","E3","A3","C4"),
            notes("D3","F#3","A3","C4"),
            notes("G3","B3","D4","G4"),
            notes("D3","G3","A3","D4")
        };
        int[] bassB = notes("C2","D2","B1","E2","A1","D2","G2","D2");
        String chorusLead =
            "E5:2 G5:2 C6:4 B5:2 A5:2 G5:2 E5:2 | " +
            "F#5:3 G5:1 A5:4 D6:4 A5:4 | " +
            "B5:2 A5:2 F#5:2 D5:2 B5:3 C6:1 B5:2 A5:2 | " +
            "G5:4 B5:2 E6:4 D6:2 B5:2 G5:2 | " +
            "A5:2 C6:2 E6:3 D6:1 C6:2 B5:2 A5:2 G5:2 | " +
            "F#5:2 A5:2 D6:4 C6:2 B5:2 A5:2 F#5:2 | " +
            "G5:4 D6:2 B5:2 G5:4 D5:2 E5:2 | " +
            "F#5:2 G5:2 A5:4 D5:4 ~:4";

        String chorusCounter =
            "C5:4 E5:4 G5:4 E5:4 | " +
            "D5:4 F#5:4 A5:4 F#5:4 | " +
            "D5:4 F#5:4 D5:4 F#5:4 | " +
            "E5:4 G5:4 B5:4 G5:4 | " +
            "E5:4 A5:4 E5:4 C5:4 | " +
            "D5:4 F#5:4 A5:4 D5:4 | " +
            "B4:4 G5:4 D5:4 B4:4 | " +
            "A4:4 D5:4 F#5:4 ~:4";

        tr.drum(TobySynthEngine.Drum.CRASH, 16 * 16.0, 0.78);
        tr.phrase(TobySynthEngine.Inst.LEAD_PULSE25, 16, chorusLead, 0.84, 0.06);
        tr.phrase(TobySynthEngine.Inst.TOUHOU_BRASS, 16, chorusLead, 0.52, -0.14);
        tr.phrase(TobySynthEngine.Inst.FLUTE_OCARINA, 16, chorusCounter, 0.56, -0.26);

        for (int b = 0; b < 8; b++) {
            int bar = 16 + b;
            tr.chord(TobySynthEngine.Inst.STRINGS_ENSEMBLE, bar * 16.0, 15.5, chB[b], 0.68, 0.0);
            tr.arp(TobySynthEngine.Inst.HARP_PLUCK, bar, chB[b], arpUpDown, 2, 0.56, 0.30);
            tr.note(TobySynthEngine.Inst.BASS_SLAP, bar * 16.0 + 0, 5, bassB[b], 0.80, 0.0);
            tr.note(TobySynthEngine.Inst.BASS_SLAP, bar * 16.0 + 6, 2, bassB[b] + 12, 0.62, 0.0);
            tr.note(TobySynthEngine.Inst.BASS_SLAP, bar * 16.0 + 8, 5, bassB[b] + 7, 0.72, 0.0);
            tr.note(TobySynthEngine.Inst.BASS_SLAP, bar * 16.0 + 14, 2, bassB[b] + 12, 0.64, 0.0);
            addAdventureDrums(tr, bar, false, b == 7);
        }
        return tr;
    }

    // -------------------------------------------------------------------------
    // TRACK 2: bgm_forest.wav — "Солнечная опушка (Sunlit Meadow)"
    // Style: "Field of Hopes and Dreams" + "Snowdin Town" — pure sunlit joy!
    // G Major, 128 BPM, 32 bars (~60.0s -> Wait: 32*4/128*60 = 60.0s! Let's use 136 BPM -> 56.5s or 24/32 bars -> 136 BPM 32 bars = 56.5s, 5.4MB stereo — awesome!)
    // Actually let's use 132 BPM, 32 bars = 58.2s — wait let's check total size across 8 tracks at 24kHz stereo:
    // 8 tracks * ~45s = 360s * 96KB = 34.5 MB. Let's keep tracks tightly paced (~40-52s each = 32 bars @ 132-156 BPM, 24 bars @ 116-120 BPM)!
    // -------------------------------------------------------------------------
    private static TobySynthEngine.StereoTrack composeForest() {
        TobySynthEngine.StereoTrack tr = new TobySynthEngine.StereoTrack(BGM_SR, 134.0, 32);

        int[][] chA = {
            notes("G3","B3","D4","G4"),
            notes("D3","F#3","A3","D4"),
            notes("E3","G3","B3","E4"),
            notes("C3","E3","G3","C4"),
            notes("G3","B3","D4","G4"),
            notes("B2","D3","F#3","B3"),
            notes("C3","E3","G3","C4"),
            notes("D3","F#3","A3","D4")
        };
        int[] bassA = notes("G2","D2","E2","C2","G2","B1","C2","D2");

        // Joyous bouncy Shieldbearer Theme (with crisp Toby Fox syncopation!)
        String melA =
            "D5:2 G5:2 A5:2 B5:3 A5:1 G5:2 E5:2 G5:2 | " +
            "A5:3 F#5:1 D5:2 E5:2 F#5:2 A5:2 D5:4 | " +
            "E5:2 G5:2 B5:2 D6:3 C6:1 B5:2 A5:2 G5:2 | " +
            "A5:2 G5:2 E5:2 G5:2 A5:6 ~:2 | " +
            "D5:2 G5:2 B5:2 D6:3 C6:1 B5:2 A5:2 G5:2 | " +
            "F#5:3 G5:1 A5:2 B5:2 A5:2 F#5:2 D5:4 | " +
            "E5:2 G5:2 C6:2 B5:2 A5:2 G5:2 F#5:2 E5:2 | " +
            "D5:2 E5:2 F#5:2 A5:2 G5:6 ~:2";

        String counterA =
            "~:4 B4:2 D5:2 G5:2 D5:2 B4:2 D5:2 | " +
            "~:4 D5:2 A4:2 F#4:2 A4:2 D5:4 | " +
            "~:4 G4:2 B4:2 E5:2 B4:2 G4:2 B4:2 | " +
            "C5:2 E5:2 G5:2 E5:2 F#5:4 D5:4 | " +
            "~:4 B4:2 D5:2 G5:2 D5:2 B4:4 | " +
            "~:4 D5:2 F#5:2 D5:2 B4:2 F#4:4 | " +
            "G4:2 C5:2 E5:2 G5:2 E5:2 C5:2 A4:2 C5:2 | " +
            "A4:2 C5:2 D5:2 F#5:2 D5:6 ~:2";

        // Section A (Bars 0..7): Crisp Pulse Lead + Bouncy Piano Comp + Slap Bass + Light Groove
        tr.drum(TobySynthEngine.Drum.CRASH, 0, 0.72);
        tr.phrase(TobySynthEngine.Inst.LEAD_PULSE25, 0, melA, 0.90, 0.06);
        for (int b = 0; b < 8; b++) {
            // Bouncy off-beat piano comping (classic Snowdin / Field of Hopes groove!)
            tr.chord(TobySynthEngine.Inst.PIANO_GRAND, b * 16.0 + 0, 3.0, chA[b], 0.62, -0.28);
            tr.chord(TobySynthEngine.Inst.PIANO_GRAND, b * 16.0 + 6, 2.0, chA[b], 0.52, -0.28);
            tr.chord(TobySynthEngine.Inst.PIANO_GRAND, b * 16.0 + 10, 2.0, chA[b], 0.56, -0.28);
            tr.chord(TobySynthEngine.Inst.PIANO_GRAND, b * 16.0 + 14, 2.0, chA[b], 0.54, -0.28);
            // Walking octave slap bass
            int r = bassA[b];
            tr.note(TobySynthEngine.Inst.BASS_SLAP, b * 16.0 + 0, 3, r, 0.86, 0.0);
            tr.note(TobySynthEngine.Inst.BASS_SLAP, b * 16.0 + 4, 2, r + 12, 0.68, 0.0);
            tr.note(TobySynthEngine.Inst.BASS_SLAP, b * 16.0 + 6, 2, r + 7, 0.72, 0.0);
            tr.note(TobySynthEngine.Inst.BASS_SLAP, b * 16.0 + 8, 3, r, 0.82, 0.0);
            tr.note(TobySynthEngine.Inst.BASS_SLAP, b * 16.0 + 12, 2, r + 7, 0.74, 0.0);
            tr.note(TobySynthEngine.Inst.BASS_SLAP, b * 16.0 + 14, 2, r + 12, 0.70, 0.0);
            addAdventureDrums(tr, b, false, b == 7);
        }

        // Section A' (Bars 8..15): Add Ocarina Harmony + Sparkly 12.5% Pulse Arp + Warm Strings!
        tr.drum(TobySynthEngine.Drum.CRASH, 8 * 16.0, 0.80);
        tr.phrase(TobySynthEngine.Inst.LEAD_PULSE25, 8, melA, 0.86, 0.08);
        tr.phrase(TobySynthEngine.Inst.FLUTE_OCARINA, 8, counterA, 0.72, -0.28);
        for (int b = 0; b < 8; b++) {
            int bar = 8 + b;
            tr.arp(TobySynthEngine.Inst.LEAD_PULSE12, bar, chA[b], new int[]{0,1,2,3, 4,3,2,1}, 2, 0.42, 0.34);
            tr.chord(TobySynthEngine.Inst.STRINGS_ENSEMBLE, bar * 16.0, 15.5, chA[b], 0.48, 0.0);
            int r = bassA[b];
            tr.note(TobySynthEngine.Inst.BASS_SLAP, bar * 16.0 + 0, 3, r, 0.88, 0.0);
            tr.note(TobySynthEngine.Inst.BASS_SLAP, bar * 16.0 + 4, 2, r + 12, 0.70, 0.0);
            tr.note(TobySynthEngine.Inst.BASS_SLAP, bar * 16.0 + 6, 2, r + 7, 0.75, 0.0);
            tr.note(TobySynthEngine.Inst.BASS_SLAP, bar * 16.0 + 8, 3, r, 0.85, 0.0);
            tr.note(TobySynthEngine.Inst.BASS_SLAP, bar * 16.0 + 11, 2, r + 5, 0.68, 0.0);
            tr.note(TobySynthEngine.Inst.BASS_SLAP, bar * 16.0 + 14, 2, r + 7, 0.78, 0.0);
            addAdventureDrums(tr, bar, true, b == 7);
        }

        // Section B (Bars 16..23): Soaring Heroic Chorus (C -> D -> Bm -> Em -> C -> D -> G -> G7)
        // Touhou Brass + Pulse Lead unison!
        int[][] chB = {
            notes("C3","E3","G3","B3"),
            notes("D3","F#3","A3","D4"),
            notes("B2","D3","F#3","B3"),
            notes("E3","G3","B3","E4"),
            notes("C3","E3","G3","C4"),
            notes("D3","F#3","A3","C4"),
            notes("G3","B3","D4","G4"),
            notes("G3","B3","D4","F4")
        };
        int[] bassB = notes("C2","D2","B1","E2","C2","D2","G2","G2");
        String melB =
            "E5:2 G5:2 C6:3 B5:1 A5:2 G5:2 E5:2 G5:2 | " +
            "A5:3 B5:1 A5:2 F#5:2 D6:4 A5:4 | " +
            "B5:2 A5:2 F#5:2 D5:2 B5:3 C6:1 B5:2 A5:2 | " +
            "G5:2 B5:2 E6:3 D6:1 B5:2 G5:2 E5:2 G5:2 | " +
            "A5:2 G5:2 E5:2 C5:2 E5:2 G5:2 C6:2 B5:2 | " +
            "A5:2 B5:2 C6:2 A5:2 D6:4 A5:4 | " +
            "B5:3 A5:1 G5:2 D5:2 G5:2 A5:2 B5:2 D6:2 | " +
            "B5:4 G5:4 D6:4 ~:4";

        tr.drum(TobySynthEngine.Drum.CRASH, 16 * 16.0, 0.90);
        tr.phrase(TobySynthEngine.Inst.TOUHOU_BRASS, 16, melB, 0.80, -0.10);
        tr.phrase(TobySynthEngine.Inst.LEAD_PULSE25, 16, melB, 0.72, 0.14);
        for (int b = 0; b < 8; b++) {
            int bar = 16 + b;
            tr.chord(TobySynthEngine.Inst.STRINGS_ENSEMBLE, bar * 16.0, 15.5, chB[b], 0.64, 0.0);
            tr.arp(TobySynthEngine.Inst.PIANO_GRAND, bar, chB[b], new int[]{0,1,2,3, 2,3,4,3}, 2, 0.58, -0.32);
            int r = bassB[b];
            for (int s = 0; s < 16; s += 2) {
                int bn = (s == 4 || s == 12) ? r + 12 : ((s == 6 || s == 14) ? r + 7 : r);
                tr.note(TobySynthEngine.Inst.BASS_SLAP, bar * 16.0 + s, 1.8, bn, (s % 4 == 0) ? 0.88 : 0.72, 0.0);
            }
            addAdventureDrums(tr, bar, true, b == 7);
        }

        // Section C (Bars 24..31): Playful Call-and-Response Bridge + Turnaround into Bar 0!
        int[][] chC = {
            notes("C3","E3","G3","C4"),
            notes("C3","Eb3","G3","C4"), // Iconic Toby Fox borrowed iv (Cm) emotional lift!
            notes("G3","B3","D4","G4"),
            notes("E3","G3","B3","E4"),
            notes("A2","C3","E3","A3"),
            notes("B2","D3","F#3","B3"),
            notes("C3","E3","G3","C4"),
            notes("D3","F#3","A3","C4")
        };
        int[] bassC = notes("C2","C2","G2","E2","A1","B1","C2","D2");
        String melC =
            "G5:2 C6:2 E6:3 D6:1 C6:2 G5:2 E5:2 C5:2 | " +
            "G5:2 C6:2 Eb6:3 D6:1 C6:2 G5:2 Eb5:4 | " +
            "D5:2 G5:2 B5:3 A5:1 G5:2 D5:2 B4:2 D5:2 | " +
            "E5:2 G5:2 B5:3 A5:1 G5:2 E5:2 B4:4 | " +
            "C5:2 E5:2 A5:2 G5:2 F#5:2 E5:2 C5:2 E5:2 | " +
            "D5:2 F#5:2 B5:2 A5:2 G5:2 F#5:2 D5:4 | " +
            "E5:2 G5:2 C6:2 B5:2 A5:2 G5:2 E5:2 G5:2 | " +
            "A5:2 B5:2 C6:2 A5:2 D6:4 ~:4";

        tr.drum(TobySynthEngine.Drum.CRASH, 24 * 16.0, 0.85);
        tr.phrase(TobySynthEngine.Inst.FLUTE_OCARINA, 24, melC, 0.86, -0.10);
        tr.phrase(TobySynthEngine.Inst.LEAD_PULSE25, 24, melC, 0.65, 0.14);
        for (int b = 0; b < 8; b++) {
            int bar = 24 + b;
            tr.arp(TobySynthEngine.Inst.HARP_PLUCK, bar, chC[b], new int[]{0,1,2,3, 4,3,2,1}, 2, 0.56, 0.28);
            tr.chord(TobySynthEngine.Inst.STRINGS_ENSEMBLE, bar * 16.0, 15.5, chC[b], 0.56, 0.0);
            int r = bassC[b];
            tr.note(TobySynthEngine.Inst.BASS_SLAP, bar * 16.0 + 0, 4, r, 0.88, 0.0);
            tr.note(TobySynthEngine.Inst.BASS_SLAP, bar * 16.0 + 6, 2, r + 7, 0.74, 0.0);
            tr.note(TobySynthEngine.Inst.BASS_SLAP, bar * 16.0 + 8, 4, r, 0.84, 0.0);
            tr.note(TobySynthEngine.Inst.BASS_SLAP, bar * 16.0 + 12, 2, r + 7, 0.78, 0.0);
            tr.note(TobySynthEngine.Inst.BASS_SLAP, bar * 16.0 + 14, 2, r + 12, 0.76, 0.0);
            addAdventureDrums(tr, bar, b >= 4, b == 7);
        }
        return tr;
    }

    // -------------------------------------------------------------------------
    // TRACK 3: bgm_quarry.wav — "Рыжая каменоломня (Canyon Stride)"
    // Style: "Bonetrousle" + "Checker Dance" — quirky, swaggering, rhythmic!
    // D Mixolydian / B Minor, 138 BPM, 32 bars (~55.6s)
    // -------------------------------------------------------------------------
    private static TobySynthEngine.StereoTrack composeQuarry() {
        TobySynthEngine.StereoTrack tr = new TobySynthEngine.StereoTrack(BGM_SR, 138.0, 32);

        int[][] chA = {
            notes("D3","F#3","A3","D4"),
            notes("C3","E3","G3","C4"),
            notes("G3","B3","D4","G4"),
            notes("A3","C#4","E4","A4"),
            notes("D3","F#3","A3","D4"),
            notes("C3","E3","G3","C4"),
            notes("G3","B3","D4","G4"),
            notes("A3","C4","E4","G4")
        };
        int[] bassA = notes("D2","C2","G2","A2","D2","C2","G2","A2");

        // Quirky syncopated canyon swagger riff (staccato charm!)
        String melA =
            "D5:2. A4:1. D5:1 F#5:2. A5:2 C6:2. B5:1 A5:1 F#5:2 D5:2 | " +
            "C5:2. G4:1. C5:1 E5:2. G5:2 A5:2. G5:1 E5:1 C5:4 | " +
            "G5:2. D5:1. G5:1 B5:2. D6:2 C6:2. B5:1 A5:1 G5:2 D5:2 | " +
            "A5:2. G5:1 F#5:1 E5:2. C#5:2 A4:4 ~:4 | " +
            "D5:2. F#5:2 A5:2. D6:2 C6:2. A5:2 F#5:2 D5:2 | " +
            "C5:2. E5:2 G5:2. C6:2 B5:2. G5:2 E5:2 C5:2 | " +
            "G5:2. B5:2 D6:3 C6:1 B5:2 A5:2 G5:2 F#5:2 | " +
            "E5:2. F#5:2 G5:2. A5:2 D5:6 ~:2";

        String counterMarimba =
            "A4:2 D5:2 F#5:2 A5:2 F#5:2 D5:2 A4:2 F#4:2 | " +
            "G4:2 C5:2 E5:2 G5:2 E5:2 C5:2 G4:2 E4:2 | " +
            "B4:2 D5:2 G5:2 B5:2 G5:2 D5:2 B4:2 G4:2 | " +
            "A4:2 C#5:2 E5:2 A5:2 G5:2 E5:2 C#5:2 A4:2 | " +
            "A4:2 D5:2 F#5:2 A5:2 F#5:2 D5:2 A4:2 F#4:2 | " +
            "G4:2 C5:2 E5:2 G5:2 E5:2 C5:2 G4:2 E4:2 | " +
            "B4:2 D5:2 G5:2 B5:2 G5:2 D5:2 B4:2 G4:2 | " +
            "A4:2 C5:2 E5:2 G5:2 F#5:4 D5:4";

        // Section A (Bars 0..7): Marimba + Harpsichord Stabs + Funky Slap Bass + Clave Canyon Groove
        tr.drum(TobySynthEngine.Drum.CRASH, 0, 0.72);
        tr.phrase(TobySynthEngine.Inst.LEAD_PULSE25, 0, melA, 0.88, 0.08);
        tr.phrase(TobySynthEngine.Inst.MARIMBA, 0, counterMarimba, 0.72, -0.30);
        for (int b = 0; b < 8; b++) {
            double s = b * 16.0;
            // Syncopated harpsichord skank stabs
            tr.chord(TobySynthEngine.Inst.HARPSICHORD, s + 2, 1.5, chA[b], 0.50, 0.34);
            tr.chord(TobySynthEngine.Inst.HARPSICHORD, s + 6, 1.5, chA[b], 0.52, 0.34);
            tr.chord(TobySynthEngine.Inst.HARPSICHORD, s + 10, 1.5, chA[b], 0.48, 0.34);
            tr.chord(TobySynthEngine.Inst.HARPSICHORD, s + 14, 1.5, chA[b], 0.54, 0.34);
            // Bouncy canyon slap bass
            int r = bassA[b];
            tr.note(TobySynthEngine.Inst.BASS_SLAP, s + 0, 2.5, r, 0.92, 0.0);
            tr.note(TobySynthEngine.Inst.BASS_SLAP, s + 3, 2.0, r + 7, 0.75, 0.0);
            tr.note(TobySynthEngine.Inst.BASS_SLAP, s + 6, 2.0, r + 10, 0.78, 0.0);
            tr.note(TobySynthEngine.Inst.BASS_SLAP, s + 8, 2.5, r + 12, 0.85, 0.0);
            tr.note(TobySynthEngine.Inst.BASS_SLAP, s + 11, 2.0, r + 7, 0.76, 0.0);
            tr.note(TobySynthEngine.Inst.BASS_SLAP, s + 14, 2.0, r + 5, 0.80, 0.0);
            addQuarryDrums(tr, b, false, b == 7);
        }

        // Section A' (Bars 8..15): Touhou Brass joins the swagger + busy percussion!
        tr.drum(TobySynthEngine.Drum.CRASH, 8 * 16.0, 0.82);
        tr.phrase(TobySynthEngine.Inst.TOUHOU_BRASS, 8, melA, 0.76, -0.10);
        tr.phrase(TobySynthEngine.Inst.LEAD_PULSE25, 8, melA, 0.68, 0.14);
        tr.phrase(TobySynthEngine.Inst.MARIMBA, 8, counterMarimba, 0.68, -0.34);
        for (int b = 0; b < 8; b++) {
            int bar = 8 + b;
            double s = bar * 16.0;
            tr.arp(TobySynthEngine.Inst.HARPSICHORD, bar, chA[b], new int[]{0,2,1,3, 2,4,3,2}, 2, 0.44, 0.36);
            int r = bassA[b];
            tr.note(TobySynthEngine.Inst.BASS_SLAP, s + 0, 2.5, r, 0.94, 0.0);
            tr.note(TobySynthEngine.Inst.BASS_SLAP, s + 3, 2.0, r + 7, 0.78, 0.0);
            tr.note(TobySynthEngine.Inst.BASS_SLAP, s + 6, 2.0, r + 10, 0.80, 0.0);
            tr.note(TobySynthEngine.Inst.BASS_SLAP, s + 8, 2.5, r + 12, 0.88, 0.0);
            tr.note(TobySynthEngine.Inst.BASS_SLAP, s + 11, 2.0, r + 7, 0.78, 0.0);
            tr.note(TobySynthEngine.Inst.BASS_SLAP, s + 14, 2.0, r + 10, 0.82, 0.0);
            addQuarryDrums(tr, bar, true, b == 7);
        }

        // Section B (Bars 16..23): Minor Twist! (Bm -> G -> Em -> F#7 -> Bm -> A -> G -> A7)
        // Cheeky Bonetrousle-style dramatic minor excursion!
        int[][] chB = {
            notes("B2","D3","F#3","B3"),
            notes("G3","B3","D4","G4"),
            notes("E3","G3","B3","E4"),
            notes("F#3","A#3","C#4","F#4"),
            notes("B2","D3","F#3","B3"),
            notes("A2","C#3","E3","A3"),
            notes("G3","B3","D4","G4"),
            notes("A3","C#4","E4","G4")
        };
        int[] bassB = notes("B1","G2","E2","F#2","B1","A1","G2","A2");
        String melB =
            "B5:2 F#5:2 D5:2 F#5:2 B5:3 C#6:1 D6:2 B5:2 | " +
            "G5:2 B5:2 D6:2 B5:2 G5:2 D5:2 B4:4 | " +
            "E5:2 G5:2 B5:2 E6:2 D6:2 C#6:2 B5:2 G5:2 | " +
            "F#5:2 A#5:2 C#6:2 E6:2 F#6:4 C#6:4 | " +
            "D6:2 B5:2 F#5:2 B5:2 D6:3 C#6:1 B5:2 A5:2 | " +
            "E5:2 A5:2 C#6:2 E6:2 C#6:2 A5:2 E5:4 | " +
            "G5:2 B5:2 D6:3 C#6:1 B5:2 A5:2 G5:2 F#5:2 | " +
            "E5:2 F#5:2 G5:2 A5:2 E6:4 C#6:4";

        tr.drum(TobySynthEngine.Drum.CRASH, 16 * 16.0, 0.90);
        tr.phrase(TobySynthEngine.Inst.LEAD_OVERDRIVE, 16, melB, 0.78, 0.08);
        tr.phrase(TobySynthEngine.Inst.HARPSICHORD, 16, melB, 0.56, -0.24);
        for (int b = 0; b < 8; b++) {
            int bar = 16 + b;
            tr.chord(TobySynthEngine.Inst.STRINGS_ENSEMBLE, bar * 16.0, 15.5, chB[b], 0.56, 0.0);
            int r = bassB[b];
            for (int s = 0; s < 16; s += 2) {
                tr.note(TobySynthEngine.Inst.BASS_ROCK, bar * 16.0 + s, 1.8, (s % 4 == 2) ? r + 12 : r, 0.84, 0.0);
            }
            addAdventureDrums(tr, bar, true, b == 7);
        }

        // Section C (Bars 24..31): Shieldbearer Leitmotif quoted triumphantly in D Major!
        int[][] chC = {
            notes("D3","F#3","A3","D4"),
            notes("A2","C#3","E3","A3"),
            notes("B2","D3","F#3","B3"),
            notes("G3","B3","D4","G4"),
            notes("D3","F#3","A3","D4"),
            notes("F#3","A3","C#4","F#4"),
            notes("G3","B3","D4","G4"),
            notes("A3","C#4","E4","A4")
        };
        int[] bassC = notes("D2","A1","B1","G2","D2","F#2","G2","A2");
        String heroInD =
            "A4:2 D5:2 E5:2 F#5:3 E5:1 D5:2 B4:2 D5:2 | " +
            "E5:4 C#5:2 A4:2 B4:3 C#5:1 A4:4 | " +
            "B4:2 D5:2 F#5:2 A5:3 G5:1 F#5:2 E5:2 D5:2 | " +
            "E5:3 D5:1 B4:2 D5:2 E5:6 ~:2 | " +
            "A4:2 D5:2 F#5:2 A5:3 G5:1 F#5:2 E5:2 D5:2 | " +
            "C#5:3 D5:1 E5:2 F#5:2 E5:2 C#5:2 A4:4 | " +
            "B4:2 D5:2 G5:2 F#5:2 E5:2 D5:2 C#5:2 B4:2 | " +
            "A4:2 B4:2 C#5:2 E5:2 D5:6 ~:2";

        tr.drum(TobySynthEngine.Drum.CRASH, 24 * 16.0, 0.88);
        tr.phrase(TobySynthEngine.Inst.TOUHOU_BRASS, 24, heroInD, 0.84, 0.0, 12); // soaring octave!
        tr.phrase(TobySynthEngine.Inst.MARIMBA, 24, heroInD, 0.62, -0.32, 12);
        for (int b = 0; b < 8; b++) {
            int bar = 24 + b;
            tr.chord(TobySynthEngine.Inst.STRINGS_ENSEMBLE, bar * 16.0, 15.5, chC[b], 0.56, 0.0);
            tr.arp(TobySynthEngine.Inst.PIANO_GRAND, bar, chC[b], new int[]{0,1,2,3, 2,1,2,3}, 2, 0.54, 0.28);
            int r = bassC[b];
            tr.note(TobySynthEngine.Inst.BASS_SLAP, bar * 16.0 + 0, 3, r, 0.90, 0.0);
            tr.note(TobySynthEngine.Inst.BASS_SLAP, bar * 16.0 + 6, 2, r + 7, 0.78, 0.0);
            tr.note(TobySynthEngine.Inst.BASS_SLAP, bar * 16.0 + 8, 3, r, 0.86, 0.0);
            tr.note(TobySynthEngine.Inst.BASS_SLAP, bar * 16.0 + 12, 2, r + 7, 0.80, 0.0);
            tr.note(TobySynthEngine.Inst.BASS_SLAP, bar * 16.0 + 14, 2, r + 12, 0.80, 0.0);
            addQuarryDrums(tr, bar, true, b == 7);
        }
        return tr;
    }

    private static void addQuarryDrums(TobySynthEngine.StereoTrack tr, int bar, boolean busy, boolean fill) {
        double b = bar * 16.0;
        tr.drum(TobySynthEngine.Drum.KICK, b + 0, 0.95);
        tr.drum(TobySynthEngine.Drum.KICK, b + 6, 0.82);
        tr.drum(TobySynthEngine.Drum.KICK, b + 8, 0.88);
        tr.drum(TobySynthEngine.Drum.SNARE, b + 4, 0.88);
        if (!fill) tr.drum(TobySynthEngine.Drum.SNARE, b + 12, 0.92);
        // Signature canyon clave + shaker groove!
        tr.drum(TobySynthEngine.Drum.CLAVE, b + 0, 0.65);
        tr.drum(TobySynthEngine.Drum.CLAVE, b + 3, 0.68);
        tr.drum(TobySynthEngine.Drum.CLAVE, b + 6, 0.62);
        tr.drum(TobySynthEngine.Drum.CLAVE, b + 10, 0.66);
        for (int s = 0; s < 16; s += 2) {
            tr.drum(TobySynthEngine.Drum.SHAKER, b + s, (s % 4 == 0) ? 0.68 : 0.44);
            if (busy) tr.drum(TobySynthEngine.Drum.HH_CLOSED, b + s + 1, 0.42);
        }
        if (fill) {
            tr.drum(TobySynthEngine.Drum.TOM_HI,  b + 11, 0.84);
            tr.drum(TobySynthEngine.Drum.TOM_HI,  b + 12, 0.88);
            tr.drum(TobySynthEngine.Drum.TOM_MID, b + 13, 0.90);
            tr.drum(TobySynthEngine.Drum.TOM_LO,  b + 14, 0.92);
            tr.drum(TobySynthEngine.Drum.TOM_LO,  b + 15, 0.96);
        }
    }

    // -------------------------------------------------------------------------
    // TRACK 4: bgm_falls.wav — "Бирюзовые водопады (Crystal Cascade)"
    // Style: "Waterfall" + "Scarlet Forest" — magical, shimmering, emotional!
    // F Major / D Minor, 122 BPM, 32 bars (~62.9s -> let's use 128 BPM, 24 bars = 45.0s or 32 bars @ 130 BPM = 59.0s; let's use 126 BPM, 24 bars? No, 32 bars @ 132 BPM = 58.2s — wait 126 BPM 24 bars is 45.7s, or let's do 32 bars @ 126 BPM? 60.9s is only 5.8 MB, totally awesome!)
    // Actually 124 BPM, 24 bars = 46.5s (3 distinct 8-bar sections: A, B, C!) — super tight, zero filler, 4.4 MB!
    // Wait: let's do 32 bars @ 128 BPM = 60.0s? Let's check: A(8) + A'(8) + B(8) + C(8) is SO good! Let's use 128 BPM, 24 bars = 45.0s? No, 32 bars @ 132 BPM is 58s — let's do 24 bars for menu & victory (36-49s) and 32 bars for gameplay biomes (45-58s)!
    // -------------------------------------------------------------------------
    private static TobySynthEngine.StereoTrack composeFalls() {
        TobySynthEngine.StereoTrack tr = new TobySynthEngine.StereoTrack(BGM_SR, 128.0, 32);

        // Magical F major -> Dm -> Bb -> C shimmering cascade
        int[][] chA = {
            notes("F3","A3","C4","E4"),
            notes("C3","G3","C4","E4"),
            notes("D3","A3","D4","F4"),
            notes("A2","E3","A3","C4"),
            notes("Bb2","F3","Bb3","D4"),
            notes("F3","A3","C4","F4"),
            notes("G2","D3","G3","Bb3"),
            notes("C3","G3","Bb3","E4")
        };
        int[] bassA = notes("F2","C2","D2","A1","Bb1","F2","G1","C2");
        // Cascading 16th-note waterfall harp pattern!
        int[] waterCascade = { 0,1,2,3, 4,3,2,1, 0,1,2,3, 4,5,4,3 };

        String melA =
            "C5:2 F5:2 G5:2 A5:3 G5:1 F5:2 C5:2 F5:2 | " +
            "G5:4 E5:2 C5:2 D5:3 E5:1 C5:4 | " +
            "D5:2 F5:2 A5:2 C6:3 Bb5:1 A5:2 G5:2 F5:2 | " +
            "E5:3 F5:1 G5:2 A5:2 E5:6 ~:2 | " +
            "D5:2 F5:2 Bb5:3 A5:1 G5:2 F5:2 D5:2 F5:2 | " +
            "C5:2 F5:2 A5:3 G5:1 F5:2 C5:2 A4:4 | " +
            "Bb4:2 D5:2 G5:2 F5:2 E5:2 D5:2 C5:2 Bb4:2 | " +
            "C5:2 E5:2 G5:2 Bb5:2 A5:6 ~:2";

        // Section A (Bars 0..7): Sparkling Harp Waterfall + Crystal Flute + Music Box echoes
        for (int b = 0; b < 8; b++) {
            tr.arp(TobySynthEngine.Inst.HARP_PLUCK, b, chA[b], waterCascade, 1, 0.56, -0.26);
            tr.chord(TobySynthEngine.Inst.PIANO_GRAND, b * 16.0, 14.0, chA[b], 0.44, 0.28);
            tr.note(TobySynthEngine.Inst.BASS_SLAP, b * 16.0 + 0, 7, bassA[b], 0.72, 0.0);
            tr.note(TobySynthEngine.Inst.BASS_SLAP, b * 16.0 + 8, 6, bassA[b] + 7, 0.60, 0.0);
            // Gentle liquid percussion
            tr.drum(TobySynthEngine.Drum.KICK, b * 16.0 + 0, 0.64);
            tr.drum(TobySynthEngine.Drum.SHAKER, b * 16.0 + 4, 0.46);
            tr.drum(TobySynthEngine.Drum.KICK, b * 16.0 + 10, 0.58);
            tr.drum(TobySynthEngine.Drum.SHAKER, b * 16.0 + 12, 0.50);
            if (b == 7) tr.drum(TobySynthEngine.Drum.SNARE, b * 16.0 + 14, 0.65);
        }
        tr.phrase(TobySynthEngine.Inst.FLUTE_OCARINA, 0, melA, 0.90, 0.06);
        tr.phrase(TobySynthEngine.Inst.MUSIC_BOX, 0, melA, 0.36, 0.32, 12);

        // Section A' (Bars 8..15): Flowing breakbeat drums + Pulse25 duet + Lush Strings!
        tr.drum(TobySynthEngine.Drum.CRASH, 8 * 16.0, 0.76);
        tr.phrase(TobySynthEngine.Inst.LEAD_PULSE25, 8, melA, 0.80, -0.06);
        tr.phrase(TobySynthEngine.Inst.FLUTE_OCARINA, 8, melA, 0.55, 0.14);
        for (int b = 0; b < 8; b++) {
            int bar = 8 + b;
            tr.arp(TobySynthEngine.Inst.HARP_PLUCK, bar, chA[b], waterCascade, 1, 0.52, -0.30);
            tr.chord(TobySynthEngine.Inst.STRINGS_ENSEMBLE, bar * 16.0, 15.5, chA[b], 0.54, 0.0);
            int r = bassA[b];
            tr.note(TobySynthEngine.Inst.BASS_SLAP, bar * 16.0 + 0, 4, r, 0.84, 0.0);
            tr.note(TobySynthEngine.Inst.BASS_SLAP, bar * 16.0 + 6, 2, r + 12, 0.68, 0.0);
            tr.note(TobySynthEngine.Inst.BASS_SLAP, bar * 16.0 + 8, 4, r + 7, 0.76, 0.0);
            tr.note(TobySynthEngine.Inst.BASS_SLAP, bar * 16.0 + 14, 2, r + 12, 0.72, 0.0);
            addAdventureDrums(tr, bar, true, b == 7);
        }

        // Section B (Bars 16..23): Emotional Undertale "Waterfall" Minor Lift!
        // Dm -> Bb -> C -> Am -> Bb -> Gm -> A7 -> A7 (heart-tugging!)
        int[][] chB = {
            notes("D3","F3","A3","D4"),
            notes("Bb2","D3","F3","Bb3"),
            notes("C3","E3","G3","C4"),
            notes("A2","C3","E3","A3"),
            notes("Bb2","D3","F3","A3"),
            notes("G2","Bb2","D3","G3"),
            notes("A2","C#3","E3","A3"),
            notes("A2","C#3","E3","G3")
        };
        int[] bassB = notes("D2","Bb1","C2","A1","Bb1","G1","A1","A1");
        String melB =
            "A5:4 F5:2 D5:2 E5:3 F5:1 A5:4 | " +
            "Bb5:4 F5:2 D5:2 F5:2 G5:2 A5:2 Bb5:2 | " +
            "C6:4 G5:2 E5:2 G5:2 A5:2 Bb5:2 G5:2 | " +
            "A5:6 E5:2 A5:2 B5:2 C6:2 A5:2 | " +
            "D6:3 C6:1 Bb5:2 A5:2 G5:2 F5:2 D5:2 F5:2 | " +
            "G5:3 A5:1 Bb5:2 A5:2 G5:2 F5:2 D5:4 | " +
            "E5:2 A5:2 C#6:4 B5:2 A5:2 G5:2 E5:2 | " +
            "A5:4 E6:4 C#6:4 ~:4";

        tr.drum(TobySynthEngine.Drum.CRASH, 16 * 16.0, 0.86);
        tr.phrase(TobySynthEngine.Inst.PIANO_GRAND, 16, melB, 0.86, -0.08);
        tr.phrase(TobySynthEngine.Inst.TOUHOU_BRASS, 16, melB, 0.62, 0.14);
        for (int b = 0; b < 8; b++) {
            int bar = 16 + b;
            tr.chord(TobySynthEngine.Inst.STRINGS_ENSEMBLE, bar * 16.0, 15.5, chB[b], 0.68, 0.0);
            tr.arp(TobySynthEngine.Inst.MUSIC_BOX, bar, chB[b], new int[]{0,1,2,3, 4,3,2,1}, 2, 0.44, 0.34);
            int r = bassB[b];
            for (int s = 0; s < 16; s += 4) {
                tr.note(TobySynthEngine.Inst.BASS_SLAP, bar * 16.0 + s, 3.5, (s == 8) ? r + 7 : r, 0.84, 0.0);
            }
            addAdventureDrums(tr, bar, false, b == 7);
        }

        // Section C (Bars 24..31): Radiant Major Resolution quoting Shieldbearer Motif in F Major!
        String heroInF =
            "C5:2 F5:2 G5:2 A5:3 G5:1 F5:2 D5:2 F5:2 | " +
            "G5:4 E5:2 C5:2 D5:3 E5:1 C5:4 | " +
            "D5:2 F5:2 A5:2 C6:3 Bb5:1 A5:2 G5:2 F5:2 | " +
            "G5:3 F5:1 D5:2 F5:2 G5:6 ~:2 | " +
            "C5:2 F5:2 A5:2 C6:3 Bb5:1 A5:2 G5:2 F5:2 | " +
            "E5:3 F5:1 G5:2 A5:2 G5:2 E5:2 C5:4 | " +
            "D5:2 F5:2 Bb5:2 A5:2 G5:2 F5:2 E5:2 D5:2 | " +
            "C5:2 D5:2 E5:2 G5:2 F5:6 ~:2";

        tr.drum(TobySynthEngine.Drum.CRASH, 24 * 16.0, 0.88);
        tr.phrase(TobySynthEngine.Inst.LEAD_PULSE25, 24, heroInF, 0.84, 0.06);
        tr.phrase(TobySynthEngine.Inst.FLUTE_OCARINA, 24, heroInF, 0.64, -0.16);
        for (int b = 0; b < 8; b++) {
            int bar = 24 + b;
            tr.arp(TobySynthEngine.Inst.HARP_PLUCK, bar, chA[b], waterCascade, 1, 0.56, 0.28);
            tr.chord(TobySynthEngine.Inst.STRINGS_ENSEMBLE, bar * 16.0, 15.5, chA[b], 0.60, 0.0);
            int r = bassA[b];
            tr.note(TobySynthEngine.Inst.BASS_SLAP, bar * 16.0 + 0, 4, r, 0.86, 0.0);
            tr.note(TobySynthEngine.Inst.BASS_SLAP, bar * 16.0 + 6, 2, r + 12, 0.72, 0.0);
            tr.note(TobySynthEngine.Inst.BASS_SLAP, bar * 16.0 + 8, 4, r + 7, 0.78, 0.0);
            tr.note(TobySynthEngine.Inst.BASS_SLAP, bar * 16.0 + 14, 2, r + 12, 0.74, 0.0);
            addAdventureDrums(tr, bar, true, b == 7);
        }
        return tr;
    }

    // -------------------------------------------------------------------------
    // TRACK 5: bgm_wind.wav — "Ветреный перевал (Gale Glider)"
    // Style: "Rude Buster" + "Field of Hopes and Dreams" — exhilarating sky rush!
    // A Major / F# Minor, 144 BPM, 32 bars (~53.3s)
    // -------------------------------------------------------------------------
    private static TobySynthEngine.StereoTrack composeWind() {
        TobySynthEngine.StereoTrack tr = new TobySynthEngine.StereoTrack(BGM_SR, 144.0, 32);

        // Soaring IV - V - iii - vi - IV - V - I progression! (Pure anime/Toby Fox sky flight!)
        int[][] chA = {
            notes("D3","F#3","A3","C#4"), // Dmaj7
            notes("E3","G#3","B3","E4"),  // E
            notes("C#3","E3","G#3","B3"), // C#m7
            notes("F#3","A3","C#4","E4"), // F#m7
            notes("D3","F#3","A3","D4"),  // D
            notes("E3","G#3","B3","E4"),  // E
            notes("A3","C#4","E4","A4"),  // A
            notes("E3","A3","B3","E4")    // Esus4
        };
        int[] bassA = notes("D2","E2","C#2","F#2","D2","E2","A1","E2");
        int[] skyArp = { 0,1,2,3, 4,3,2,1, 0,2,3,4, 5,4,3,2 };

        String melA =
            "A5:2 B5:2 C#6:3 B5:1 A5:2 F#5:2 D5:2 F#5:2 | " +
            "G#5:3 A5:1 B5:2 E6:2 B5:4 G#5:4 | " +
            "E5:2 G#5:2 B5:3 A5:1 G#5:2 E5:2 C#5:2 E5:2 | " +
            "F#5:2 A5:2 C#6:3 B5:1 A5:6 ~:2 | " +
            "D5:2 F#5:2 A5:2 D6:3 C#6:1 B5:2 A5:2 F#5:2 | " +
            "G#5:2 B5:2 E6:3 D6:1 B5:2 G#5:2 E5:4 | " +
            "A5:2 C#6:2 E6:3 D6:1 C#6:2 B5:2 A5:2 E5:2 | " +
            "B5:4 A5:2 G#5:2 E5:6 ~:2";

        // Section A (Bars 0..7): Exhilarating Pulse Lead + Fast 16th Sky Arps + Galloping Bass
        tr.drum(TobySynthEngine.Drum.CRASH, 0, 0.85);
        tr.phrase(TobySynthEngine.Inst.LEAD_PULSE25, 0, melA, 0.90, 0.06);
        for (int b = 0; b < 8; b++) {
            tr.arp(TobySynthEngine.Inst.LEAD_PULSE12, b, chA[b], skyArp, 1, 0.42, -0.32);
            tr.chord(TobySynthEngine.Inst.PIANO_GRAND, b * 16.0, 6.0, chA[b], 0.48, 0.30);
            tr.chord(TobySynthEngine.Inst.PIANO_GRAND, b * 16.0 + 8, 6.0, chA[b], 0.46, 0.30);
            int r = bassA[b];
            // Galloping rock-chiptune bassline!
            tr.note(TobySynthEngine.Inst.BASS_ROCK, b * 16.0 + 0, 2, r, 0.90, 0.0);
            tr.note(TobySynthEngine.Inst.BASS_ROCK, b * 16.0 + 3, 2, r, 0.78, 0.0);
            tr.note(TobySynthEngine.Inst.BASS_ROCK, b * 16.0 + 6, 2, r + 12, 0.82, 0.0);
            tr.note(TobySynthEngine.Inst.BASS_ROCK, b * 16.0 + 8, 2, r, 0.88, 0.0);
            tr.note(TobySynthEngine.Inst.BASS_ROCK, b * 16.0 + 11, 2, r + 7, 0.80, 0.0);
            tr.note(TobySynthEngine.Inst.BASS_ROCK, b * 16.0 + 14, 2, r + 12, 0.84, 0.0);
            addAdventureDrums(tr, b, true, b == 7);
        }

        // Section A' (Bars 8..15): Touhou Brass blasts in + Wide Strings + Sparkling Flute Counter!
        tr.drum(TobySynthEngine.Drum.CRASH, 8 * 16.0, 0.92);
        tr.phrase(TobySynthEngine.Inst.TOUHOU_BRASS, 8, melA, 0.78, -0.10);
        tr.phrase(TobySynthEngine.Inst.LEAD_PULSE25, 8, melA, 0.72, 0.14);
        for (int b = 0; b < 8; b++) {
            int bar = 8 + b;
            tr.arp(TobySynthEngine.Inst.HARP_PLUCK, bar, chA[b], skyArp, 1, 0.48, 0.32);
            tr.chord(TobySynthEngine.Inst.STRINGS_ENSEMBLE, bar * 16.0, 15.5, chA[b], 0.58, 0.0);
            int r = bassA[b];
            for (int s = 0; s < 16; s += 2) {
                int bn = (s == 6 || s == 14) ? r + 12 : ((s == 4 || s == 12) ? r + 7 : r);
                tr.note(TobySynthEngine.Inst.BASS_ROCK, bar * 16.0 + s, 1.8, bn, (s % 4 == 0) ? 0.90 : 0.74, 0.0);
            }
            addAdventureDrums(tr, bar, true, b == 7);
        }

        // Section B (Bars 16..23): High-Altitude F# Minor -> A Major Soaring Bridge!
        int[][] chB = {
            notes("F#3","A3","C#4","F#4"),
            notes("D3","F#3","A3","D4"),
            notes("E3","G#3","B3","E4"),
            notes("C#3","E#3","G#3","C#4"),
            notes("F#3","A3","C#4","E4"),
            notes("B2","D3","F#3","B3"),
            notes("D3","F#3","A3","D4"),
            notes("E3","G#3","B3","D4")
        };
        int[] bassB = notes("F#2","D2","E2","C#2","F#2","B1","D2","E2");
        String melB =
            "C#6:3 B5:1 A5:2 F#5:2 A5:2 B5:2 C#6:4 | " +
            "D6:3 C#6:1 B5:2 A5:2 F#5:2 A5:2 D6:4 | " +
            "E6:3 D6:1 C#6:2 B5:2 G#5:2 B5:2 E6:4 | " +
            "F#6:2 E6:2 D6:2 C#6:2 G#5:4 C#6:4 | " +
            "A5:2 C#6:2 F#6:3 E6:1 C#6:2 A5:2 F#5:4 | " +
            "B5:2 D6:2 F#6:3 E6:1 D6:2 B5:2 F#5:4 | " +
            "A5:2 D6:2 F#6:2 E6:2 D6:2 C#6:2 B5:2 A5:2 | " +
            "G#5:2 B5:2 E6:4 B5:4 ~:4";

        tr.drum(TobySynthEngine.Drum.CRASH, 16 * 16.0, 0.90);
        tr.phrase(TobySynthEngine.Inst.LEAD_OVERDRIVE, 16, melB, 0.78, 0.06);
        tr.phrase(TobySynthEngine.Inst.FLUTE_OCARINA, 16, melB, 0.56, -0.22);
        for (int b = 0; b < 8; b++) {
            int bar = 16 + b;
            tr.chord(TobySynthEngine.Inst.STRINGS_ENSEMBLE, bar * 16.0, 15.5, chB[b], 0.64, 0.0);
            tr.arp(TobySynthEngine.Inst.PIANO_GRAND, bar, chB[b], new int[]{0,1,2,3, 4,3,2,1}, 2, 0.52, -0.32);
            int r = bassB[b];
            for (int s = 0; s < 16; s += 2) {
                tr.note(TobySynthEngine.Inst.BASS_ROCK, bar * 16.0 + s, 1.8, (s % 4 == 2) ? r + 12 : r, 0.86, 0.0);
            }
            addDrivingBossDrums(tr, bar, false, b == 7);
        }

        // Section C (Bars 24..31): Shieldbearer Leitmotif Soaring in A Major!
        int[][] chC = {
            notes("A3","C#4","E4","A4"),
            notes("E3","G#3","B3","E4"),
            notes("F#3","A3","C#4","F#4"),
            notes("D3","F#3","A3","D4"),
            notes("A3","C#4","E4","A4"),
            notes("C#3","E3","G#3","C#4"),
            notes("D3","F#3","A3","D4"),
            notes("E3","G#3","B3","E4")
        };
        int[] bassC = notes("A1","E2","F#2","D2","A1","C#2","D2","E2");
        String heroInA =
            "E5:2 A5:2 B5:2 C#6:3 B5:1 A5:2 F#5:2 A5:2 | " +
            "B5:4 G#5:2 E5:2 F#5:3 G#5:1 E5:4 | " +
            "F#5:2 A5:2 C#6:2 E6:3 D6:1 C#6:2 B5:2 A5:2 | " +
            "B5:3 A5:1 F#5:2 A5:2 B5:6 ~:2 | " +
            "E5:2 A5:2 C#6:2 E6:3 D6:1 C#6:2 B5:2 A5:2 | " +
            "G#5:3 A5:1 B5:2 C#6:2 B5:2 G#5:2 E5:4 | " +
            "F#5:2 A5:2 D6:2 C#6:2 B5:2 A5:2 G#5:2 F#5:2 | " +
            "E5:2 F#5:2 G#5:2 B5:2 A5:6 ~:2";

        tr.drum(TobySynthEngine.Drum.CRASH, 24 * 16.0, 0.94);
        tr.phrase(TobySynthEngine.Inst.TOUHOU_BRASS, 24, heroInA, 0.84, -0.08);
        tr.phrase(TobySynthEngine.Inst.LEAD_PULSE25, 24, heroInA, 0.78, 0.12);
        for (int b = 0; b < 8; b++) {
            int bar = 24 + b;
            tr.arp(TobySynthEngine.Inst.LEAD_PULSE12, bar, chC[b], skyArp, 1, 0.40, 0.34);
            tr.chord(TobySynthEngine.Inst.STRINGS_ENSEMBLE, bar * 16.0, 15.5, chC[b], 0.64, 0.0);
            int r = bassC[b];
            for (int s = 0; s < 16; s += 2) {
                int bn = (s == 6 || s == 14) ? r + 12 : r;
                tr.note(TobySynthEngine.Inst.BASS_ROCK, bar * 16.0 + s, 1.8, bn, (s % 4 == 0) ? 0.92 : 0.76, 0.0);
            }
            addAdventureDrums(tr, bar, true, b == 7);
        }
        return tr;
    }

    // -------------------------------------------------------------------------
    // TRACK 6: bgm_tower.wav — "Вершина Башни (Citadel of the Sun)"
    // Style: "CORE" + "Another Medium" + "Chaos King" — noble, urgent final climb!
    // D Minor -> F Major -> D Major, 140 BPM, 32 bars (~54.8s)
    // -------------------------------------------------------------------------
    private static TobySynthEngine.StereoTrack composeTower() {
        TobySynthEngine.StereoTrack tr = new TobySynthEngine.StereoTrack(BGM_SR, 140.0, 32);

        // Driving Baroque-Synth D Minor ascent: Dm | Bb | C | Am | Gm | Dm | Bb | A7
        int[][] chA = {
            notes("D3","F3","A3","D4"),
            notes("Bb2","D3","F3","Bb3"),
            notes("C3","E3","G3","C4"),
            notes("A2","C3","E3","A3"),
            notes("G2","Bb2","D3","G3"),
            notes("D3","F3","A3","D4"),
            notes("Bb2","D3","F3","Bb3"),
            notes("A2","C#3","E3","A3")
        };
        int[] bassA = notes("D2","Bb1","C2","A1","G1","D2","Bb1","A1");
        int[] baroqueArp = { 0,3,2,3, 1,3,2,3, 0,3,2,3, 4,3,2,1 };

        String melA =
            "D5:2 A5:2 F5:2 D5:2 A5:3 Bb5:1 A5:2 G5:2 | " +
            "F5:2 Bb5:2 D6:3 C6:1 Bb5:2 A5:2 F5:4 | " +
            "E5:2 G5:2 C6:3 Bb5:1 A5:2 G5:2 E5:2 G5:2 | " +
            "A5:4 E5:2 C5:2 E5:2 A5:2 C6:4 | " +
            "Bb5:2 A5:2 G5:2 D5:2 G5:2 A5:2 Bb5:2 G5:2 | " +
            "A5:2 G5:2 F5:2 D5:2 F5:2 G5:2 A5:4 | " +
            "Bb5:2 A5:2 G5:2 F5:2 D5:2 F5:2 Bb5:2 G5:2 | " +
            "A5:2 C#6:2 E6:4 A5:4 ~:4";

        // Section A (Bars 0..7): Baroque Harpsichord Ostinato + Urgent Pulse Lead + Tight Driving Bass
        tr.drum(TobySynthEngine.Drum.CRASH, 0, 0.82);
        tr.phrase(TobySynthEngine.Inst.LEAD_PULSE25, 0, melA, 0.88, 0.06);
        for (int b = 0; b < 8; b++) {
            tr.arp(TobySynthEngine.Inst.HARPSICHORD, b, chA[b], baroqueArp, 1, 0.50, -0.32);
            tr.chord(TobySynthEngine.Inst.ORGAN_BRIGHT, b * 16.0, 14.5, chA[b], 0.36, 0.28);
            int r = bassA[b];
            for (int s = 0; s < 16; s += 2) {
                tr.note(TobySynthEngine.Inst.BASS_ROCK, b * 16.0 + s, 1.7, (s % 4 == 2) ? r + 12 : r, (s % 4 == 0) ? 0.90 : 0.72, 0.0);
            }
            addAdventureDrums(tr, b, true, b == 7);
        }

        // Section A' (Bars 8..15): Noble Touhou Brass fanfare + Organ + Strings!
        tr.drum(TobySynthEngine.Drum.CRASH, 8 * 16.0, 0.90);
        tr.phrase(TobySynthEngine.Inst.TOUHOU_BRASS, 8, melA, 0.84, -0.08);
        tr.phrase(TobySynthEngine.Inst.LEAD_PULSE25, 8, melA, 0.66, 0.14);
        for (int b = 0; b < 8; b++) {
            int bar = 8 + b;
            tr.arp(TobySynthEngine.Inst.HARPSICHORD, bar, chA[b], baroqueArp, 1, 0.48, -0.34);
            tr.chord(TobySynthEngine.Inst.STRINGS_ENSEMBLE, bar * 16.0, 15.5, chA[b], 0.62, 0.0);
            int r = bassA[b];
            for (int s = 0; s < 16; s += 2) {
                tr.note(TobySynthEngine.Inst.BASS_ROCK, bar * 16.0 + s, 1.7, (s == 6 || s == 14) ? r + 7 : (s % 4 == 2 ? r + 12 : r), 0.88, 0.0);
            }
            addDrivingBossDrums(tr, bar, false, b == 7);
        }

        // Section B (Bars 16..23): Glorious Radiant Sun-Citadel Lift (F Major / Heroic Determination!)
        int[][] chB = {
            notes("F3","A3","C4","F4"),
            notes("C3","E3","G3","C4"),
            notes("D3","F3","A3","D4"),
            notes("Bb2","D3","F3","Bb3"),
            notes("F3","A3","C4","F4"),
            notes("A2","C3","E3","A3"),
            notes("Bb2","D3","F3","Bb3"),
            notes("C3","E3","G3","C4")
        };
        int[] bassB = notes("F2","C2","D2","Bb1","F2","A1","Bb1","C2");
        String melB =
            "C5:2 F5:2 G5:2 A5:3 G5:1 F5:2 D5:2 F5:2 | " +
            "G5:4 E5:2 C5:2 D5:3 E5:1 C5:4 | " +
            "D5:2 F5:2 A5:2 C6:3 Bb5:1 A5:2 G5:2 F5:2 | " +
            "G5:3 F5:1 D5:2 F5:2 G5:6 ~:2 | " +
            "C5:2 F5:2 A5:2 C6:3 Bb5:1 A5:2 G5:2 F5:2 | " +
            "E5:3 F5:1 G5:2 A5:2 G5:2 E5:2 C5:4 | " +
            "D5:2 F5:2 Bb5:2 A5:2 G5:2 F5:2 E5:2 D5:2 | " +
            "C5:2 E5:2 G5:2 Bb5:2 C6:6 ~:2";

        tr.drum(TobySynthEngine.Drum.CRASH, 16 * 16.0, 0.94);
        tr.phrase(TobySynthEngine.Inst.TOUHOU_BRASS, 16, melB, 0.86, 0.0);
        tr.phrase(TobySynthEngine.Inst.LEAD_OVERDRIVE, 16, melB, 0.68, 0.14);
        for (int b = 0; b < 8; b++) {
            int bar = 16 + b;
            tr.chord(TobySynthEngine.Inst.STRINGS_ENSEMBLE, bar * 16.0, 15.5, chB[b], 0.68, 0.0);
            tr.arp(TobySynthEngine.Inst.PIANO_GRAND, bar, chB[b], new int[]{0,1,2,3, 4,3,2,1}, 2, 0.56, 0.30);
            int r = bassB[b];
            for (int s = 0; s < 16; s += 2) {
                tr.note(TobySynthEngine.Inst.BASS_ROCK, bar * 16.0 + s, 1.8, (s % 4 == 2) ? r + 12 : r, 0.88, 0.0);
            }
            addAdventureDrums(tr, bar, true, b == 7);
        }

        // Section C (Bars 24..31): Dramatic Cathedral Climax back to D Minor!
        int[][] chC = {
            notes("Bb2","D3","F3","Bb3"),
            notes("C3","E3","G3","C4"),
            notes("D3","F3","A3","D4"),
            notes("D3","F3","A3","C4"),
            notes("G2","Bb2","D3","G3"),
            notes("A2","C#3","E3","A3"),
            notes("Bb2","D3","F3","Bb3"),
            notes("A2","C#3","E3","G3")
        };
        int[] bassC = notes("Bb1","C2","D2","D2","G1","A1","Bb1","A1");
        String melC =
            "D6:4 Bb5:2 F5:2 Bb5:2 C6:2 D6:2 F6:2 | " +
            "E6:4 C6:2 G5:2 C6:2 D6:2 E6:2 G6:2 | " +
            "F6:4 D6:2 A5:2 D6:3 E6:1 F6:2 D6:2 | " +
            "C6:4 A5:2 F5:2 A5:4 F5:4 | " +
            "Bb5:2 D6:2 G6:3 F6:1 E6:2 D6:2 Bb5:4 | " +
            "A5:2 C#6:2 E6:3 D6:1 C#6:2 A5:2 E5:4 | " +
            "D5:2 F5:2 Bb5:2 A5:2 G5:2 F5:2 E5:2 D5:2 | " +
            "E5:2 G5:2 A5:2 C#6:2 E6:4 ~:4";

        tr.drum(TobySynthEngine.Drum.CRASH, 24 * 16.0, 0.94);
        tr.phrase(TobySynthEngine.Inst.ORGAN_BRIGHT, 24, melC, 0.72, -0.22);
        tr.phrase(TobySynthEngine.Inst.LEAD_OVERDRIVE, 24, melC, 0.82, 0.10);
        for (int b = 0; b < 8; b++) {
            int bar = 24 + b;
            tr.arp(TobySynthEngine.Inst.HARPSICHORD, bar, chC[b], baroqueArp, 1, 0.48, 0.34);
            tr.chord(TobySynthEngine.Inst.STRINGS_ENSEMBLE, bar * 16.0, 15.5, chC[b], 0.64, 0.0);
            int r = bassC[b];
            for (int s = 0; s < 16; s += 2) {
                tr.note(TobySynthEngine.Inst.BASS_ROCK, bar * 16.0 + s, 1.8, (s % 4 == 2) ? r + 12 : r, 0.90, 0.0);
            }
            addDrivingBossDrums(tr, bar, b >= 4, b == 7);
        }
        return tr;
    }

    // -------------------------------------------------------------------------
    // TRACK 7: bgm_boss.wav — "Страж Затмения (DUEL OF THE SUN SHIELD)"
    // Style: "Hopes and Dreams" + "ASGORE" + "Megalovania" + "BIG SHOT"
    // E Minor -> G Major Hero Breakthrough -> E Minor, 156 BPM, 40 bars (~61.5s)
    // -------------------------------------------------------------------------
    private static TobySynthEngine.StereoTrack composeBoss() {
        TobySynthEngine.StereoTrack tr = new TobySynthEngine.StereoTrack(BGM_SR, 156.0, 40);

        // Chords Section A/A': Em | C | Am | B7 | Em | G | Am | B7
        int[][] chA = {
            notes("E3","G3","B3","E4"),
            notes("C3","E3","G3","C4"),
            notes("A2","C3","E3","A3"),
            notes("B2","D#3","F#3","B3"),
            notes("E3","G3","B3","E4"),
            notes("G3","B3","D4","G4"),
            notes("A2","C3","E3","A3"),
            notes("B2","D#3","F#3","A3")
        };
        int[] bassA = notes("E2","C2","A1","B1","E2","G2","A1","B1");
        int[] shredArp = { 0,1,2,3, 4,3,2,1, 0,2,3,4, 3,2,1,0 };

        // FIERCE ECLIPSE GUARDIAN MOTIF (8 bars)
        String bossRiffA =
            "E5:2 B4:1 E5:1 G5:2 F#5:2 E5:2 D#5:2 B4:2 E5:2 | " +
            "G5:2 E5:1 G5:1 C6:2 B5:2 A5:2 G5:2 F#5:2 E5:2 | " +
            "A5:3 G5:1 F#5:2 E5:2 D5:2 C5:2 B4:2 A4:2 | " +
            "B4:2 D#5:2 F#5:2 A5:2 B5:4 ~:2 F#5:2 | " +
            "E5:2 B4:1 E5:1 G5:2 A5:2 B5:3 A5:1 G5:2 F#5:2 | " +
            "G5:2 B5:1 D6:1 G6:2 F#6:2 D6:2 B5:2 G5:4 | " +
            "A5:2 C6:2 E6:2 D6:2 C6:2 B5:2 A5:2 G5:2 | " +
            "F#5:2 A5:2 B5:2 D#6:2 B5:6 ~:2";

        // --- SECTION A (Bars 0..7): Shredding Overdrive Square + Harpsichord + Double-Time Rock Bass ---
        tr.drum(TobySynthEngine.Drum.CRASH, 0, 1.00);
        tr.phrase(TobySynthEngine.Inst.LEAD_OVERDRIVE, 0, bossRiffA, 0.92, 0.06);
        for (int b = 0; b < 8; b++) {
            tr.arp(TobySynthEngine.Inst.HARPSICHORD, b, chA[b], shredArp, 1, 0.50, -0.34);
            tr.chord(TobySynthEngine.Inst.ORGAN_BRIGHT, b * 16.0, 14.0, chA[b], 0.34, 0.32);
            int r = bassA[b];
            for (int s = 0; s < 16; s += 2) {
                int bn = (s == 6 || s == 14) ? r + 12 : ((s == 10) ? r + 7 : r);
                tr.note(TobySynthEngine.Inst.BASS_ROCK, b * 16.0 + s, 1.7, bn, (s % 4 == 0) ? 0.96 : 0.78, 0.0);
            }
            addDrivingBossDrums(tr, b, true, b == 7);
        }

        // --- SECTION A' (Bars 8..15): Touhou Brass Duel Call-and-Response + Blistering 12.5% Pulse Arp! ---
        String bossBrassReply =
            "E6:2 B5:1 E6:1 G6:2 F#6:2 E6:2 D#6:2 B5:4 | " +
            "C6:2 G5:1 C6:1 E6:2 D6:2 C6:2 B5:2 G5:4 | " +
            "A5:2 E5:1 A5:1 C6:2 B5:2 A5:2 G5:2 E5:4 | " +
            "F#5:2 B5:2 D#6:2 F#6:2 B6:4 ~:4 | " +
            "E6:2 B5:1 E6:1 G6:2 A6:2 B6:3 A6:1 G6:2 F#6:2 | " +
            "D6:2 B5:2 G5:2 B5:2 D6:3 E6:1 D6:2 B5:2 | " +
            "C6:2 A5:2 E5:2 A5:2 C6:2 D6:2 E6:2 C6:2 | " +
            "B5:2 D#6:2 F#6:2 A6:2 B6:4 ~:4";

        tr.drum(TobySynthEngine.Drum.CRASH, 8 * 16.0, 1.00);
        tr.phrase(TobySynthEngine.Inst.TOUHOU_BRASS, 8, bossBrassReply, 0.86, -0.10);
        tr.phrase(TobySynthEngine.Inst.LEAD_OVERDRIVE, 8, bossRiffA, 0.68, 0.16);
        for (int b = 0; b < 8; b++) {
            int bar = 8 + b;
            tr.arp(TobySynthEngine.Inst.LEAD_PULSE12, bar, chA[b], shredArp, 1, 0.44, 0.36);
            tr.chord(TobySynthEngine.Inst.STRINGS_ENSEMBLE, bar * 16.0, 15.5, chA[b], 0.56, 0.0);
            int r = bassA[b];
            for (int s = 0; s < 16; s += 2) {
                tr.note(TobySynthEngine.Inst.BASS_ROCK, bar * 16.0 + s, 1.7, (s % 4 == 2) ? r + 12 : r, 0.92, 0.0);
            }
            addDrivingBossDrums(tr, bar, true, b == 7);
        }

        // --- SECTION B (Bars 16..23): Dramatic ASGORE-style Harmonic-Minor Tension Breakdown! ---
        // C -> D -> Em -> Em -> C -> D -> B7 -> B7 (building massive hype into the Hero Breakthrough!)
        int[][] chB = {
            notes("C3","E3","G3","C4"),
            notes("D3","F#3","A3","D4"),
            notes("E3","G3","B3","E4"),
            notes("E3","G3","B3","D4"),
            notes("C3","E3","G3","C4"),
            notes("D3","F#3","A3","D4"),
            notes("B2","D#3","F#3","B3"),
            notes("B2","D#3","F#3","A3")
        };
        int[] bassB = notes("C2","D2","E2","E2","C2","D2","B1","B1");
        String breakMel =
            "G5:4 C6:2 B5:2 A5:4 G5:4 | " +
            "A5:4 D6:2 C6:2 B5:4 A5:4 | " +
            "B5:6 G5:2 E5:4 G5:2 A5:2 | " +
            "B5:4 E6:4 D6:4 B5:4 | " +
            "C6:4 G5:2 E5:2 G5:2 A5:2 B5:2 C6:2 | " +
            "D6:4 A5:2 F#5:2 A5:2 B5:2 C6:2 D6:2 | " +
            "D#6:4 B5:2 F#5:2 B5:2 D#6:2 F#6:4 | " +
            "B5:2 C6:2 D#6:2 F#6:2 B6:4 ~:4";

        tr.drum(TobySynthEngine.Drum.CRASH, 16 * 16.0, 0.96);
        tr.phrase(TobySynthEngine.Inst.ORGAN_BRIGHT, 16, breakMel, 0.78, -0.18);
        tr.phrase(TobySynthEngine.Inst.PIANO_GRAND, 16, breakMel, 0.76, 0.18);
        for (int b = 0; b < 8; b++) {
            int bar = 16 + b;
            tr.chord(TobySynthEngine.Inst.STRINGS_ENSEMBLE, bar * 16.0, 15.5, chB[b], 0.72, 0.0);
            int r = bassB[b];
            // Half-time dramatic pounding bass building to 16th snare roll on bar 23!
            tr.note(TobySynthEngine.Inst.BASS_ROCK, bar * 16.0 + 0, 7, r, 0.94, 0.0);
            tr.note(TobySynthEngine.Inst.BASS_ROCK, bar * 16.0 + 8, 7, r + 7, 0.88, 0.0);
            if (b < 7) {
                tr.drum(TobySynthEngine.Drum.KICK, bar * 16.0 + 0, 1.00);
                tr.drum(TobySynthEngine.Drum.SNARE, bar * 16.0 + 8, 0.96);
                tr.drum(TobySynthEngine.Drum.KICK, bar * 16.0 + 12, 0.85);
                for (int s = 0; s < 16; s += 4) tr.drum(TobySynthEngine.Drum.HH_OPEN, bar * 16.0 + s, 0.56);
            } else {
                // Iconic Toby Fox snare build-up roll into the Hero Chorus!!
                for (int s = 0; s < 16; s++) {
                    double ramp = 0.45 + 0.62 * (s / 15.0);
                    tr.drum(TobySynthEngine.Drum.SNARE, bar * 16.0 + s, ramp);
                    if (s % 4 == 0) tr.drum(TobySynthEngine.Drum.KICK, bar * 16.0 + s, 0.95);
                }
            }
        }

        // --- SECTION C (Bars 24..31): THE SHIELDBEARER LEITMOTIF BREAKS THROUGH!! ---
        // Pure "Hopes and Dreams" / "SAVE the World" blazing G Major climax!!
        int[][] chHero = {
            notes("G3","B3","D4","G4"),
            notes("D3","F#3","A3","D4"),
            notes("E3","G3","B3","E4"),
            notes("C3","E3","G3","C4"),
            notes("G3","B3","D4","G4"),
            notes("B2","D3","F#3","B3"),
            notes("C3","E3","G3","C4"),
            notes("D3","F#3","A3","D4")
        };
        int[] bassHero = notes("G2","D2","E2","C2","G2","B1","C2","D2");
        String heroBlaze =
            "D5:2 G5:2 A5:2 B5:3 A5:1 G5:2 E5:2 G5:2 | " +
            "A5:4 F#5:2 D5:2 E5:3 F#5:1 D5:4 | " +
            "E5:2 G5:2 B5:2 D6:3 C6:1 B5:2 A5:2 G5:2 | " +
            "A5:3 G5:1 E5:2 G5:2 A5:6 ~:2 | " +
            "D5:2 G5:2 B5:2 D6:3 C6:1 B5:2 A5:2 G5:2 | " +
            "F#5:3 G5:1 A5:2 B5:2 A5:2 F#5:2 D5:4 | " +
            "E5:2 G5:2 C6:2 B5:2 A5:2 G5:2 F#5:2 E5:2 | " +
            "D5:2 E5:2 F#5:2 A5:2 G5:6 ~:2";

        tr.drum(TobySynthEngine.Drum.CRASH, 24 * 16.0, 1.05);
        tr.phrase(TobySynthEngine.Inst.LEAD_OVERDRIVE, 24, heroBlaze, 0.90, 0.10, 12); // BLAZING HIGH OCTAVE!
        tr.phrase(TobySynthEngine.Inst.TOUHOU_BRASS,   24, heroBlaze, 0.88, -0.10, 0); // HEROIC MID BRASS!
        for (int b = 0; b < 8; b++) {
            int bar = 24 + b;
            tr.arp(TobySynthEngine.Inst.LEAD_PULSE12, bar, chHero[b], shredArp, 1, 0.44, 0.35);
            tr.chord(TobySynthEngine.Inst.STRINGS_ENSEMBLE, bar * 16.0, 15.5, chHero[b], 0.70, 0.0);
            int r = bassHero[b];
            for (int s = 0; s < 16; s += 2) {
                tr.note(TobySynthEngine.Inst.BASS_ROCK, bar * 16.0 + s, 1.7, (s % 4 == 2) ? r + 12 : r, 0.96, 0.0);
            }
            addDrivingBossDrums(tr, bar, true, b == 7);
        }

        // --- SECTION D (Bars 32..39): Final Frenetic Solo & Epic Turnaround into Bar 0! ---
        int[][] chD = {
            notes("C3","E3","G3","C4"),
            notes("D3","F#3","A3","D4"),
            notes("E3","G3","B3","E4"),
            notes("G3","B3","D4","G4"),
            notes("C3","E3","G3","C4"),
            notes("A2","C3","E3","A3"),
            notes("B2","D#3","F#3","B3"),
            notes("B2","D#3","F#3","A3")
        };
        int[] bassD = notes("C2","D2","E2","G2","C2","A1","B1","B1");
        String soloD =
            "E6:2 G6:1 E6:1 C6:2 G5:2 E5:2 G5:2 C6:2 E6:2 | " +
            "F#6:2 A6:1 F#6:1 D6:2 A5:2 F#5:2 A5:2 D6:2 F#6:2 | " +
            "G6:2 F#6:2 E6:2 B5:2 G5:2 B5:2 E6:2 G6:2 | " +
            "B6:3 A6:1 G6:2 D6:2 B5:2 D6:2 G6:4 | " +
            "E6:2 D6:2 C6:2 B5:2 A5:2 G5:2 E5:2 G5:2 | " +
            "A5:2 C6:2 E6:2 D6:2 C6:2 B5:2 A5:4 | " +
            "B5:2 D#6:2 F#6:2 A6:2 G6:2 F#6:2 D#6:2 B5:2 | " +
            "F#5:2 A5:2 B5:2 D#6:2 B5:4 ~:4";

        tr.drum(TobySynthEngine.Drum.CRASH, 32 * 16.0, 1.00);
        tr.phrase(TobySynthEngine.Inst.LEAD_OVERDRIVE, 32, soloD, 0.92, 0.0);
        tr.phrase(TobySynthEngine.Inst.HARPSICHORD, 32, soloD, 0.50, -0.30, -12);
        for (int b = 0; b < 8; b++) {
            int bar = 32 + b;
            tr.chord(TobySynthEngine.Inst.STRINGS_ENSEMBLE, bar * 16.0, 15.5, chD[b], 0.62, 0.0);
            int r = bassD[b];
            for (int s = 0; s < 16; s += 2) {
                tr.note(TobySynthEngine.Inst.BASS_ROCK, bar * 16.0 + s, 1.7, (s % 4 == 2) ? r + 12 : r, 0.95, 0.0);
            }
            addDrivingBossDrums(tr, bar, true, b == 7);
        }
        return tr;
    }

    // -------------------------------------------------------------------------
    // TRACK 8: bgm_victory.wav — "Фонарь Возвращён! (Dawn Over the Kingdom)"
    // Style: "Bring It In, Guys!" + "Reunited" — radiant, emotional celebration!
    // G Major, 120 BPM, 24 bars (~48.0s)
    // -------------------------------------------------------------------------
    private static TobySynthEngine.StereoTrack composeVictory() {
        TobySynthEngine.StereoTrack tr = new TobySynthEngine.StereoTrack(BGM_SR, 120.0, 24);

        int[][] chA = {
            notes("G3","B3","D4","G4"),
            notes("D3","F#3","A3","D4"),
            notes("E3","G3","B3","E4"),
            notes("C3","E3","G3","C4"),
            notes("G3","B3","D4","G4"),
            notes("B2","D3","F#3","B3"),
            notes("C3","E3","G3","C4"),
            notes("D3","F#3","A3","D4")
        };
        int[] bassA = notes("G2","D2","E2","C2","G2","B1","C2","D2");
        int[] joyArp = { 0,1,2,3, 4,3,2,1 };

        // Radiant full-bloom Shieldbearer Leitmotif!
        String heroTriumph =
            "D5:2 G5:2 A5:2 B5:3 A5:1 G5:2 E5:2 G5:2 | " +
            "A5:4 F#5:2 D5:2 E5:3 F#5:1 D5:4 | " +
            "E5:2 G5:2 B5:2 D6:3 C6:1 B5:2 A5:2 G5:2 | " +
            "A5:3 G5:1 E5:2 G5:2 A5:6 ~:2 | " +
            "D5:2 G5:2 B5:2 D6:3 C6:1 B5:2 A5:2 G5:2 | " +
            "F#5:3 G5:1 A5:2 B5:2 A5:2 F#5:2 D5:4 | " +
            "E5:2 G5:2 C6:2 B5:2 A5:2 G5:2 F#5:2 E5:2 | " +
            "D5:2 E5:2 F#5:2 A5:2 G5:6 ~:2";

        // Section 1 (Bars 0..7): Grand Piano + Sparkling Music Box + Warm Strings + Celebratory Brass!
        tr.drum(TobySynthEngine.Drum.CRASH, 0, 0.85);
        tr.phrase(TobySynthEngine.Inst.TOUHOU_BRASS, 0, heroTriumph, 0.80, -0.08);
        tr.phrase(TobySynthEngine.Inst.MUSIC_BOX,    0, heroTriumph, 0.56, 0.24, 12);
        for (int b = 0; b < 8; b++) {
            tr.chord(TobySynthEngine.Inst.STRINGS_ENSEMBLE, b * 16.0, 15.5, chA[b], 0.64, 0.0);
            tr.arp(TobySynthEngine.Inst.PIANO_GRAND, b, chA[b], joyArp, 2, 0.62, -0.26);
            int r = bassA[b];
            tr.note(TobySynthEngine.Inst.BASS_SLAP, b * 16.0 + 0, 5, r, 0.84, 0.0);
            tr.note(TobySynthEngine.Inst.BASS_SLAP, b * 16.0 + 8, 5, r + 7, 0.74, 0.0);
            addAdventureDrums(tr, b, false, b == 7);
        }

        // Section 2 (Bars 8..15): Warm Emotional Piano + Harp + Flute Dawn Reflection (C -> G/B -> Am7 -> G -> C -> Cm -> G -> D)
        int[][] chB = {
            notes("C3","E3","G3","B3"),
            notes("B2","D3","G3","B3"),
            notes("A2","C3","E3","G3"),
            notes("G2","B2","D3","G3"),
            notes("C3","E3","G3","C4"),
            notes("C3","Eb3","G3","C4"), // Bittersweet Undertale major->minor IV tearjerker!
            notes("G3","B3","D4","G4"),
            notes("D3","F#3","A3","D4")
        };
        int[] bassB = notes("C2","B1","A1","G1","C2","C2","G2","D2");
        String dawnMel =
            "E5:2 G5:2 C6:4 B5:2 A5:2 G5:4 | " +
            "D5:2 G5:2 B5:4 A5:2 G5:2 D5:4 | " +
            "C5:2 E5:2 A5:3 G5:1 F#5:2 E5:2 C5:4 | " +
            "B4:2 D5:2 G5:4 B5:2 A5:2 G5:4 | " +
            "E5:2 G5:2 C6:3 B5:1 A5:2 G5:2 E5:2 C5:2 | " +
            "Eb5:2 G5:2 C6:3 Bb5:1 G5:2 Eb5:2 C5:4 | " +
            "D5:2 G5:2 B5:4 D6:2 B5:2 G5:4 | " +
            "A5:2 B5:2 C6:2 A5:2 D6:4 ~:4";

        tr.phrase(TobySynthEngine.Inst.FLUTE_OCARINA, 8, dawnMel, 0.88, 0.06);
        tr.phrase(TobySynthEngine.Inst.PIANO_GRAND,   8, dawnMel, 0.64, -0.18);
        for (int b = 0; b < 8; b++) {
            int bar = 8 + b;
            tr.arp(TobySynthEngine.Inst.HARP_PLUCK, bar, chB[b], joyArp, 2, 0.62, 0.30);
            tr.chord(TobySynthEngine.Inst.STRINGS_ENSEMBLE, bar * 16.0, 15.5, chB[b], 0.62, 0.0);
            int r = bassB[b];
            tr.note(TobySynthEngine.Inst.BASS_SLAP, bar * 16.0 + 0, 7, r, 0.76, 0.0);
            tr.note(TobySynthEngine.Inst.BASS_SLAP, bar * 16.0 + 8, 6, r + 7, 0.66, 0.0);
            tr.drum(TobySynthEngine.Drum.KICK, bar * 16.0 + 0, 0.65);
            tr.drum(TobySynthEngine.Drum.SHAKER, bar * 16.0 + 4, 0.48);
            tr.drum(TobySynthEngine.Drum.KICK, bar * 16.0 + 8, 0.60);
            tr.drum(TobySynthEngine.Drum.SHAKER, bar * 16.0 + 12, 0.52);
            if (b == 7) {
                tr.drum(TobySynthEngine.Drum.TOM_HI,  bar * 16.0 + 12, 0.82);
                tr.drum(TobySynthEngine.Drum.TOM_MID, bar * 16.0 + 14, 0.86);
                tr.drum(TobySynthEngine.Drum.TOM_LO,  bar * 16.0 + 15, 0.90);
            }
        }

        // Section 3 (Bars 16..23): Full Band Finale Encore (Pulse25 + Brass + Strings + Harp + Music Box)!
        tr.drum(TobySynthEngine.Drum.CRASH, 16 * 16.0, 0.96);
        tr.phrase(TobySynthEngine.Inst.LEAD_PULSE25, 16, heroTriumph, 0.86, 0.08);
        tr.phrase(TobySynthEngine.Inst.TOUHOU_BRASS, 16, heroTriumph, 0.78, -0.10);
        tr.phrase(TobySynthEngine.Inst.MUSIC_BOX,    16, heroTriumph, 0.52, 0.28, 12);
        for (int b = 0; b < 8; b++) {
            int bar = 16 + b;
            tr.chord(TobySynthEngine.Inst.STRINGS_ENSEMBLE, bar * 16.0, 15.5, chA[b], 0.72, 0.0);
            tr.arp(TobySynthEngine.Inst.HARP_PLUCK, bar, chA[b], new int[]{0,1,2,3, 4,3,2,1, 0,2,3,4, 5,4,3,2}, 1, 0.44, -0.30);
            int r = bassA[b];
            for (int s = 0; s < 16; s += 2) {
                tr.note(TobySynthEngine.Inst.BASS_SLAP, bar * 16.0 + s, 1.8, (s % 4 == 2) ? r + 12 : r, (s % 4 == 0) ? 0.88 : 0.72, 0.0);
            }
            addAdventureDrums(tr, bar, true, b == 7);
        }
        return tr;
    }
}
