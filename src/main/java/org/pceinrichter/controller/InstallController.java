package org.pceinrichter.controller;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;
import org.pceinrichter.model.AppEntry;

public class InstallController {

    // winget exit code for "already installed"
    private static final int ALREADY_INSTALLED = 0x8A150061;

    private final Consumer<String> log;

    public InstallController(Consumer<String> log) {
        this.log = log;
    }

    /** Checks that winget exists on this PC. */
    public boolean isWingetAvailable() {
        try {
            Process p = new ProcessBuilder("winget", "--version")
                    .redirectErrorStream(true).start();
            p.getInputStream().readAllBytes();
            return p.waitFor(20, TimeUnit.SECONDS) && p.exitValue() == 0;
        } catch (Exception e) {
            return false;
        }
    }

    public Map<String, Boolean> installAll(List<AppEntry> apps) {
        Map<String, Boolean> results = new LinkedHashMap<>();
        for (AppEntry app : apps) results.put(app.name(), installApp(app));
        return results;
    }

    public boolean installApp(AppEntry app) {
        List<String> cmd = new ArrayList<>(List.of(
                "winget", "install",
                "--id", app.wingetId(),
                "--exact",
                "--silent",
                "--accept-package-agreements",
                "--accept-source-agreements",
                "--disable-interactivity"
        ));
        if (app.extraArgs() != null) cmd.addAll(app.extraArgs());

        log.accept("Installing " + app.name() + " ...");

        try {
            Process p = new ProcessBuilder(cmd).redirectErrorStream(true).start();

            try (BufferedReader r = new BufferedReader(
                    new InputStreamReader(p.getInputStream(), StandardCharsets.UTF_8))) {
                String line;
                while ((line = r.readLine()) != null) {
                    String t = line.strip();
                    // skip empty lines and the spinner characters (- \ | /)
                    if (t.length() > 1) log.accept(t);
                }
            }

            if (!p.waitFor(15, TimeUnit.MINUTES)) {
                p.destroyForcibly();
                log.accept(app.name() + ": timeout");
                return false;
            }

            int exit = p.exitValue();
            if (exit == 0) {
                log.accept(app.name() + " installed.");
                return true;
            }
            if (exit == ALREADY_INSTALLED) {
                log.accept(app.name() + " is already installed.");
                return true;
            }
            log.accept(app.name() + " failed, exit code " + exit);
            return false;

        } catch (IOException | InterruptedException e) {
            log.accept(app.name() + ": " + e.getMessage());
            return false;
        }
    }
}