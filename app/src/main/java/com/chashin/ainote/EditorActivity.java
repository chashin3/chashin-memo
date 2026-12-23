package com.chashin.ainote;

import android.app.Activity;
import android.content.Context;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.view.inputmethod.InputMethodManager;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import java.util.concurrent.atomic.AtomicLong;

public final class EditorActivity extends Activity {
    static final String EXTRA_NOTE_ID = "com.chashin.ainote.NOTE_ID";
    private static final long SAVE_DELAY_MILLIS = 600;

    private final Handler handler = new Handler(Looper.getMainLooper());
    private AtomicLong noteId = new AtomicLong(-1);
    private NotesRepository repository;
    private EditText titleInput;
    private EditText bodyInput;
    private Button saveButton;
    private boolean loading;
    private boolean hasUnsavedChanges;
    private boolean finishAfterSave;
    private final Runnable saveRunnable = this::saveNow;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        repository = NotesRepository.get(this);
        RetainedDraft retainedDraft = (RetainedDraft) getLastNonConfigurationInstance();
        if (retainedDraft != null) {
            noteId = retainedDraft.noteId;
        } else if (savedInstanceState != null) {
            noteId.set(savedInstanceState.getLong("note_id", -1));
        } else {
            noteId.set(getIntent().getLongExtra(EXTRA_NOTE_ID, -1));
        }
        setContentView(createContentView());
        attachAutosave();

        if (retainedDraft != null || savedInstanceState != null) {
            loading = true;
            String title = retainedDraft != null
                    ? retainedDraft.title : savedInstanceState.getString("note_title", "");
            String body = retainedDraft != null
                    ? retainedDraft.body : savedInstanceState.getString("note_body", "");
            titleInput.setText(title);
            bodyInput.setText(body);
            loading = false;
            hasUnsavedChanges = true;
            handler.post(saveRunnable);
        } else if (noteId.get() > 0) {
            loading = true;
            setEditorEnabled(false);
            repository.loadNote(
                    noteId.get(),
                    note -> {
                        if (isFinishing() || isDestroyed()) {
                            return;
                        }
                        if (note == null) {
                            Toast.makeText(this, "메모를 찾을 수 없습니다.", Toast.LENGTH_LONG).show();
                            finish();
                            return;
                        }
                        titleInput.setText(note.title);
                        bodyInput.setText(note.body);
                        loading = false;
                        hasUnsavedChanges = false;
                        setEditorEnabled(true);
                    },
                    exception -> {
                        showSaveError(exception);
                        finish();
                    });
        }
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        outState.putLong("note_id", noteId.get());
        outState.putString("note_title", titleInput.getText().toString());
        outState.putString("note_body", bodyInput.getText().toString());
        super.onSaveInstanceState(outState);
    }

    @Override
    public Object onRetainNonConfigurationInstance() {
        return new RetainedDraft(noteId, titleInput.getText().toString(),
                bodyInput.getText().toString());
    }

    @Override
    protected void onPause() {
        handler.removeCallbacks(saveRunnable);
        if (hasUnsavedChanges) {
            saveNow();
        }
        super.onPause();
    }

    @Override
    protected void onDestroy() {
        handler.removeCallbacks(saveRunnable);
        super.onDestroy();
    }

    private View createContentView() {
        int padding = dp(20);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(padding, padding, padding, padding);

        LinearLayout header = new LinearLayout(this);
        header.setGravity(Gravity.CENTER_VERTICAL);
        TextView heading = new TextView(this);
        heading.setText("메모 작성");
        heading.setTextSize(22);
        header.addView(heading, new LinearLayout.LayoutParams(0, -2, 1));

        saveButton = new Button(this);
        saveButton.setText("저장");
        saveButton.setOnClickListener(view -> {
            handler.removeCallbacks(saveRunnable);
            finishAfterSave = true;
            hasUnsavedChanges = true;
            saveNow();
            hideKeyboard();
        });
        header.addView(saveButton);
        root.addView(header);

        titleInput = new EditText(this);
        titleInput.setSingleLine(true);
        titleInput.setTextSize(20);
        titleInput.setHint("제목 (예: 주일 설교)");
        root.addView(titleInput);

        bodyInput = new EditText(this);
        bodyInput.setGravity(Gravity.TOP | Gravity.START);
        bodyInput.setTextSize(17);
        bodyInput.setHint("성경 말씀과 설교 내용을 기록하세요");
        bodyInput.setInputType(android.text.InputType.TYPE_CLASS_TEXT
                | android.text.InputType.TYPE_TEXT_FLAG_CAP_SENTENCES
                | android.text.InputType.TYPE_TEXT_FLAG_MULTI_LINE);
        bodyInput.setMinLines(8);
        bodyInput.setSingleLine(false);
        root.addView(bodyInput, new LinearLayout.LayoutParams(-1, 0, 1));
        return root;
    }

    private void attachAutosave() {
        TextWatcher watcher = new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence text, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence text, int start, int before, int count) {
                if (!loading) {
                    hasUnsavedChanges = true;
                    handler.removeCallbacks(saveRunnable);
                    handler.postDelayed(saveRunnable, SAVE_DELAY_MILLIS);
                }
            }

            @Override
            public void afterTextChanged(Editable editable) {
            }
        };
        titleInput.addTextChangedListener(watcher);
        bodyInput.addTextChangedListener(watcher);
    }

    private void saveNow() {
        if (loading || !hasUnsavedChanges || isFinishing() || isDestroyed()) {
            return;
        }
        String title = titleInput.getText().toString();
        String body = bodyInput.getText().toString();
        hasUnsavedChanges = false;
        repository.saveNote(noteId, title, body, savedId -> {
            noteId.set(savedId);
            if (finishAfterSave && !isFinishing() && !isDestroyed()) {
                finish();
            }
        }, exception -> {
            hasUnsavedChanges = true;
            finishAfterSave = false;
            showSaveError(exception);
        });
    }

    private void hideKeyboard() {
        InputMethodManager inputMethodManager =
                (InputMethodManager) getSystemService(Context.INPUT_METHOD_SERVICE);
        View focusedView = getCurrentFocus();
        if (inputMethodManager != null && focusedView != null) {
            inputMethodManager.hideSoftInputFromWindow(focusedView.getWindowToken(), 0);
        }
    }

    private void showSaveError(Exception exception) {
        Toast.makeText(getApplicationContext(),
                "메모를 저장하지 못했습니다: " + exception.getMessage(),
                Toast.LENGTH_LONG).show();
    }

    private void setEditorEnabled(boolean enabled) {
        titleInput.setEnabled(enabled);
        bodyInput.setEnabled(enabled);
        saveButton.setEnabled(enabled);
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }

    private static final class RetainedDraft {
        final AtomicLong noteId;
        final String title;
        final String body;

        RetainedDraft(AtomicLong noteId, String title, String body) {
            this.noteId = noteId;
            this.title = title;
            this.body = body;
        }
    }
}
