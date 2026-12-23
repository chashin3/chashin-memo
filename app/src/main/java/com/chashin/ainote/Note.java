package com.chashin.ainote;

final class Note {
    final long id;
    final String title;
    final String body;
    final long updatedAt;

    Note(long id, String title, String body, long updatedAt) {
        this.id = id;
        this.title = title;
        this.body = body;
        this.updatedAt = updatedAt;
    }
}
