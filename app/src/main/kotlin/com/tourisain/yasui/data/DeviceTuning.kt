package com.tourisain.yasui.data

import android.app.ActivityManager
import android.content.Context

object DeviceTuning {
    fun cores(): Int = Runtime.getRuntime().availableProcessors().coerceIn(1, 8)

    fun totalRamMb(context: Context): Long {
        val info = ActivityManager.MemoryInfo()
        val manager = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        manager.getMemoryInfo(info)
        return info.totalMem / (1024L * 1024L)
    }

    fun sevenZipThreads(context: Context, level: CompressionLevel): Int {
        val cores = cores()
        val ram = totalRamMb(context)
        val cap = when {
            ram < 3_500 -> 2
            ram < 6_000 -> 4
            else -> 8
        }
        return when (level) {
            CompressionLevel.MAX -> minOf(cores, cap, 4)
            else -> minOf(cores, cap, 6)
        }.coerceAtLeast(1)
    }

    fun sevenZipDictionary(context: Context, level: CompressionLevel): String = when (level) {
        CompressionLevel.FAST -> "8m"
        CompressionLevel.BALANCED -> "16m"
        CompressionLevel.MAX -> if (totalRamMb(context) < 6_000) "32m" else "64m"
    }

    fun xzThreads(context: Context, level: CompressionLevel): Int {
        val cores = cores()
        val ram = totalRamMb(context)
        return when {
            ram < 3_500 -> 1
            level == CompressionLevel.MAX -> minOf(cores, 2)
            else -> minOf(cores, 4)
        }.coerceAtLeast(1)
    }

    fun zstdThreads(context: Context): Int {
        val ram = totalRamMb(context)
        return when {
            ram < 3_000 -> 1
            ram < 6_000 -> 2
            else -> minOf(cores(), 4).coerceAtLeast(1)
        }
    }
}
