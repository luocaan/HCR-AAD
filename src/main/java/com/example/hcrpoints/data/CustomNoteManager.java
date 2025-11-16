package com.example.hcrpoints.data;

public class CustomNoteManager {
    private static String customNote = "";
    
    public static void setCustomNote(String note) {
        customNote = note;
    }
    
    public static String getCustomNote() {
        return customNote;
    }
    
    public static void clearCustomNote() {
        customNote = "";
    }
    
    public static boolean hasCustomNote() {
        return !customNote.isEmpty();
    }
}