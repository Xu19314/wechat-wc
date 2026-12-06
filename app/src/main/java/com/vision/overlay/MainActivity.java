package com.vision.overlay;

import android.app.Activity;
import android.app.AlarmManager;
import android.app.DatePickerDialog;
import android.app.PendingIntent;
import android.app.TimePickerDialog;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.Toast;
import java.util.Calendar;

public class MainActivity extends Activity {
    private EditText etTarget, etMsg, etDays;
    private int setYear, setMonth, setDay, setHour, setMinute;
    private SharedPreferences sp;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        sp = getSharedPreferences("WeChatAutoConfig", MODE_PRIVATE);

        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(50, 50, 50, 50);

        etTarget = new EditText(this); etTarget.setHint("发给谁 (微信备注)"); layout.addView(etTarget);
        etMsg = new EditText(this); etMsg.setHint("发什么内容 (支持[微笑])"); layout.addView(etMsg);
        etDays = new EditText(this); etDays.setHint("连续发几天 (填1只发1天)"); etDays.setText("1"); layout.addView(etDays);

        Button btnTime = new Button(this); btnTime.setText("选择发送时间"); btnTime.setOnClickListener(v -> showTimePicker(btnTime)); layout.addView(btnTime);
        Button btnDate = new Button(this); btnDate.setText("选择开始日期"); btnDate.setOnClickListener(v -> showDatePicker(btnDate)); layout.addView(btnDate);

        Button btnSave = new Button(this);
        btnSave.setText("保存并开启无障碍");
        btnSave.setOnClickListener(v -> {
            String daysStr = etDays.getText().toString();
            int days = daysStr.isEmpty() ? 1 : Integer.parseInt(daysStr);

            sp.edit()
              .putString("target", etTarget.getText().toString())
              .putString("msg", etMsg.getText().toString())
              .putInt("days", days)
              .putInt("hour", setHour).putInt("minute", setMinute)
              .putInt("current_day", 1)
              .apply();
            
            try {
                setAlarm();
            } catch (Exception e) {
                e.printStackTrace();
            }
            
            Toast.makeText(this, "定时已保存！请开启无障碍", Toast.LENGTH_SHORT).show();
            startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS));
        });
        layout.addView(btnSave);
        setContentView(layout);

        Calendar c = Calendar.getInstance();
        c.add(Calendar.MINUTE, 1);
        setYear = c.get(Calendar.YEAR); setMonth = c.get(Calendar.MONTH); setDay = c.get(Calendar.DAY_OF_MONTH);
        setHour = c.get(Calendar.HOUR_OF_DAY); setMinute = c.get(Calendar.MINUTE);
        btnTime.setText("时间: " + setHour + ":" + String.format("%02d", setMinute));
        btnDate.setText("日期: 今天");
    }

    private void showTimePicker(Button btn) {
        new TimePickerDialog(this, (view, hour, minute) -> {
            setHour = hour; setMinute = minute;
            btn.setText("时间: " + hour + ":" + String.format("%02d", minute));
        }, setHour, setMinute, true).show();
    }

    private void showDatePicker(Button btn) {
        new DatePickerDialog(this, (view, year, month, day) -> {
            setYear = year; setMonth = month; setDay = day;
            btn.setText("日期: " + year + "-" + (month + 1) + "-" + day);
        }, setYear, setMonth, setDay).show();
    }

    private void setAlarm() {
        AlarmManager am = (AlarmManager) getSystemService(Context.ALARM_SERVICE);
        Intent i = new Intent(this, AlarmReceiver.class);
        PendingIntent pi = PendingIntent.getBroadcast(this, 0, i, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        Calendar c = Calendar.getInstance();
        c.set(setYear, setMonth, setDay, setHour, setMinute, 0);
        
        if (c.getTimeInMillis() < System.currentTimeMillis()) {
            c.add(Calendar.DAY_OF_MONTH, 1);
        }

        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                if (am.canScheduleExactAlarms()) {
                    am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, c.getTimeInMillis(), pi);
                } else {
                    am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, c.getTimeInMillis(), pi);
                }
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, c.getTimeInMillis(), pi);
            } else {
                am.setExact(AlarmManager.RTC_WAKEUP, c.getTimeInMillis(), pi);
            }
        } catch (Exception e) {
            am.set(AlarmManager.RTC_WAKEUP, c.getTimeInMillis(), pi);
        }
    }
}
