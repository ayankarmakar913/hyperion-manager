package config

import (
	"encoding/json"
	"os"
	"path/filepath"
)

const (
	AppVersion   = "0.2.0-tui"
	SemVersion   = "0.2.0"
	IsPrerelease = false
	RepoURL      = "https://github.com/ayankarmakar913/hyperion-manager"
	Developer    = "Zed On"
	License      = "MIT License"
)

type ThemeMode string

const (
	ThemeDark   ThemeMode = "dark"
	ThemeAMOLED ThemeMode = "amoled"
	ThemeLight  ThemeMode = "light"
)

type ColorPreset struct {
	Name string
	Hex  string
}

var ColorPresets = []ColorPreset{
	{"Green", "#34C759"},
	{"Mint", "#00C7BE"},
	{"Blue", "#0A84FF"},
	{"Cyan", "#32ADE6"},
	{"Indigo", "#5E5CE6"},
	{"Purple", "#BF5AF2"},
	{"Pink", "#FF375F"},
	{"Red", "#FF453A"},
	{"Amber", "#FF9500"},
	{"Yellow", "#FFD60A"},
	{"Teal", "#30B0C7"},
	{"Slate", "#8E8E93"},
}

type Settings struct {
	ThemeMode      ThemeMode `json:"theme_mode"`
	ToggleColorHex string    `json:"toggle_color_hex"`
	ButtonColorHex string    `json:"button_color_hex"`
	AccentColorHex string    `json:"accent_color_hex"`
	MouseEnabled   bool      `json:"mouse_enabled"`
}

func DefaultSettings() Settings {
	return Settings{
		ThemeMode:      ThemeDark,
		ToggleColorHex: "#34C759",
		ButtonColorHex: "#FF9500",
		AccentColorHex: "#0A84FF",
		MouseEnabled:   true,
	}
}

func configPath() string {
	home, err := os.UserHomeDir()
	if err != nil || home == "" {
		home = "/data/data/com.termux/files/home"
	}
	return filepath.Join(home, ".config", "hyperion-tui", "settings.json")
}

func Load() Settings {
	s := DefaultSettings()
	data, err := os.ReadFile(configPath())
	if err != nil {
		return s
	}
	if err := json.Unmarshal(data, &s); err != nil {
		return DefaultSettings()
	}
	switch s.ThemeMode {
	case ThemeDark, ThemeAMOLED, ThemeLight:
	default:
		s.ThemeMode = ThemeDark
	}
	if len(s.ToggleColorHex) != 7 || s.ToggleColorHex[0] != '#' {
		s.ToggleColorHex = "#34C759"
	}
	if len(s.ButtonColorHex) != 7 || s.ButtonColorHex[0] != '#' {
		s.ButtonColorHex = "#FF9500"
	}
	if len(s.AccentColorHex) != 7 || s.AccentColorHex[0] != '#' {
		s.AccentColorHex = "#0A84FF"
	}
	return s
}

func Save(s Settings) error {
	p := configPath()
	if err := os.MkdirAll(filepath.Dir(p), 0o700); err != nil {
		return err
	}
	raw, err := json.MarshalIndent(s, "", "  ")
	if err != nil {
		return err
	}
	raw = append(raw, '\n')
	tmp := p + ".tmp"
	if err := os.WriteFile(tmp, raw, 0o600); err != nil {
		return err
	}
	return os.Rename(tmp, p)
}
