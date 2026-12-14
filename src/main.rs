use eframe::egui;
use serde::{Deserialize, Serialize};
use std::{fs, path::PathBuf};

#[derive(Debug, Clone, Serialize, Deserialize)]
struct Account {
    username: String,
    provider: String,
    uuid: Option<String>,
}
#[derive(Debug, Clone, Serialize, Deserialize)]
struct Settings {
    game_dir: String,
    mods_dir: String,
    shaders_dir: String,
    selected_account: String,
    selected_version: String,
    ram_gb: u32,
    #[serde(default)]
    accounts: Vec<Account>,
}
impl Default for Settings {
    fn default() -> Self {
        let home = dirs::home_dir().unwrap_or_else(|| PathBuf::from("."));
        let game = home.join("AppData").join("Roaming").join(".youlauncher");
        Self {
            game_dir: game.to_string_lossy().to_string(),
            mods_dir: game.join("mods").to_string_lossy().to_string(),
            shaders_dir: game.join("shaderpacks").to_string_lossy().to_string(),
            selected_account: String::new(),
            selected_version: "1.21.11".into(),
            ram_gb: 4,
            accounts: Vec::new(),
        }
    }
}
fn settings_path() -> PathBuf {
    dirs::config_dir().unwrap_or_else(|| PathBuf::from(".")).join("YouLauncher").join("settings.json")
}
fn load_settings() -> Settings {
    fs::read_to_string(settings_path()).ok()
        .and_then(|s| serde_json::from_str(&s).ok()).unwrap_or_default()
}
fn save_settings(s: &Settings) {
    let path = settings_path();
    if let Some(parent) = path.parent() { let _ = fs::create_dir_all(parent); }
    if let Ok(json) = serde_json::to_string_pretty(s) { let _ = fs::write(path, json); }
}
#[derive(PartialEq)]
enum Page { Minecraft, Mods, Shaders, Settings, Accounts }
struct YouLauncherApp {
    settings: Settings,
    page: Page,
    status: String,
    new_offline_name: String,
}
impl Default for YouLauncherApp {
    fn default() -> Self {
        Self { settings: load_settings(), page: Page::Minecraft, status: "Готов к работе".into(), new_offline_name: String::new() }
    }
}
impl YouLauncherApp {
    fn choose_dir(current: &str) -> String {
        rfd::FileDialog::new().set_directory(current).pick_folder()
            .map(|p| p.to_string_lossy().to_string()).unwrap_or_else(|| current.to_string())
    }
    fn section_button(ui: &mut egui::Ui, label: &str, active: bool) -> bool {
        ui.add_sized([120.0, 38.0], egui::Button::new(label).fill(
            if active { egui::Color32::from_rgb(125, 55, 245) } else { egui::Color32::from_rgb(42, 38, 67) }
        )).clicked()
    }
    fn add_offline_account(&mut self) {
        let name = self.new_offline_name.trim().to_string();
        if name.is_empty() { self.status = "Введите ник для локального профиля.".into(); return; }
        if self.settings.accounts.iter().any(|a| a.username.eq_ignore_ascii_case(&name)) {
            self.status = "Такой аккаунт уже добавлен.".into(); return;
        }
        self.settings.accounts.push(Account { username: name.clone(), provider: "Локальный профиль".into(), uuid: None });
        self.settings.selected_account = name;
        self.new_offline_name.clear();
        save_settings(&self.settings);
        self.status = "Локальный профиль добавлен и выбран.".into();
    }
}
impl eframe::App for YouLauncherApp {
    fn update(&mut self, ctx: &egui::Context, _frame: &mut eframe::Frame) {
        let bg = egui::Color32::from_rgb(18, 16, 39);
        egui::CentralPanel::default().frame(egui::Frame::none().fill(bg).inner_margin(18.0)).show(ctx, |ui| {
            ui.horizontal(|ui| {
                ui.heading(egui::RichText::new("✦ YouLauncher").size(27.0).color(egui::Color32::from_rgb(202, 160, 255)));
                ui.with_layout(egui::Layout::right_to_left(egui::Align::Center), |ui| {
                    ui.label(egui::RichText::new("YOUR GAME. YOUR WORLD.").small().color(egui::Color32::LIGHT_GRAY));
                });
            });
            ui.add_space(12.0);
            ui.horizontal(|ui| {
                if Self::section_button(ui, "Minecraft", self.page == Page::Minecraft) { self.page = Page::Minecraft; }
                if Self::section_button(ui, "Моды", self.page == Page::Mods) { self.page = Page::Mods; }
                if Self::section_button(ui, "Шейдеры", self.page == Page::Shaders) { self.page = Page::Shaders; }
                if Self::section_button(ui, "Аккаунты", self.page == Page::Accounts) { self.page = Page::Accounts; }
                if Self::section_button(ui, "Настройки", self.page == Page::Settings) { self.page = Page::Settings; }
            });
            ui.add_space(18.0);
            egui::Frame::none().fill(egui::Color32::from_rgb(31, 27, 57)).corner_radius(14.0).inner_margin(18.0).show(ui, |ui| {
                match self.page {
                    Page::Minecraft => {
                        ui.heading("Версии Minecraft");
                        ui.label("Выберите версию и игровой профиль.");
                        ui.add_space(10.0);
                        egui::ComboBox::from_label("Версия").selected_text(&self.settings.selected_version).show_ui(ui, |ui| {
                            for v in ["1.21.11", "1.21.10", "1.21.9", "1.21.8", "1.21.7", "Последний Snapshot"] {
                                ui.selectable_value(&mut self.settings.selected_version, v.to_string(), v);
                            }
                        });
                        let account_label = if self.settings.selected_account.is_empty() { "Аккаунт не выбран" } else { &self.settings.selected_account };
                        egui::ComboBox::from_label("Аккаунт").selected_text(account_label).show_ui(ui, |ui| {
                            for a in &self.settings.accounts {
                                ui.selectable_value(&mut self.settings.selected_account, a.username.clone(), &a.username);
                            }
                        });
                        ui.add_space(12.0);
                        ui.horizontal(|ui| {
                            if ui.add_sized([150.0, 42.0], egui::Button::new("Установить").fill(egui::Color32::from_rgb(130, 55, 245))).clicked() {
                                self.status = "Установка Minecraft будет подключена следующим этапом.".into();
                            }
                            if ui.add_sized([150.0, 42.0], egui::Button::new("Играть")).clicked() {
                                self.status = "Игровой запуск ещё не подключён. Сначала добавьте аккаунт.".into();
                            }
                        });
                    }
                    Page::Accounts => {
                        ui.heading("Менеджер аккаунтов");
                        ui.label("Выберите профиль, который будет использоваться в лаунчере.");
                        ui.add_space(10.0);
                        if self.settings.accounts.is_empty() {
                            ui.label("Пока нет добавленных аккаунтов.");
                        } else {
                            egui::ScrollArea::vertical().max_height(190.0).show(ui, |ui| {
                                let mut remove_index = None;
                                for (i, account) in self.settings.accounts.iter().enumerate() {
                                    let selected = self.settings.selected_account == account.username;
                                    ui.horizontal(|ui| {
                                        ui.label(if selected { "●" } else { "○" });
                                        if ui.selectable_label(selected, format!("{}  ·  {}", account.username, account.provider)).clicked() {
                                            self.settings.selected_account = account.username.clone();
                                            save_settings(&self.settings);
                                            self.status = format!("Выбран профиль {}.", account.username);
                                        }
                                        if ui.small_button("Удалить").clicked() { remove_index = Some(i); }
                                    });
                                }
                                if let Some(i) = remove_index {
                                    let removed = self.settings.accounts.remove(i);
                                    if self.settings.selected_account == removed.username { self.settings.selected_account.clear(); }
                                    save_settings(&self.settings);
                                    self.status = format!("Профиль {} удалён из списка.", removed.username);
                                }
                            });
                        }
                        ui.separator();
                        ui.label("Добавить аккаунт Ely.by");
                        if ui.button("Открыть Ely.by").clicked() {
                            let _ = webbrowser::open("https://ely.by/");
                            self.status = "Открыл Ely.by. OAuth-подключение появится после настройки приложения YouLauncher.".into();
                        }
                        ui.add_space(8.0);
                        ui.label("Добавить локальный профиль (для тестирования интерфейса)");
                        ui.horizontal(|ui| {
                            ui.text_edit_singleline(&mut self.new_offline_name);
                            if ui.button("Добавить").clicked() { self.add_offline_account(); }
                        });
                        ui.add_space(8.0);
                        ui.label(egui::RichText::new("Важно: кнопка Ely.by пока открывает сайт, но ещё не выполняет OAuth-вход и не получает игровой токен. Не вводите пароль Ely.by в YouLauncher.").small().color(egui::Color32::from_rgb(255, 190, 130)));
                    }
                    Page::Mods => {
                        ui.heading("Моды");
                        ui.label("Папка модов выбранного игрового профиля:");
                        ui.horizontal(|ui| { ui.label(&self.settings.mods_dir); if ui.button("Выбрать папку").clicked() { self.settings.mods_dir = Self::choose_dir(&self.settings.mods_dir); } });
                        ui.label("Каталог и установка модов через Modrinth будут добавлены следующим этапом.");
                    }
                    Page::Shaders => {
                        ui.heading("Шейдеры");
                        ui.label("Папка шейдеров:");
                        ui.horizontal(|ui| { ui.label(&self.settings.shaders_dir); if ui.button("Выбрать папку").clicked() { self.settings.shaders_dir = Self::choose_dir(&self.settings.shaders_dir); } });
                        ui.label("Управление Iris и установкой шейдер-паков будет добавлено следующим этапом.");
                    }
                    Page::Settings => {
                        ui.heading("Настройки");
                        ui.horizontal(|ui| { ui.label("Папка игры:"); ui.text_edit_singleline(&mut self.settings.game_dir); if ui.button("Обзор…").clicked() { self.settings.game_dir = Self::choose_dir(&self.settings.game_dir); } });
                        ui.horizontal(|ui| { ui.label("ОЗУ:"); ui.add(egui::Slider::new(&mut self.settings.ram_gb, 2..=16).suffix(" ГБ")); });
                        if ui.button("Сохранить настройки").clicked() { save_settings(&self.settings); self.status = "Настройки сохранены".into(); }
                    }
                }
            });
            ui.add_space(12.0);
            ui.horizontal(|ui| {
                ui.label(egui::RichText::new(&self.status).color(egui::Color32::from_rgb(198, 175, 255)));
                ui.with_layout(egui::Layout::right_to_left(egui::Align::Center), |ui| { ui.label("YouLauncher • v0.2.0"); });
            });
        });
        ctx.request_repaint_after(std::time::Duration::from_millis(100));
    }
}
fn main() -> eframe::Result<()> {
    let options = eframe::NativeOptions {
        viewport: egui::ViewportBuilder::default().with_inner_size([1080.0, 700.0]).with_min_inner_size([800.0, 560.0]),
        ..Default::default()
    };
    eframe::run_native("YouLauncher", options, Box::new(|_cc| Ok(Box::new(YouLauncherApp::default()))))
}
