import java.io.*;
import java.util.*;

/**
 * Custom 16-bit / Chiptune-Orchestral Stereo Synthesizer & Sequencer Engine
 * designed specifically for Toby Fox (Undertale / Deltarune) style music and
 * crisp, tactile retro-indie SFX.
 *
 * Features:
 * - Bandlimited additive Pulse (12.5%, 25%, 50%), Saw, Triangle (zero harsh aliasing)
 * - 14 expressive signature instruments: NES Pulse Lead, Overdrive Square Lead,
 *   Touhou FM Brass, Ocarina Flute, Grand Piano, Baroque Harpsichord, Shimmering Harp,
 *   Music Box / Celesta, Canyon Marimba, Warm Ensemble Strings, Punchy Slap/Synth Bass,
 *   Driving Rock Bass, Church Organ, Warm Square Pad
 * - 10-piece synthesized 16-bit drum kit (Kick, Snare, Rim/Clave, Closed/Open HH,
 *   Hi/Mid/Lo Toms, Crash Cymbal, Shaker/Tambourine)
 * - Exact 16th-note musical notation parser ("G5:2 A5:1 B5:3 ~:2") with bar-length verification
 * - Circular wrap-around stereo Schroeder plate reverb & stereo ping-pong delay (100% seamless loops!)
 * - Warm stereo bus mastering limiter + DC filter
 */
public class TobySynthEngine {

    public enum Inst {
        LEAD_PULSE25,       // Classic Toby Fox 25% pulse lead with vibrato & grace scoop
        LEAD_PULSE12,       // Thin sparkly 12.5% chiptune counter-lead / arpeggio
        LEAD_OVERDRIVE,     // Boss / Megalovania / Hopes & Dreams saturated square lead
        TOUHOU_BRASS,       // Iconic FM + saw brass trumpet (ASGORE / Spear of Justice)
        FLUTE_OCARINA,      // Warm sunlit wooden flute / ocarina
        PIANO_GRAND,        // Expressive Undertale/Deltarune piano
        HARPSICHORD,        // Crisp baroque harpsichord (Heartache / Spider Dance)
        HARP_PLUCK,         // Shimmering Waterfall-style harp
        MUSIC_BOX,          // Glistening Once Upon a Time celesta / music box
        MARIMBA,            // Warm woody canyon marimba
        STRINGS_ENSEMBLE,   // Lush detuned stereo SNES strings
        BASS_SLAP,          // Punchy snappy synth/slap bass
        BASS_ROCK,          // Driving gritty octave rock bass
        ORGAN_BRIGHT        // Dramatic tower/boss cathedral organ
    }

    public enum Drum {
        KICK, SNARE, HH_CLOSED, HH_OPEN, TOM_HI, TOM_MID, TOM_LO, CRASH, SHAKER, CLAVE
    }

    // -------------------------------------------------------------------------
    // Stereo Music Track Buffer (24000 Hz Stereo for lush wide sound + compact size)
    // -------------------------------------------------------------------------
    public static class StereoTrack {
        public final int sr;
        public final double bpm;
        public final int totalBars;
        public final double stepSec;       // duration of one 16th note
        public final int totalSamples;

        public final double[] dryL, dryR;
        public final double[] revL, revR;
        public final double[] delL, delR;

        public StereoTrack(int sr, double bpm, int totalBars) {
            this.sr = sr;
            this.bpm = bpm;
            this.totalBars = totalBars;
            this.stepSec = 60.0 / bpm / 4.0;
            this.totalSamples = (int) Math.round(totalBars * 16.0 * stepSec * sr);
            this.dryL = new double[totalSamples];
            this.dryR = new double[totalSamples];
            this.revL = new double[totalSamples];
            this.revR = new double[totalSamples];
            this.delL = new double[totalSamples];
            this.delR = new double[totalSamples];
        }

        private void addSample(int idx, double l, double r, double revAmt, double delAmt) {
            int p = idx % totalSamples;
            if (p < 0) p += totalSamples;
            dryL[p] += l;
            dryR[p] += r;
            if (revAmt > 0) {
                revL[p] += l * revAmt;
                revR[p] += r * revAmt;
            }
            if (delAmt > 0) {
                delL[p] += l * delAmt;
                delR[p] += r * delAmt;
            }
        }

        /**
         * Parses a concise readable musical phrase string over 16th-note steps.
         * Format: "G5:2 A5:1 B5:3 ~:2" where note is [A-G][#|b]?[0-8] or ~ (rest),
         * and duration is in 16th notes (supports decimals like 1.5 or integers).
         * Optional suffix '.' makes note staccato (55% gate), '_' legato (102% gate).
         */
        public void phrase(Inst inst, int startBar, String notation, double vel, double pan) {
            phraseAtStep(inst, startBar * 16.0, notation, vel, pan, 0);
        }

        public void phrase(Inst inst, int startBar, String notation, double vel, double pan, int transposeSemitones) {
            phraseAtStep(inst, startBar * 16.0, notation, vel, pan, transposeSemitones);
        }

        public void phraseAtStep(Inst inst, double startStep16, String notation, double vel, double pan, int transpose) {
            String[] tokens = notation.trim().split("\\s+");
            double cursor = startStep16;
            double barSteps = 0.0;
            int barNum = 0;
            for (String tok : tokens) {
                if (tok.isEmpty()) continue;
                if (tok.equals("|")) {
                    if (Math.abs(barSteps - 16.0) > 1e-4) {
                        throw new IllegalStateException("Bar " + barNum + " has " + barSteps + " sixteenth-notes (expected 16.0) near startStep=" + startStep16);
                    }
                    barSteps = 0.0;
                    barNum++;
                    continue;
                }
                boolean staccato = tok.endsWith(".");
                boolean legato = tok.endsWith("_");
                if (staccato || legato) tok = tok.substring(0, tok.length() - 1);

                String[] parts = tok.split(":");
                String pitch = parts[0];
                double dur16 = parts.length > 1 ? Double.parseDouble(parts[1]) : 2.0;

                if (!pitch.equals("~") && !pitch.equals("R")) {
                    // Support chords separated by '+' e.g. "G4+B4+D5:4"
                    String[] notes = pitch.split("\\+");
                    double gate = staccato ? 0.52 : (legato ? 1.04 : 0.90);
                    double noteVel = notes.length > 1 ? vel / Math.pow(notes.length, 0.38) : vel;
                    for (String n : notes) {
                        int midi = parseMidi(n) + transpose;
                        note(inst, cursor, dur16 * gate, midi, noteVel, pan);
                    }
                }
                cursor += dur16;
                barSteps += dur16;
            }
            if (barSteps > 1e-4 && Math.abs(barSteps - 16.0) > 1e-4) {
                throw new IllegalStateException("Final bar " + barNum + " has " + barSteps + " sixteenth-notes (expected 16.0) near startStep=" + startStep16);
            }
        }

        public void chord(Inst inst, double step16, double dur16, int[] midis, double vel, double pan) {
            double v = vel / Math.pow(Math.max(1, midis.length), 0.35);
            for (int k = 0; k < midis.length; k++) {
                // Subtle stereo spread across chord tones
                double spread = (midis.length > 1) ? ((double) k / (midis.length - 1) - 0.5) * 0.22 : 0.0;
                double p = Math.max(-0.9, Math.min(0.9, pan + spread));
                // Tiny humanizing strum (4ms) for piano/harp/harpsichord
                double strum = (inst == Inst.HARP_PLUCK) ? k * 0.09 : (inst == Inst.PIANO_GRAND ? k * 0.03 : 0.0);
                note(inst, step16 + strum, dur16, midis[k], v, p);
            }
        }

        public void arp(Inst inst, int bar, int[] chordMidis, int[] patternIdx, int stepWidth16, double vel, double pan) {
            double base = bar * 16.0;
            for (int i = 0; i < patternIdx.length; i++) {
                int idx = patternIdx[i];
                if (idx < 0) continue;
                int oct = idx / chordMidis.length;
                int midi = chordMidis[idx % chordMidis.length] + oct * 12;
                double p = pan + ((i % 2 == 0) ? -0.10 : 0.10);
                double accent = (i % 4 == 0) ? 1.08 : 0.92;
                note(inst, base + i * stepWidth16, stepWidth16 * 0.92, midi, vel * accent, p);
            }
        }

        public void note(Inst inst, double step16, double dur16, int midi, double vel, double pan) {
            int startSample = (int) Math.round(step16 * stepSec * sr);
            double durSec = Math.max(0.03, dur16 * stepSec);
            double freq = midiToFreq(midi);

            // Stereo equal-power panning
            double angle = (Math.max(-1.0, Math.min(1.0, pan)) + 1.0) * 0.25 * Math.PI;
            double gL = Math.cos(angle);
            double gR = Math.sin(angle);

            double revAmt = defaultReverb(inst);
            double delAmt = defaultDelay(inst);
            double relSec = releaseTime(inst);
            int totalN = (int) Math.round((durSec + relSec) * sr);
            int gateN = (int) Math.round(durSec * sr);

            double nyq = sr * 0.44;
            int maxHarm = Math.max(1, Math.min(18, (int) (nyq / freq)));

            // Stateful filter / phase variables
            double phase = 0.0, phase2 = 0.0, phase3 = 0.0, phaseFm = 0.0;
            double lp = 0.0, lp2 = 0.0;
            long rng = (long) midi * 1103515245L + startSample * 12345L + 98765L;

            for (int i = 0; i < totalN; i++) {
                double t = (double) i / sr;
                double sL = 0.0, sR = 0.0;

                // Release envelope factor once past gateN
                double rel = 1.0;
                if (i >= gateN) {
                    double rt = (double) (i - gateN) / Math.max(1, totalN - gateN);
                    rel = Math.pow(1.0 - rt, 1.8);
                }

                switch (inst) {
                    case LEAD_PULSE25: {
                        // Fast 10ms grace scoop + warm delayed vibrato
                        double pitchMod = (t < 0.012) ? (1.0 - 0.025 * (1.0 - t / 0.012)) : 1.0;
                        double vibDepth = Math.min(1.0, Math.max(0.0, (t - 0.13) / 0.16)) * 0.0045;
                        double f = freq * pitchMod * (1.0 + vibDepth * Math.sin(2.0 * Math.PI * 5.6 * t));
                        phase += 2.0 * Math.PI * f / sr;
                        phase2 += 2.0 * Math.PI * (f * 1.0032) / sr;
                        double env = Math.min(1.0, t / 0.007) * (0.72 + 0.28 * Math.exp(-t * 5.5)) * rel;
                        double w1 = bandlimitedPulse(phase, 0.25, Math.min(maxHarm, 12));
                        double w2 = bandlimitedPulse(phase2, 0.25, Math.min(maxHarm, 10));
                        // Subtle stereo width via micro-detuned pair
                        sL = (w1 * 0.72 + w2 * 0.28) * env * 0.24;
                        sR = (w1 * 0.28 + w2 * 0.72) * env * 0.24;
                        break;
                    }
                    case LEAD_PULSE12: {
                        double vib = 1.0 + 0.0025 * Math.sin(2.0 * Math.PI * 5.2 * t);
                        phase += 2.0 * Math.PI * freq * vib / sr;
                        double env = Math.min(1.0, t / 0.005) * Math.exp(-t * 3.8) * rel;
                        double w = bandlimitedPulse(phase, 0.125, Math.min(maxHarm, 13));
                        double v = w * env * 0.20;
                        sL = v; sR = v;
                        break;
                    }
                    case LEAD_OVERDRIVE: {
                        // Shredding Undertale Boss Lead (Hopes & Dreams / Megalovania / BIG SHOT)
                        double pitchMod = (t < 0.016) ? (1.0 - 0.04 * (1.0 - t / 0.016)) : 1.0;
                        double vibDepth = Math.min(1.0, Math.max(0.0, (t - 0.10) / 0.14)) * 0.0065;
                        double f = freq * pitchMod * (1.0 + vibDepth * Math.sin(2.0 * Math.PI * 6.2 * t));
                        phase += 2.0 * Math.PI * f / sr;
                        phase2 += 2.0 * Math.PI * (f * 1.0045) / sr;
                        phase3 += 2.0 * Math.PI * (f * 0.5) / sr;
                        double env = Math.min(1.0, t / 0.005) * (0.78 + 0.22 * Math.exp(-t * 4.5)) * rel;
                        double w1 = bandlimitedPulse(phase, 0.42, Math.min(maxHarm, 14));
                        double w2 = bandlimitedSaw(phase2, Math.min(maxHarm, 12)) * 0.55;
                        double sub = Math.sin(phase3) * 0.22;
                        double rawL = Math.tanh((w1 * 0.85 + w2 * 0.45 + sub) * 1.65);
                        double rawR = Math.tanh((w1 * 0.45 + w2 * 0.85 + sub) * 1.65);
                        sL = rawL * env * 0.23;
                        sR = rawR * env * 0.23;
                        break;
                    }
                    case TOUHOU_BRASS: {
                        // Classic Touhou / Toby Fox FM-Saw Trumpet (ASGORE / Spear of Justice)
                        double lip = (t < 0.018) ? (1.0 - 0.022 * Math.pow(1.0 - t / 0.018, 2)) : 1.0;
                        double vibDepth = Math.min(1.0, Math.max(0.0, (t - 0.14) / 0.18)) * 0.004;
                        double f = freq * lip * (1.0 + vibDepth * Math.sin(2.0 * Math.PI * 5.4 * t));
                        phase += 2.0 * Math.PI * f / sr;
                        phase2 += 2.0 * Math.PI * (f * 1.0038) / sr;
                        phaseFm += 2.0 * Math.PI * f / sr;
                        double atk = Math.min(1.0, t / 0.024);
                        double brightEnv = Math.min(1.0, t / 0.030) * (0.55 + 0.45 * Math.exp(-t * 3.8));
                        double fmIdx = 1.65 * brightEnv;
                        double fmSig = Math.sin(phase + fmIdx * Math.sin(phaseFm));
                        double sawSig = bandlimitedSaw(phase2, Math.min(maxHarm, 12));
                        double mix = fmSig * 0.58 + sawSig * 0.42;
                        // Warm brass filter
                        double cutoff = 650.0 + 2600.0 * brightEnv;
                        double alpha = Math.min(0.95, 2.0 * Math.PI * cutoff / sr);
                        lp += alpha * (mix - lp);
                        double env = atk * (0.82 + 0.18 * Math.exp(-t * 2.5)) * rel;
                        sL = lp * env * 0.30;
                        sR = (lp * 0.86 + fmSig * 0.14) * env * 0.30;
                        break;
                    }
                    case FLUTE_OCARINA: {
                        double vibDepth = Math.min(1.0, Math.max(0.0, (t - 0.12) / 0.20)) * 0.0042;
                        double f = freq * (1.0 + vibDepth * Math.sin(2.0 * Math.PI * 5.0 * t));
                        phase += 2.0 * Math.PI * f / sr;
                        double env = Math.min(1.0, t / 0.032) * (0.82 + 0.18 * Math.exp(-t * 2.4)) * rel;
                        // Gentle wooden breath transient
                        rng = rng * 6364136223846793005L + 1;
                        double n = ((rng >> 33) / (double) Integer.MAX_VALUE);
                        double breath = n * Math.exp(-t * 38.0) * 0.18;
                        double tone = Math.sin(phase) * 0.66
                                    + Math.sin(2.0 * phase) * 0.24
                                    + Math.sin(3.0 * phase) * 0.07;
                        double v = (tone + breath) * env * 0.26;
                        sL = v; sR = v;
                        break;
                    }
                    case PIANO_GRAND: {
                        phase += 2.0 * Math.PI * freq / sr;
                        double env1 = Math.min(1.0, t / 0.004) * (0.58 * Math.exp(-t * 2.4) + 0.42 * Math.exp(-t * 0.85)) * rel;
                        double s = Math.sin(phase) * 0.56
                                 + Math.sin(2.0005 * phase) * 0.26 * Math.exp(-t * 2.8)
                                 + Math.sin(3.0018 * phase) * 0.13 * Math.exp(-t * 4.5)
                                 + Math.sin(4.0040 * phase) * 0.06 * Math.exp(-t * 7.0)
                                 + Math.sin(5.0080 * phase) * 0.03 * Math.exp(-t * 11.0);
                        // Soft hammer thump
                        double hammer = Math.sin(2.0 * Math.PI * freq * 6.2 * t) * Math.exp(-t * 65.0) * 0.08;
                        double v = (s + hammer) * env1 * 0.30;
                        sL = v; sR = v;
                        break;
                    }
                    case HARPSICHORD: {
                        phase += 2.0 * Math.PI * freq / sr;
                        double env = Math.min(1.0, t / 0.0025) * Math.exp(-t * 5.2) * rel;
                        double s = 0.0;
                        int nh = Math.min(maxHarm, 12);
                        for (int h = 1; h <= nh; h++) {
                            double hDecay = Math.exp(-t * (1.2 + h * 1.15));
                            s += (Math.sin(h * phase) / Math.pow(h, 0.72)) * hDecay;
                        }
                        rng = rng * 6364136223846793005L + 1;
                        double pluck = ((rng >> 33) / (double) Integer.MAX_VALUE) * Math.exp(-t * 95.0) * 0.16;
                        double v = (s * 0.48 + pluck) * env * 0.25;
                        sL = v; sR = v;
                        break;
                    }
                    case HARP_PLUCK: {
                        phase += 2.0 * Math.PI * freq / sr;
                        double env = Math.min(1.0, t / 0.003) * Math.exp(-t * 2.8) * rel;
                        double s = Math.sin(phase) * 0.62
                                 + Math.sin(2.0 * phase) * 0.26 * Math.exp(-t * 4.2)
                                 + Math.sin(3.0 * phase) * 0.12 * Math.exp(-t * 8.5)
                                 + Math.sin(4.0 * phase) * 0.06 * Math.exp(-t * 15.0);
                        double v = s * env * 0.26;
                        sL = v; sR = v;
                        break;
                    }
                    case MUSIC_BOX: {
                        phase += 2.0 * Math.PI * freq / sr;
                        double env = Math.min(1.0, t / 0.002) * Math.exp(-t * 3.1) * rel;
                        double s = Math.sin(phase) * 0.68
                                 + Math.sin(2.0 * phase) * 0.16 * Math.exp(-t * 5.5)
                                 + Math.sin(3.98 * phase) * 0.12 * Math.exp(-t * 14.0)
                                 + Math.sin(5.42 * phase) * 0.05 * Math.exp(-t * 24.0);
                        double v = s * env * 0.24;
                        sL = v; sR = v;
                        break;
                    }
                    case MARIMBA: {
                        phase += 2.0 * Math.PI * freq / sr;
                        double env = Math.min(1.0, t / 0.0025) * Math.exp(-t * 7.2) * rel;
                        double s = Math.sin(phase) * 0.78
                                 + Math.sin(3.96 * phase) * 0.20 * Math.exp(-t * 28.0)
                                 + Math.sin(9.1 * phase) * 0.05 * Math.exp(-t * 75.0);
                        double v = s * env * 0.30;
                        sL = v; sR = v;
                        break;
                    }
                    case STRINGS_ENSEMBLE: {
                        double vib = 1.0 + 0.0032 * Math.sin(2.0 * Math.PI * 5.1 * t);
                        phase  += 2.0 * Math.PI * freq * 0.9965 * vib / sr;
                        phase2 += 2.0 * Math.PI * freq * 1.0000 * vib / sr;
                        phase3 += 2.0 * Math.PI * freq * 1.0038 * vib / sr;
                        double atk = Math.min(1.0, t / 0.075);
                        double env = atk * rel;
                        int nh = Math.min(maxHarm, 10);
                        double w1 = bandlimitedSaw(phase, nh);
                        double w2 = bandlimitedSaw(phase2, nh);
                        double w3 = bandlimitedSaw(phase3, nh);
                        double mixL = w1 * 0.55 + w2 * 0.35 + w3 * 0.10;
                        double mixR = w1 * 0.10 + w2 * 0.35 + w3 * 0.55;
                        double alpha = Math.min(0.85, 2.0 * Math.PI * (1400.0 + 700.0 * atk) / sr);
                        lp  += alpha * (mixL - lp);
                        lp2 += alpha * (mixR - lp2);
                        sL = lp * env * 0.20;
                        sR = lp2 * env * 0.20;
                        break;
                    }
                    case BASS_SLAP: {
                        phase += 2.0 * Math.PI * freq / sr;
                        double env = Math.min(1.0, t / 0.004) * (0.76 * Math.exp(-t * 3.8) + 0.24 * Math.exp(-t * 1.2)) * rel;
                        double sub = Math.sin(phase) * 0.62 + triangle(phase) * 0.25;
                        double saw = bandlimitedSaw(phase, Math.min(maxHarm, 10));
                        double cutoff = 230.0 + 1650.0 * Math.exp(-t * 18.0);
                        double alpha = Math.min(0.95, 2.0 * Math.PI * cutoff / sr);
                        lp += alpha * (saw - lp);
                        double v = Math.tanh((sub + lp * 0.58) * 1.2) * env * 0.34;
                        sL = v; sR = v;
                        break;
                    }
                    case BASS_ROCK: {
                        phase += 2.0 * Math.PI * freq / sr;
                        double env = Math.min(1.0, t / 0.003) * (0.82 * Math.exp(-t * 3.2) + 0.18 * Math.exp(-t * 1.0)) * rel;
                        double saw = bandlimitedSaw(phase, Math.min(maxHarm, 12));
                        double sq = bandlimitedPulse(phase, 0.35, Math.min(maxHarm, 8));
                        double cutoff = 320.0 + 2100.0 * Math.exp(-t * 14.0);
                        double alpha = Math.min(0.95, 2.0 * Math.PI * cutoff / sr);
                        lp += alpha * ((saw * 0.65 + sq * 0.35) - lp);
                        double v = Math.tanh((Math.sin(phase) * 0.52 + lp * 0.72) * 1.45) * env * 0.34;
                        sL = v; sR = v;
                        break;
                    }
                    case ORGAN_BRIGHT: {
                        phase += 2.0 * Math.PI * freq / sr;
                        double env = Math.min(1.0, t / 0.012) * rel;
                        // Drawbar cathedral organ (16' + 8' + 4' + 2-2/3' + 2')
                        double s = Math.sin(phase * 0.5) * 0.28
                                 + Math.sin(phase) * 0.42
                                 + Math.sin(phase * 2.0) * 0.24
                                 + Math.sin(phase * 3.0) * 0.14
                                 + Math.sin(phase * 4.0) * 0.09;
                        double rotary = 1.0 + 0.07 * Math.sin(2.0 * Math.PI * 5.8 * t);
                        sL = s * rotary * env * 0.22;
                        sR = s * (2.0 - rotary) * env * 0.22;
                        break;
                    }
                }

                addSample(startSample + i, sL * gL * vel, sR * gR * vel, revAmt, delAmt);
            }
        }

        public void drum(Drum type, double step16, double vel) {
            drum(type, step16, vel, defaultDrumPan(type));
        }

        public void drum(Drum type, double step16, double vel, double pan) {
            int startSample = (int) Math.round(step16 * stepSec * sr);
            double angle = (Math.max(-1.0, Math.min(1.0, pan)) + 1.0) * 0.25 * Math.PI;
            double gL = Math.cos(angle);
            double gR = Math.sin(angle);
            long rng = startSample * 2654435761L + type.ordinal() * 99991L + 777L;

            switch (type) {
                case KICK: {
                    int n = (int) (0.20 * sr);
                    double ph = 0.0;
                    for (int i = 0; i < n; i++) {
                        double t = (double) i / sr;
                        double f = 46.0 + 130.0 * Math.exp(-t * 36.0);
                        ph += 2.0 * Math.PI * f / sr;
                        double body = Math.sin(ph) * Math.exp(-t * 14.5);
                        double click = Math.sin(2.0 * Math.PI * 1600.0 * t) * Math.exp(-t * 240.0) * 0.35;
                        double s = Math.tanh((body + click) * 1.35) * 0.46;
                        addSample(startSample + i, s * gL * vel, s * gR * vel, 0.03, 0.0);
                    }
                    break;
                }
                case SNARE: {
                    int n = (int) (0.22 * sr);
                    double ph = 0.0, hp = 0.0, prevN = 0.0;
                    for (int i = 0; i < n; i++) {
                        double t = (double) i / sr;
                        double f = 165.0 + 95.0 * Math.exp(-t * 48.0);
                        ph += 2.0 * Math.PI * f / sr;
                        double body = Math.sin(ph) * Math.exp(-t * 24.0) * 0.55;
                        rng = rng * 6364136223846793005L + 1;
                        double rawN = ((rng >> 33) / (double) Integer.MAX_VALUE);
                        hp = 0.65 * (hp + rawN - prevN);
                        prevN = rawN;
                        double wires = hp * Math.exp(-t * 17.5) * 0.68;
                        double s = Math.tanh((body + wires) * 1.25) * 0.34;
                        addSample(startSample + i, s * gL * vel, s * gR * vel, 0.22, 0.0);
                    }
                    break;
                }
                case HH_CLOSED:
                case HH_OPEN: {
                    boolean open = (type == Drum.HH_OPEN);
                    int n = (int) ((open ? 0.26 : 0.065) * sr);
                    double decay = open ? 11.5 : 58.0;
                    double hp = 0.0, prev = 0.0;
                    for (int i = 0; i < n; i++) {
                        double t = (double) i / sr;
                        rng = rng * 6364136223846793005L + 1;
                        double raw = ((rng >> 33) / (double) Integer.MAX_VALUE);
                        // Metallic shimmer blend
                        double metal = Math.sin(2.0 * Math.PI * 3420 * t) * 0.25
                                     + Math.sin(2.0 * Math.PI * 5180 * t) * 0.25
                                     + Math.sin(2.0 * Math.PI * 7340 * t) * 0.20;
                        double x = raw * 0.72 + metal * 0.28;
                        hp = 0.78 * (hp + x - prev);
                        prev = x;
                        double s = hp * Math.exp(-t * decay) * (open ? 0.16 : 0.14);
                        addSample(startSample + i, s * gL * vel, s * gR * vel, 0.14, 0.0);
                    }
                    break;
                }
                case TOM_HI:
                case TOM_MID:
                case TOM_LO: {
                    double baseF = (type == Drum.TOM_HI) ? 195.0 : (type == Drum.TOM_MID ? 142.0 : 98.0);
                    int n = (int) (0.24 * sr);
                    double ph = 0.0;
                    for (int i = 0; i < n; i++) {
                        double t = (double) i / sr;
                        double f = baseF * (1.0 + 0.55 * Math.exp(-t * 28.0));
                        ph += 2.0 * Math.PI * f / sr;
                        double s = (Math.sin(ph) * 0.85 + Math.sin(2.0 * ph) * 0.15) * Math.exp(-t * 13.0) * 0.36;
                        addSample(startSample + i, s * gL * vel, s * gR * vel, 0.20, 0.0);
                    }
                    break;
                }
                case CRASH: {
                    int n = (int) (0.95 * sr);
                    double hp = 0.0, prev = 0.0;
                    for (int i = 0; i < n; i++) {
                        double t = (double) i / sr;
                        rng = rng * 6364136223846793005L + 1;
                        double raw = ((rng >> 33) / (double) Integer.MAX_VALUE);
                        double ring = Math.sin(2.0 * Math.PI * 2870 * t) * 0.2
                                    + Math.sin(2.0 * Math.PI * 4310 * t) * 0.2
                                    + Math.sin(2.0 * Math.PI * 6190 * t) * 0.18;
                        double x = raw * 0.7 + ring * 0.3;
                        hp = 0.72 * (hp + x - prev);
                        prev = x;
                        double env = Math.min(1.0, t / 0.008) * Math.exp(-t * 3.8);
                        double s = hp * env * 0.18;
                        addSample(startSample + i, s * gL * vel, s * gR * vel, 0.32, 0.0);
                    }
                    break;
                }
                case SHAKER: {
                    int n = (int) (0.055 * sr);
                    double hp = 0.0, prev = 0.0;
                    for (int i = 0; i < n; i++) {
                        double t = (double) i / sr;
                        rng = rng * 6364136223846793005L + 1;
                        double raw = ((rng >> 33) / (double) Integer.MAX_VALUE);
                        hp = 0.80 * (hp + raw - prev);
                        prev = raw;
                        double env = Math.sin(Math.PI * i / n);
                        double s = hp * env * 0.11;
                        addSample(startSample + i, s * gL * vel, s * gR * vel, 0.10, 0.0);
                    }
                    break;
                }
                case CLAVE: {
                    int n = (int) (0.075 * sr);
                    for (int i = 0; i < n; i++) {
                        double t = (double) i / sr;
                        double s = (Math.sin(2.0 * Math.PI * 1920 * t) * 0.7
                                  + Math.sin(2.0 * Math.PI * 2860 * t) * 0.3) * Math.exp(-t * 58.0) * 0.22;
                        addSample(startSample + i, s * gL * vel, s * gR * vel, 0.18, 0.0);
                    }
                    break;
                }
            }
        }

        /**
         * Renders seamless circular stereo reverb + ping-pong delay + warm mastering limiter.
         */
        public short[] renderMasterStereo(double reverbMix, double delayMix) {
            double[] wetRL = new double[totalSamples];
            double[] wetRR = new double[totalSamples];

            // 1. Circular 4-comb Stereo Schroeder Plate Reverb (2 passes for 100% seamless loop wrap!)
            int[] combL = { (int)(0.0297 * sr), (int)(0.0371 * sr), (int)(0.0411 * sr), (int)(0.0437 * sr) };
            int[] combR = { (int)(0.0309 * sr), (int)(0.0383 * sr), (int)(0.0423 * sr), (int)(0.0451 * sr) };
            double[] gains = { 0.76, 0.74, 0.72, 0.70 };
            double damp = 0.34;

            for (int c = 0; c < 4; c++) {
                runCircularComb(revL, wetRL, combL[c], gains[c], damp);
                runCircularComb(revR, wetRR, combR[c], gains[c], damp);
            }
            // Subtle stereo cross-blend for lush hall space
            for (int i = 0; i < totalSamples; i++) {
                double l = wetRL[i] * 0.25;
                double r = wetRR[i] * 0.25;
                wetRL[i] = l * 0.75 + r * 0.25;
                wetRR[i] = r * 0.75 + l * 0.25;
            }

            // 2. Circular Stereo Dotted-Eighth Ping-Pong Delay
            int dStepL = (int) Math.round(stepSec * 3.0 * sr);
            int dStepR = (int) Math.round(stepSec * 6.0 * sr);
            double[] dOutL = new double[totalSamples];
            double[] dOutR = new double[totalSamples];
            double[] fbL = new double[totalSamples];
            double[] fbR = new double[totalSamples];
            // 3 echoes wrapped circularly
            double fb = 0.34;
            for (int i = 0; i < totalSamples; i++) {
                fbL[i] = delL[i];
                fbR[i] = delR[i];
            }
            for (int tap = 1; tap <= 3; tap++) {
                double g = Math.pow(fb, tap);
                for (int i = 0; i < totalSamples; i++) {
                    int srcL = (i - tap * dStepL) % totalSamples; if (srcL < 0) srcL += totalSamples;
                    int srcR = (i - tap * dStepR) % totalSamples; if (srcR < 0) srcR += totalSamples;
                    if (tap % 2 == 1) {
                        dOutL[i] += fbR[srcL] * g;
                        dOutR[i] += fbL[srcR] * g;
                    } else {
                        dOutL[i] += fbL[srcL] * g;
                        dOutR[i] += fbR[srcR] * g;
                    }
                }
            }

            // 3. Mix dry + wet + gentle DC blocker
            double[] outL = new double[totalSamples];
            double[] outR = new double[totalSamples];
            double dcL = 0, prevL = 0, dcR = 0, prevR = 0;
            double dcCoeff = 0.995;

            for (int i = 0; i < totalSamples; i++) {
                double l = dryL[i] + wetRL[i] * reverbMix + dOutL[i] * delayMix;
                double r = dryR[i] + wetRR[i] * reverbMix + dOutR[i] * delayMix;
                dcL = l - prevL + dcCoeff * dcL; prevL = l;
                dcR = r - prevR + dcCoeff * dcR; prevR = r;
                outL[i] = dcL;
                outR[i] = dcR;
            }

            // 4. Measure RMS & normalize cleanly to lively, consistent indie-OST loudness with warm soft-clip
            double sumSq = 0.0;
            for (int i = 0; i < totalSamples; i++) {
                sumSq += outL[i] * outL[i] + outR[i] * outR[i];
            }
            double rms = Math.sqrt(sumSq / (2.0 * totalSamples) + 1e-12);
            double targetRms = 0.21; // Lush, punchy, consistent across all 8 tracks
            double gain = Math.min(2.8, targetRms / rms);

            short[] pcm = new short[totalSamples * 2];
            for (int i = 0; i < totalSamples; i++) {
                double l = softLimit(outL[i] * gain);
                double r = softLimit(outR[i] * gain);
                pcm[i * 2]     = clamp16(l * 0.90);
                pcm[i * 2 + 1] = clamp16(r * 0.90);
            }
            return pcm;
        }

        private void runCircularComb(double[] in, double[] accum, int delayLen, double feedback, double damp) {
            double[] buf = new double[delayLen];
            int idx = 0;
            double lp = 0.0;
            // Warmup pass from tail of track (last 1.8s) so bar 0 starts with seamless reverb tail!
            int warmup = Math.min(totalSamples, (int) (1.8 * sr));
            for (int i = totalSamples - warmup; i < totalSamples; i++) {
                double y = buf[idx];
                lp = y * (1.0 - damp) + lp * damp;
                buf[idx] = in[i] + lp * feedback;
                idx++; if (idx >= delayLen) idx = 0;
            }
            for (int i = 0; i < totalSamples; i++) {
                double y = buf[idx];
                lp = y * (1.0 - damp) + lp * damp;
                buf[idx] = in[i] + lp * feedback;
                accum[i] += y;
                idx++; if (idx >= delayLen) idx = 0;
            }
        }
    }

    // -------------------------------------------------------------------------
    // Helpers & Bandlimited Waveforms
    // -------------------------------------------------------------------------
    private static double defaultReverb(Inst inst) {
        switch (inst) {
            case BASS_SLAP:
            case BASS_ROCK:        return 0.04;
            case HARPSICHORD:      return 0.26;
            case LEAD_PULSE25:
            case LEAD_OVERDRIVE:   return 0.24;
            case LEAD_PULSE12:     return 0.30;
            case TOUHOU_BRASS:     return 0.32;
            case MARIMBA:          return 0.25;
            case FLUTE_OCARINA:    return 0.36;
            case PIANO_GRAND:      return 0.38;
            case HARP_PLUCK:       return 0.44;
            case MUSIC_BOX:        return 0.46;
            case STRINGS_ENSEMBLE: return 0.48;
            case ORGAN_BRIGHT:     return 0.42;
            default:               return 0.25;
        }
    }

    private static double defaultDelay(Inst inst) {
        switch (inst) {
            case LEAD_PULSE25:
            case LEAD_OVERDRIVE:   return 0.14;
            case LEAD_PULSE12:     return 0.22;
            case HARP_PLUCK:       return 0.18;
            case MUSIC_BOX:        return 0.22;
            case FLUTE_OCARINA:    return 0.14;
            default:               return 0.0;
        }
    }

    private static double releaseTime(Inst inst) {
        switch (inst) {
            case STRINGS_ENSEMBLE: return 0.22;
            case PIANO_GRAND:      return 0.26;
            case HARP_PLUCK:       return 0.32;
            case MUSIC_BOX:        return 0.34;
            case ORGAN_BRIGHT:     return 0.12;
            case BASS_SLAP:
            case BASS_ROCK:        return 0.045;
            default:               return 0.085;
        }
    }

    private static double defaultDrumPan(Drum d) {
        switch (d) {
            case HH_CLOSED: return 0.24;
            case HH_OPEN:   return 0.28;
            case SHAKER:    return -0.26;
            case CLAVE:     return -0.22;
            case TOM_HI:    return -0.30;
            case TOM_MID:   return 0.05;
            case TOM_LO:    return 0.32;
            case CRASH:     return -0.24;
            default:        return 0.0;
        }
    }

    /** Additive bandlimited pulse wave — silky retro chiptune with zero harsh aliasing. */
    public static double bandlimitedPulse(double phase, double duty, int harmonics) {
        double sum = 0.0;
        for (int n = 1; n <= harmonics; n++) {
            double coef = Math.sin(n * Math.PI * duty) / n;
            // Gentle Gibbs smoothing near Nyquist
            double win = 1.0 - 0.35 * ((double) n / (harmonics + 1));
            sum += coef * Math.cos(n * phase) * win;
        }
        return sum * (2.0 / Math.PI) * 1.15;
    }

    /** Additive bandlimited sawtooth wave. */
    public static double bandlimitedSaw(double phase, int harmonics) {
        double sum = 0.0;
        for (int n = 1; n <= harmonics; n++) {
            double win = 1.0 - 0.30 * ((double) n / (harmonics + 1));
            sum += ((n % 2 == 1 ? 1.0 : -1.0) / n) * Math.sin(n * phase) * win;
        }
        return sum * (2.0 / Math.PI) * 1.05;
    }

    public static double triangle(double phase) {
        return (2.0 / Math.PI) * Math.asin(Math.sin(phase));
    }

    public static double softLimit(double x) {
        if (Math.abs(x) <= 0.72) return x;
        return Math.signum(x) * (0.72 + 0.28 * Math.tanh((Math.abs(x) - 0.72) / 0.28));
    }

    public static short clamp16(double x) {
        int v = (int) Math.round(x * 32767.0);
        if (v > 32767) return 32767;
        if (v < -32768) return -32768;
        return (short) v;
    }

    public static double midiToFreq(int midi) {
        return 440.0 * Math.pow(2.0, (midi - 69) / 12.0);
    }

    public static int parseMidi(String note) {
        note = note.trim();
        char letter = Character.toUpperCase(note.charAt(0));
        int base;
        switch (letter) {
            case 'C': base = 0; break;
            case 'D': base = 2; break;
            case 'E': base = 4; break;
            case 'F': base = 5; break;
            case 'G': base = 7; break;
            case 'A': base = 9; break;
            case 'B': base = 11; break;
            default: throw new IllegalArgumentException("Bad note: " + note);
        }
        int idx = 1;
        int acc = 0;
        if (idx < note.length()) {
            char c = note.charAt(idx);
            if (c == '#') { acc = 1; idx++; }
            else if (c == 'b') { acc = -1; idx++; }
        }
        int oct = Integer.parseInt(note.substring(idx));
        return (oct + 1) * 12 + base + acc;
    }

    // -------------------------------------------------------------------------
    // WAV File Writers (Mono 16-bit for SFX, Stereo 16-bit for BGM)
    // -------------------------------------------------------------------------
    public static void writeWavMono(File file, int sr, double[] samples) throws IOException {
        int dataLen = samples.length * 2;
        try (DataOutputStream out = new DataOutputStream(new BufferedOutputStream(new FileOutputStream(file)))) {
            out.writeBytes("RIFF");
            writeIntLE(out, 36 + dataLen);
            out.writeBytes("WAVEfmt ");
            writeIntLE(out, 16);
            writeShortLE(out, 1); // PCM
            writeShortLE(out, 1); // Mono
            writeIntLE(out, sr);
            writeIntLE(out, sr * 2);
            writeShortLE(out, 2);
            writeShortLE(out, 16);
            out.writeBytes("data");
            writeIntLE(out, dataLen);
            for (double s : samples) {
                writeShortLE(out, clamp16(softLimit(s)));
            }
        }
    }

    public static void writeWavStereo(File file, int sr, short[] interleavedPcm) throws IOException {
        int dataLen = interleavedPcm.length * 2;
        try (DataOutputStream out = new DataOutputStream(new BufferedOutputStream(new FileOutputStream(file)))) {
            out.writeBytes("RIFF");
            writeIntLE(out, 36 + dataLen);
            out.writeBytes("WAVEfmt ");
            writeIntLE(out, 16);
            writeShortLE(out, 1); // PCM
            writeShortLE(out, 2); // Stereo
            writeIntLE(out, sr);
            writeIntLE(out, sr * 4);
            writeShortLE(out, 4);
            writeShortLE(out, 16);
            out.writeBytes("data");
            writeIntLE(out, dataLen);
            for (short s : interleavedPcm) {
                writeShortLE(out, s);
            }
        }
    }

    private static void writeIntLE(DataOutputStream out, int v) throws IOException {
        out.write(v & 0xFF);
        out.write((v >> 8) & 0xFF);
        out.write((v >> 16) & 0xFF);
        out.write((v >> 24) & 0xFF);
    }

    private static void writeShortLE(DataOutputStream out, int v) throws IOException {
        out.write(v & 0xFF);
        out.write((v >> 8) & 0xFF);
    }
}
