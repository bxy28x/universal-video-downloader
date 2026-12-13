package com.example.videoindirici

import android.content.Context
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.view.ViewGroup

val BG = Color.parseColor("#0B0F1A")
val CARD = Color.parseColor("#151B2B")
val FIELD = Color.parseColor("#0F1424")
val MUTED = Color.parseColor("#9AA4BF")
val C1 = Color.parseColor("#7C4DFF")
val C2 = Color.parseColor("#00B8D4")
const val M = ViewGroup.LayoutParams.MATCH_PARENT
const val W = ViewGroup.LayoutParams.WRAP_CONTENT

fun Context.dp(v: Int) = (v * resources.displayMetrics.density).toInt()
fun Context.box(color: Int, r: Int) = GradientDrawable().apply { setColor(color); cornerRadius = dp(r).toFloat() }
fun Context.grad(r: Int) = GradientDrawable(GradientDrawable.Orientation.TL_BR, intArrayOf(C1, C2))
    .apply { cornerRadius = dp(r).toFloat() }
