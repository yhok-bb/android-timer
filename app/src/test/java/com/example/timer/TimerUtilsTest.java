package com.example.timer;

import org.junit.Test;
import static org.junit.Assert.*;

/**
 * TimerUtils のユニットテスト
 * JVM上で実行される高速なテスト
 */
public class TimerUtilsTest {

    @Test
    public void formatTime_1分() {
        String result = TimerUtils.formatTime(60000);
        assertEquals("01:00", result);
    }

    @Test
    public void formatTime_59秒() {
        String result = TimerUtils.formatTime(59000);
        assertEquals("00:59", result);
    }

    @Test
    public void formatTime_0秒() {
        String result = TimerUtils.formatTime(0);
        assertEquals("00:00", result);
    }

    @Test
    public void formatTime_1秒() {
        String result = TimerUtils.formatTime(1000);
        assertEquals("00:01", result);
    }

    @Test
    public void formatTime_10分() {
        String result = TimerUtils.formatTime(600000);
        assertEquals("10:00", result);
    }

    @Test
    public void formatTime_99分59秒() {
        String result = TimerUtils.formatTime(5999000);
        assertEquals("99:59", result);
    }

    @Test
    public void formatTime_1分30秒() {
        String result = TimerUtils.formatTime(90000);
        assertEquals("01:30", result);
    }

    @Test
    public void formatTime_負の値() {
        // 負の値は想定外だが、動作確認
        // 実際の動作: 秒がマイナスになる
        String result = TimerUtils.formatTime(-1000);
        assertEquals("00:-1", result);
    }

    @Test
    public void formatTime_500ミリ秒_切り捨て() {
        // 1秒未満は切り捨て
        String result = TimerUtils.formatTime(500);
        assertEquals("00:00", result);
    }
}
