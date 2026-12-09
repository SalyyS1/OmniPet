package io.github.salyvn.omnipet.paper.update;

import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.atomic.AtomicReference;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.plugin.java.JavaPlugin;

import io.github.salyvn.omnipet.paper.config.UpdateCheckerConfig;
import io.github.salyvn.omnipet.paper.text.MessageKey;
import io.github.salyvn.omnipet.paper.text.Messages;

/**
 * Non-blocking Modrinth and SpigotMC update checker.
 */
public final class UpdateChecker implements Listener {
    private static final Duration REQUEST_TIMEOUT = Duration.ofSeconds(5);
    private static final Pattern VERSION_NUMBER = Pattern.compile("\"version_number\"\\s*:\\s*\"([^\"]+)\"");
    private static final String ADMIN_NOTICE_PERMISSION = "omnipet.admin.reload";

    private final JavaPlugin plugin;
    private final String currentVersion;
    private final HttpClient client;
    private final AtomicReference<UpdateCheckerConfig> config;
    private final AtomicReference<CheckState> state;

    public UpdateChecker(JavaPlugin plugin, UpdateCheckerConfig initialConfig) {
        this.plugin = Objects.requireNonNull(plugin, "plugin");
        this.currentVersion = plugin.getPluginMeta().getVersion();
        this.client = HttpClient.newBuilder()
                .connectTimeout(REQUEST_TIMEOUT)
                .followRedirects(HttpClient.Redirect.NORMAL)
                .build();
        UpdateCheckerConfig resolved = initialConfig == null ? UpdateCheckerConfig.defaults() : initialConfig;
        this.config = new AtomicReference<>(resolved);
        this.state = new AtomicReference<>(resolved.enabled()
                ? CheckState.checking(currentVersion)
                : CheckState.disabled(currentVersion));
    }

    public void updateConfig(UpdateCheckerConfig nextConfig) {
        UpdateCheckerConfig resolved = nextConfig == null ? UpdateCheckerConfig.defaults() : nextConfig;
        config.set(resolved);
        if (!resolved.enabled()) {
            state.set(CheckState.disabled(currentVersion));
        }
    }

    public void checkAsync() {
        UpdateCheckerConfig active = config.get();
        if (!active.enabled()) {
            state.set(CheckState.disabled(currentVersion));
            return;
        }
        state.set(CheckState.checking(currentVersion));
        CompletableFuture.runAsync(() -> {
            CheckState result = fetchLatest(active);
            state.set(result);
            if (result.status() == Status.UPDATE_AVAILABLE) {
                plugin.getLogger().info("OmniPet update available: v" + result.latestVersion()
                        + " (running v" + result.currentVersion() + "). Download: " + result.downloadUrl());
            }
        });
    }

    public CheckState currentState() {
        return state.get();
    }

    public void sendVersionReport(CommandSender sender) {
        Objects.requireNonNull(sender, "sender");
        CheckState snapshot = state.get();
        sender.sendMessage(Messages.line(MessageKey.VERSION_CURRENT,
                Messages.of("detail", snapshot.currentVersion())));
        switch (snapshot.status()) {
            case DISABLED -> sender.sendMessage(Messages.line(MessageKey.VERSION_DISABLED));
            case CHECKING -> sender.sendMessage(Messages.line(MessageKey.VERSION_CHECKING));
            case UP_TO_DATE -> sender.sendMessage(Messages.line(MessageKey.VERSION_UP_TO_DATE,
                    Messages.of("detail", snapshot.currentVersion())));
            case UPDATE_AVAILABLE -> sender.sendMessage(Messages.line(MessageKey.VERSION_UPDATE_AVAILABLE,
                    Messages.of("status", snapshot.latestVersion()),
                    Messages.of("detail", "running v" + snapshot.currentVersion() + " - " + snapshot.downloadUrl())));
            case FAILED -> sender.sendMessage(Messages.line(MessageKey.VERSION_CHECK_FAILED));
        }
    }

    @EventHandler
    public void onAdminJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        if (!player.isOp() && !player.hasPermission(ADMIN_NOTICE_PERMISSION)) return;
        CheckState snapshot = state.get();
        if (snapshot.status() != Status.UPDATE_AVAILABLE) return;
        player.sendMessage(Messages.line(MessageKey.VERSION_UPDATE_AVAILABLE,
                Messages.of("status", snapshot.latestVersion()),
                Messages.of("detail", "running v" + snapshot.currentVersion() + " - " + snapshot.downloadUrl())));
    }

    private CheckState fetchLatest(UpdateCheckerConfig active) {
        if (!active.modrinthProjectId().isBlank()) {
            Optional<String> modrinthVersion = queryModrinth(active.modrinthProjectId());
            if (modrinthVersion.isPresent()) {
                String latest = modrinthVersion.get();
                String url = "https://modrinth.com/plugin/" + active.modrinthProjectId();
                return evaluate(currentVersion, latest, url);
            }
        }
        if (active.spigotResourceId() > 0) {
            Optional<String> spigotVersion = querySpigot(active.spigotResourceId());
            if (spigotVersion.isPresent()) {
                String latest = spigotVersion.get();
                String url = "https://www.spigotmc.org/resources/" + active.spigotResourceId() + "/";
                return evaluate(currentVersion, latest, url);
            }
        }
        return CheckState.failed(currentVersion);
    }

    private Optional<String> queryModrinth(String projectId) {
        try {
            String encoded = URLEncoder.encode(projectId, StandardCharsets.UTF_8);
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create("https://api.modrinth.com/v2/project/" + encoded + "/version"))
                    .timeout(REQUEST_TIMEOUT)
                    .header("User-Agent", "SalyVn/OmniPet/" + currentVersion)
                    .header("Accept", "application/json")
                    .GET()
                    .build();
            HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() != 200) return Optional.empty();
            return parseFirstModrinthVersion(response.body());
        } catch (Exception ignored) {
            return Optional.empty();
        }
    }

    private Optional<String> querySpigot(int resourceId) {
        try {
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create("https://api.spigotmc.org/legacy/update.php?resource=" + resourceId))
                    .timeout(REQUEST_TIMEOUT)
                    .header("User-Agent", "SalyVn/OmniPet/" + currentVersion)
                    .GET()
                    .build();
            HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() != 200) return Optional.empty();
            String body = response.body() == null ? "" : response.body().trim();
            return body.isEmpty() ? Optional.empty() : Optional.of(body);
        } catch (Exception ignored) {
            return Optional.empty();
        }
    }

    static Optional<String> parseFirstModrinthVersion(String jsonBody) {
        if (jsonBody == null || jsonBody.isBlank()) return Optional.empty();
        Matcher matcher = VERSION_NUMBER.matcher(jsonBody);
        if (!matcher.find()) return Optional.empty();
        String value = matcher.group(1).trim();
        return value.isEmpty() ? Optional.empty() : Optional.of(value);
    }

    static CheckState evaluate(String current, String latest, String downloadUrl) {
        if (isNewer(latest, current)) {
            return new CheckState(Status.UPDATE_AVAILABLE, current, latest, downloadUrl);
        }
        return new CheckState(Status.UP_TO_DATE, current, latest, downloadUrl);
    }

    static boolean isNewer(String candidate, String current) {
        int[] left = parseNumericParts(candidate);
        int[] right = parseNumericParts(current);
        int max = Math.max(left.length, right.length);
        for (int i = 0; i < max; i++) {
            int l = i < left.length ? left[i] : 0;
            int r = i < right.length ? right[i] : 0;
            if (l != r) return l > r;
        }
        boolean currentIsPreRelease = current != null && current.contains("-");
        boolean candidateIsPreRelease = candidate != null && candidate.contains("-");
        return currentIsPreRelease && !candidateIsPreRelease;
    }

    private static int[] parseNumericParts(String raw) {
        if (raw == null || raw.isBlank()) return new int[] {0};
        String cleaned = raw.trim();
        if (cleaned.startsWith("v") || cleaned.startsWith("V")) {
            cleaned = cleaned.substring(1);
        }
        int dash = cleaned.indexOf('-');
        if (dash >= 0) cleaned = cleaned.substring(0, dash);
        int plus = cleaned.indexOf('+');
        if (plus >= 0) cleaned = cleaned.substring(0, plus);
        String[] segments = cleaned.split("\\.");
        int[] values = new int[segments.length];
        for (int i = 0; i < segments.length; i++) {
            String digits = segments[i].replaceAll("[^0-9]", "");
            values[i] = digits.isEmpty() ? 0 : Integer.parseInt(digits);
        }
        return values;
    }

    public enum Status {
        DISABLED,
        CHECKING,
        UP_TO_DATE,
        UPDATE_AVAILABLE,
        FAILED
    }

    public record CheckState(Status status, String currentVersion, String latestVersion, String downloadUrl) {
        static CheckState disabled(String currentVersion) {
            return new CheckState(Status.DISABLED, currentVersion, "", "");
        }

        static CheckState checking(String currentVersion) {
            return new CheckState(Status.CHECKING, currentVersion, "", "");
        }

        static CheckState failed(String currentVersion) {
            return new CheckState(Status.FAILED, currentVersion, "", "");
        }
    }
}
