package com.university.room.reservation.ai.knowledge;

public record KnowledgeChunk(String sourceFile, int sectionNumber, String heading, String content) {

    String sourceLabel() {
        return sourceFile + " § " + heading;
    }

    String textWithHeading() {
        return heading + "\n\n" + content;
    }
}
