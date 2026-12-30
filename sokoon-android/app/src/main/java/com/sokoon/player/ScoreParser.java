package com.sokoon.player;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public final class ScoreParser {
    private ScoreParser() {}

    public static final class Event {
        public final String instrument;
        public final String note;
        public final double frequency;
        public final double startSeconds;
        public final double durationSeconds;
        public final float volume;
        public final float pan;
        public final int trackIndex;
        public final boolean muted;
        public final boolean bass;
        public final boolean kick;
        public final float reverbSend;
        public final float delaySend;
        public final double glideFromHz;
        public final float glideMs;
        public final int filterMode;
        public final float filterFromHz;
        public final float filterToHz;
        public final double filterStartSeconds;
        public final double filterEndSeconds;

        Event(String instrument, String note, double frequency, double startSeconds,
              double durationSeconds, float volume, float pan, int trackIndex,
              boolean muted, boolean bass, boolean kick, float reverbSend,
              float delaySend, double glideFromHz, float glideMs, int filterMode,
              float filterFromHz, float filterToHz, double filterStartSeconds,
              double filterEndSeconds) {
            this.instrument = instrument;
            this.note = note;
            this.frequency = frequency;
            this.startSeconds = startSeconds;
            this.durationSeconds = durationSeconds;
            this.volume = volume;
            this.pan = pan;
            this.trackIndex = trackIndex;
            this.muted = muted;
            this.bass = bass;
            this.kick = kick;
            this.reverbSend = reverbSend;
            this.delaySend = delaySend;
            this.glideFromHz = glideFromHz;
            this.glideMs = glideMs;
            this.filterMode = filterMode;
            this.filterFromHz = filterFromHz;
            this.filterToHz = filterToHz;
            this.filterStartSeconds = filterStartSeconds;
            this.filterEndSeconds = filterEndSeconds;
        }
    }

    public static final class Score {
        public final String title;
        public final int bpm;
        public final int beatsPerBar;
        public final int bars;
        public final double durationSeconds;
        public final List<Event> events;
        public final String rawJson;
        public final boolean sidechainEnabled;
        public final float sidechainBassGain;
        public final int sidechainReleaseMs;
        public final int trackCount;

        Score(String title, int bpm, int beatsPerBar, int bars, double durationSeconds,
              List<Event> events, String rawJson, boolean sidechainEnabled,
              float sidechainBassGain, int sidechainReleaseMs, int trackCount) {
            this.title = title;
            this.bpm = bpm;
            this.beatsPerBar = beatsPerBar;
            this.bars = bars;
            this.durationSeconds = durationSeconds;
            this.events = Collections.unmodifiableList(events);
            this.rawJson = rawJson;
            this.sidechainEnabled = sidechainEnabled;
            this.sidechainBassGain = sidechainBassGain;
            this.sidechainReleaseMs = sidechainReleaseMs;
            this.trackCount = trackCount;
        }
    }

    private static final class SectionOccurrence {
        final String name;
        final double offsetBeat;
        final double lengthBeats;
        SectionOccurrence(String name, double offsetBeat, double lengthBeats) {
            this.name = name;
            this.offsetBeat = offsetBeat;
            this.lengthBeats = lengthBeats;
        }
    }

    private static final class TrackSettings {
        String instrument;
        int family;
        double volume;
        double pan;
        float reverb;
        float delay;
        float humanizeMs;
        float strumMs;
        float glideMs;
        boolean muted;
        boolean solo;
        int filterMode;
        float filterFromHz;
        float filterToHz;
        double filterStartSeconds;
        double filterEndSeconds;
    }

    public static Score parse(String raw) throws JSONException {
        if (raw == null || raw.trim().isEmpty())
            throw new JSONException("الصق كود المقطوعة أولًا.");

        JSONObject root = new JSONObject(raw.trim());
        String title = root.optString("title", "مقطوعة جديدة").trim();
        if (title.isEmpty()) title = "مقطوعة جديدة";

        int bpm = root.has("bpm") ? root.getInt("bpm") : root.optInt("tempo", 80);
        int beatsPerBar = root.optInt("beatsPerBar", 4);
        if (bpm < 30 || bpm > 220)
            throw new JSONException("سرعة bpm يجب أن تكون بين 30 و220.");
        if (beatsPerBar < 1 || beatsPerBar > 16)
            throw new JSONException("beatsPerBar غير صالح.");

        JSONArray tracks = root.optJSONArray("tracks");
        if (tracks == null || tracks.length() == 0 || tracks.length() > 16)
            throw new JSONException("يجب أن تحتوي المقطوعة على مسار واحد على الأقل، وبحد أقصى 16 مسارًا.");

        double secondsPerBeat = 60.0 / bpm;
        float defaultHumanizeMs = (float)root.optDouble("humanizeMs", 0.0);
        if (defaultHumanizeMs < 0 || defaultHumanizeMs > 20)
            throw new JSONException("humanizeMs يجب أن يكون بين 0 و20 ms.");

        List<SectionOccurrence> arrangement = parseArrangement(root, beatsPerBar);
        boolean arranged = !arrangement.isEmpty();
        int arrangedBars = 0;
        double arrangementBeats = 0;
        for (SectionOccurrence occurrence : arrangement) {
            arrangedBars += (int)Math.round(occurrence.lengthBeats / beatsPerBar);
            arrangementBeats += occurrence.lengthBeats;
        }

        TrackSettings[] settings = new TrackSettings[tracks.length()];
        boolean anySolo = false;
        for (int ti = 0; ti < tracks.length(); ti++) {
            JSONObject track = tracks.getJSONObject(ti);
            TrackSettings config = parseTrackSettings(track, ti, secondsPerBeat, defaultHumanizeMs);
            settings[ti] = config;
            anySolo |= config.solo;
        }

        JSONObject sidechain = root.optJSONObject("sidechain");
        boolean sidechainEnabled = sidechain != null && sidechain.optBoolean("enabled", true);
        float sidechainBassGain = sidechain == null ? 0.58f :
            (float)sidechain.optDouble("bassGain", 0.58);
        int sidechainReleaseMs = sidechain == null ? 125 : sidechain.optInt("releaseMs", 125);
        if (sidechainBassGain < 0.25f || sidechainBassGain > 1.0f)
            throw new JSONException("sidechain.bassGain يجب أن يكون بين 0.25 و1.");
        if (sidechainReleaseMs < 40 || sidechainReleaseMs > 400)
            throw new JSONException("sidechain.releaseMs يجب أن يكون بين 40 و400 ms.");

        List<Event> events = new ArrayList<>();
        double maxBeat = 0;
        int totalNotes = 0;

        for (int ti = 0; ti < tracks.length(); ti++) {
            JSONObject track = tracks.getJSONObject(ti);
            TrackSettings config = settings[ti];
            boolean muted = config.muted || (anySolo && !config.solo);
            int notesInTrack = 0;
            double previousBassFrequency = 0.0;
            Map<Long, Integer> chordPositions = new HashMap<>();

            if (arranged) {
                JSONObject sectionNotes = track.optJSONObject("sections");
                if (sectionNotes == null)
                    throw new JSONException("المسار " + (ti + 1) + " يحتاج إلى sections عند استخدام arrangement.");
                for (SectionOccurrence occurrence : arrangement) {
                    JSONArray notes = sectionNotes.optJSONArray(occurrence.name);
                    if (notes == null) continue;
                    int added = appendNotes(events, notes, config, ti, muted,
                        occurrence.offsetBeat, occurrence.lengthBeats, secondsPerBeat,
                        chordPositions, previousBassFrequency, totalNotes, maxBeat);
                    previousBassFrequency = lastBassFrequency(events, ti, previousBassFrequency);
                    notesInTrack += added;
                    totalNotes += added;
                    for (int i = 0; i < notes.length(); i++) {
                        JSONObject note = notes.optJSONObject(i);
                        if (note != null) {
                            double beat = note.optDouble("beat", -1);
                            double length = note.optDouble("length", -1);
                            if (beat >= 0 && length > 0)
                                maxBeat = Math.max(maxBeat, occurrence.offsetBeat + beat + length);
                        }
                    }
                    if (totalNotes > 5000)
                        throw new JSONException("الحد الأقصى هو 5000 نغمة بعد تكرار المقاطع.");
                }
            } else {
                JSONArray notes = track.optJSONArray("notes");
                if (notes == null || notes.length() == 0)
                    throw new JSONException("المسار " + (ti + 1) + " لا يحتوي على نغمات.");
                int added = appendNotes(events, notes, config, ti, muted,
                    0.0, Double.POSITIVE_INFINITY, secondsPerBeat,
                    chordPositions, previousBassFrequency, totalNotes, maxBeat);
                notesInTrack += added;
                totalNotes += added;
                for (int i = 0; i < notes.length(); i++) {
                    JSONObject note = notes.optJSONObject(i);
                    if (note != null) {
                        double beat = note.optDouble("beat", -1);
                        double length = note.optDouble("length", -1);
                        if (beat >= 0 && length > 0) maxBeat = Math.max(maxBeat, beat + length);
                    }
                }
                if (totalNotes > 5000)
                    throw new JSONException("الحد الأقصى هو 5000 نغمة في المقطوعة.");
            }

            if (notesInTrack == 0)
                throw new JSONException("المسار " + (ti + 1) + " لا يحتوي على نغمات مستخدمة.");
        }

        int bars;
        double totalBeats;
        if (arranged) {
            bars = arrangedBars;
            totalBeats = arrangementBeats;
            if (bars < 1 || bars > 512)
                throw new JSONException("مجموع المقاطع يجب أن يكون بين 1 و512 مازورة.");
            if (maxBeat > totalBeats + 0.0001)
                throw new JSONException("هناك نغمات تتجاوز ترتيب المقاطع.");
        } else {
            bars = root.has("bars") ? root.getInt("bars") : (int)Math.ceil(maxBeat / beatsPerBar);
            if (bars < 1 || bars > 512)
                throw new JSONException("قيمة bars يجب أن تكون بين 1 و512.");
            totalBeats = (double)bars * beatsPerBar;
            if (maxBeat > totalBeats + 0.0001)
                throw new JSONException("هناك نغمات تتجاوز طول المقطوعة. زد قيمة bars.");
        }

        double duration = totalBeats * secondsPerBeat;
        if (duration > 900)
            throw new JSONException("مدة المقطوعة تتجاوز 15 دقيقة.");

        events.sort(Comparator.comparingDouble(e -> e.startSeconds));
        return new Score(title, bpm, beatsPerBar, bars, duration, events, raw,
            sidechainEnabled, sidechainBassGain, sidechainReleaseMs, tracks.length());
    }

    private static List<SectionOccurrence> parseArrangement(JSONObject root, int beatsPerBar)
            throws JSONException {
        JSONArray sequence = root.optJSONArray("arrangement");
        if (sequence == null || sequence.length() == 0) return Collections.emptyList();

        JSONObject definitions = root.optJSONObject("sections");
        if (definitions == null || definitions.length() == 0)
            throw new JSONException("أضف sections لتعريف طول كل مقطع مستخدم في arrangement.");

        List<SectionOccurrence> result = new ArrayList<>();
        double offset = 0;
        if (sequence.length() > 128)
            throw new JSONException("ترتيب المقاطع لا يمكن أن يتجاوز 128 مقطعًا.");
        for (int i = 0; i < sequence.length(); i++) {
            String name = sequence.optString(i, "").trim();
            if (name.isEmpty())
                throw new JSONException("اسم مقطع فارغ في arrangement.");
            int sectionBars = definitions.optInt(name, 0);
            if (sectionBars < 1 || sectionBars > 64)
                throw new JSONException("عرّف عدد الموازير للمقطع " + name + " داخل sections (من 1 إلى 64).");
            double length = (double)sectionBars * beatsPerBar;
            result.add(new SectionOccurrence(name, offset, length));
            offset += length;
        }
        return result;
    }

    private static TrackSettings parseTrackSettings(JSONObject track, int trackIndex,
            double secondsPerBeat, float defaultHumanizeMs) throws JSONException {
        TrackSettings config = new TrackSettings();
        String requested = track.optString("instrument", "").toLowerCase(Locale.ROOT).trim();
        config.instrument = InstrumentCatalog.canonical(requested);
        if (config.instrument == null)
            throw new JSONException("الآلة غير موجودة في قاموس سكون في المسار " +
                (trackIndex + 1) + ": " + requested + ".");
        config.family = InstrumentCatalog.family(config.instrument);

        config.volume = track.optDouble("volume", 0.5);
        config.pan = track.optDouble("pan", 0.0);
        config.reverb = (float)track.optDouble("reverb",
            config.family == 3 || config.family == 4 || config.family == 8 ? 0.08 : 0.0);
        config.delay = (float)track.optDouble("delay", config.family == 8 ? 0.035 : 0.0);
        config.humanizeMs = (float)track.optDouble("humanizeMs", defaultHumanizeMs);
        config.strumMs = (float)track.optDouble("strumMs", 0.0);
        config.glideMs = (float)track.optDouble("glideMs", 0.0);
        config.muted = track.optBoolean("mute", false);
        config.solo = track.optBoolean("solo", false);

        if (config.volume < 0 || config.volume > 1)
            throw new JSONException("قيمة volume يجب أن تكون بين 0 و1.");
        if (config.pan < -1 || config.pan > 1)
            throw new JSONException("قيمة pan يجب أن تكون بين -1 و1.");
        if (config.reverb < 0 || config.reverb > 0.35f ||
            config.delay < 0 || config.delay > 0.35f)
            throw new JSONException("reverb وdelay يجب أن يكونا بين 0 و0.35.");
        if (config.humanizeMs < 0 || config.humanizeMs > 20)
            throw new JSONException("humanizeMs للمسار يجب أن يكون بين 0 و20 ms.");
        if (config.strumMs < 0 || config.strumMs > 35)
            throw new JSONException("strumMs يجب أن يكون بين 0 و35 ms.");
        if (config.glideMs < 0 || config.glideMs > 300)
            throw new JSONException("glideMs يجب أن يكون بين 0 و300 ms.");

        JSONObject filter = track.optJSONObject("filter");
        config.filterMode = 0;
        config.filterFromHz = 18000;
        config.filterToHz = 18000;
        config.filterStartSeconds = 0;
        config.filterEndSeconds = 0;
        if (filter != null) {
            String type = filter.optString("type", "lowpass").toLowerCase(Locale.ROOT);
            if ("lowpass".equals(type)) config.filterMode = 1;
            else if ("highpass".equals(type)) config.filterMode = 2;
            else throw new JSONException("filter.type يجب أن يكون lowpass أو highpass.");

            config.filterFromHz = (float)filter.optDouble("fromHz", 500);
            config.filterToHz = (float)filter.optDouble("toHz", 12000);
            double startBeat = filter.optDouble("startBeat", 0);
            double endBeat = filter.optDouble("endBeat", 0);
            if (config.filterFromHz < 40 || config.filterFromHz > 18000 ||
                config.filterToHz < 40 || config.filterToHz > 18000 ||
                startBeat < 0 || endBeat < startBeat || endBeat > 2048)
                throw new JSONException("قيم فلتر المسار غير صالحة. تحقق من cutoff وstartBeat وendBeat.");
            config.filterStartSeconds = startBeat * secondsPerBeat;
            config.filterEndSeconds = endBeat * secondsPerBeat;
            if (config.filterEndSeconds <= config.filterStartSeconds)
                throw new JSONException("filter.endBeat يجب أن يكون أكبر من startBeat.");
        }
        return config;
    }

    private static int appendNotes(List<Event> events, JSONArray notes,
            TrackSettings config, int trackIndex, boolean muted,
            double sectionOffsetBeat, double sectionLengthBeats, double secondsPerBeat,
            Map<Long, Integer> chordPositions, double previousBassFrequency,
            int totalNotesBefore, double maxBeatBefore) throws JSONException {
        int added = 0;
        double maxBeat = maxBeatBefore;
        for (int ni = 0; ni < notes.length(); ni++) {
            JSONObject note = notes.getJSONObject(ni);
            String noteName = note.optString("note", "").trim();
            if (noteName.isEmpty()) throw new JSONException("اسم النغمة مفقود.");
            boolean percussion = InstrumentCatalog.isPercussion(config.instrument);
            boolean pitchedPercussion = percussion &&
                noteName.matches("(?i)^[A-G][#b]?-?\\d+$");
            double frequency = percussion && !pitchedPercussion ? 110.0 : noteFrequency(noteName);

            double beat = note.optDouble("beat", -1);
            double length = note.optDouble("length", -1);
            if (beat < 0 || length <= 0 || length > 256 ||
                Double.isNaN(beat) || Double.isInfinite(beat) ||
                Double.isNaN(length) || Double.isInfinite(length))
                throw new JSONException("موضع أو مدة نغمة غير صالحين في المسار " + (trackIndex + 1) + ".");
            if (beat + length > sectionLengthBeats + 0.0001)
                throw new JSONException("نغمة تتجاوز نهاية المقطع في المسار " + (trackIndex + 1) + ".");

            double velocity = note.optDouble("velocity", 1.0);
            double panValue = note.has("pan") ? note.optDouble("pan", config.pan) : config.pan;
            if (velocity < 0 || velocity > 1 || panValue < -1 || panValue > 1)
                throw new JSONException("velocity يجب أن يكون بين 0 و1 وpan بين -1 و1.");

            double absoluteBeat = sectionOffsetBeat + beat;
            long beatKey = Math.round(absoluteBeat * 100000.0);
            int chordPosition = chordPositions.containsKey(beatKey) ? chordPositions.get(beatKey) : 0;
            chordPositions.put(beatKey, chordPosition + 1);

            double startSeconds = absoluteBeat * secondsPerBeat;
            if (config.family == 8 && config.strumMs > 0)
                startSeconds += chordPosition * config.strumMs / 1000.0;

            if ((config.family == 8 || (percussion && isHatName(noteName))) &&
                config.humanizeMs > 0) {
                double random = deterministicUnit(trackIndex, ni, absoluteBeat);
                startSeconds += ((random * 2.0) - 1.0) * config.humanizeMs / 1000.0;
            }
            startSeconds = Math.max(0.0, startSeconds);

            boolean isKick = percussion && isKickName(noteName);
            boolean isBass = config.family == 6;
            float pan = (isKick || isBass) ? 0f : (float)panValue;

            double glideFrom = (isBass && config.glideMs > 0) ? previousBassFrequency : 0.0;
            if (isBass) previousBassFrequency = frequency;

            events.add(new Event(config.instrument, noteName.toLowerCase(Locale.ROOT),
                frequency, startSeconds, length * secondsPerBeat,
                (float)(config.volume * velocity), pan, trackIndex, muted,
                isBass, isKick, config.reverb, config.delay, glideFrom,
                config.glideMs, config.filterMode, config.filterFromHz,
                config.filterToHz, config.filterStartSeconds,
                config.filterEndSeconds));
            added++;
            if (totalNotesBefore + added > 5000)
                throw new JSONException("الحد الأقصى هو 5000 نغمة بعد تكرار المقاطع.");
        }
        return added;
    }

    private static double lastBassFrequency(List<Event> events, int trackIndex, double fallback) {
        for (int i = events.size() - 1; i >= 0; i--) {
            Event event = events.get(i);
            if (event.trackIndex == trackIndex && event.bass) return event.frequency;
        }
        return fallback;
    }

    private static boolean isHatName(String note) {
        String value = note.toLowerCase(Locale.ROOT).replace('-', '_').replace(' ', '_');
        return value.equals("hat") || value.equals("hi_hat") || value.equals("hihat") ||
            value.equals("closed_hat") || value.equals("open_hat") || value.equals("pedal_hat");
    }

    private static boolean isKickName(String note) {
        String value = note.toLowerCase(Locale.ROOT);
        return value.equals("kick") || value.equals("bass") || value.equals("dum") ||
            value.equals("doom") || value.equals("boom") || value.equals("low_boom");
    }

    private static double deterministicUnit(int trackIndex, int noteIndex, double beat) {
        long value = 0x9E3779B97F4A7C15L ^ ((long)trackIndex * 0xBF58476D1CE4E5B9L);
        value ^= ((long)noteIndex * 0x94D049BB133111EBL);
        value ^= Double.doubleToLongBits(beat);
        value ^= value >>> 30;
        value *= 0xBF58476D1CE4E5B9L;
        value ^= value >>> 27;
        value *= 0x94D049BB133111EBL;
        value ^= value >>> 31;
        return (value & 0x7fffffffL) / (double)0x7fffffffL;
    }

    private static double noteFrequency(String name) throws JSONException {
        if (name.length() < 2) throw new JSONException("اسم النغمة غير صحيح: " + name);
        char letter = Character.toUpperCase(name.charAt(0));
        int semitone;
        switch (letter) {
            case 'C': semitone = 0; break; case 'D': semitone = 2; break;
            case 'E': semitone = 4; break; case 'F': semitone = 5; break;
            case 'G': semitone = 7; break; case 'A': semitone = 9; break;
            case 'B': semitone = 11; break;
            default: throw new JSONException("نغمة غير معروفة: " + name);
        }
        int index = 1;
        if (name.charAt(index) == '#') { semitone++; index++; }
        else if (name.charAt(index) == 'b') { semitone--; index++; }
        int octave;
        try { octave = Integer.parseInt(name.substring(index)); }
        catch (Exception e) { throw new JSONException("صيغة النغمة يجب أن تكون مثل C4 أو F#5."); }
        int midi = (octave + 1) * 12 + semitone;
        if (midi < 12 || midi > 119) throw new JSONException("النغمة خارج المجال: " + name);
        return 440.0 * Math.pow(2.0, (midi - 69) / 12.0);
    }
}