package com.mrorangemist.gearscounter;

import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.MinecraftClient;
import net.minecraft.registry.RegistryKey;
import net.minecraft.world.World;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.channels.FileChannel;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.Locale;

public final class RoundEventDetector {
    private static final int LOG_POLL_TICKS = 20;
    private static final int MAX_LOG_CHUNK = 1_000_000;

    private final Runnable onRoundEnd;
    private final Path logPath;
    private RegistryKey<World> lastDimension;
    private long logOffset;
    private boolean logInitialized;
    private int ticksSinceLogCheck;
    private String pendingLogText = "";

    public RoundEventDetector(Runnable onRoundEnd) {
        this.onRoundEnd = onRoundEnd;
        this.logPath = FabricLoader.getInstance().getGameDir().resolve("logs/latest.log");
    }

    public void tick(MinecraftClient client) {
        if (client.player == null || client.world == null) {
            lastDimension = null;
            return;
        }

        RegistryKey<World> currentDimension = client.world.getRegistryKey();
        if (lastDimension != null && !lastDimension.equals(currentDimension)) {
            onRoundEnd.run();
        }
        lastDimension = currentDimension;

        ticksSinceLogCheck++;
        if (ticksSinceLogCheck >= LOG_POLL_TICKS) {
            ticksSinceLogCheck = 0;
            pollLog();
        }
    }

    private void pollLog() {
        if (!Files.isRegularFile(logPath)) {
            logInitialized = false;
            return;
        }

        try (FileChannel channel = FileChannel.open(logPath, StandardOpenOption.READ)) {
            long size = channel.size();
            if (!logInitialized || size < logOffset) {
                logOffset = size;
                logInitialized = true;
                pendingLogText = "";
                return;
            }
            if (size == logOffset) {
                return;
            }

            long available = size - logOffset;
            if (available > MAX_LOG_CHUNK) {
                logOffset = size;
                pendingLogText = "";
                return;
            }

            ByteBuffer buffer = ByteBuffer.allocate((int) available);
            int read = channel.read(buffer, logOffset);
            if (read <= 0) {
                return;
            }
            logOffset += read;
            buffer.flip();
            String decoded = StandardCharsets.UTF_8.decode(buffer).toString();
            String content = pendingLogText + decoded;
            int lastNewline = content.lastIndexOf('\n');
            if (lastNewline >= 0) {
                pendingLogText = content.substring(lastNewline + 1);
                content = content.substring(0, lastNewline + 1);
            } else {
                pendingLogText = content;
                content = "";
            }

            boolean roundEnded = false;
            for (String line : content.split("\\R")) {
                if (isRoundEndLine(line)) {
                    roundEnded = true;
                    break;
                }
            }
            if (roundEnded) {
                onRoundEnd.run();
            }
        } catch (IOException ignored) {
            logInitialized = false;
        }
    }

    private static boolean isRoundEndLine(String line) {
        String normalized = line.toLowerCase(Locale.ROOT);
        boolean teleport = normalized.contains("teleport") || normalized.contains("телепорт");
        boolean spawn = normalized.contains("spawn") || normalized.contains("спавн");
        return teleport && spawn;
    }
}
