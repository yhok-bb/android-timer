package com.example.timer;

public class TimerUtils {
    /**
     * ミリ秒を MM:SS 形式の文字列に変換
     * @param millis ミリ秒
     * @return "MM:SS" 形式の文字列
     */
    public static String formatTime(long millis) {
        long totalSeconds = millis / 1000;
        long minutes = totalSeconds / 60;
        long seconds = totalSeconds % 60;
        return String.format("%02d:%02d", minutes, seconds);
    }
}
