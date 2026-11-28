
package com.vocab.app

import android.app.AlertDialog
import android.app.DatePickerDialog
import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.Switch
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

class SettingsActivity : AppCompatActivity() {

    private var selectedDateMillis: Long = 0L
    private val dateFormat =
        SimpleDateFormat("yyyy/MM/dd", Locale.getDefault())

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_settings)

        val btnTheme: Button = findViewById(R.id.btnTheme)
        val btnVersion: Button = findViewById(R.id.btnVersion)
        val btnResetProgress: Button =
            findViewById(R.id.btnResetProgress)
        val btnClearAllWords: Button =
            findViewById(R.id.btnClearAllWords)

        val switchCountdown: Switch =
            findViewById(R.id.switchCountdown)
        val etCountdownName: EditText =
            findViewById(R.id.etCountdownName)
        val btnPickDate: Button =
            findViewById(R.id.btnPickDate)
        val tvSelectedDate: TextView =
            findViewById(R.id.tvSelectedDate)
        val btnSaveCountdown: Button =
            findViewById(R.id.btnSaveCountdown)

        val switchTimer: Switch =
            findViewById(R.id.switchTimer)
        val etTimerSeconds: EditText =
            findViewById(R.id.etTimerSeconds)
        val btnSaveTimer: Button =
            findViewById(R.id.btnSaveTimer)

        updateThemeButton(btnTheme)

        btnTheme.setOnClickListener {
            showThemeDialog(btnTheme)
        }

        btnVersion.setOnClickListener {
            startActivity(
                Intent(this, VersionActivity::class.java)
            )
        }

        btnResetProgress.setOnClickListener {
            AlertDialog.Builder(this)
                .setTitle("重置單字學習進度")
                .setMessage(
                    "所有單字都會變回「新字」狀態，" +
                    "但不會刪除單字本身，確定嗎？"
                )
                .setPositiveButton("重置") { _, _ ->
                    val words = WordStore.loadWords(this)
                    words.forEach { it.status = 0 }
                    WordStore.saveWords(this, words)

                    Toast.makeText(
                        this,
                        "已重置學習進度",
                        Toast.LENGTH_SHORT
                    ).show()
                }
                .setNegativeButton("取消", null)
                .show()
        }

        btnClearAllWords.setOnClickListener {
            AlertDialog.Builder(this)
                .setTitle("清空所有單字")
                .setMessage(
                    "這會刪除目前所有單字，且無法復原，確定嗎？"
                )
                .setPositiveButton("清空") { _, _ ->
                    WordStore.saveWords(this, emptyList())

                    Toast.makeText(
                        this,
                        "已清空所有單字",
                        Toast.LENGTH_SHORT
                    ).show()
                }
                .setNegativeButton("取消", null)
                .show()
        }

        switchCountdown.isChecked =
            CountdownStore.isEnabled(this)

        etCountdownName.setText(
            CountdownStore.getName(this)
        )

        selectedDateMillis =
            CountdownStore.getTargetDate(this)

        updateSelectedDateText(tvSelectedDate)

        btnPickDate.setOnClickListener {
            val cal = Calendar.getInstance()

            if (selectedDateMillis > 0L) {
                cal.timeInMillis = selectedDateMillis
            }

            val dialog = DatePickerDialog(
                this,
                R.style.DatePickerTheme,
                { _, year, month, dayOfMonth ->
                    val picked = Calendar.getInstance()

                    picked.set(
                        year,
                        month,
                        dayOfMonth,
                        0,
                        0,
                        0
                    )

                    picked.set(
                        Calendar.MILLISECOND,
                        0
                    )

                    selectedDateMillis =
                        picked.timeInMillis

                    updateSelectedDateText(tvSelectedDate)
                },
                cal.get(Calendar.YEAR),
                cal.get(Calendar.MONTH),
                cal.get(Calendar.DAY_OF_MONTH)
            )

            dialog.show()

            dialog.getButton(
                DatePickerDialog.BUTTON_POSITIVE
            )?.setTextColor(getColor(R.color.black))

            dialog.getButton(
                DatePickerDialog.BUTTON_NEGATIVE
            )?.setTextColor(getColor(R.color.black))
        }

        btnSaveCountdown.setOnClickListener {
            val name =
                etCountdownName.text.toString().trim()

            if (switchCountdown.isChecked) {
                if (name.isEmpty()) {
                    Toast.makeText(
                        this,
                        "請輸入事件名稱",
                        Toast.LENGTH_SHORT
                    ).show()
                    return@setOnClickListener
                }

                if (selectedDateMillis <= 0L) {
                    Toast.makeText(
                        this,
                        "請選擇目標日期",
                        Toast.LENGTH_SHORT
                    ).show()
                    return@setOnClickListener
                }
            }

            CountdownStore.setEnabled(
                this,
                switchCountdown.isChecked
            )

            CountdownStore.setName(this, name)

            CountdownStore.setTargetDate(
                this,
                selectedDateMillis
            )

            Toast.makeText(
                this,
                "已儲存倒數日設定",
                Toast.LENGTH_SHORT
            ).show()
        }

        switchTimer.isChecked =
            TimerStore.isEnabled(this)

        etTimerSeconds.setText(
            TimerStore.getSeconds(this).toString()
        )

        btnSaveTimer.setOnClickListener {
            val seconds =
                etTimerSeconds.text.toString()
                    .trim()
                    .toIntOrNull()

            if (
                seconds == null ||
                seconds < TimerStore.MIN_SECONDS ||
                seconds > TimerStore.MAX_SECONDS
            ) {
                Toast.makeText(
                    this,
                    "請輸入 ${TimerStore.MIN_SECONDS} 到 " +
                    "${TimerStore.MAX_SECONDS} 之間的秒數",
                    Toast.LENGTH_SHORT
                ).show()

                return@setOnClickListener
            }

            TimerStore.setEnabled(
                this,
                switchTimer.isChecked
            )

            TimerStore.setSeconds(this, seconds)

            Toast.makeText(
                this,
                "已儲存計時設定",
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    private fun showThemeDialog(button: Button) {
        val options = arrayOf(
            "Follow system",
            "Dark（OLED 純黑）",
            "Light"
        )

        val currentMode = ThemeManager.getMode(this)

        AlertDialog.Builder(this)
            .setTitle("外觀")
            .setSingleChoiceItems(
                options,
                currentMode
            ) { dialog, which ->

                dialog.dismiss()

                ThemeManager.setMode(this, which)
            }
            .setNegativeButton("取消", null)
            .show()
    }

    private fun updateThemeButton(button: Button) {
        button.text =
            "外觀：${ThemeManager.getModeName(
                ThemeManager.getMode(this)
            )}  ›"
    }

    private fun updateSelectedDateText(
        tvSelectedDate: TextView
    ) {
        tvSelectedDate.text =
            if (selectedDateMillis > 0L) {
                "目標日期：${
                    dateFormat.format(Date(selectedDateMillis))
                }"
            } else {
                "尚未選擇日期"
            }
    }
}
