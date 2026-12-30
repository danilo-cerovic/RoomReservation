package com.university.room.reservation.ai.knowledge;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

@Component
class KnowledgeDocuments {

    private static final List<String> FILES = List.of(
            "korisnicki-prirucnik.md",
            "kako-koristiti-ai-chat.md",
            "vodic-za-preporuke-sala.md",
            "resavanje-cestih-problema.md"
    );
    private static final Pattern SECTION = Pattern.compile("^##[ \\t]+([^\\r\\n]+)\\R?", Pattern.MULTILINE);

    private final Path directory;

    KnowledgeDocuments(@Value("${app.knowledge.directory}") String directory) {
        this.directory = Path.of(directory);
    }

    List<KnowledgeChunk> load() {
        return FILES.stream()
                .flatMap(file -> splitIntoChunks(file, readGuide(file)).stream())
                .toList();
    }

    private String readGuide(String filename) {
        try {
            return Files.readString(directory.resolve(filename));
        } catch (IOException exception) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                    "Knowledge guide is unavailable: " + filename, exception);
        }
    }

    private List<KnowledgeChunk> splitIntoChunks(String filename, String markdown) {
        List<KnowledgeChunk> chunks = new ArrayList<>();
        var headings = SECTION.matcher(markdown);
        String heading = null;
        int contentStart = 0;
        while (headings.find()) {
            if (heading != null) {
                chunks.add(chunk(filename, chunks.size() + 1, heading, markdown, contentStart, headings.start()));
            }
            heading = headings.group(1).strip();
            contentStart = headings.end();
        }
        if (heading == null) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                    "Knowledge guide has no level-two headings: " + filename);
        }
        chunks.add(chunk(filename, chunks.size() + 1, heading, markdown, contentStart, markdown.length()));
        return chunks;
    }

    private KnowledgeChunk chunk(String filename, int number, String heading, String markdown, int start, int end) {
        return new KnowledgeChunk(filename, number, heading, markdown.substring(start, end).strip());
    }
}
