package com.chashin.ainote;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Typeface;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public final class MainActivity extends Activity {
    private NotesRepository repository;
    private LinearLayout notesContainer;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        repository = NotesRepository.get(this);
        setContentView(createContentView());
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadNotes();
    }

    private View createContentView() {
        int padding = dp(20);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(padding, padding, padding, 0);

        LinearLayout header = new LinearLayout(this);
        header.setGravity(Gravity.CENTER_VERTICAL);
        TextView heading = new TextView(this);
        heading.setText("차신메모");
        heading.setTextSize(26);
        heading.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        header.addView(heading, new LinearLayout.LayoutParams(0, -2, 1));

        Button addButton = new Button(this);
        addButton.setText("새 메모");
        addButton.setOnClickListener(view -> openEditor(-1));
        header.addView(addButton);
        root.addView(header);

        TextView subtitle = new TextView(this);
        subtitle.setText("성경과 설교의 기록을 이 기기 안에 안전하게 저장합니다.");
        subtitle.setTextSize(14);
        subtitle.setPadding(0, dp(8), 0, dp(16));
        root.addView(subtitle);

        ScrollView scrollView = new ScrollView(this);
        notesContainer = new LinearLayout(this);
        notesContainer.setOrientation(LinearLayout.VERTICAL);
        scrollView.addView(notesContainer);
        root.addView(scrollView, new LinearLayout.LayoutParams(-1, 0, 1));
        return root;
    }

    private void loadNotes() {
        notesContainer.removeAllViews();
        repository.loadNotes(
                this::showNotes,
                exception -> showDatabaseError(exception));
    }

    private void showNotes(List<Note> notes) {
        if (isFinishing() || isDestroyed()) {
            return;
        }
        notesContainer.removeAllViews();
        if (notes.isEmpty()) {
            TextView empty = new TextView(this);
            empty.setText("아직 메모가 없습니다.\n새 메모를 눌러 기록을 시작하세요.");
            empty.setTextSize(16);
            empty.setPadding(0, dp(24), 0, dp(24));
            notesContainer.addView(empty);
            return;
        }

        SimpleDateFormat dateFormat = new SimpleDateFormat("yyyy.MM.dd HH:mm", Locale.KOREA);
        for (Note note : notes) {
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.VERTICAL);
            row.setPadding(0, dp(14), 0, dp(14));
            row.setFocusable(true);
            row.setClickable(true);
            row.setOnClickListener(view -> openEditor(note.id));

            TextView title = new TextView(this);
            String displayTitle = note.title.trim().isEmpty() ? "제목 없는 메모" : note.title.trim();
            title.setText(displayTitle);
            title.setTextSize(18);
            title.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
            row.addView(title);

            TextView preview = new TextView(this);
            preview.setText(note.body.trim().replace('\n', ' '));
            preview.setTextSize(14);
            preview.setMaxLines(2);
            row.addView(preview);

            TextView updated = new TextView(this);
            updated.setText(dateFormat.format(new Date(note.updatedAt)));
            updated.setTextSize(12);
            row.addView(updated);
            notesContainer.addView(row);

            View divider = new View(this);
            divider.setBackgroundColor(0xFFE0E0E0);
            notesContainer.addView(divider, new LinearLayout.LayoutParams(-1, dp(1)));
        }
    }

    private void openEditor(long noteId) {
        Intent intent = new Intent(this, EditorActivity.class);
        intent.putExtra(EditorActivity.EXTRA_NOTE_ID, noteId);
        startActivity(intent);
    }

    private void showDatabaseError(Exception exception) {
        if (!isFinishing() && !isDestroyed()) {
            Toast.makeText(this, "메모를 불러오지 못했습니다: " + exception.getMessage(),
                    Toast.LENGTH_LONG).show();
        }
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }
}
