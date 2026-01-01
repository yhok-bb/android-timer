package com.example.timer;

import android.Manifest;
import android.app.AlertDialog;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.text.TextUtils;
import android.util.Log;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import org.w3c.dom.Text;

import java.util.Timer;

public class MainActivity extends AppCompatActivity {
    private static final String TAG = "MainActivity";

    private TextView tvTimer;
    private EditText etMinutes;
    private EditText etSeconds;
    private Button btnStart;
    private Button btnPause;
    private Button btnReset;

    private final Handler handler = new Handler();
    private boolean isRunning = false;

    private static final int REQUEST_CODE_POST_NOTIFICATIONS = 1001;

    private final BroadcastReceiver timerUpdateReceiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            long remainingMillis = intent.getLongExtra("remainingTime", 0);
            boolean running = intent.getBooleanExtra("isRunning", false);
            Log.d(TAG, "Broadcast受信" + remainingMillis + "ms, running=" + running);

            updateTimerDisplay(remainingMillis);
            isRunning = running;
            updateButtonStates();
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_main);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        initViews();
        setupClickListeners();
        checkNotificationPermission();
    }

    @Override
    protected void onResume() {
        Log.d(TAG, "★★★★★ onResume 呼ばれた！ ★★★★★");
        super.onResume();

        Log.d(TAG, "★受信アクション名: [" + TimerService.BROADCAST_TIMER_UPDATE + "]");

        IntentFilter filter = new IntentFilter(TimerService.BROADCAST_TIMER_UPDATE);

        // Build.VERSION_CODES.TIRAMISU = API 33 = Android 13
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            registerReceiver(timerUpdateReceiver, filter, Context.RECEIVER_NOT_EXPORTED);
        } else {
            registerReceiver(timerUpdateReceiver, filter);
        }

        Log.d(TAG, "BroadcastReceiver登録 (SDK: " + Build.VERSION.SDK_INT + ")");
    }

    @Override
    protected void onPause() {
        super.onPause();

        unregisterReceiver(timerUpdateReceiver);
        Log.d(TAG, "BroadcastReceiver解除");
    }

    @Override
    protected void onStop() {
        super.onStop();
        Log.d(TAG, "onStop: 停止");
    }
    private void initViews() {
        tvTimer = findViewById(R.id.tvTimer);
        etMinutes = findViewById(R.id.etMinutes);
        etSeconds = findViewById(R.id.etSeconds);
        btnStart = findViewById(R.id.btnStart);
        btnPause = findViewById(R.id.btnPause);
        btnReset = findViewById(R.id.btnReset);
    }

    private void setupClickListeners() {
        btnStart.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                startTimer();
            }
        });

        btnPause.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                pauseTimer();
            }
        });

        btnReset.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                resetTimer();
            }
        });
    }

    private void startTimer() {
        String minutesStr = etMinutes.getText().toString().trim();
        String secondsStr = etSeconds.getText().toString().trim();

        if(TextUtils.isEmpty(minutesStr) && TextUtils.isEmpty(secondsStr)) {
            Toast.makeText(this, "時間を入力してください", Toast.LENGTH_SHORT).show();
            return;
        }

        int minutes = TextUtils.isEmpty(minutesStr) ? 0 : Integer.parseInt(minutesStr);
        int seconds = TextUtils.isEmpty(secondsStr) ? 0 : Integer.parseInt(secondsStr);

        if(seconds >= 60) {
            Toast.makeText(this, "秒は0 ~ 59の範囲で入力してください", Toast.LENGTH_SHORT).show();
            return;
        }

        long totalMillis = (minutes * 60L + seconds) * 1000L;

        if(totalMillis == 0) {
            Toast.makeText(this, "0秒より大きい時間を指定してください", Toast.LENGTH_SHORT).show();
            return;
        }

        //Serviceにタイマー開始を指示
        Intent intent = new Intent(this, TimerService.class);
        intent.setAction(TimerService.ACTION_START);
        intent.putExtra("duration", totalMillis);
        startService(intent);

        isRunning = true;
        updateButtonStates();

        Toast.makeText(this, "タイマー開始", Toast.LENGTH_SHORT).show();
    }

    private void pauseTimer() {
        Intent intent = new Intent(this, TimerService.class);
        intent.setAction(TimerService.ACTION_PAUSE);
        startService(intent);

        isRunning = false;
        updateButtonStates();

        Toast.makeText(this, "一時停止", Toast.LENGTH_SHORT).show();
    }

    private void resetTimer() {
        Intent intent = new Intent(this, TimerService.class);
        intent.setAction(TimerService.ACTION_RESET);
        startService(intent);

        tvTimer.setText(R.string.remaining_time);
        etMinutes.setText("");
        etSeconds.setText("");

        isRunning = false;
        updateButtonStates();

        Toast.makeText(this, "リセット", Toast.LENGTH_SHORT).show();
    }

    private void updateTimerDisplay(long millis) {
        String timeString = TimerUtils.formatTime(millis);
        tvTimer.setText(timeString);
    }

    private void updateButtonStates() {
        if(isRunning) {
            btnStart.setEnabled(false);
            btnPause.setEnabled(true);
            btnReset.setEnabled(false);
            etMinutes.setEnabled(false);
            etSeconds.setEnabled(false);
        } else {
            btnStart.setEnabled(true);
            btnPause.setEnabled(false);
            btnReset.setEnabled(true);
            etMinutes.setEnabled(true);
            etSeconds.setEnabled(true);
        }
    }

    private void checkNotificationPermission() {
        // Android 13 未満は不要（自動的に許可される）
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            // 権限があるかチェック
            if (ContextCompat.checkSelfPermission(this,
                    Manifest.permission.POST_NOTIFICATIONS)
                    != PackageManager.PERMISSION_GRANTED) {

                // 「理由を説明すべきか」チェック（2回目以降の拒否）
                if (ActivityCompat.shouldShowRequestPermissionRationale(this,
                        Manifest.permission.POST_NOTIFICATIONS)) {

                    // 説明ダイアログを表示してからリクエスト
                    new AlertDialog.Builder(this)
                            .setTitle("通知権限が必要です")
                            .setMessage("タイマー完了時に通知するため、通知権限が必要です。")
                            .setPositiveButton("許可する", (dialog, which) -> {
                                ActivityCompat.requestPermissions(this,
                                        new String[]{Manifest.permission.POST_NOTIFICATIONS},
                                        REQUEST_CODE_POST_NOTIFICATIONS);
                            })
                            .setNegativeButton("キャンセル", null)
                            .show();
                } else {
                    // 初回リクエスト
                    ActivityCompat.requestPermissions(this,
                            new String[]{Manifest.permission.POST_NOTIFICATIONS},
                            REQUEST_CODE_POST_NOTIFICATIONS);
                }
            }
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == REQUEST_CODE_POST_NOTIFICATIONS) {
            if (grantResults.length > 0
                    && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                // 許可された
                Log.d(TAG, "通知権限が許可されました");
                Toast.makeText(this, "通知権限が許可されました", Toast.LENGTH_SHORT).show();
            } else {
                // 拒否された
                Log.d(TAG, "通知権限が拒否されました");
                Toast.makeText(this, "通知権限が拒否されました。タイマー完了時の通知が表示されません。",
                        Toast.LENGTH_LONG).show();
            }
        }
    }
}