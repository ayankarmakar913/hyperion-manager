package main

import (
	"fmt"
	"os"
	"strings"

	tea "github.com/charmbracelet/bubbletea"
	"hyperion-tui/internal/config"
	"hyperion-tui/internal/data"
	"hyperion-tui/internal/ui"
)

func main() {
	startTab := ui.TabHome
	noMouse := false
	for i := 1; i < len(os.Args); i++ {
		arg := os.Args[i]
		switch arg {
		case "-v", "--version":
			fmt.Printf("hyperion-tui v%s\n", config.AppVersion)
			return
		case "--no-mouse":
			noMouse = true
		case "--export-diag":
			settings := config.Load()
			out, err := data.ExportDiagnosticsReport(settings)
			if err != nil {
				fmt.Fprintf(os.Stderr, "Export failed: %v\n", err)
				os.Exit(1)
			}
			fmt.Println("Saved diagnostics report:")
			fmt.Println(out)
			return
		case "--tab":
			if i+1 < len(os.Args) {
				i++
				switch strings.ToLower(os.Args[i]) {
				case "home":
					startTab = ui.TabHome
				case "drives", "drive":
					startTab = ui.TabDrives
				case "hid", "usb":
					startTab = ui.TabHID
				case "diag", "diagnostics":
					startTab = ui.TabDiag
				case "settings", "setting":
					startTab = ui.TabSettings
				}
			}
		case "-h", "--help":
			fmt.Println("Hyperion Manager — Termux Bubble Tea TUI")
			fmt.Println("Usage: hyperion-ctl [options]")
			fmt.Println("  --tab <home|drives|hid|diag|settings>  Start on a specific tab")
			fmt.Println("  --no-mouse                             Disable mouse/touch events")
			fmt.Println("  --export-diag                          Export full diagnostics ZIP and exit")
			fmt.Println("  -v, --version                          Show version")
			return
		}
	}

	settings := config.Load()
	if noMouse {
		settings.MouseEnabled = false
	}
	model := ui.NewModel(settings, startTab)
	opts := []tea.ProgramOption{tea.WithAltScreen()}
	if settings.MouseEnabled {
		opts = append(opts, tea.WithMouseCellMotion())
	}
	p := tea.NewProgram(model, opts...)
	if _, err := p.Run(); err != nil {
		fmt.Fprintf(os.Stderr, "Error running Hyperion TUI: %v\n", err)
		os.Exit(1)
	}
}
