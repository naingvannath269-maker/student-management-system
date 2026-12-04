package com.sms.controller;

import javafx.scene.control.DateCell;
import javafx.scene.control.DatePicker;
import javafx.scene.control.TextFormatter;
import javafx.util.StringConverter;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;

final class DateInputSupport {
    private static final DateTimeFormatter FORMAT = DateTimeFormatter.ofPattern("dd/MM/uuuu");
    private DateInputSupport() {}

    static void configure(DatePicker picker) {
        picker.setEditable(true);
        picker.setPromptText("dd/MM/yyyy");
        picker.setConverter(new StringConverter<>() {
            @Override public String toString(LocalDate date) { return date == null ? "" : FORMAT.format(date); }
            @Override public LocalDate fromString(String text) {
                if (text == null || text.isBlank()) return null;
                try { return LocalDate.parse(text.trim(), FORMAT); }
                catch (DateTimeParseException ignored) { return null; }
            }
        });
        picker.getEditor().setTextFormatter(new TextFormatter<String>(change -> {
            if (!change.isContentChange()) return change;
            String oldText = change.getControlNewText();
            String digits = oldText.replaceAll("[^0-9]", "");
            if (digits.length() > 8) return null;
            int caret = Math.min(change.getControlCaretPosition(), oldText.length());
            int digitsBeforeCaret = (int) oldText.substring(0, caret).chars().filter(Character::isDigit).count();
            String formatted = formatDigits(digits);
            int newCaret = caretAfterDigits(formatted, digitsBeforeCaret);
            change.setRange(0, change.getControlText().length());
            change.setText(formatted);
            change.setCaretPosition(newCaret);
            change.setAnchor(newCaret);
            return change;
        }));
        picker.setDayCellFactory(datePicker -> new DateCell() {
            @Override public void updateItem(LocalDate date, boolean empty) {
                super.updateItem(date, empty);
                setDisable(empty || date == null || date.isAfter(LocalDate.now()));
            }
        });
    }

    static LocalDate read(DatePicker picker) {
        String text = picker.getEditor().getText().trim();
        if (text.isEmpty()) { picker.setValue(null); return null; }
        LocalDate date = LocalDate.parse(text, FORMAT);
        if (date.isAfter(LocalDate.now())) throw new DateTimeParseException("Future date", text, 0);
        picker.setValue(date);
        return date;
    }

    static String format(LocalDate date) { return date == null ? "—" : FORMAT.format(date); }

    private static String formatDigits(String digits) {
        if (digits.length() <= 2) return digits;
        if (digits.length() <= 4) return digits.substring(0,2)+"/"+digits.substring(2);
        return digits.substring(0,2)+"/"+digits.substring(2,4)+"/"+digits.substring(4);
    }
    private static int caretAfterDigits(String text,int digitCount) {
        if(digitCount<=0)return 0;int seen=0;
        for(int i=0;i<text.length();i++) if(Character.isDigit(text.charAt(i))&&++seen==digitCount)
            return i+1<text.length()&&text.charAt(i+1)=='/'?i+2:i+1;
        return text.length();
    }
}
