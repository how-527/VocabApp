package com.vocab.app

import android.content.Context
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.LayoutInflater
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

class WeekPagerAdapter(
    private val context: Context,
    private val centerPosition: Int
) : RecyclerView.Adapter<WeekPagerAdapter.VH>() {

    private val dayKeyFormat = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
    private val weekdayLabels = arrayOf("日", "一", "二", "三", "四", "五", "六")
    private val todayKey = dayKeyFormat.format(Date())

    class VH(val container: LinearLayout) : RecyclerView.ViewHolder(container)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_week_row, parent, false) as LinearLayout
        return VH(view)
    }

    override fun getItemCount(): Int = centerPosition * 2 + 1

    override fun onBindViewHolder(holder: VH, position: Int) {
        holder.container.removeAllViews()

        val weekOffset = position - centerPosition
        val cal = Calendar.getInstance()
        cal.add(Calendar.WEEK_OF_YEAR, weekOffset)
        cal.set(Calendar.DAY_OF_WEEK, Calendar.SUNDAY)

        for (i in 0 until 7) {
            val dayCal = cal.clone() as Calendar
            dayCal.add(Calendar.DAY_OF_MONTH, i)
            val dateKey = dayKeyFormat.format(dayCal.time)
            val dayOfMonth = dayCal.get(Calendar.DAY_OF_MONTH)
            val isToday = dateKey == todayKey
            val checked = CheckInStore.isChecked(context, dateKey)

            val cell = LinearLayout(context)
            cell.orientation = LinearLayout.VERTICAL
            cell.gravity = Gravity.CENTER
            cell.layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, 1f)

            val tvWeekday = TextView(context)
            tvWeekday.text = weekdayLabels[i]
            tvWeekday.textSize = 11f
            tvWeekday.gravity = Gravity.CENTER
            tvWeekday.setTextColor(context.getColor(R.color.gray_medium))

            val tvDay = TextView(context)
            tvDay.text = dayOfMonth.toString()
            tvDay.textSize = 14f
            tvDay.gravity = Gravity.CENTER
            val size = (34 * context.resources.displayMetrics.density).toInt()
            val dayParams = LinearLayout.LayoutParams(size, size)
            dayParams.topMargin = (4 * context.resources.displayMetrics.density).toInt()
            tvDay.layoutParams = dayParams

            val circle = GradientDrawable()
            circle.shape = GradientDrawable.OVAL
            when {
                checked -> {
                    circle.setColor(context.getColor(R.color.black))
                    tvDay.setTextColor(context.getColor(R.color.white))
                }
                isToday -> {
                    circle.setColor(context.getColor(R.color.gray_light))
                    tvDay.setTextColor(context.getColor(R.color.black))
                }
                else -> {
                    circle.setColor(context.getColor(R.color.white))
                    tvDay.setTextColor(context.getColor(R.color.black))
                }
            }
            tvDay.background = circle

            // Check-in is now automatic (entering flashcard/quiz screens) — no manual tap toggle.

            cell.addView(tvWeekday)
            cell.addView(tvDay)
            holder.container.addView(cell)
        }
    }
}
