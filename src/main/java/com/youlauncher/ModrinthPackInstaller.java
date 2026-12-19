package com.youlauncher;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.Duration;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;

public final class ModrinthPackInstaller {
    private static final String API = "https://api.modrinth.com/v2";
    private static final String USER_AGENT = "YouLauncher/0.3.0 (https://github.com/smerk3r/YouLauncher)";
    private static final List<Mod> DEFAULT_MODS = List.of(
            new Mod("Sodium", "sodium"),
            new Mod("Lithium", "lithium"),
            new Mod("FerriteCore", "ferrite-core"),
            new Mod("ImmediatelyFast", "immediatelyfast"),
            new Mod("EntityCulling", "entityculling"),
            new Mod("Fabric API", "fabric-api")
    );

    private final HttpClient http = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(20))
            .followRedirects(HttpClient.Redirect.NORMAL)
            .build();

    private ModrinthPackInstaller() {}

    public static ModrinthPackInstaller create() {
        return new ModrinthPackInstaller();
    }

    public int installDefault(String minecraftVersion, Path modsDirectory,
                              Consumer<String> progress) throws Exception {
        if (minecraftVersion == null || !minecraftVersion.matches("\\d+\\.\\d+(\\.\\d+)?")) {
            throw new IllegalArgumentException("Некорректная версия Minecraft.");
        }

        Files.createDirectories(modsDirectory);
        Path staging = Files.createTempDirectory(modsDirectory, ".youlauncher-default-");
        Path manifest = modsDirectory.resolve(".youlauncher-default-mods.txt");
        Set<String> previouslyManaged = new HashSet<>();
        if (Files.isRegularFile(manifest)) {
            previouslyManaged.addAll(Files.readAllLines(manifest, StandardCharsets.UTF_8));
        }

        List<String> installedNames = new ArrayList<>();
        try {
            for (Mod mod : DEFAULT_MODS) {
                progress.accept("Поиск " + mod.name() + " для Minecraft " + minecraftVersion + "…");
                ModFile file = resolve(mod, minecraftVersion);
                progress.accept("Загрузка " + mod.name() + "…");
                byte[] bytes = download(file.url());
                Path stagedFile = staging.resolve(file.fileName());
                Files.write(stagedFile, bytes);
                installedNames.add(file.fileName());
            }

            if ("1.21.11".equals(minecraftVersion)) {
                progress.accept("Проверка официального SU35CLIENT.jar…");
                ModFile su35 = resolveSu35Client();
                if (su35 != null) {
                    progress.accept("Загрузка SU35CLIENT…");
                    Files.write(staging.resolve(su35.fileName()), download(su35.url()));
                    installedNames.add(su35.fileName());
                } else {
                    progress.accept("Официальный SU35CLIENT.jar ещё не опубликован; остальные моды будут установлены.");
                }
            } else {
                progress.accept("SU35CLIENT пока выпускается только для Minecraft 1.21.11; установлены совместимые оптимизационные моды.");
            }

            for (String oldName : previouslyManaged) {
                if (!installedNames.contains(oldName)) {
                    Path oldFile = safeChild(modsDirectory, oldName);
                    Files.deleteIfExists(oldFile);
                }
            }

            int count = 0;
            Set<String> managedNow = new HashSet<>();
            for (String name : installedNames) {
                Path destination = safeChild(modsDirectory, name);
                if (Files.exists(destination) && !previouslyManaged.contains(name)) {
                    // Never overwrite or claim a file the user placed in the mods folder.
                    continue;
                }
                move(staging.resolve(name), destination);
                managedNow.add(name);
                count++;
            }

            Files.write(manifest, managedNow, StandardCharsets.UTF_8);
            return count;
        } finally {
            deleteTree(staging);
        }
    }

    private ModFile resolveSu35Client() throws Exception {
        URI uri = URI.create("https://api.github.com/repos/smerk3r/su-35/releases/latest");
        HttpRequest request = HttpRequest.newBuilder(uri)
                .timeout(Duration.ofSeconds(25))
                .header("Accept", "application/vnd.github+json")
                .header("User-Agent", USER_AGENT)
                .GET().build();
        HttpResponse<String> response = http.send(request, HttpResponse.BodyHandlers.ofString());
        if (response.statusCode() == 404) return null;
        if (response.statusCode() != 200) {
            throw new IOException("Не удалось проверить релиз SU35CLIENT (HTTP " + response.statusCode() + ").");
        }
        JsonObject release = JsonParser.parseString(response.body()).getAsJsonObject();
        JsonArray assets = release.getAsJsonArray("assets");
        for (JsonElement element : assets) {
            JsonObject asset = element.getAsJsonObject();
            if (!"SU35CLIENT-1.0.0.jar".equals(asset.get("name").getAsString())) continue;
            String url = asset.get("browser_download_url").getAsString();
            URI fileUri = URI.create(url);
            if (!"https".equalsIgnoreCase(fileUri.getScheme())
                    || !"github.com".equalsIgnoreCase(fileUri.getHost())) {
                throw new IOException("Небезопасный адрес SU35CLIENT.");
            }
            return new ModFile("SU35CLIENT-1.0.0.jar", url);
        }
        return null;
    }

    private ModFile resolve(Mod mod, String gameVersion) throws Exception {
        String gameVersions = URLEncoder.encode("[\"" + gameVersion + "\"]", StandardCharsets.UTF_8);
        String loaders = URLEncoder.encode("[\"fabric\"]", StandardCharsets.UTF_8);
        URI uri = URI.create(API + "/project/" + mod.slug()
                + "/version?game_versions=" + gameVersions + "&loaders=" + loaders);
        HttpRequest request = HttpRequest.newBuilder(uri)
                .timeout(Duration.ofSeconds(30))
                .header("User-Agent", USER_AGENT)
                .GET().build();
        HttpResponse<String> response = http.send(request, HttpResponse.BodyHandlers.ofString());
        if (response.statusCode() != 200) {
            throw new IOException("Modrinth не ответил для " + mod.name() + " (HTTP " + response.statusCode() + ").");
        }

        JsonArray versions = JsonParser.parseString(response.body()).getAsJsonArray();
        if (versions.isEmpty()) {
            throw new IOException(mod.name() + " пока не поддерживает Minecraft " + gameVersion + " на Fabric.");
        }

        JsonObject selected = null;
        for (JsonElement element : versions) {
            JsonObject candidate = element.getAsJsonObject();
            if (candidate.has("version_type") && "release".equals(candidate.get("version_type").getAsString())) {
                selected = candidate;
                break;
            }
        }
        if (selected == null) selected = versions.get(0).getAsJsonObject();

        JsonArray files = selected.getAsJsonArray("files");
        JsonObject chosen = null;
        for (JsonElement element : files) {
            JsonObject candidate = element.getAsJsonObject();
            if (candidate.has("primary") && candidate.get("primary").getAsBoolean()) {
                chosen = candidate;
                break;
            }
        }
        if (chosen == null && !files.isEmpty()) chosen = files.get(0).getAsJsonObject();
        if (chosen == null) throw new IOException("Modrinth не предоставил файл для " + mod.name() + ".");

        String name = chosen.get("filename").getAsString();
        if (!name.toLowerCase().endsWith(".jar")) {
            throw new IOException("Для " + mod.name() + " получен файл не формата JAR.");
        }
        String url = chosen.get("url").getAsString();
        URI fileUri = URI.create(url);
        if (!"https".equalsIgnoreCase(fileUri.getScheme())
                || fileUri.getHost() == null
                || !(fileUri.getHost().equals("modrinth.com") || fileUri.getHost().endsWith(".modrinth.com"))) {
            throw new IOException("Небезопасный адрес загрузки для " + mod.name() + ".");
        }
        return new ModFile(name, url);
    }

    private byte[] download(String url) throws Exception {
        HttpRequest request = HttpRequest.newBuilder(URI.create(url))
                .timeout(Duration.ofMinutes(2))
                .header("User-Agent", USER_AGENT)
                .GET().build();
        HttpResponse<byte[]> response = http.send(request, HttpResponse.BodyHandlers.ofByteArray());
        if (response.statusCode() != 200) {
            throw new IOException("Не удалось скачать мод (HTTP " + response.statusCode() + ").");
        }
        if (response.body().length < 4
                || response.body()[0] != 'P' || response.body()[1] != 'K') {
            throw new IOException("Загруженный файл не похож на корректный JAR.");
        }
        return response.body();
    }

    private static Path safeChild(Path directory, String fileName) throws IOException {
        Path name = Path.of(fileName).getFileName();
        if (name == null || !name.toString().equals(fileName) || !fileName.endsWith(".jar")) {
            throw new IOException("Некорректное имя файла мода.");
        }
        return directory.resolve(name);
    }

    private static void move(Path source, Path destination) throws IOException {
        try {
            Files.move(source, destination, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
        } catch (AtomicMoveNotSupportedException ignored) {
            Files.move(source, destination, StandardCopyOption.REPLACE_EXISTING);
        }
    }

    private static void deleteTree(Path directory) {
        try (var paths = Files.walk(directory)) {
            paths.sorted((a, b) -> b.compareTo(a)).forEach(path -> {
                try { Files.deleteIfExists(path); } catch (IOException ignored) {}
            });
        } catch (IOException ignored) {}
    }

    private record Mod(String name, String slug) {}
    private record ModFile(String fileName, String url) {}
}
