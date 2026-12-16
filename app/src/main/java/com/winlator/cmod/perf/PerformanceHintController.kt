package com.winlator.cmod.perf

import android.content.Context
import android.os.Build
import android.os.PerformanceHintManager
import android.os.Process
import java.io.File
import java.util.concurrent.Executors
import java.util.concurrent.ScheduledFuture
import java.util.concurrent.TimeUnit

object PerformanceHintController {
    private const val TARGET_NS = 16_666_666L
    private val io = Executors.newSingleThreadScheduledExecutor { r ->
        Thread(r, "PerfHint").apply { isDaemon = true }
    }
    @Volatile private var session: PerformanceHintManager.Session? = null
    @Volatile private var future: ScheduledFuture<*>? = null
    @Volatile private var rootPid: Int = -1

    @JvmStatic
    fun start(context: Context, pid: Int) {
        stop()
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return
        rootPid = pid
        try {
            val mgr = context.applicationContext.getSystemService(PerformanceHintManager::class.java) ?: return
            future = io.scheduleWithFixedDelay({
                try { refresh(mgr) } catch (_: Throwable) {}
            }, 0, 5, TimeUnit.SECONDS)
        } catch (_: Throwable) {}
    }

    @JvmStatic
    fun refreshNow(context: Context, pid: Int) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return
        if (pid > 0) rootPid = pid
        try {
            val mgr = context.applicationContext.getSystemService(PerformanceHintManager::class.java) ?: return
            refresh(mgr)
        } catch (_: Throwable) {}
    }

    @JvmStatic
    fun stop() {
        future?.cancel(false)
        future = null
        rootPid = -1
        try { session?.close() } catch (_: Throwable) {}
        session = null
    }

    private fun refresh(mgr: PerformanceHintManager) {
        val tids = collectTids()
        if (tids.isEmpty()) return
        val current = session
        if (current != null) {
            try {
                current.updateTargetWorkDuration(TARGET_NS)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                    current.setThreads(tids)
                }
                return
            } catch (_: Throwable) {
                try { current.close() } catch (_: Throwable) {}
                session = null
            }
        }
        try {
            session = mgr.createHintSession(tids, TARGET_NS)
        } catch (_: Throwable) {}
    }

    private fun collectTids(): IntArray {
        val out = LinkedHashSet<Int>()
        val myPid = Process.myPid()
        addTasks(myPid, out)
        val pid = rootPid
        if (pid > 0) {
            addTasks(pid, out)
            val uid = Process.myUid()
            File("/proc").list()?.forEach { name ->
                val p = name.toIntOrNull() ?: return@forEach
                if (p == myPid || p == pid) return@forEach
                try {
                    if (android.system.Os.stat("/proc/$p").st_uid != uid) return@forEach
                    val ppid = readPpid(p)
                    if (ppid == pid || out.contains(ppid)) addTasks(p, out)
                } catch (_: Throwable) {}
            }
        }
        return out.take(64).toIntArray()
    }

    private fun addTasks(pid: Int, out: MutableSet<Int>) {
        try {
            File("/proc/$pid/task").list()?.forEach { t -> t.toIntOrNull()?.let { out.add(it) } }
        } catch (_: Throwable) {}
    }

    private fun readPpid(pid: Int): Int {
        return try {
            val stat = File("/proc/$pid/stat").readText()
            val parts = stat.substringAfter(") ").trim().split(' ')
            parts.getOrNull(1)?.toIntOrNull() ?: -1
        } catch (_: Throwable) { -1 }
    }
}
