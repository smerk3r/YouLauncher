#define AppName "YouLauncher"
#define AppVersion "0.2.0"
#define AppPublisher "YouLauncher"
#define AppExeName "YouLauncher.exe"

[Setup]
AppId={{A7E4B982-6F1B-4F9B-A4D4-YouLauncher020}}
AppName={#AppName}
AppVersion={#AppVersion}
AppPublisher={#AppPublisher}
DefaultDirName={autopf}\YouLauncher
DefaultGroupName=YouLauncher
UninstallDisplayName=YouLauncher
OutputDir=..\dist
OutputBaseFilename=YouLauncher-Setup
SetupIconFile=YouLauncher.ico
UninstallDisplayIcon={app}\{#AppExeName}
ArchitecturesInstallIn64BitMode=x64
Compression=lzma2
SolidCompression=yes
WizardStyle=modern
PrivilegesRequired=admin

[Tasks]
Name: "desktopicon"; Description: "Создать ярлык на рабочем столе"; GroupDescription: "Дополнительные задачи:"; Flags: checkedonce

[Files]
Source: "..\dist\YouLauncher.exe"; DestDir: "{app}"; Flags: ignoreversion

[Icons]
Name: "{group}\YouLauncher"; Filename: "{app}\{#AppExeName}"
Name: "{autodesktop}\YouLauncher"; Filename: "{app}\{#AppExeName}"; Tasks: desktopicon

[Run]
Filename: "{app}\{#AppExeName}"; Description: "Запустить YouLauncher"; Flags: postinstall nowait skipifsilent
