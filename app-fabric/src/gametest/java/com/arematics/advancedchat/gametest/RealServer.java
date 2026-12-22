package com.arematics.advancedchat.gametest;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.net.InetAddress;
import java.net.ServerSocket;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** A Paper server or a Velocity proxy in a process of its own, used through its console. */
class RealServer implements AutoCloseable {

    private static final Logger LOGGER = LoggerFactory.getLogger("advancedchat-servers");
    private static final int MAX_SECONDS = 120;

    private final String name;
    private final Path folder;
    private final int port;
    private final String stopCommand;
    private final List<String> lines = new ArrayList<>();
    private Process process;

    private RealServer(String name, Path folder, String stopCommand) {
        this.name = name;
        this.folder = folder;
        this.port = freePort();
        this.stopCommand = stopCommand;
    }

    /** @param files folder with Paper.jar, see scripts/servers.sh */
    static RealServer paper(String name, Path files, Path folder) {
        if (!Boolean.getBoolean("com.mojang.eula.agree")) {
            throw new AssertionError("Agree to the EULA of Minecraft with -Peula=true, see https://aka.ms/MinecraftEULA");
        }
        RealServer server = new RealServer(name, folder, "stop");
        server.write("server.properties", """
                server-ip=127.0.0.1
                server-port=%d
                online-mode=false
                white-list=false
                level-type=minecraft\\:flat
                generate-structures=false
                view-distance=2
                simulation-distance=2
                spawn-monsters=false
                """.formatted(server.port));
        server.write("bukkit.yml", "settings:\n  allow-end: false\n");
        server.start(
                "-Dcom.mojang.eula.agree=true", "-DbundlerRepoDir=" + files.resolve("repo"),
                "-jar", files.resolve("Paper.jar").toString(), "--nogui"
        );
        return server;
    }

    /** @param files folder with Velocity.jar, see scripts/servers.sh */
    static RealServer velocity(Path files, Path folder, RealServer first, RealServer second) {
        RealServer proxy = new RealServer("velocity", folder, "shutdown");
        proxy.write("velocity.toml", """
                config-version = "2.9"
                bind = "127.0.0.1:%d"
                online-mode = false
                player-info-forwarding-mode = "none"
                [servers]
                first = "%s"
                second = "%s"
                try = ["first"]
                [forced-hosts]
                """.formatted(proxy.port, first.address(), second.address()));
        proxy.start("-jar", files.resolve("Velocity.jar").toString());
        return proxy;
    }

    String address() {
        return "127.0.0.1:" + port;
    }

    void command(String command) {
        try {
            process.outputWriter().write(command + "\n");
            process.outputWriter().flush();
        } catch (IOException exception) {
            throw new UncheckedIOException(name + " is gone", exception);
        }
    }

    /** Also finds lines that are there already. The game stands still meanwhile, so never wait for a player here. */
    void waitFor(String text) {
        long end = System.nanoTime() + TimeUnit.SECONDS.toNanos(MAX_SECONDS);
        synchronized (lines) {
            while (lines.stream().noneMatch(line -> line.contains(text))) {
                long left = TimeUnit.NANOSECONDS.toMillis(end - System.nanoTime());
                if (left <= 0 || !process.isAlive()) throw new AssertionError(name + " never said: " + text);
                waitForLine(Math.min(left, 1000));
            }
        }
    }

    /** Runs a command and waits for a line it writes, earlier ones do not count. */
    void command(String command, String answer) {
        synchronized (lines) {
            lines.clear();
        }
        command(command);
        waitFor(answer);
    }

    boolean hasSaid(String text) {
        synchronized (lines) {
            return lines.stream().anyMatch(line -> line.contains(text));
        }
    }

    /** Replaces the file completely. */
    void write(String file, String content) {
        try {
            Path target = folder.resolve(file);
            Files.createDirectories(target.getParent());
            Files.writeString(target, content);
        } catch (IOException exception) {
            throw new UncheckedIOException(exception);
        }
    }

    static void copy(Path file, Path target) {
        try {
            Files.createDirectories(target.getParent());
            Files.copy(file, target, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException exception) {
            throw new UncheckedIOException(exception);
        }
    }

    @Override
    public void close() {
        try {
            if (process.isAlive()) command(stopCommand);
            if (!process.waitFor(30, TimeUnit.SECONDS)) process.destroyForcibly();
        } catch (UncheckedIOException exception) {
            process.destroyForcibly();
        } catch (InterruptedException exception) {
            process.destroyForcibly();
            Thread.currentThread().interrupt();
        }
    }

    private void start(String... arguments) {
        List<String> command = new ArrayList<>(List.of(
                ProcessHandle.current().info().command().orElseThrow(), "-Xmx1G", "-Djava.awt.headless=true"
        ));
        command.addAll(List.of(arguments));
        try {
            process = new ProcessBuilder(command).directory(folder.toFile()).redirectErrorStream(true).start();
        } catch (IOException exception) {
            throw new UncheckedIOException(exception);
        }
        // A test that is killed must not leave servers behind
        Runtime.getRuntime().addShutdownHook(new Thread(process::destroyForcibly));
        Thread.ofVirtual().start(this::readLines);
    }

    private void readLines() {
        try (BufferedReader output = process.inputReader()) {
            String line;
            while ((line = output.readLine()) != null) {
                LOGGER.info("[{}] {}", name, line);
                synchronized (lines) {
                    lines.add(line);
                    lines.notifyAll();
                }
            }
        } catch (IOException exception) {
            LOGGER.info("[{}] no more output: {}", name, exception.getMessage());
        }
    }

    private void waitForLine(long millis) {
        try {
            lines.wait(millis);
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw new AssertionError(name + " was interrupted", exception);
        }
    }

    private static int freePort() {
        try (ServerSocket socket = new ServerSocket(0, 1, InetAddress.getLoopbackAddress())) {
            return socket.getLocalPort();
        } catch (IOException exception) {
            throw new UncheckedIOException(exception);
        }
    }

}
