package com.winlator.cmod.session;

import android.os.Handler;
import android.os.HandlerThread;
import android.os.SystemClock;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileReader;
import java.util.Locale;
import java.util.function.DoubleSupplier;

public final class SessionPerfMonitor {
    private static final long INTERVAL_MS = 5000L;
    private static final long DURATION_MS = 10L * 60L * 1000L;

    private static final Object LOCK = new Object();
    private static HandlerThread thread;
    private static Handler handler;
    private static long startElapsedMs;
    private static DoubleSupplier fpsSupplier = () -> -1d;
    private static long[] lastCpuTotal;
    private static long[] lastCpuIdle;

    private SessionPerfMonitor() {}

    public static void setFpsSupplier(DoubleSupplier supplier) {
        synchronized (LOCK) {
            fpsSupplier = supplier != null ? supplier : () -> -1d;
        }
    }

    public static void start() {
        synchronized (LOCK) {
            stopLocked();
            if (SessionLogger.currentDirectory() == null) return;
            startElapsedMs = SystemClock.elapsedRealtime();
            lastCpuTotal = null;
            lastCpuIdle = null;
            thread = new HandlerThread("SessionPerfMonitor");
            thread.start();
            handler = new Handler(thread.getLooper());
            handler.post(SessionPerfMonitor::tick);
        }
    }

    public static void stop() {
        synchronized (LOCK) {
            stopLocked();
        }
    }

    private static void stopLocked() {
        if (handler != null) handler.removeCallbacksAndMessages(null);
        if (thread != null) {
            thread.quitSafely();
            thread = null;
        }
        handler = null;
        fpsSupplier = () -> -1d;
    }

    private static void tick() {
        long now = SystemClock.elapsedRealtime();
        long elapsed = now - startElapsedMs;
        String line = sample(elapsed);
        SessionLogger.onLine(line, false);

        if (elapsed >= DURATION_MS) {
            SessionLogger.onLine("[perf] monitor finished after 10 min", false);
            stop();
            return;
        }
        Handler h;
        synchronized (LOCK) { h = handler; }
        if (h != null) h.postDelayed(SessionPerfMonitor::tick, INTERVAL_MS);
    }

    private static String sample(long elapsedMs) {
        DoubleSupplier supplier;
        synchronized (LOCK) { supplier = fpsSupplier; }
        double fps = -1d;
        try { fps = supplier.getAsDouble(); } catch (Throwable ignored) {}

        String cpu = cpuUsage();
        String cpuFreq = cpuFreqs();
        String gpu = gpuInfo();
        String temp = thermal();

        String fpsText = fps >= 0 ? String.format(Locale.US, "%.1f", fps) : "n/a";
        return "[perf +" + (elapsedMs / 1000) + "s] fps=" + fpsText
                + " cpu=" + cpu
                + " cpu_freq=" + cpuFreq
                + " gpu=" + gpu
                + " temp=" + temp;
    }

    private static String cpuUsage() {
        try (BufferedReader br = new BufferedReader(new FileReader("/proc/stat"))) {
            String line;
            java.util.ArrayList<long[]> totals = new java.util.ArrayList<>();
            java.util.ArrayList<long[]> idles = new java.util.ArrayList<>();
            java.util.ArrayList<Integer> cores = new java.util.ArrayList<>();
            while ((line = br.readLine()) != null) {
                if (!line.startsWith("cpu")) break;
                if (line.startsWith("cpu ")) continue;
                String[] p = line.trim().split("\\s+");
                if (p.length < 8) continue;
                int core;
                try { core = Integer.parseInt(p[0].substring(3)); } catch (Throwable e) { continue; }
                long user = parseLong(p, 1); long nice = parseLong(p, 2); long system = parseLong(p, 3);
                long idle = parseLong(p, 4); long iowait = parseLong(p, 5); long irq = parseLong(p, 6);
                long softirq = parseLong(p, 7); long steal = parseLong(p, 8);
                long total = user + nice + system + idle + iowait + irq + softirq + steal;
                long idleAll = idle + iowait;
                cores.add(core);
                totals.add(new long[] { total });
                idles.add(new long[] { idleAll });
            }
            if (cores.isEmpty()) return "n/a";
            long[] prevTotal;
            long[] prevIdle;
            synchronized (LOCK) { prevTotal = lastCpuTotal; prevIdle = lastCpuIdle; }
            StringBuilder sb = new StringBuilder();
            long[] curTotal = new long[cores.size()];
            long[] curIdle = new long[cores.size()];
            for (int i = 0; i < cores.size(); i++) {
                curTotal[i] = totals.get(i)[0];
                curIdle[i] = idles.get(i)[0];
                if (i > 0) sb.append(' ');
                sb.append(cores.get(i)).append(':');
                if (prevTotal == null || i >= prevTotal.length) {
                    sb.append("n/a");
                } else {
                    long dt = curTotal[i] - prevTotal[i];
                    long di = curIdle[i] - prevIdle[i];
                    if (dt <= 0) sb.append("n/a");
                    else sb.append(Math.max(0, Math.min(100, Math.round((dt - di) * 100f / dt)))).append('%');
                }
            }
            synchronized (LOCK) { lastCpuTotal = curTotal; lastCpuIdle = curIdle; }
            return sb.toString();
        } catch (Throwable ignored) {
            return "n/a";
        }
    }

    private static long parseLong(String[] p, int idx) {
        if (idx >= p.length) return 0;
        try { return Long.parseLong(p[idx]); } catch (Throwable e) { return 0; }
    }

    private static String cpuFreqs() {
        StringBuilder sb = new StringBuilder();
        for (int cpu = 0; cpu < 16; cpu++) {
            String f = readFirstLine("/sys/devices/system/cpu/cpu" + cpu + "/cpufreq/scaling_cur_freq");
            if (f == null) {
                if (cpu == 0) continue;
                break;
            }
            if (sb.length() > 0) sb.append(' ');
            sb.append(cpu).append(':').append(formatKhz(f));
        }
        return sb.length() == 0 ? "n/a" : sb.toString();
    }

    private static String formatKhz(String khz) {
        try {
            long v = Long.parseLong(khz.trim());
            if (v > 100000) return String.format(Locale.US, "%.2fGHz", v / 1000000f);
            return String.format(Locale.US, "%.0fMHz", v / 1000f);
        } catch (Throwable e) {
            return khz.trim();
        }
    }

    private static String gpuInfo() {
        String freq = readFirstLine("/sys/class/kgsl/kgsl-3d0/gpuclk");
        if (freq == null) freq = readFirstLine("/sys/class/kgsl/kgsl-3d0/devfreq/cur_freq");
        if (freq == null) freq = readFirstLine("/sys/class/devfreq/5000000.qcom,kgsl-3d0/cur_freq");
        if (freq == null) freq = readFirstLine("/sys/class/devfreq/3d00000.qcom,kgsl-3d0/cur_freq");
        String busy = readFirstLine("/sys/class/kgsl/kgsl-3d0/gpu_busy_percentage");
        if (busy == null) busy = readFirstLine("/sys/class/kgsl/kgsl-3d0/gpubusy");
        String fText = freq != null ? formatHz(freq) : "n/a";
        String bText = busy != null ? busy.trim().replace('%',' ') + "%" : "n/a";
        if (busy != null && busy.contains(" ")) {
            String[] p = busy.trim().split("\\s+");
            if (p.length == 2) {
                try {
                    long b = Long.parseLong(p[0]); long t = Long.parseLong(p[1]);
                    bText = t > 0 ? Math.round(b * 100f / t) + "%" : "n/a";
                } catch (Throwable ignored) {}
            }
        }
        return "freq=" + fText + " load=" + bText;
    }

    private static String formatHz(String raw) {
        try {
            long v = Long.parseLong(raw.trim());
            if (v > 100000000L) return String.format(Locale.US, "%.0fMHz", v / 1000000f);
            if (v > 100000L) return String.format(Locale.US, "%.0fMHz", v / 1000f);
            return v + "kHz";
        } catch (Throwable e) {
            return raw.trim();
        }
    }

    private static String thermal() {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < 80; i++) {
            String type = readFirstLine("/sys/class/thermal/thermal_zone" + i + "/type");
            if (type == null) {
                if (i > 20 && sb.length() > 0) break;
                continue;
            }
            String t = type.trim().toLowerCase(Locale.US);
            if (!(t.contains("cpu") || t.contains("gpu") || t.contains("soc") || t.contains("skin") || t.contains("ddr") || t.contains("gpuss"))) continue;
            String temp = readFirstLine("/sys/class/thermal/thermal_zone" + i + "/temp");
            if (temp == null) continue;
            String c = formatTemp(temp);
            if (c == null) continue;
            if (sb.length() > 0) sb.append(' ');
            sb.append(type.trim()).append('=').append(c);
            if (sb.length() > 180) { sb.append(" ..."); break; }
        }
        return sb.length() == 0 ? "n/a" : sb.toString();
    }

    private static String formatTemp(String raw) {
        try {
            float v = Float.parseFloat(raw.trim());
            if (v > 1000) v = v / 1000f;
            if (v > 200 || v < -20) return null;
            return String.format(Locale.US, "%.1fC", v);
        } catch (Throwable e) {
            return null;
        }
    }

    private static String readFirstLine(String path) {
        try (BufferedReader br = new BufferedReader(new FileReader(path))) {
            return br.readLine();
        } catch (Throwable ignored) {
            return null;
        }
    }
}
