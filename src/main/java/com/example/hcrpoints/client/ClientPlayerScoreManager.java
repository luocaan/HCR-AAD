package com.example.hcrpoints.client;

import java.util.HashMap;
import java.util.Map;

public class ClientPlayerScoreManager {
    private static Map<String, Integer> playerScores = new HashMap<>();
    private static int playerScore = 0;
    
    public static int getPlayerScore() {
        return playerScore;
    }
    
    public static void setPlayerScore(int score) {
        playerScore = score;
    }
    
    public static Map<String, Integer> getPlayerScores() {
        return playerScores;
    }
    
    public static void setPlayerScores(Map<String, Integer> scores) {
        playerScores.clear();
        playerScores.putAll(scores);
    }
    
    public static void updatePlayerScore(String playerName, int score) {
        playerScores.put(playerName, score);
    }
}