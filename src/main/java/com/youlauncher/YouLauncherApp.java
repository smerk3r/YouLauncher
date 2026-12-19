package com.youlauncher;

import javafx.application.Application;
import javafx.application.Platform;
import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.stage.DirectoryChooser;
import javafx.stage.Stage;

import java.awt.Desktop;
import java.io.IOException;
import java.net.URI;
import java.nio.file.*;
import java.util.prefs.Preferences;

public class YouLauncherApp extends Application {
    private final Preferences prefs = Preferences.userRoot().node("YouLauncher");
    private final ComboBox<String> version = new ComboBox<>();
    private final ComboBox<String> account = new ComboBox<>();
    private final Label status = new Label("Готов к работе");
    private final TextField gameDir = new TextField();
    private final TextField modsDir = new TextField();
    private final TextField shadersDir = new TextField();
    private final Spinner<Integer> ram = new Spinner<>(2, 16, 4);
    private BorderPane root;

    @Override public void start(Stage stage) {
        stage.setTitle("YouLauncher");
        version.setItems(FXCollections.observableArrayList("1.21.11", "1.21.10", "1.21.9", "1.21.8", "1.21.7"));
        version.setValue(prefs.get("version", "1.21.11"));
        account.setItems(FXCollections.observableArrayList(prefs.get("accounts", "").isBlank()
                ? new String[0] : prefs.get("accounts", "").split("\\n")));
        account.setValue(prefs.get("selectedAccount", ""));
        gameDir.setText(prefs.get("gameDir", Path.of(System.getProperty("user.home"), "AppData", "Roaming", ".youlauncher").toString()));
        modsDir.setText(prefs.get("modsDir", Path.of(gameDir.getText(), "mods").toString()));
        shadersDir.setText(prefs.get("shadersDir", Path.of(gameDir.getText(), "shaderpacks").toString()));
        ram.getValueFactory().setValue(prefs.getInt("ram", 4));

        root = new BorderPane();
        root.setPadding(new Insets(22));
        root.setStyle("-fx-background-color: #121027;");
        Label brand = new Label("✦ YouLauncher");
        brand.setStyle("-fx-text-fill: #caa0ff; -fx-font-size: 28px; -fx-font-weight: bold;");
        Label tagline = new Label("YOUR GAME. YOUR WORLD.");
        tagline.setStyle("-fx-text-fill: #bdb8cc;");
        HBox header = new HBox(18, brand, tagline);
        header.setPadding(new Insets(0, 0, 18, 0));
        root.setTop(header);

        VBox navigation = new VBox(10);
        navigation.setPrefWidth(145);
        Button minecraft = nav("Minecraft", this::showMinecraft);
        Button packs = nav("Сборки", this::showPacks);
        Button mods = nav("Моды", () -> showFolders("Моды", modsDir, "modsDir"));
        Button shaders = nav("Шейдеры", () -> showFolders("Шейдеры", shadersDir, "shadersDir"));
        Button accounts = nav("Аккаунты", this::showAccounts);
        Button settings = nav("Настройки", this::showSettings);
        navigation.getChildren().addAll(minecraft, packs, mods, shaders, accounts, settings);
        root.setLeft(navigation);
        root.setCenter(panel());
        status.setStyle("-fx-text-fill: #c6afff;");
        root.setBottom(status);
        Scene scene = new Scene(root, 1080, 700);
        stage.setMinWidth(800); stage.setMinHeight(560);
        stage.setScene(scene); stage.show();
        showMinecraft();
    }

    private VBox panel() {
        VBox box = new VBox(14);
        box.setPadding(new Insets(22));
        box.setStyle("-fx-background-color: #1f1b39; -fx-background-radius: 16;");
        return box;
    }
    private Button nav(String text, Runnable action) {
        Button b = new Button(text);
        b.setMaxWidth(Double.MAX_VALUE);
        b.setPrefHeight(42);
        b.setStyle("-fx-background-color: #2a2643; -fx-text-fill: white; -fx-background-radius: 9;");
        b.setOnAction(e -> action.run());
        return b;
    }
    private void setPanel(VBox box) { root.setCenter(box); }

    private void showMinecraft() {
        VBox box = panel();
        Label title = heading("Версии Minecraft");
        Button install = action("Установить", () -> status.setText("Установка Minecraft ещё не подключена."));
        Button play = action("Играть", () -> status.setText("Игровой запуск ещё не подключён. Выбери аккаунт."));
        box.getChildren().addAll(title, new Label("Выберите версию и игровой профиль."), new Label("Версия"), version,
                new Label("Аккаунт"), account, new HBox(12, install, play));
        setPanel(box);
    }

    private void showPacks() {
        VBox box = panel();
        box.getChildren().add(heading("Сборки"));
        box.getChildren().add(new Label("Готовая клиентская сборка для Fabric. Выбери версию Minecraft на вкладке Minecraft."));
        Label defaultTitle = heading("Default");
        Label description = new Label("Лёгкая сборка с оптимизацией графики, памяти и отрисовки.");
        ListView<String> contents = new ListView<>(FXCollections.observableArrayList(
                "Sodium — оптимизация рендеринга",
                "Lithium — оптимизация игровой логики",
                "FerriteCore — экономия оперативной памяти",
                "ImmediatelyFast — ускорение отрисовки интерфейса",
                "EntityCulling — пропуск невидимых объектов",
                "Fabric API — библиотека совместимости"
        ));
        contents.setPrefHeight(190);
        Label target = new Label("Папка модов: " + modsDir.getText());
        target.setStyle("-fx-text-fill: #bdb8cc;");
        Button install = action("Установить Default", () -> {});
        install.setOnAction(event -> installDefaultPack(install, target));
        Label firstRelease = new Label("SU35CLIENT не входит в первый выпуск Default. Его добавление запланировано для следующих обновлений сборки.");
        firstRelease.setWrapText(true);
        firstRelease.setStyle("-fx-text-fill: #c6afff;");
        Label fabricNote = new Label("Важно: эта операция устанавливает моды в папку mods. Fabric Loader должен быть установлен отдельно; установка и запуск самой игры в этой версии лаунчера ещё не подключены.");
        fabricNote.setWrapText(true);
        fabricNote.setStyle("-fx-text-fill: #bdb8cc;");
        box.getChildren().addAll(defaultTitle, description, contents, target, install, firstRelease, fabricNote);
        setPanel(box);
    }

    private void installDefaultPack(Button installButton, Label targetLabel) {
        String selectedVersion = version.getValue();
        if (selectedVersion == null || selectedVersion.isBlank()) selectedVersion = "1.21.11";
        final String gameVersion = selectedVersion;
        final Path destination;
        try {
            String configured = modsDir.getText().isBlank()
                    ? Path.of(gameDir.getText(), "mods").toString()
                    : modsDir.getText();
            destination = Path.of(configured);
        } catch (InvalidPathException ex) {
            status.setText("Путь к папке модов указан неверно.");
            return;
        }

        installButton.setDisable(true);
        status.setText("Подготовка сборки Default для Minecraft " + gameVersion + "…");
        Thread worker = new Thread(() -> {
            try {
                int installed = ModrinthPackInstaller.create().installDefault(
                        gameVersion, destination,
                        message -> Platform.runLater(() -> status.setText(message))
                );
                Platform.runLater(() -> {
                    modsDir.setText(destination.toString());
                    prefs.put("modsDir", destination.toString());
                    targetLabel.setText("Папка модов: " + destination);
                    status.setText("Default готова: установлено/обновлено модов — " + installed + ". Fabric Loader требуется отдельно.");
                    installButton.setDisable(false);
                });
            } catch (Exception ex) {
                Platform.runLater(() -> {
                    status.setText("Не удалось установить Default: " + ex.getMessage());
                    installButton.setDisable(false);
                });
            }
        }, "youlauncher-default-installer");
        worker.setDaemon(true);
        worker.start();
    }

    private void showAccounts() {
        VBox box = panel();
        TextField nickname = new TextField(); nickname.setPromptText("Имя локального профиля");
        Button add = action("Добавить профиль", () -> {
            String name = nickname.getText().trim();
            if (name.isEmpty()) { status.setText("Введите имя профиля."); return; }
            if (!account.getItems().contains(name)) account.getItems().add(name);
            account.setValue(name); nickname.clear(); save();
            status.setText("Профиль добавлен.");
        });
        Button ely = action("Войти через Ely.by", () -> open("https://ely.by/"));
        box.getChildren().addAll(heading("Менеджер аккаунтов"),
                new Label("Выбери профиль или открой официальный сайт Ely.by."),
                account, new HBox(10, nickname, add), ely,
                new Label("Важно: Ely.by OAuth ещё не подключён. Не вводи пароль в YouLauncher."));
        setPanel(box);
    }

    private void showFolders(String title, TextField field, String key) {
        VBox box = panel();
        Button browse = action("Выбрать папку…", () -> {
            DirectoryChooser chooser = new DirectoryChooser(); chooser.setTitle(title);
            Path current = Path.of(field.getText());
            if (Files.isDirectory(current)) chooser.setInitialDirectory(current.toFile());
            var selected = chooser.showDialog(root.getScene().getWindow());
            if (selected != null) { field.setText(selected.getAbsolutePath()); prefs.put(key, field.getText()); }
        });
        box.getChildren().addAll(heading(title), new Label("Папка:"), field, browse,
                new Label("Здесь находится выбранная папка для модов или шейдеров."));
        setPanel(box);
    }

    private void showSettings() {
        VBox box = panel();
        Button browse = action("Обзор…", () -> {
            DirectoryChooser chooser = new DirectoryChooser();
            var selected = chooser.showDialog(root.getScene().getWindow());
            if (selected != null) gameDir.setText(selected.getAbsolutePath());
        });
        Button save = action("Сохранить настройки", () -> { save(); status.setText("Настройки сохранены."); });
        box.getChildren().addAll(heading("Настройки"), new Label("Папка игры"), gameDir, browse,
                new Label("Оперативная память (ГБ)"), ram, save);
        setPanel(box);
    }

    private Label heading(String text) {
        Label l = new Label(text); l.setStyle("-fx-text-fill: white; -fx-font-size: 22px; -fx-font-weight: bold;"); return l;
    }
    private Button action(String text, Runnable run) {
        Button b = new Button(text); b.setStyle("-fx-background-color: #8237f5; -fx-text-fill: white; -fx-padding: 10 18;");
        b.setOnAction(e -> run.run()); return b;
    }
    private void save() {
        prefs.put("version", version.getValue());
        prefs.put("selectedAccount", account.getValue() == null ? "" : account.getValue());
        prefs.put("accounts", String.join("\n", account.getItems()));
        prefs.put("gameDir", gameDir.getText()); prefs.put("modsDir", modsDir.getText());
        prefs.put("shadersDir", shadersDir.getText()); prefs.putInt("ram", ram.getValue());
    }
    private void open(String url) {
        try { if (Desktop.isDesktopSupported()) Desktop.getDesktop().browse(URI.create(url)); }
        catch (IOException ex) { status.setText("Не удалось открыть браузер: " + ex.getMessage()); }
    }
    @Override public void stop() { save(); }
    public static void main(String[] args) { launch(args); }
}
