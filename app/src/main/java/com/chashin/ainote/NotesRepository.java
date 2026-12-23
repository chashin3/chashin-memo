package com.chashin.ainote;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;

import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicLong;

final class NotesRepository {
    private static final ExecutorService DATABASE_EXECUTOR =
            Executors.newSingleThreadExecutor();
    private static final Handler MAIN_HANDLER = new Handler(Looper.getMainLooper());
    private static NotesRepository instance;

    private final NotesDatabase database;

    private NotesRepository(Context context) {
        database = new NotesDatabase(context.getApplicationContext());
    }

    static synchronized NotesRepository get(Context context) {
        if (instance == null) {
            instance = new NotesRepository(context);
        }
        return instance;
    }

    void loadNotes(ResultCallback<List<Note>> onSuccess, ResultCallback<Exception> onError) {
        DATABASE_EXECUTOR.execute(() -> {
            try {
                List<Note> notes = database.getNotes();
                MAIN_HANDLER.post(() -> onSuccess.onResult(notes));
            } catch (Exception exception) {
                MAIN_HANDLER.post(() -> onError.onResult(exception));
            }
        });
    }

    void loadNote(long id, ResultCallback<Note> onSuccess, ResultCallback<Exception> onError) {
        DATABASE_EXECUTOR.execute(() -> {
            try {
                Note note = database.getNote(id);
                MAIN_HANDLER.post(() -> onSuccess.onResult(note));
            } catch (Exception exception) {
                MAIN_HANDLER.post(() -> onError.onResult(exception));
            }
        });
    }

    void saveNote(
            AtomicLong noteId,
            String title,
            String body,
            ResultCallback<Long> onSuccess,
            ResultCallback<Exception> onError) {
        DATABASE_EXECUTOR.execute(() -> {
            try {
                long savedId = database.save(noteId.get(), title, body);
                if (savedId > 0) {
                    noteId.set(savedId);
                }
                MAIN_HANDLER.post(() -> onSuccess.onResult(savedId));
            } catch (Exception exception) {
                MAIN_HANDLER.post(() -> onError.onResult(exception));
            }
        });
    }

    interface ResultCallback<T> {
        void onResult(T result);
    }
}
