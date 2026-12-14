#define AppName "YouLauncher"
#define AppVersion "0.3.0"
#define AppPublisher "YouLauncher"

[Setup]
AppId={{A7E4B982-6F1B-4F9B-A4D4-020000000001}}
AppName={#AppName}
AppVersion={#AppVersion}
AppPublisher={#AppPublisher}
DefaultDirName={localappdata}\Programs\YouLauncher
DefaultGroupName=YouLauncher
UninstallDisplayName=YouLauncher
OutputDir=..\dist
OutputBaseFilename=YouLauncher-Setup
ArchitecturesInstallIn64BitMode=x64
Compression=lzma2
SolidCompression=yes
WizardStyle=modern
PrivilegesRequired=lowest

[Tasks]
Name: "desktopicon"; Description: "Создать ярлык на рабочем столе"; GroupDescription: "Дополнительные задачи:"; Flags: checkedonce

[Files]
Source: "..\target\YouLauncher\*"; DestDir: "{app}"; Flags: ignoreversion recursesubdirs createallsubdirs

[Icons]
Name: "{group}\YouLauncher"; Filename: "{app}\bin\\YouLauncher.exe"
Name: "{userdesktop}\YouLauncher"; Filename: "{app}\bin\\YouLauncher.exe"; Tasks: desktopicon

[Run]
Filename: "{app}\bin\\YouLauncher.exe"; Description: "Запустить YouLauncher"; Flags: postinstall nowait skipifsilent
