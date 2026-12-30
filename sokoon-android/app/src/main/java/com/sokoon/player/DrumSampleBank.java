package com.sokoon.player;

import java.util.List;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Small generated one-shot percussion bank. Samples are generated once per
 * sample rate and hit family, then reused by all matching events. This keeps
 * percussion processing out of the real-time per-sample hot path.
 */
final class DrumSampleBank {
    private static final ConcurrentHashMap<String, float[]> CACHE = new ConcurrentHashMap<>();

    private DrumSampleBank() {}

    static void preload(List<ScoreParser.Event> events, int sampleRate) {
        for (ScoreParser.Event event : events) {
            if (InstrumentCatalog.isPercussion(event.instrument)) {
                get(event.instrument, event.note, sampleRate);
            }
        }
    }

    static float[] get(String instrument, String note, int sampleRate) {
        String key = keyFor(instrument, note);
        String cacheKey = sampleRate + ":" + key;
        synchronized (CACHE) {
            float[] sample = CACHE.get(cacheKey);
            if (sample == null) {
                sample = generate(key, sampleRate);
                CACHE.put(cacheKey, sample);
            }
            return sample;
        }
    }

    private static String keyFor(String instrumentName, String noteName) {
        String instrument = instrumentName == null ? "" : instrumentName.toLowerCase(java.util.Locale.ROOT);
        String note = noteName == null ? "" : noteName.toLowerCase(java.util.Locale.ROOT);

        if (note.equals("crash") || note.equals("splash") ||
            instrument.equals("crash_cymbal") || instrument.equals("splash_cymbal")) return "crash";
        if (note.equals("ride") || instrument.equals("ride_cymbal")) return "ride";
        if (note.equals("open_hat") || note.equals("open-hi-hat") ||
            instrument.equals("open_hat")) return "open_hat";
        if (note.equals("rim") || instrument.equals("rim_shot")) return "rim";
        if (note.equals("clap") || instrument.equals("hand_clap")) return "clap";
        if (note.equals("hat") || note.equals("hi-hat") || note.equals("hihat") ||
            note.equals("closed_hat") || note.equals("pedal_hat") ||
            instrument.equals("hi_hat") || instrument.equals("closed_hat") ||
            instrument.equals("pedal_hat")) return "hat";
        if (note.equals("kick") || note.equals("bass") || note.equals("dum") ||
            note.equals("doom") || note.equals("boom") || note.equals("low_boom") ||
            instrument.equals("kick_drum") || instrument.equals("bass_drum") ||
            instrument.equals("gran_cassa") || instrument.equals("surdo")) return "kick";
        if (note.equals("snare") || note.equals("clap") || note.equals("rim") ||
            note.equals("slap") || note.equals("tap") || instrument.equals("snare_drum") ||
            instrument.equals("side_snare")) return "snare";
        if (instrument.equals("gong") || instrument.equals("tam_tam") ||
            instrument.equals("waterphone")) return "gong";
        if (instrument.equals("shaker") || instrument.equals("maracas") ||
            instrument.equals("cabasa") || instrument.equals("shekere") ||
            instrument.equals("caxixi") || instrument.equals("rainstick") ||
            instrument.equals("sleigh_bells") || instrument.equals("zills") ||
            instrument.equals("finger_cymbals") || instrument.equals("tambourine") ||
            instrument.equals("riq") || instrument.equals("req")) return "shaker";
        if (instrument.equals("tabla") || instrument.equals("dayan") ||
            instrument.equals("bayan") || instrument.equals("darbuka") ||
            instrument.equals("doumbek") || instrument.equals("dumbek") ||
            instrument.equals("dhol") || instrument.equals("dholak") ||
            instrument.equals("mridangam") || instrument.equals("pakhawaj") ||
            instrument.equals("conga") || instrument.equals("bongo") ||
            instrument.equals("cajon") || instrument.equals("davul") ||
            instrument.equals("tapan") || instrument.equals("nagara") ||
            instrument.equals("talking_drum") || instrument.equals("frame_drum") ||
            instrument.equals("bendir") || instrument.equals("daf") ||
            instrument.equals("dayereh") || instrument.equals("kanjira") ||
            instrument.equals("ghatam") || instrument.equals("timbales") ||
            instrument.equals("taiko") || instrument.equals("odaiko") ||
            instrument.equals("shime_daiko") || instrument.equals("tsuzumi") ||
            instrument.equals("pandeiro") || instrument.equals("udu") ||
            instrument.equals("rebolo") || instrument.equals("repinique")) {
            if (note.equals("dha") || note.equals("dum") || note.equals("ge") ||
                note.equals("dhoom") || note.equals("low") || note.equals("boom")) return "hand_low";
            return "hand_high";
        }
        if (note.equals("tom") || note.equals("low") || note.equals("ge") ||
            note.equals("gum") || note.equals("dha") || note.equals("dhoom") ||
            note.equals("tun") || note.equals("open") || note.equals("tone") ||
            note.equals("floor_tom") || note.equals("high_tom") || note.equals("mid_tom"))
            return (note.equals("dha") || note.equals("dum") || note.equals("ge") ||
                note.equals("dhoom") || note.equals("low")) ? "hand_low" : "hand_high";
        if (instrument.equals("timpani") || instrument.equals("taiko") ||
            instrument.equals("odaiko") || instrument.equals("nagara")) return "hand_low";
        if (instrument.equals("cowbell") || instrument.equals("agogo") ||
            instrument.equals("triangle") || instrument.equals("woodblock") ||
            instrument.equals("temple_blocks") || instrument.equals("claves") ||
            instrument.equals("castanets") || instrument.equals("vibraslap") ||
            instrument.equals("ratchet")) return "wood_metal";
        return "percussion";
    }

    private static float[] generate(String kind, int sampleRate) {
        double seconds;
        switch (kind) {
            case "crash": seconds = 1.45; break;
            case "gong": seconds = 1.8; break;
            case "ride": seconds = .85; break;
            case "hat": seconds = .14; break;
            case "open_hat": seconds = .42; break;
            case "rim": seconds = .16; break;
            case "clap": seconds = .30; break;
            case "shaker": seconds = .28; break;
            case "kick": seconds = .42; break;
            case "snare": seconds = .32; break;
            case "hand_low": seconds = .42; break;
            case "hand_high": seconds = .30; break;
            case "wood_metal": seconds = .24; break;
            default: seconds = .30; break;
        }

        int length = Math.max(1, (int)(seconds * sampleRate));
        float[] sample = new float[length];
        long random = 0x6a09e667f3bcc909L ^ kind.hashCode();
        double phase = 0.0;
        double phase2 = 0.0;
        double lastNoise = 0.0;

        for (int i = 0; i < length; i++) {
            double t = i / (double)sampleRate;
            random ^= random << 13;
            random ^= random >>> 7;
            random ^= random << 17;
            double noise = ((random & 0x7fffffffL) / (double)0x3fffffffL) - 1.0;
            double value;
            double envelope;

            switch (kind) {
                case "kick": {
                    double pitch = 47.0 + 112.0 * Math.exp(-t * 23.0);
                    phase += 2.0 * Math.PI * pitch / sampleRate;
                    value = Math.sin(phase);
                    envelope = Math.exp(-t * 7.4);
                    break;
                }
                case "snare": {
                    phase += 2.0 * Math.PI * 185.0 / sampleRate;
                    value = noise * .76 + Math.sin(phase) * .24;
                    envelope = Math.exp(-t * 10.0);
                    break;
                }
                case "hat": {
                    value = noise - lastNoise * .35;
                    lastNoise = noise;
                    envelope = Math.exp(-t * 29.0);
                    break;
                }
                case "open_hat": {
                    value = noise - lastNoise * .25;
                    lastNoise = noise;
                    envelope = Math.exp(-t * 7.4);
                    break;
                }
                case "rim": {
                    phase += 2.0 * Math.PI * 940.0 / sampleRate;
                    phase2 += 2.0 * Math.PI * 1460.0 / sampleRate;
                    value = noise * .22 + Math.sin(phase) * .52 + Math.sin(phase2) * .26;
                    envelope = Math.exp(-t * 22.0);
                    break;
                }
                case "clap": {
                    double burst = (t < .018 ? 1.0 : (t < .045 ? .58 : (t < .078 ? .34 : .0)));
                    value = noise * burst;
                    envelope = Math.exp(-t * 9.0);
                    break;
                }
                case "crash": {
                    phase += 2.0 * Math.PI * 317.0 / sampleRate;
                    phase2 += 2.0 * Math.PI * 521.0 / sampleRate;
                    value = noise * .72 + Math.sin(phase) * .18 + Math.sin(phase2) * .10;
                    envelope = Math.exp(-t * 2.25);
                    break;
                }
                case "ride": {
                    phase += 2.0 * Math.PI * 431.0 / sampleRate;
                    value = noise * .68 + Math.sin(phase) * .32;
                    envelope = Math.exp(-t * 4.8);
                    break;
                }
                case "gong": {
                    phase += 2.0 * Math.PI * 174.0 / sampleRate;
                    phase2 += 2.0 * Math.PI * 281.0 / sampleRate;
                    value = noise * .18 + Math.sin(phase) * .52 + Math.sin(phase2) * .30;
                    envelope = Math.exp(-t * 2.0);
                    break;
                }
                case "hand_low":
                case "hand_high": {
                    double base = kind.equals("hand_low") ? 92.0 : 158.0;
                    double pitch = base + 52.0 * Math.exp(-t * 15.0);
                    phase += 2.0 * Math.PI * pitch / sampleRate;
                    value = Math.sin(phase) * .72 + noise * .28 * Math.exp(-t * 14.0);
                    envelope = Math.exp(-t * 5.4);
                    break;
                }
                case "shaker": {
                    value = noise - lastNoise * .58;
                    lastNoise = noise;
                    envelope = Math.exp(-t * 10.5);
                    break;
                }
                case "wood_metal": {
                    phase += 2.0 * Math.PI * 620.0 / sampleRate;
                    value = Math.sin(phase) * .65 + noise * .35;
                    envelope = Math.exp(-t * 17.0);
                    break;
                }
                default: {
                    value = noise;
                    envelope = Math.exp(-t * 8.0);
                    break;
                }
            }
            sample[i] = (float)(value * envelope * .82);
        }
        return sample;
    }
}
