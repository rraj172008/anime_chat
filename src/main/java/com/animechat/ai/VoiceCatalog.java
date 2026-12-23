package com.animechat.ai;

import java.util.List;
import java.util.Set;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/** The built-in Gemini speech voices an admin can give to a character. */
public final class VoiceCatalog {

    public record Voice(String name, String tone) {}

    public static final List<Voice> VOICES = List.of(
            new Voice("Zephyr", "Bright"), new Voice("Puck", "Upbeat"), new Voice("Charon", "Informative"),
            new Voice("Kore", "Firm"), new Voice("Fenrir", "Excitable"), new Voice("Leda", "Youthful"),
            new Voice("Orus", "Firm"), new Voice("Aoede", "Breezy"), new Voice("Callirrhoe", "Easy-going"),
            new Voice("Autonoe", "Bright"), new Voice("Enceladus", "Breathy"), new Voice("Iapetus", "Clear"),
            new Voice("Umbriel", "Easy-going"), new Voice("Algieba", "Smooth"), new Voice("Despina", "Smooth"),
            new Voice("Erinome", "Clear"), new Voice("Algenib", "Gravelly"), new Voice("Rasalgethi", "Informative"),
            new Voice("Laomedeia", "Upbeat"), new Voice("Achernar", "Soft"), new Voice("Alnilam", "Firm"),
            new Voice("Schedar", "Even"), new Voice("Gacrux", "Mature"), new Voice("Pulcherrima", "Forward"),
            new Voice("Achird", "Friendly"), new Voice("Zubenelgenubi", "Casual"), new Voice("Vindemiatrix", "Gentle"),
            new Voice("Sadachbia", "Lively"), new Voice("Sadaltager", "Knowledgeable"), new Voice("Sulafat", "Warm"));

    private static final Set<String> NAMES = VOICES.stream().map(Voice::name).collect(Collectors.toUnmodifiableSet());

    /** A designed or library voice ID pasted from Google AI Studio, e.g. voice_abc123. Letters, digits and _ - . : only. */
    private static final Pattern CUSTOM_ID = Pattern.compile("^[A-Za-z0-9][A-Za-z0-9_.:-]{2,119}$");

    private VoiceCatalog() {}

    /** True for one of the built-in voice names or for a well-formed custom voice ID. */
    public static boolean isValid(String name) {
        return name != null && (NAMES.contains(name) || CUSTOM_ID.matcher(name).matches());
    }
}
