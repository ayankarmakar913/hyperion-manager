package ui

import (
	"fmt"
	"strconv"
	"strings"

	"github.com/charmbracelet/lipgloss"
	"hyperion-tui/internal/config"
)

type Theme struct {
	Bg       lipgloss.Color
	CardBg   lipgloss.Color
	FieldBg  lipgloss.Color
	Border   lipgloss.Color
	Text     lipgloss.Color
	Muted    lipgloss.Color
	Toggle   lipgloss.Color
	Button   lipgloss.Color
	Accent   lipgloss.Color
	Green    lipgloss.Color
	Amber    lipgloss.Color
	Red      lipgloss.Color
	SelBg    lipgloss.Color
	IsLight  bool
	IsAMOLED bool
}

func BuildTheme(s config.Settings) Theme {
	switch s.ThemeMode {
	case config.ThemeAMOLED:
		return Theme{
			Bg:       lipgloss.Color("#000000"),
			CardBg:   lipgloss.Color("#09090C"),
			FieldBg:  lipgloss.Color("#141418"),
			Border:   lipgloss.Color("#3A3A44"),
			Text:     lipgloss.Color("#F5F5F7"),
			Muted:    lipgloss.Color("#9898A2"),
			Toggle:   lipgloss.Color(s.ToggleColorHex),
			Button:   lipgloss.Color(s.ButtonColorHex),
			Accent:   lipgloss.Color(s.AccentColorHex),
			Green:    lipgloss.Color("#34C759"),
			Amber:    lipgloss.Color("#FF9500"),
			Red:      lipgloss.Color("#FF453A"),
			SelBg:    lipgloss.Color("#1B2432"),
			IsLight:  false,
			IsAMOLED: true,
		}
	case config.ThemeLight:
		return Theme{
			Bg:       lipgloss.Color("#F2F2F7"),
			CardBg:   lipgloss.Color("#FFFFFF"),
			FieldBg:  lipgloss.Color("#E5E5EA"),
			Border:   lipgloss.Color("#C7C7CC"),
			Text:     lipgloss.Color("#1C1C1E"),
			Muted:    lipgloss.Color("#636366"),
			Toggle:   lipgloss.Color(s.ToggleColorHex),
			Button:   lipgloss.Color(s.ButtonColorHex),
			Accent:   lipgloss.Color(s.AccentColorHex),
			Green:    lipgloss.Color("#248A3D"),
			Amber:    lipgloss.Color("#C96A00"),
			Red:      lipgloss.Color("#D70015"),
			SelBg:    lipgloss.Color("#DCEAFE"),
			IsLight:  true,
			IsAMOLED: false,
		}
	default: // Dark (slightly gray, matching Android app)
		return Theme{
			Bg:       lipgloss.Color("#141416"),
			CardBg:   lipgloss.Color("#1D1D22"),
			FieldBg:  lipgloss.Color("#27272E"),
			Border:   lipgloss.Color("#383842"),
			Text:     lipgloss.Color("#F2F2F7"),
			Muted:    lipgloss.Color("#9A9AA6"),
			Toggle:   lipgloss.Color(s.ToggleColorHex),
			Button:   lipgloss.Color(s.ButtonColorHex),
			Accent:   lipgloss.Color(s.AccentColorHex),
			Green:    lipgloss.Color("#34C759"),
			Amber:    lipgloss.Color("#FF9500"),
			Red:      lipgloss.Color("#FF453A"),
			SelBg:    lipgloss.Color("#232F42"),
			IsLight:  false,
			IsAMOLED: false,
		}
	}
}

// ContrastOn chooses readable black/white foreground text for any #RRGGBB background.
func ContrastOn(c lipgloss.Color) lipgloss.Color {
	hex := strings.TrimPrefix(string(c), "#")
	if len(hex) != 6 {
		return lipgloss.Color("#FFFFFF")
	}
	r, err1 := strconv.ParseUint(hex[0:2], 16, 8)
	g, err2 := strconv.ParseUint(hex[2:4], 16, 8)
	b, err3 := strconv.ParseUint(hex[4:6], 16, 8)
	if err1 != nil || err2 != nil || err3 != nil {
		return lipgloss.Color("#FFFFFF")
	}
	lum := (0.299*float64(r) + 0.587*float64(g) + 0.114*float64(b)) / 255.0
	if lum > 0.58 {
		return lipgloss.Color("#111113")
	}
	return lipgloss.Color("#FFFFFF")
}

func (t Theme) Badge(text string, color lipgloss.Color) string {
	return lipgloss.NewStyle().
		Foreground(ContrastOn(color)).
		Background(color).
		Bold(true).
		Padding(0, 1).
		Render(text)
}

func (t Theme) SoftBadge(text string, color lipgloss.Color) string {
	return lipgloss.NewStyle().
		Foreground(color).
		Bold(true).
		Render("[" + text + "]")
}

func (t Theme) ToggleSwitch(on bool) string {
	if on {
		return lipgloss.NewStyle().
			Foreground(ContrastOn(t.Toggle)).
			Background(t.Toggle).
			Bold(true).
			Padding(0, 1).
			Render("● ON")
	}
	return lipgloss.NewStyle().
		Foreground(t.Muted).
		Background(t.FieldBg).
		Padding(0, 1).
		Render("○ OFF")
}

func (t Theme) StatusBadge(status string) string {
	switch status {
	case "ON":
		return t.Badge("ON", t.Green)
	case "MOD":
		return t.Badge("MOD", t.Amber)
	case "OFF":
		return t.Badge("OFF", t.Red)
	case "MISS":
		return t.Badge("MISS", t.Red)
	default:
		return t.SoftBadge(status, t.Muted)
	}
}

func (t Theme) ButtonPill(label string, color lipgloss.Color, focused bool) string {
	st := lipgloss.NewStyle().
		Foreground(ContrastOn(color)).
		Background(color).
		Bold(true).
		Padding(0, 2)
	if focused {
		st = st.Underline(true)
	}
	return st.Render(label)
}

func (t Theme) GhostPill(label string, focused bool) string {
	fg := t.Text
	bg := t.FieldBg
	if focused {
		bg = t.Accent
		fg = ContrastOn(t.Accent)
	}
	return lipgloss.NewStyle().
		Foreground(fg).
		Background(bg).
		Bold(focused).
		Padding(0, 2).
		Render(label)
}

func truncate(s string, max int) string {
	if max <= 0 {
		return ""
	}
	rs := []rune(s)
	if len(rs) <= max {
		return s
	}
	if max <= 1 {
		return "…"
	}
	return string(rs[:max-1]) + "…"
}

func padKV(key, val string, width int) string {
	if width < 16 {
		return truncate(fmt.Sprintf("%s: %s", key, val), width)
	}
	kr := []rune(key)
	vr := []rune(val)
	if len(kr)+len(vr)+2 > width {
		avail := width - len(kr) - 2
		if avail < 6 {
			return truncate(key+": "+val, width)
		}
		val = truncate(val, avail)
		vr = []rune(val)
	}
	gap := width - len(kr) - len(vr)
	if gap < 1 {
		gap = 1
	}
	return key + strings.Repeat(" ", gap) + val
}
