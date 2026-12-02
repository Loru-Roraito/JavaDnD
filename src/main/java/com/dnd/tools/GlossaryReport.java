package com.dnd.tools;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.TreeMap;

import com.dnd.frontend.language.Glossary;
import com.dnd.frontend.language.TranslationManager;
import com.dnd.frontend.tooltip.RichText;

/**
 * Development tool: lists every link the glossary makes, with some context, so wrong links
 * (homonyms) can be spotted and fixed. Run it from the IDE; it writes glossary-report-LANG.txt
 * in the working directory. Not used by the app.
 *
 * <p>Fixing a wrong link: write the occurrence as [[|word]] in the text, or add the longer
 * phrase it belongs to to glossary.nolink, or set ID.autolink=false (see Glossary).
 */
public final class GlossaryReport {
    private static final String[] DESCRIPTION_FILES = {"spellDescriptions", "spellMaterials", "traitDescriptions", "itemDescriptions"};
    private static final int CONTEXT = 40;
    private static final int MAX_EXAMPLES = 8;

    public static void main(String[] args) throws IOException {
        for (String language : args.length > 0 ? args : new String[] {"en", "it"}) {
            report(language);
        }
    }

    private static void report(String language) throws IOException {
        TranslationManager.initialize(language);
        Glossary.initialize(language);

        Map<String, List<String>> linksById = new TreeMap<>();
        Properties glossary = resource("glossary_" + language);
        if (!language.equals("en")) {
            Properties merged = resource("glossary_en");
            merged.putAll(glossary);
            glossary = merged;
        }
        for (String key : new TreeMap<>(glossary).keySet().stream().map(Object::toString).toList()) {
            String id = key.substring(0, Math.max(0, key.lastIndexOf('.')));
            if (key.endsWith(".summary")) {
                collect("glossary " + key, Glossary.summary(id), linksById);
            } else if (key.endsWith(".text")) {
                collect("glossary " + key, Glossary.text(id), linksById);
            }
        }
        for (String file : DESCRIPTION_FILES) {
            Properties descriptions = resource(file + "_" + language);
            for (String key : new TreeMap<>(descriptions).keySet().stream().map(Object::toString).toList()) {
                collect(file + " " + key, Glossary.parse(descriptions.getProperty(key)), linksById);
            }
        }

        Path output = Path.of("glossary-report-" + language + ".txt");
        try (PrintWriter out = new PrintWriter(Files.newBufferedWriter(output, StandardCharsets.UTF_8))) {
            out.println("Glossary links (" + language + "). Check that each «linked word» means its entry.");
            out.println("Wrong link? Write it as [[|word]] in that text, add the longer phrase to glossary.nolink,");
            out.println("or set ID.autolink=false in glossary_" + language + ".properties.");
            Map<String, List<String>> conflicts = Glossary.termConflicts(language);
            if (!conflicts.isEmpty()) {
                out.println();
                out.println("== Terms claimed by several entries (never linked automatically) ==");
                conflicts.forEach((term, ids) -> out.println("  " + term + " -> " + ids));
            }
            for (Map.Entry<String, List<String>> entry : linksById.entrySet()) {
                List<String> examples = entry.getValue();
                out.println();
                out.println("== " + entry.getKey() + " (" + Glossary.title(entry.getKey()) + "): " + examples.size() + " links ==");
                examples.stream().limit(MAX_EXAMPLES).forEach(example -> out.println("  " + example));
                if (examples.size() > MAX_EXAMPLES) {
                    out.println("  ... and " + (examples.size() - MAX_EXAMPLES) + " more");
                }
            }
        }
        System.out.println("Written " + output.toAbsolutePath());
    }

    /** Records each link of the text with the words around it. */
    private static void collect(String source, RichText text, Map<String, List<String>> linksById) {
        List<RichText.Segment> segments = text.segments();
        for (int i = 0; i < segments.size(); i++) {
            if (!(segments.get(i) instanceof RichText.Segment.Link link)) {
                continue;
            }
            String id = Glossary.resolve(link.id());
            if (id == null || !Glossary.hasContent(id)) {
                continue;
            }
            String label = link.label() != null ? link.label() : Glossary.title(id);
            String before = plain(segments.subList(0, i));
            String after = plain(segments.subList(i + 1, segments.size()));
            before = before.substring(Math.max(0, before.length() - CONTEXT));
            after = after.substring(0, Math.min(CONTEXT, after.length()));
            linksById.computeIfAbsent(id, _ -> new ArrayList<>())
                .add(("…" + before + "«" + label + "»" + after + "…").replace('\n', ' ') + "   [" + source + "]");
        }
    }

    private static String plain(List<RichText.Segment> segments) {
        StringBuilder text = new StringBuilder();
        for (RichText.Segment segment : segments) {
            text.append(switch (segment) {
                case RichText.Segment.Plain plain -> plain.text();
                case RichText.Segment.NoLink noLink -> noLink.text();
                case RichText.Segment.Link link -> link.label() != null ? link.label() : Glossary.title(link.id());
            });
        }
        return text.toString();
    }

    private static Properties resource(String name) throws IOException {
        Properties properties = new Properties();
        try (InputStream input = GlossaryReport.class.getResourceAsStream("/" + name + ".properties")) {
            if (input != null) {
                properties.load(new InputStreamReader(input, StandardCharsets.UTF_8));
            }
        }
        return properties;
    }
}
