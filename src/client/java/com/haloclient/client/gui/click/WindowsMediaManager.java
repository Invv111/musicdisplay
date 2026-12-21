package com.haloclient.client.gui.click;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.client.Minecraft;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Manager for Windows System Media Transport Controls (SMTC).
 * Launches a sidecar .exe (SMTCBridge.exe) compiled from C#,
 * reads JSON status lines from its stdout, and sends commands via stdin.
 * Provides album art, volume, play/pause, next, previous controls
 * for any media player running on Windows.
 */
public final class WindowsMediaManager {

    private static final WindowsMediaManager INSTANCE = new WindowsMediaManager();
    private static final ExecutorService EXECUTOR = Executors.newSingleThreadExecutor(runnable -> {
        Thread thread = new Thread(runnable, "Halo Windows Media Reader");
        thread.setDaemon(true);
        return thread;
    });

    private volatile SpotifyManager.MediaStatus currentStatus = SpotifyManager.MediaStatus.EMPTY;
    private volatile boolean running = false;
    private volatile boolean bridgeReady = false;
    private Process bridgeProcess;
    private OutputStream bridgeStdin;
    private Path bridgeExePath;

    private WindowsMediaManager() {
    }

    public static WindowsMediaManager getInstance() {
        return INSTANCE;
    }

    public static SpotifyManager.MediaStatus getStatus() {
        return INSTANCE.currentStatus;
    }

    public static boolean isConfigured() {
        return INSTANCE.bridgeReady;
    }

    private static final boolean IS_WINDOWS =
            System.getProperty("os.name", "").toLowerCase(java.util.Locale.ROOT).contains("win");
    private static final int MAX_FAILED_STARTS = 5;
    private Thread shutdownHook;

    /**
     * Extract the sidecar exe from the mod resources to the config directory,
     * then launch the process and begin reading status lines.
     * Only does anything on Windows; the bridge is a Windows program.
     */
    public void start() {
        if (!IS_WINDOWS || running) return;
        running = true;
        EXECUTOR.execute(this::runBridgeLoop);
    }

    public void stop() {
        running = false;
        bridgeReady = false;
        currentStatus = SpotifyManager.MediaStatus.EMPTY;
        Process p = bridgeProcess;
        bridgeProcess = null;
        if (p != null) {
            try {
                p.destroyForcibly();
            } catch (Exception ignored) {
            }
        }
    }

    /** Starts or stops the bridge to match the selected music source. */
    public void syncWithSource(MusicDisplayOverlay.MusicSource source) {
        if (source == MusicDisplayOverlay.MusicSource.WINDOWS) {
            start();
        } else {
            stop();
        }
    }

    private void runBridgeLoop() {
        int failures = 0;
        while (running) {
            long startedAt = System.currentTimeMillis();
            try {
                extractBridge();
                launchBridge();
            } catch (Exception e) {
                System.err.println("[Halo/WindowsMedia] Bridge error: " + e.getMessage());
            } finally {
                bridgeReady = false;
            }
            if (!running) break;
            // A run that lasted a while was a real session; only count quick failures
            failures = System.currentTimeMillis() - startedAt > 30_000L ? 0 : failures + 1;
            if (failures >= MAX_FAILED_STARTS) {
                System.err.println("[Halo/WindowsMedia] Bridge keeps failing, giving up until the source is selected again.");
                running = false;
                break;
            }
            try {
                Thread.sleep(2000L * failures);
            } catch (InterruptedException e) {
                break;
            }
            System.out.println("[Halo/WindowsMedia] Restarting bridge...");
        }
    }

    private void extractBridge() throws IOException {
        File configDir = new File(Minecraft.getInstance().gameDirectory, "config");
        if (!configDir.exists()) {
            configDir.mkdirs();
        }
        bridgeExePath = new File(configDir, "SMTCBridge.exe").toPath();

        // A bridge left over from a crashed game session keeps the file locked; end it first
        killStaleBridges();

        // Always extract fresh on startup to ensure latest version
        try (InputStream is = WindowsMediaManager.class.getClassLoader()
                .getResourceAsStream("assets/halo/SMTCBridge.exe")) {
            if (is == null) {
                throw new IOException("SMTCBridge.exe not found in mod resources");
            }
            Files.copy(is, bridgeExePath, StandardCopyOption.REPLACE_EXISTING);
            System.out.println("[Halo/WindowsMedia] Extracted SMTCBridge.exe to " + bridgeExePath);
        } catch (IOException e) {
            if (!Files.isRegularFile(bridgeExePath)) throw e;
            System.err.println("[Halo/WindowsMedia] Could not refresh SMTCBridge.exe (" + e.getMessage() + "), using the existing copy.");
        }
    }

    /** Ends bridge processes started from our exe path that are not ours (left behind by a crash). */
    private void killStaleBridges() {
        Path exe = bridgeExePath.toAbsolutePath().normalize();
        Process own = bridgeProcess;
        ProcessHandle.allProcesses()
                .filter(ph -> own == null || ph.pid() != own.pid())
                .filter(ph -> ph.info().command()
                        .map(c -> {
                            try {
                                return Path.of(c).toAbsolutePath().normalize().equals(exe);
                            } catch (Exception ex) {
                                return false;
                            }
                        })
                        .orElse(false))
                .forEach(ph -> {
                    System.out.println("[Halo/WindowsMedia] Ending leftover bridge process (PID " + ph.pid() + ")");
                    ph.destroyForcibly();
                    try {
                        ph.onExit().get(2, java.util.concurrent.TimeUnit.SECONDS);
                    } catch (Exception ignored) {
                    }
                });
    }

    private void launchBridge() throws IOException {
        String artworkPath = new File(Minecraft.getInstance().gameDirectory, "config/windows-media-art.png").getAbsolutePath();
        ProcessBuilder pb = new ProcessBuilder(bridgeExePath.toString(), artworkPath);
        pb.redirectErrorStream(false);
        Process process = pb.start();
        bridgeProcess = process;
        bridgeStdin = process.getOutputStream();
        bridgeReady = true;
        if (shutdownHook == null) {
            // The bridge does not exit on its own when the game dies, so end it with the JVM
            shutdownHook = new Thread(() -> {
                Process p = bridgeProcess;
                if (p != null) p.destroyForcibly();
            }, "Halo Windows Media Shutdown");
            Runtime.getRuntime().addShutdownHook(shutdownHook);
        }

        System.out.println("[Halo/WindowsMedia] Bridge process started (PID " + process.pid() + ")");

        // Read stderr in a separate thread for diagnostics
        Thread stderrThread = new Thread(() -> {
            try (BufferedReader err = new BufferedReader(
                    new InputStreamReader(process.getErrorStream(), StandardCharsets.UTF_8))) {
                String line;
                while ((line = err.readLine()) != null) {
                    System.err.println("[SMTCBridge/err] " + line);
                }
            } catch (Exception ignored) {
            }
        }, "Halo Windows Media Stderr");
        stderrThread.setDaemon(true);
        stderrThread.start();

        // Read stdout JSON lines
        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(process.getInputStream(), StandardCharsets.UTF_8))) {
            String line;
            while (running && (line = reader.readLine()) != null) {
                try {
                    parseStatusLine(line);
                } catch (Exception e) {
                    System.err.println("[Halo/WindowsMedia] Failed to parse status line: " + e.getMessage());
                }
            }
        } finally {
            if (bridgeProcess == process) {
                process.destroyForcibly();
                bridgeProcess = null;
            }
        }
    }

    private void parseStatusLine(String json) {
        JsonObject obj = JsonParser.parseString(json).getAsJsonObject();
        String title = obj.has("Title") && !obj.get("Title").isJsonNull() ? obj.get("Title").getAsString() : "";
        String artist = obj.has("Artist") && !obj.get("Artist").isJsonNull() ? obj.get("Artist").getAsString() : "";
        boolean isPlaying = obj.has("IsPlaying") && obj.get("IsPlaying").getAsBoolean();
        double positionSeconds = obj.has("PositionSeconds") ? obj.get("PositionSeconds").getAsDouble() : 0.0;
        double durationSeconds = obj.has("DurationSeconds") ? obj.get("DurationSeconds").getAsDouble() : 0.0;
        int volumePercent = obj.has("VolumePercent") ? obj.get("VolumePercent").getAsInt() : 100;
        String artworkPath = obj.has("ArtworkPath") && !obj.get("ArtworkPath").isJsonNull() ? obj.get("ArtworkPath").getAsString() : "";


        currentStatus = new SpotifyManager.MediaStatus(
                title, artist, positionSeconds, durationSeconds,
                artworkPath, title + "|" + artist, // trackId
                isPlaying, false, volumePercent, false, "off"
        );
    }

    // --- Control methods (send commands to bridge stdin) ---

    private void sendCommand(String command) {
        if (!bridgeReady || bridgeStdin == null) return;
        try {
            bridgeStdin.write((command + "\n").getBytes(StandardCharsets.UTF_8));
            bridgeStdin.flush();
        } catch (Exception e) {
            System.err.println("[Halo/WindowsMedia] Failed to send command '" + command + "': " + e.getMessage());
        }
    }

    public void togglePlayPause() {
        sendCommand("playpause");
        // Optimistically toggle local state for responsive UI
        if (currentStatus != SpotifyManager.MediaStatus.EMPTY) {
            currentStatus = new SpotifyManager.MediaStatus(
                    currentStatus.title(), currentStatus.artist(),
                    currentStatus.positionSeconds(), currentStatus.durationSeconds(),
                    currentStatus.artworkPath(), currentStatus.trackId(),
                    !currentStatus.isPlaying(), currentStatus.shuffleState(),
                    currentStatus.volumePercent(), currentStatus.liked(),
                    currentStatus.repeatState()
            );
        }
    }

    public void next() {
        sendCommand("next");
    }

    public void previous() {
        sendCommand("previous");
    }

    private long lastVolumeCmd = 0L;

    public void setVolume(int percent) {
        // Immediately update local status for fluid rendering
        if (currentStatus != SpotifyManager.MediaStatus.EMPTY) {
            currentStatus = new SpotifyManager.MediaStatus(
                    currentStatus.title(), currentStatus.artist(),
                    currentStatus.positionSeconds(), currentStatus.durationSeconds(),
                    currentStatus.artworkPath(), currentStatus.trackId(),
                    currentStatus.isPlaying(), currentStatus.shuffleState(),
                    percent, currentStatus.liked(),
                    currentStatus.repeatState()
            );
        }
        // Throttle: max once per 100ms
        long now = System.currentTimeMillis();
        if (now - lastVolumeCmd > 100L) {
            lastVolumeCmd = now;
            sendCommand("volume " + Math.max(0, Math.min(100, percent)));
        }
    }

    // Unsupported on Windows SMTC – no-ops
    public void toggleLike() { }
    public void toggleShuffle(boolean state) { }
    public void toggleRepeat() { }
}
