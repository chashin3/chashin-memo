package com.chashin.ainote;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import java.util.ArrayList;
import java.util.List;

final class NotesDatabase extends SQLiteOpenHelper {
    private static final String DATABASE_NAME = "chashin-notes.db";
    private static final int DATABASE_VERSION = 1;
    private static final String TABLE_NOTES = "notes";

    NotesDatabase(Context context) {
        super(context, DATABASE_NAME, null, DATABASE_VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE " + TABLE_NOTES + " ("
                + "id INTEGER PRIMARY KEY AUTOINCREMENT, "
                + "title TEXT NOT NULL, "
                + "body TEXT NOT NULL, "
                + "updated_at INTEGER NOT NULL)");
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        throw new IllegalStateException("Unsupported database upgrade: "
                + oldVersion + " -> " + newVersion);
    }

    List<Note> getNotes() {
        List<Note> notes = new ArrayList<>();
        SQLiteDatabase db = getReadableDatabase();
        try (Cursor cursor = db.query(
                TABLE_NOTES,
                new String[]{"id", "title", "body", "updated_at"},
                null,
                null,
                null,
                null,
                "updated_at DESC, id DESC")) {
            while (cursor.moveToNext()) {
                notes.add(new Note(
                        cursor.getLong(0),
                        cursor.getString(1),
                        cursor.getString(2),
                        cursor.getLong(3)));
            }
        }
        return notes;
    }

    Note getNote(long id) {
        SQLiteDatabase db = getReadableDatabase();
        try (Cursor cursor = db.query(
                TABLE_NOTES,
                new String[]{"id", "title", "body", "updated_at"},
                "id = ?",
                new String[]{Long.toString(id)},
                null,
                null,
                null)) {
            if (!cursor.moveToFirst()) {
                return null;
            }
            return new Note(
                    cursor.getLong(0),
                    cursor.getString(1),
                    cursor.getString(2),
                    cursor.getLong(3));
        }
    }

    long save(long id, String title, String body) {
        if (id <= 0 && title.trim().isEmpty() && body.trim().isEmpty()) {
            return -1;
        }

        SQLiteDatabase db = getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put("title", title);
        values.put("body", body);
        values.put("updated_at", System.currentTimeMillis());
        if (id > 0) {
            int rows = db.update(TABLE_NOTES, values, "id = ?", new String[]{Long.toString(id)});
            if (rows == 0) {
                throw new IllegalStateException("Note no longer exists: " + id);
            }
            return id;
        }

        long insertedId = db.insertOrThrow(TABLE_NOTES, null, values);
        if (insertedId <= 0) {
            throw new IllegalStateException("Could not save note");
        }
        return insertedId;
    }
}
