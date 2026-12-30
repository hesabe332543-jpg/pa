package com.sokoon.player;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

/**
 * Extensible instrument catalogue.
 *
 * The renderer uses lightweight synthesized timbres grouped by acoustic family.
 * This accepts a broad international instrument vocabulary; it does not claim
 * to reproduce every instrument with a sampled, concert-realistic recording.
 */
public final class InstrumentCatalog {
    private static final Map<String, String> CANONICAL = new HashMap<>();
    private static final Map<String, Integer> FAMILY = new HashMap<>();

    // Family IDs consumed by AudioEngine:
    // 1 piano, 2 bowed strings, 3 flute-like, 4 mallet, 5 reed/wind,
    // 6 bass, 7 organ/pad, 8 plucked strings, 9 brass, 10 synth,
    // 11 electric keys, 12 free-reed, 15 voice, 20 percussion.
    static {
        add(1, "piano", "acoustic_piano", "grand_piano", "upright_piano",
            "honky_tonk_piano", "toy_piano", "prepared_piano", "felt_piano");

        add(11, "electric_piano", "rhodes", "wurlitzer", "wurli",
            "digital_piano", "clavinet", "electric_clavinet", "fm_piano");

        add(12, "accordion", "bandoneon", "concertina", "harmonium",
            "melodica", "harmonica", "mouth_organ", "sheng", "shēng");

        add(2, "strings", "string_ensemble", "string_section", "orchestral_strings",
            "violin", "fiddle", "viola", "cello", "violoncello", "contrabass_bowed",
            "nyckelharpa", "erhu", "gaohu", "zhonghu", "sarangi", "rebab",
            "rebec", "hardanger_fiddle", "morin_khuur", "kamancheh", "kokyu",
            "bowed_strings", "tremolo_strings", "pizzicato_strings");

        add(3, "flute", "concert_flute", "piccolo", "alto_flute", "bass_flute",
            "recorder", "soprano_recorder", "pan_flute", "panpipes", "shakuhachi",
            "bansuri", "dizi", "xiao", "ney", "nai", "kawala", "kawala_flute",
            "quena", "quenacho", "siku", "zampona", "tin_whistle", "low_whistle",
            "irish_flute", "ocarina", "fujara", "khlui", "bawu", "hulusi",
            "suling", "seruling", "venu", "venu_flute");

        add(5, "clarinet", "bass_clarinet", "contrabass_clarinet", "eb_clarinet",
            "oboe", "english_horn", "cor_anglais", "bassoon", "contrabassoon",
            "saxophone", "soprano_sax", "alto_sax", "tenor_sax", "baritone_sax",
            "bass_sax", "sopranino_sax", "duduk", "zurna", "mizmar", "shaw",
            "shawm", "bagpipe", "uilleann_pipes", "great_highland_bagpipe",
            "suona", "piri", "taepyeongso", "aulos", "crumhorn", "rauschpfeife",
            "recorder_reed", "harmonic_flute");

        add(9, "brass", "trumpet", "piccolo_trumpet", "bass_trumpet", "cornet",
            "flugelhorn", "french_horn", "horn", "mellophone", "trombone",
            "bass_trombone", "alto_trombone", "tuba", "euphonium", "baritone_horn",
            "sousaphone", "bugle", "natural_trumpet", "serpent", "ophicleide",
            "sackbut", "didgeridoo", "alphorn");

        add(4, "bell", "celesta", "glockenspiel", "vibraphone", "xylophone",
            "marimba", "tubular_bells", "church_bells", "crotales", "music_box",
            "kalimba", "mbira", "thumb_piano", "handpan", "hang_drum", "steelpan",
            "steel_drum", "tongue_drum", "metallophone", "santur",
            "yangqin", "hammered_dulcimer", "dulcimer_mallet", "gamelan_bell",
            "bonang", "gender", "saron", "gambang", "agung_bell");

        add(8, "guitar", "acoustic_guitar", "electric_guitar", "classical_guitar",
            "nylon_guitar", "steel_string_guitar", "steel_guitar", "slide_guitar",
            "resonator_guitar", "twelve_string_guitar", "seven_string_guitar",
            "bass_guitar", "oud", "ud", "lute", "mandolin", "mandola",
            "mandocello", "banjo", "five_string_banjo", "ukulele", "charango",
            "cuatro", "tres", "balalaika", "bouzouki", "saz", "baglama",
            "tambura", "tanbur", "setar", "sitar", "surbahar", "veena",
            "rudra_veena", "saraswati_veena", "koto", "guzheng", "guqin",
            "pipa", "sanxian", "shamisen", "biwa", "gayageum", "geomungo",
            "dan_tranh", "dan_bau", "dan_nguyet", "dan_ty_ba", "qanun",
            "kanun", "zither", "autoharp", "psaltery", "lyre", "harp",
            "lever_harp", "pedal_harp", "arpa", "kora", "ngoni", "berimbau",
            "mbira_plucked", "pizzicato", "plucked_strings", "guzheng_zither");

        add(6, "bass", "electric_bass", "acoustic_bass", "upright_bass",
            "double_bass", "contrabass", "fretless_bass", "synth_bass",
            "sub_bass", "bass_synth", "bass_guitar_low");

        add(7, "pad", "choir_pad", "synth_pad", "warm_pad", "ambient_pad",
            "organ", "pipe_organ", "church_organ", "reed_organ", "electric_organ",
            "hammond_organ", "drawbar_organ", "theatre_organ", "positive_organ",
            "portative_organ", "drone", "ambient", "string_pad");

        add(10, "synth", "synthesizer", "synth_lead", "lead_synth",
            "analog_synth", "digital_synth", "wavetable_synth", "fm_synth",
            "supersaw", "synth_brass", "synth_strings", "arp", "arpeggiator",
            "sequence", "electronic_lead", "chiptune", "chip_lead", "sfx_tone");

        add(15, "voice", "choir", "chorus", "vocal", "vocal_hum",
            "humming", "female_choir", "male_choir", "soprano_voice",
            "alto_voice", "tenor_voice", "bass_voice", "ahh_voice",
            "ooh_voice", "vocal_pad");

        add(20, "drums", "drum_kit", "percussion", "kick_drum", "bass_drum",
            "snare_drum", "side_snare", "hi_hat", "hihat", "closed_hat",
            "open_hat", "pedal_hat", "ride_cymbal", "crash_cymbal",
            "splash_cymbal", "china_cymbal", "cymbal", "gong", "tam_tam",
            "timpani", "orchestral_percussion", "tabla", "dayan", "bayan",
            "darbuka", "doumbek", "dumbek", "riq", "req", "daf", "dayereh",
            "bendir", "frame_drum", "tar_drum", "kanjira", "ghatam",
            "mridangam", "pakhawaj", "dhol", "dholak", "nagara", "davul",
            "tapan", "taiko", "odaiko", "shime_daiko", "tsuzumi", "conga",
            "bongo", "timbales", "cajon", "cajón", "claves", "shaker",
            "maracas", "guiro", "güiro", "cabasa", "cowbell", "triangle",
            "agogo", "woodblock", "temple_blocks", "vibraslap", "ratchet",
            "tambourine", "jingle_bells", "castanets", "finger_cymbals",
            "zills", "sleigh_bells", "rainstick", "thunder_sheet",
            "whip", "slapstick", "bell_tree", "mark_tree", "anvil",
            "brake_drum", "waterphone", "ocean_drum", "talking_drum",
            "udu", "shekere", "axatse", "rebolo", "surdo", "repinique",
            "pandeiro", "cuica", "caxixi", "berimbau_percussion",
            "steel_kick", "electronic_drums", "taiko_drum", "tubular_drum");

        alias("string", "strings");
        alias("strings_ensemble", "string_ensemble");
        alias("violin_section", "string_section");
        alias("electricpiano", "electric_piano");
        alias("grandpiano", "grand_piano");
        alias("acousticpiano", "acoustic_piano");
        alias("electricguitar", "electric_guitar");
        alias("acousticguitar", "acoustic_guitar");
        alias("classicalguitar", "classical_guitar");
        alias("steelstringguitar", "steel_string_guitar");
        alias("bassguitar", "bass_guitar");
        alias("synthpad", "synth_pad");
        alias("choirpad", "choir_pad");
        alias("hi-hat", "hi_hat");
        alias("highhat", "hi_hat");
        alias("kick", "kick_drum");
        alias("snare", "snare_drum");
        alias("tom", "orchestral_percussion");
        alias("crash", "crash_cymbal");
        alias("ride", "ride_cymbal");
        alias("tamborine", "tambourine");
        alias("oud_arabic", "oud");
        alias("qanun_arabic", "qanun");
        alias("arabic_oud", "oud");
        alias("arabic_qanun", "qanun");
        alias("persian_tar", "tar_drum");
        alias("sax", "saxophone");
        alias("tenorsax", "tenor_sax");
        alias("altosax", "alto_sax");
        alias("sopranosax", "soprano_sax");
        alias("baritonesax", "baritone_sax");
        alias("frenchhorn", "french_horn");
        alias("bassdrum", "bass_drum");
        alias("snaredrum", "snare_drum");
        alias("drumkit", "drum_kit");
        alias("tamtam", "tam_tam");
        alias("steel drum", "steel_drum");
        // Arabic names accepted in score JSON as well.
        alias("بيانو", "piano");
        alias("بيانو كبير", "grand_piano");
        alias("بيانو كهربائي", "electric_piano");
        alias("عود", "oud");
        alias("عود عربي", "oud");
        alias("قانون", "qanun");
        alias("ناي", "ney");
        alias("كمان", "violin");
        alias("فيولا", "viola");
        alias("تشيلو", "cello");
        alias("كونترباص", "double_bass");
        alias("جيتار", "guitar");
        alias("غيتار", "guitar");
        alias("جيتار كهربائي", "electric_guitar");
        alias("غيتار كهربائي", "electric_guitar");
        alias("قيثارة", "harp");
        alias("فلوت", "flute");
        alias("مزمار", "mizmar");
        alias("كلارينيت", "clarinet");
        alias("ساكسفون", "saxophone");
        alias("ساكسوفون", "saxophone");
        alias("ترومبيت", "trumpet");
        alias("ترومبون", "trombone");
        alias("هورن فرنسي", "french_horn");
        alias("بوق", "trumpet");
        alias("أكورديون", "accordion");
        alias("اورغ", "organ");
        alias("أورغ", "organ");
        alias("أرغن", "organ");
        alias("جرس", "bell");
        alias("أجراس", "bell");
        alias("ماريمبا", "marimba");
        alias("كاليمبا", "kalimba");
        alias("سينث", "synth");
        alias("طبول", "drums");
        alias("طبل", "drums");
        alias("طبلة", "tabla");
        alias("دربكة", "darbuka");
        alias("دف", "daf");
        alias("رق", "riq");
        alias("باس", "bass");
        alias("كورس", "choir");
        alias("كورال", "choir");
    }

    private InstrumentCatalog() {}

    private static void add(int family, String... names) {
        for (String name : names) {
            String key = key(name);
            CANONICAL.put(key, key);
            FAMILY.put(key, family);
        }
    }

    private static void alias(String alias, String canonical) {
        String target = key(canonical);
        if (FAMILY.containsKey(target)) CANONICAL.put(key(alias), target);
    }

    private static String key(String value) {
        return value == null ? "" : value.trim().toLowerCase(Locale.ROOT)
            .replaceAll("[\\s-]+", "_");
    }

    public static String canonical(String requested) {
        return CANONICAL.get(key(requested));
    }

    public static boolean isSupported(String requested) {
        return canonical(requested) != null;
    }

    public static boolean isPercussion(String canonicalName) {
        return family(canonicalName) == 20;
    }

    public static int family(String canonicalName) {
        Integer value = FAMILY.get(key(canonicalName));
        return value == null ? 10 : value;
    }

    public static int size() {
        return FAMILY.size();
    }

    public static List<String> names() {
        List<String> values = new ArrayList<>(FAMILY.keySet());
        Collections.sort(values);
        return Collections.unmodifiableList(values);
    }
}
