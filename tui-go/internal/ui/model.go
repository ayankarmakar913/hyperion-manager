package ui

import (
	"fmt"
	"path"
	"strings"
	"time"

	"github.com/charmbracelet/bubbles/spinner"
	"github.com/charmbracelet/bubbles/textinput"
	tea "github.com/charmbracelet/bubbletea"
	"github.com/charmbracelet/lipgloss"
	"hyperion-tui/internal/config"
	"hyperion-tui/internal/data"
	"hyperion-tui/internal/root"
)

type Model struct {
	width    int
	height   int
	settings config.Settings
	theme    Theme

	activeTab Tab
	spinner   spinner.Model
	busyCount int
	hasRoot   bool

	// Per-tab cursor and scroll offset
	cursors [5]int
	scrolls [5]int
	// Remembered collapsible section states (default false = collapsed, matching app!)
	expanded map[string]bool

	// Cached tab data
	homeInfo   *data.HomeDeviceInfo
	devices    []data.BlockDevice
	netMounts  []data.ExternalMount
	safEntries []data.SafRootEntry
	autoMount  bool
	helpers    []data.HelperStatus
	driveLogs  []string
	hidStatus  *data.HidStatus
	kernelDiag *data.KernelDiagnostics
	hwDiag     *data.HardwareDiagnostics

	// Diagnostics filters
	missingOnly bool
	diagFilter  string

	// Transient toast/status line
	statusMsg   string
	statusIsErr bool

	// Current rendered rows (used for cursor & mouse click hit-testing)
	rows      []viewRow
	bodyTopY  int
	bodyRowsH int

	// Modal state
	modal           modalKind
	modalFocus      int
	modalTitle      string
	modalBody       string
	modalIsErr      bool
	modalTargetDev  *data.BlockDevice
	modalTargetPath string
	modalFsIndex    int
	modalReadOnly   bool
	modalLazy       bool
	modalColorSlot  string // "toggle" | "button" | "accent"
	modalLogLines   []string
	modalLogScroll  int
	inputs          []textinput.Model
}

func NewModel(settings config.Settings, startTab Tab) Model {
	sp := spinner.New()
	sp.Spinner = spinner.Dot
	t := BuildTheme(settings)
	sp.Style = lipgloss.NewStyle().Foreground(t.Accent)
	return Model{
		width:     60,
		height:    28,
		bodyTopY:  6,
		bodyRowsH: 20,
		settings:  settings,
		theme:     t,
		activeTab: startTab,
		spinner:   sp,
		autoMount: true,
		expanded: map[string]bool{
			"home_device": false,
			"home_kernel": false,
			"home_stack":  false,
			"home_quick":  false,
			"drv_logs":    false,
			"hid_details": false,
			"diag_kernel": false,
			"diag_usbn":   false,
			"diag_acm":    false,
			"diag_fw":     false,
			"set_appear":  false,
			"set_tools":   false,
		},
	}
}

func (m Model) Init() tea.Cmd {
	return tea.Batch(
		m.spinner.Tick,
		m.refreshTabCmd(m.activeTab),
	)
}

func (m *Model) addLog(msg string) {
	ts := time.Now().Format("15:04:05")
	m.driveLogs = append([]string{ts + " " + msg}, m.driveLogs...)
	if len(m.driveLogs) > 40 {
		m.driveLogs = m.driveLogs[:40]
	}
}

func (m *Model) setStatus(msg string, isErr bool) {
	m.statusMsg = msg
	m.statusIsErr = isErr
}

func (m *Model) refreshTabCmd(tab Tab) tea.Cmd {
	m.busyCount++
	switch tab {
	case TabHome:
		return func() tea.Msg {
			return homeLoadedMsg{info: data.LoadHomeInfo()}
		}
	case TabDrives:
		return func() tea.Msg {
			hr := root.HasRoot()
			if !hr {
				return drivesLoadedMsg{hasRoot: false}
			}
			return drivesLoadedMsg{
				devices:   data.DetectRemovableBlocks(),
				netMounts: data.GetNetworkMounts(),
				saf:       data.GetSafEntries(),
				autoMount: data.GetAutoMountEnabled(),
				hasRoot:   true,
			}
		}
	case TabHID:
		return func() tea.Msg {
			hr := root.HasRoot()
			if !hr {
				return hidLoadedMsg{hasRoot: false}
			}
			return hidLoadedMsg{status: data.GetHidStatus(), hasRoot: true}
		}
	case TabDiag:
		return func() tea.Msg {
			hr := root.HasRoot()
			if !hr {
				return diagLoadedMsg{hasRoot: false}
			}
			return diagLoadedMsg{
				kernel:  data.GetKernelDiagnostics(),
				hw:      data.GetHardwareDiagnostics(),
				hasRoot: true,
			}
		}
	default:
		return func() tea.Msg {
			return rootCheckMsg{hasRoot: root.HasRoot()}
		}
	}
}

func (m *Model) switchTab(next Tab) tea.Cmd {
	if next < TabHome || next > TabSettings {
		return nil
	}
	if next == m.activeTab {
		return nil
	}
	m.activeTab = next
	m.rebuildRows()
	m.ensureCursorVisible()
	return m.refreshTabCmd(next)
}

func (m Model) Update(msg tea.Msg) (tea.Model, tea.Cmd) {
	switch msg := msg.(type) {
	case tea.WindowSizeMsg:
		m.width = msg.Width
		m.height = msg.Height
		if m.width < 32 {
			m.width = 32
		}
		if m.height < 14 {
			m.height = 14
		}
		m.bodyTopY = 6
		m.bodyRowsH = m.height - 8
		if m.bodyRowsH < 4 {
			m.bodyRowsH = 4
		}
		m.rebuildRows()
		m.ensureCursorVisible()
		return m, nil

	case spinner.TickMsg:
		var cmd tea.Cmd
		m.spinner, cmd = m.spinner.Update(msg)
		return m, cmd

	case homeLoadedMsg:
		if m.busyCount > 0 {
			m.busyCount--
		}
		m.homeInfo = &msg.info
		m.hasRoot = msg.info.HasRoot
		if msg.info.HasRoot {
			m.setStatus("Home refreshed", false)
		} else {
			m.setStatus("Root missing — grant root and press [r]", true)
		}
		m.rebuildRows()
		m.clampCursor()
		return m, nil

	case drivesLoadedMsg:
		if m.busyCount > 0 {
			m.busyCount--
		}
		m.hasRoot = msg.hasRoot
		if msg.hasRoot {
			m.devices = msg.devices
			m.netMounts = msg.netMounts
			m.safEntries = msg.saf
			m.autoMount = msg.autoMount
			m.setStatus(fmt.Sprintf("%d drive(s), %d net, %d SAF", len(msg.devices), len(msg.netMounts), len(msg.saf)), false)
		} else {
			m.setStatus("Root missing — grant root and press [r]", true)
		}
		m.rebuildRows()
		m.clampCursor()
		return m, nil

	case helpersLoadedMsg:
		if m.busyCount > 0 {
			m.busyCount--
		}
		m.helpers = msg.helpers
		m.expanded["drv_logs"] = true
		m.addLog(fmt.Sprintf("Checked %d helper binaries", len(msg.helpers)))
		m.setStatus("Helpers checked", false)
		m.rebuildRows()
		return m, nil

	case hidLoadedMsg:
		if m.busyCount > 0 {
			m.busyCount--
		}
		m.hasRoot = msg.hasRoot
		if msg.hasRoot {
			m.hidStatus = &msg.status
			m.setStatus("USB HID status updated", false)
		} else {
			m.setStatus("Root missing — grant root and press [r]", true)
		}
		m.rebuildRows()
		m.clampCursor()
		return m, nil

	case diagLoadedMsg:
		if m.busyCount > 0 {
			m.busyCount--
		}
		m.hasRoot = msg.hasRoot
		if msg.hasRoot {
			m.kernelDiag = &msg.kernel
			m.hwDiag = &msg.hw
			m.setStatus(fmt.Sprintf("Kernel %s (%d flags)", msg.kernel.Uname, len(msg.kernel.ConfigEntries)), false)
		} else {
			m.setStatus("Root missing — grant root and press [r]", true)
		}
		m.rebuildRows()
		m.clampCursor()
		return m, nil

	case cmdDoneMsg:
		if m.busyCount > 0 {
			m.busyCount--
		}
		if msg.logLine != "" {
			m.addLog(msg.logLine)
		}
		if !msg.res.Success || msg.openAlert {
			body := msg.res.Text()
			if body == "" {
				if msg.res.Success {
					body = "Done."
				} else {
					body = fmt.Sprintf("Command failed (exit %d).", msg.res.Code)
				}
			}
			m.openResultModal(msg.title, body, !msg.res.Success)
		}
		if msg.res.Success {
			m.setStatus(msg.title+": OK", false)
		} else {
			m.setStatus(msg.title+": failed", true)
		}
		return m, m.refreshTabCmd(msg.refresh)

	case luksUnlockMsg:
		if m.busyCount > 0 {
			m.busyCount--
		}
		if msg.err != nil {
			m.addLog("LUKS unlock failed: " + msg.err.Error())
			m.openResultModal("LUKS2 Unlock Failed", msg.err.Error(), true)
			m.setStatus("LUKS2 unlock failed", true)
			return m, nil
		}
		detail := fmt.Sprintf("Unlocked %s\nMapper : /dev/mapper/%s\nFS     : %s\nMount  : %s\nLink   : %s",
			msg.info.Device, msg.info.Mapper, msg.info.FSType, msg.info.MountPoint, msg.info.LinkPath)
		m.addLog("Unlocked LUKS2 " + msg.info.Label + " -> " + msg.info.MountPoint)
		m.openResultModal("LUKS2 Unlocked", detail, false)
		m.setStatus("LUKS2 unlocked", false)
		return m, m.refreshTabCmd(TabDrives)

	case autoMountLogMsg:
		if m.busyCount > 0 {
			m.busyCount--
		}
		m.modal = modalAutoMountLog
		m.modalTitle = "AutoMount Log"
		m.modalLogLines = msg.lines
		m.modalLogScroll = len(msg.lines)
		return m, nil

	case diagExportMsg:
		if m.busyCount > 0 {
			m.busyCount--
		}
		if msg.err != nil {
			m.openResultModal("Export Failed", msg.err.Error(), true)
			m.setStatus("Export failed", true)
		} else {
			m.openResultModal("Report Saved", msg.summary, false)
			m.setStatus("Diagnostics ZIP exported", false)
		}
		return m, nil

	case updateCheckMsg:
		if m.busyCount > 0 {
			m.busyCount--
		}
		ch := "Stable"
		if config.IsPrerelease {
			ch = "Beta"
		}
		if msg.err != nil {
			m.openResultModal("Update Check", msg.err.Error(), true)
			return m, nil
		}
		if msg.rel == nil || !msg.rel.IsNewer {
			m.openResultModal("Up to Date", fmt.Sprintf("Hyperion TUI v%s (%s channel) is up to date.", config.AppVersion, ch), false)
			return m, nil
		}
		body := fmt.Sprintf("New %s release available: %s\n%s\n\n%s\n\n%s",
			ch, msg.rel.TagName, msg.rel.Title, msg.rel.HTMLURL, truncate(msg.rel.Changelog, 360))
		m.openResultModal("Update Available", body, false)
		return m, nil

	case rootCheckMsg:
		if m.busyCount > 0 {
			m.busyCount--
		}
		m.hasRoot = msg.hasRoot
		if msg.hasRoot {
			m.setStatus("Root access granted", false)
		} else {
			m.setStatus("Root missing — grant root in KernelSU/Magisk/APatch", true)
		}
		m.rebuildRows()
		return m, nil

	case tea.MouseMsg:
		return m.handleMouse(msg)

	case tea.KeyMsg:
		if m.modal != modalNone {
			return m.handleModalKey(msg)
		}
		return m.handleMainKey(msg)
	}
	return m, nil
}

func (m *Model) handleMainKey(msg tea.KeyMsg) (tea.Model, tea.Cmd) {
	switch msg.String() {
	case "q", "ctrl+c":
		return m, tea.Quit
	case "1":
		return m, m.switchTab(TabHome)
	case "2":
		return m, m.switchTab(TabDrives)
	case "3":
		return m, m.switchTab(TabHID)
	case "4":
		return m, m.switchTab(TabDiag)
	case "5":
		return m, m.switchTab(TabSettings)
	case "tab", "right", "l":
		next := Tab((int(m.activeTab) + 1) % 5)
		return m, m.switchTab(next)
	case "shift+tab", "left", "h":
		prev := Tab((int(m.activeTab) + 4) % 5)
		return m, m.switchTab(prev)
	case "up", "k":
		m.moveCursor(-1)
		return m, nil
	case "down", "j":
		m.moveCursor(1)
		return m, nil
	case "pgup", "ctrl+u":
		m.moveCursor(-8)
		return m, nil
	case "pgdown", "ctrl+d":
		m.moveCursor(8)
		return m, nil
	case "home", "g":
		m.cursors[m.activeTab] = m.firstSelectable()
		m.scrolls[m.activeTab] = 0
		return m, nil
	case "end", "G":
		m.cursors[m.activeTab] = m.lastSelectable()
		m.ensureCursorVisible()
		return m, nil
	case "r":
		m.setStatus("Refreshing…", false)
		return m, m.refreshTabCmd(m.activeTab)
	case "/":
		if m.activeTab == TabDiag {
			m.openDiagSearchModal()
			return m, nil
		}
	case "m":
		if m.activeTab == TabDiag {
			m.missingOnly = !m.missingOnly
			m.expanded["diag_kernel"] = true
			m.rebuildRows()
			return m, nil
		}
	case "esc":
		if m.activeTab == TabDiag && m.diagFilter != "" {
			m.diagFilter = ""
			m.rebuildRows()
			return m, nil
		}
	case "d":
		if m.activeTab == TabDrives {
			row := m.currentRow()
			if row != nil && (row.action == actToggleDrive || row.action == actDriveDetail) && row.index >= 0 && row.index < len(m.devices) {
				d := m.devices[row.index]
				m.openDriveDetailModal(&d)
				return m, nil
			}
		}
	case "x", "delete", "backspace":
		if m.activeTab == TabDrives {
			row := m.currentRow()
			if row != nil && (row.action == actToggleSaf || row.action == actRemoveSaf) {
				return m, m.execSafRemove(row.key)
			}
		}
	case "enter", " ":
		row := m.currentRow()
		if row != nil {
			return m.activateRow(*row)
		}
	}
	return m, nil
}

func (m *Model) handleMouse(msg tea.MouseMsg) (tea.Model, tea.Cmd) {
	if msg.Button == tea.MouseButtonWheelUp {
		if m.modal == modalAutoMountLog {
			m.modalLogScroll -= 3
			if m.modalLogScroll < 0 {
				m.modalLogScroll = 0
			}
			return m, nil
		}
		if m.modal == modalNone {
			m.moveCursor(-2)
		}
		return m, nil
	}
	if msg.Button == tea.MouseButtonWheelDown {
		if m.modal == modalAutoMountLog {
			m.modalLogScroll += 3
			return m, nil
		}
		if m.modal == modalNone {
			m.moveCursor(2)
		}
		return m, nil
	}
	if msg.Action != tea.MouseActionPress || msg.Button != tea.MouseButtonLeft {
		return m, nil
	}
	if m.modal != modalNone {
		if m.modal == modalResult || m.modal == modalAutoMountLog {
			m.modal = modalNone
		}
		return m, nil
	}
	// Tab bar is rendered on row y == 3 (header pill = rows 0..2, tab bar = rows 3..5)
	if msg.Y >= 3 && msg.Y <= 5 {
		tabW := m.width / 5
		if tabW < 1 {
			tabW = 1
		}
		idx := msg.X / tabW
		if idx >= 0 && idx < 5 {
			return m, m.switchTab(Tab(idx))
		}
	}
	// Body row click
	if msg.Y >= m.bodyTopY && msg.Y < m.bodyTopY+m.bodyRowsH {
		rowIdx := m.scrolls[m.activeTab] + (msg.Y - m.bodyTopY)
		if rowIdx >= 0 && rowIdx < len(m.rows) && m.rows[rowIdx].selectable {
			m.cursors[m.activeTab] = rowIdx
			return m.activateRow(m.rows[rowIdx])
		}
	}
	return m, nil
}

func (m *Model) activateRow(row viewRow) (tea.Model, tea.Cmd) {
	switch row.action {
	case actToggleSection:
		m.expanded[row.key] = !m.expanded[row.key]
		m.rebuildRows()
		m.clampCursor()
		return m, nil
	case actRefreshNow:
		return m, m.refreshTabCmd(m.activeTab)
	case actToggleAutoMount:
		next := !m.autoMount
		m.autoMount = next
		m.busyCount++
		return m, func() tea.Msg {
			res := data.SetAutoMountEnabled(next)
			label := "OFF"
			if next {
				label = "ON"
			}
			return cmdDoneMsg{title: "Auto-Mount " + label, res: res, refresh: TabDrives, logLine: "Auto-mount set to " + label}
		}
	case actToggleDrive:
		if row.index < 0 || row.index >= len(m.devices) {
			return m, nil
		}
		dev := m.devices[row.index]
		if len(dev.Mounts) == 0 {
			if dev.IsLuks() {
				m.openLuksModal(&dev)
			} else {
				m.openMountModal(&dev)
			}
			return m, nil
		}
		if dev.IsLuks() {
			m.busyCount++
			target := strings.SplitN(dev.Mounts[0], " (", 2)[0]
			return m, func() tea.Msg {
				uuid := dev.UUID
				if uuid == "" {
					uuid = root.Exec("blkid -s UUID -o value " + root.ShQuote(dev.Path) + " 2>/dev/null | head -n 1").Text()
				}
				mapper := data.DefaultMapperName(uuid)
				res := data.LockAndEject(uuid, mapper, target)
				return cmdDoneMsg{title: "Lock & Eject " + dev.Name, res: res, refresh: TabDrives, logLine: "Locked & ejected " + dev.Name}
			}
		}
		target := strings.SplitN(dev.Mounts[0], " (", 2)[0]
		m.openUnmountModal(target)
		return m, nil
	case actDriveDetail:
		if row.index >= 0 && row.index < len(m.devices) {
			dev := m.devices[row.index]
			m.openDriveDetailModal(&dev)
		}
		return m, nil
	case actOpenCifs:
		m.openCifsModal()
		return m, nil
	case actOpenNfs:
		m.openNfsModal()
		return m, nil
	case actUnmountNet:
		m.openUnmountModal(row.key)
		return m, nil
	case actToggleSaf:
		var next bool
		for _, e := range m.safEntries {
			if e.Path == row.key {
				next = !e.Enabled
				break
			}
		}
		p := row.key
		m.busyCount++
		return m, func() tea.Msg {
			res := data.SetSafRootEnabled(p, next)
			state := "OFF"
			if next {
				state = "ON"
			}
			return cmdDoneMsg{title: "SAF " + state, res: res, refresh: TabDrives, logLine: "SAF " + p + " -> " + state}
		}
	case actRemoveSaf:
		return m, m.execSafRemove(row.key)
	case actOpenAddSaf:
		m.openAddSafModal()
		return m, nil
	case actCheckHelpers:
		m.busyCount++
		return m, func() tea.Msg { return helpersLoadedMsg{helpers: data.CheckHelpers()} }
	case actViewAutoMountLog:
		m.busyCount++
		return m, func() tea.Msg { return autoMountLogMsg{lines: data.ReadAutoMountLog(120)} }
	case actToggleHidKbd:
		kbd := !(m.hidStatus != nil && m.hidStatus.KbdLinked)
		mouse := m.hidStatus != nil && m.hidStatus.MouseLinked
		m.busyCount++
		return m, func() tea.Msg {
			res := data.SetHidEnabled(kbd, mouse)
			return cmdDoneMsg{title: "USB HID Keyboard", res: res, refresh: TabHID}
		}
	case actToggleHidMouse:
		kbd := m.hidStatus != nil && m.hidStatus.KbdLinked
		mouse := !(m.hidStatus != nil && m.hidStatus.MouseLinked)
		m.busyCount++
		return m, func() tea.Msg {
			res := data.SetHidEnabled(kbd, mouse)
			return cmdDoneMsg{title: "USB HID Mouse", res: res, refresh: TabHID}
		}
	case actToggleMissingOnly:
		m.missingOnly = !m.missingOnly
		m.rebuildRows()
		return m, nil
	case actOpenDiagSearch:
		m.openDiagSearchModal()
		return m, nil
	case actClearDiagSearch:
		m.diagFilter = ""
		m.rebuildRows()
		return m, nil
	case actCycleTheme:
		switch m.settings.ThemeMode {
		case config.ThemeDark:
			m.settings.ThemeMode = config.ThemeAMOLED
		case config.ThemeAMOLED:
			m.settings.ThemeMode = config.ThemeLight
		default:
			m.settings.ThemeMode = config.ThemeDark
		}
		m.applySettings()
		return m, nil
	case actPickToggleColor:
		m.openColorModal("toggle", "Toggle Color", m.settings.ToggleColorHex)
		return m, nil
	case actPickButtonColor:
		m.openColorModal("button", "Button Color", m.settings.ButtonColorHex)
		return m, nil
	case actPickAccentColor:
		m.openColorModal("accent", "Accent Color", m.settings.AccentColorHex)
		return m, nil
	case actToggleMouse:
		m.settings.MouseEnabled = !m.settings.MouseEnabled
		m.applySettings()
		m.setStatus("Restart hyperion-ctl to apply mouse toggle", false)
		return m, nil
	case actCheckUpdates:
		m.busyCount++
		return m, func() tea.Msg {
			rel, err := data.CheckLatestRelease()
			return updateCheckMsg{rel: rel, err: err}
		}
	case actExportDiag:
		m.busyCount++
		st := m.settings
		return m, func() tea.Msg {
			sum, err := data.ExportDiagnosticsReport(st)
			return diagExportMsg{summary: sum, err: err}
		}
	case actCheckRoot:
		m.busyCount++
		return m, func() tea.Msg { return rootCheckMsg{hasRoot: root.HasRoot()} }
	case actOpenResetConfirm:
		m.modal = modalResetConfirm
		m.modalTitle = "Reset Settings"
		m.modalFocus = 1
		return m, nil
	case actShowRepoURL:
		m.openResultModal("Repository", config.RepoURL, false)
		return m, nil
	}
	return m, nil
}

func (m *Model) execSafRemove(p string) tea.Cmd {
	m.busyCount++
	return func() tea.Msg {
		res := data.RemoveSafRoot(p)
		return cmdDoneMsg{title: "Remove SAF", res: res, refresh: TabDrives, logLine: "Removed SAF " + p}
	}
}

func (m *Model) applySettings() {
	m.theme = BuildTheme(m.settings)
	m.spinner.Style = lipgloss.NewStyle().Foreground(m.theme.Accent)
	_ = config.Save(m.settings)
	m.rebuildRows()
}

// --- Modal openers ---

func newInput(placeholder, value string, echo textinput.EchoMode) textinput.Model {
	ti := textinput.New()
	ti.Placeholder = placeholder
	ti.SetValue(value)
	ti.EchoMode = echo
	ti.CharLimit = 256
	ti.Width = 36
	return ti
}

func (m *Model) openResultModal(title, body string, isErr bool) {
	m.modal = modalResult
	m.modalTitle = title
	m.modalBody = body
	m.modalIsErr = isErr
}

func (m *Model) openMountModal(dev *data.BlockDevice) {
	d := *dev
	m.modal = modalMount
	m.modalTitle = "Mount " + d.Name
	m.modalTargetDev = &d
	m.modalFsIndex = 0
	for i, opt := range data.MountFSOptions {
		if opt.Key == strings.ToLower(d.FSType) {
			m.modalFsIndex = i
			break
		}
	}
	m.modalReadOnly = d.ReadOnly
	defName := data.SanitizeName(d.Label)
	if defName == "" {
		defName = d.Name
	}
	ti := newInput("/mnt/media_rw/usb", data.DefaultMntRoot+"/"+defName, textinput.EchoNormal)
	m.inputs = []textinput.Model{ti}
	m.modalFocus = 0
}

func (m *Model) openUnmountModal(target string) {
	m.modal = modalUnmount
	m.modalTitle = "Unmount Drive"
	m.modalTargetPath = target
	m.modalLazy = false
	m.modalFocus = 0
}

func (m *Model) openDriveDetailModal(dev *data.BlockDevice) {
	d := *dev
	m.modal = modalDriveDetail
	m.modalTitle = d.Name + " Details"
	m.modalTargetDev = &d
	m.modalFocus = 0
}

func (m *Model) openFormatModal(dev *data.BlockDevice) {
	d := *dev
	m.modal = modalFormat
	m.modalTitle = "FORMAT " + d.Name + " (DESTRUCTIVE)"
	m.modalTargetDev = &d
	m.modalFsIndex = 0
	ti := newInput("Type FORMAT to confirm", "", textinput.EchoNormal)
	m.inputs = []textinput.Model{ti}
	m.modalFocus = 0
}

func (m *Model) openLuksModal(dev *data.BlockDevice) {
	d := *dev
	m.modal = modalLuksUnlock
	m.modalTitle = "Unlock LUKS2: " + d.Name
	m.modalTargetDev = &d
	ti := newInput("Passphrase (sent via stdin)", "", textinput.EchoPassword)
	ti.Focus()
	m.inputs = []textinput.Model{ti}
	m.modalFocus = 0
}

func (m *Model) openCifsModal() {
	m.modal = modalCifs
	m.modalTitle = "Mount SMB / CIFS Share"
	s := newInput("//192.168.1.10/Share", "", textinput.EchoNormal)
	mnt := newInput("/mnt/media_rw/smb", data.DefaultMntRoot+"/smb", textinput.EchoNormal)
	user := newInput("guest (or username)", "guest", textinput.EchoNormal)
	pass := newInput("password (optional)", "", textinput.EchoPassword)
	ver := newInput("3.0 / 2.1 / 2.0 / 1.0", "3.0", textinput.EchoNormal)
	s.Focus()
	m.inputs = []textinput.Model{s, mnt, user, pass, ver}
	m.modalFocus = 0
}

func (m *Model) openNfsModal() {
	m.modal = modalNfs
	m.modalTitle = "Mount NFS Export"
	exp := newInput("192.168.1.10:/srv/nfs", "", textinput.EchoNormal)
	mnt := newInput("/mnt/media_rw/nfs", data.DefaultMntRoot+"/nfs", textinput.EchoNormal)
	opts := newInput("nolock,vers=3", "nolock,vers=3", textinput.EchoNormal)
	exp.Focus()
	m.inputs = []textinput.Model{exp, mnt, opts}
	m.modalFocus = 0
}

func (m *Model) openAddSafModal() {
	m.modal = modalAddSaf
	m.modalTitle = "Add Directory to SAF"
	ti := newInput("/mnt/media_rw/usb", data.DefaultMntRoot+"/", textinput.EchoNormal)
	ti.Focus()
	m.inputs = []textinput.Model{ti}
	m.modalFocus = 0
}

func (m *Model) openDiagSearchModal() {
	m.modal = modalDiagSearch
	m.modalTitle = "Filter Kernel Config"
	ti := newInput("e.g. WIREGUARD, BTRFS, HID", m.diagFilter, textinput.EchoNormal)
	ti.Focus()
	m.inputs = []textinput.Model{ti}
	m.modalFocus = 0
}

func (m *Model) openColorModal(slot, title, currentHex string) {
	m.modal = modalColorPicker
	m.modalTitle = title
	m.modalColorSlot = slot
	m.modalFocus = 0
	for i, p := range config.ColorPresets {
		if strings.EqualFold(p.Hex, currentHex) {
			m.modalFocus = i
			break
		}
	}
}

func (m *Model) focusModalInputs() {
	for i := range m.inputs {
		if i == m.modalFocus {
			m.inputs[i].Focus()
		} else {
			m.inputs[i].Blur()
		}
	}
}

func (m *Model) handleModalKey(msg tea.KeyMsg) (tea.Model, tea.Cmd) {
	k := msg.String()
	if k == "ctrl+c" {
		return m, tea.Quit
	}
	if k == "esc" {
		m.modal = modalNone
		m.inputs = nil
		return m, nil
	}

	switch m.modal {
	case modalResult:
		if k == "enter" || k == " " || k == "q" {
			m.modal = modalNone
		}
		return m, nil

	case modalAutoMountLog:
		switch k {
		case "up", "k":
			if m.modalLogScroll > 0 {
				m.modalLogScroll--
			}
		case "down", "j":
			m.modalLogScroll++
		case "enter", "q":
			m.modal = modalNone
		}
		return m, nil

	case modalResetConfirm:
		switch k {
		case "left", "right", "tab", "h", "l":
			m.modalFocus = 1 - m.modalFocus
		case "enter":
			if m.modalFocus == 0 {
				m.settings = config.DefaultSettings()
				m.applySettings()
				m.setStatus("Settings reset to defaults", false)
			}
			m.modal = modalNone
		}
		return m, nil

	case modalColorPicker:
		switch k {
		case "up", "k":
			if m.modalFocus > 0 {
				m.modalFocus--
			}
		case "down", "j":
			if m.modalFocus < len(config.ColorPresets)-1 {
				m.modalFocus++
			}
		case "enter":
			hex := config.ColorPresets[m.modalFocus].Hex
			switch m.modalColorSlot {
			case "toggle":
				m.settings.ToggleColorHex = hex
			case "button":
				m.settings.ButtonColorHex = hex
			case "accent":
				m.settings.AccentColorHex = hex
			}
			m.applySettings()
			m.modal = modalNone
		}
		return m, nil

	case modalDriveDetail:
		switch k {
		case "left", "right", "tab", "h", "l":
			m.modalFocus = 1 - m.modalFocus
		case "enter":
			dev := m.modalTargetDev
			m.modal = modalNone
			if m.modalFocus == 1 && dev != nil {
				m.openFormatModal(dev)
			}
		}
		return m, nil

	case modalUnmount:
		switch k {
		case "tab", "down", "j":
			m.modalFocus = (m.modalFocus + 1) % 3
		case "shift+tab", "up", "k":
			m.modalFocus = (m.modalFocus + 2) % 3
		case " ":
			if m.modalFocus == 0 {
				m.modalLazy = !m.modalLazy
			}
		case "enter":
			if m.modalFocus == 0 {
				m.modalLazy = !m.modalLazy
				return m, nil
			}
			target := m.modalTargetPath
			lazy := m.modalLazy
			m.modal = modalNone
			if m.modalFocus == 1 {
				m.busyCount++
				return m, func() tea.Msg {
					res := data.UnmountPath(target, lazy)
					return cmdDoneMsg{title: "Unmount " + path.Base(target), res: res, refresh: TabDrives, logLine: "Unmounted " + target}
				}
			}
		}
		return m, nil

	case modalMount:
		// 0=FS picker, 1=Mountpoint input, 2=RO toggle, 3=Mount btn, 4=Cancel btn
		if m.modalFocus == 1 && k != "tab" && k != "shift+tab" && k != "enter" && k != "up" && k != "down" {
			var cmd tea.Cmd
			m.inputs[0], cmd = m.inputs[0].Update(msg)
			return m, cmd
		}
		switch k {
		case "tab", "down":
			m.modalFocus = (m.modalFocus + 1) % 5
			if m.modalFocus == 1 {
				m.inputs[0].Focus()
			} else {
				m.inputs[0].Blur()
			}
		case "shift+tab", "up":
			m.modalFocus = (m.modalFocus + 4) % 5
			if m.modalFocus == 1 {
				m.inputs[0].Focus()
			} else {
				m.inputs[0].Blur()
			}
		case "left", "h":
			if m.modalFocus == 0 {
				m.modalFsIndex = (m.modalFsIndex + len(data.MountFSOptions) - 1) % len(data.MountFSOptions)
			}
		case "right", "l":
			if m.modalFocus == 0 {
				m.modalFsIndex = (m.modalFsIndex + 1) % len(data.MountFSOptions)
			}
		case " ":
			if m.modalFocus == 2 {
				m.modalReadOnly = !m.modalReadOnly
			}
		case "enter":
			if m.modalFocus == 2 {
				m.modalReadOnly = !m.modalReadOnly
				return m, nil
			}
			if m.modalFocus == 4 {
				m.modal = modalNone
				m.inputs = nil
				return m, nil
			}
			dev := *m.modalTargetDev
			fsKey := data.MountFSOptions[m.modalFsIndex].Key
			mnt := m.inputs[0].Value()
			ro := m.modalReadOnly
			m.modal = modalNone
			m.inputs = nil
			m.busyCount++
			return m, func() tea.Msg {
				res := data.MountDevice(dev, fsKey, mnt, ro)
				return cmdDoneMsg{title: "Mount " + dev.Name, res: res, refresh: TabDrives, logLine: "Mounted " + dev.Name + " -> " + mnt}
			}
		}
		return m, nil

	case modalFormat:
		// 0=FS picker, 1=Confirm input ("FORMAT"), 2=Format btn, 3=Cancel btn
		if m.modalFocus == 1 && k != "tab" && k != "shift+tab" && k != "enter" && k != "up" && k != "down" {
			var cmd tea.Cmd
			m.inputs[0], cmd = m.inputs[0].Update(msg)
			return m, cmd
		}
		switch k {
		case "tab", "down":
			m.modalFocus = (m.modalFocus + 1) % 4
			if m.modalFocus == 1 {
				m.inputs[0].Focus()
			} else {
				m.inputs[0].Blur()
			}
		case "shift+tab", "up":
			m.modalFocus = (m.modalFocus + 3) % 4
			if m.modalFocus == 1 {
				m.inputs[0].Focus()
			} else {
				m.inputs[0].Blur()
			}
		case "left", "h":
			if m.modalFocus == 0 {
				m.modalFsIndex = (m.modalFsIndex + len(data.FormatFSOptions) - 1) % len(data.FormatFSOptions)
			}
		case "right", "l":
			if m.modalFocus == 0 {
				m.modalFsIndex = (m.modalFsIndex + 1) % len(data.FormatFSOptions)
			}
		case "enter":
			if m.modalFocus == 3 {
				m.modal = modalNone
				m.inputs = nil
				return m, nil
			}
			if strings.TrimSpace(m.inputs[0].Value()) != "FORMAT" {
				m.setStatus("Type FORMAT in caps to confirm wipe", true)
				return m, nil
			}
			dev := *m.modalTargetDev
			fsKey := data.FormatFSOptions[m.modalFsIndex].Key
			m.modal = modalNone
			m.inputs = nil
			m.busyCount++
			return m, func() tea.Msg {
				res := data.FormatDevice(dev, fsKey)
				return cmdDoneMsg{title: "Format " + dev.Name, res: res, refresh: TabDrives, logLine: "Formatted " + dev.Name + " as " + fsKey, openAlert: true}
			}
		}
		return m, nil

	case modalLuksUnlock:
		switch k {
		case "enter":
			pw := []byte(m.inputs[0].Value())
			dev := *m.modalTargetDev
			m.modal = modalNone
			m.inputs = nil
			if len(pw) == 0 {
				m.setStatus("Passphrase cannot be empty", true)
				return m, nil
			}
			m.busyCount++
			return m, func() tea.Msg {
				info, err := data.UnlockAndMount(dev.Path, dev.UUID, pw)
				return luksUnlockMsg{info: info, err: err}
			}
		default:
			var cmd tea.Cmd
			m.inputs[0], cmd = m.inputs[0].Update(msg)
			return m, cmd
		}

	case modalCifs:
		switch k {
		case "tab", "down":
			m.modalFocus = (m.modalFocus + 1) % len(m.inputs)
			m.focusModalInputs()
			return m, nil
		case "shift+tab", "up":
			m.modalFocus = (m.modalFocus + len(m.inputs) - 1) % len(m.inputs)
			m.focusModalInputs()
			return m, nil
		case "enter":
			share := m.inputs[0].Value()
			mnt := m.inputs[1].Value()
			user := m.inputs[2].Value()
			pass := m.inputs[3].Value()
			ver := m.inputs[4].Value()
			m.modal = modalNone
			m.inputs = nil
			m.busyCount++
			return m, func() tea.Msg {
				res := data.MountCifs(share, mnt, user, pass, ver)
				return cmdDoneMsg{title: "Mount SMB/CIFS", res: res, refresh: TabDrives, logLine: "SMB " + share + " -> " + mnt}
			}
		default:
			var cmd tea.Cmd
			m.inputs[m.modalFocus], cmd = m.inputs[m.modalFocus].Update(msg)
			return m, cmd
		}

	case modalNfs:
		switch k {
		case "tab", "down":
			m.modalFocus = (m.modalFocus + 1) % len(m.inputs)
			m.focusModalInputs()
			return m, nil
		case "shift+tab", "up":
			m.modalFocus = (m.modalFocus + len(m.inputs) - 1) % len(m.inputs)
			m.focusModalInputs()
			return m, nil
		case "enter":
			exp := m.inputs[0].Value()
			mnt := m.inputs[1].Value()
			opts := m.inputs[2].Value()
			m.modal = modalNone
			m.inputs = nil
			m.busyCount++
			return m, func() tea.Msg {
				res := data.MountNfs(exp, mnt, opts)
				return cmdDoneMsg{title: "Mount NFS", res: res, refresh: TabDrives, logLine: "NFS " + exp + " -> " + mnt}
			}
		default:
			var cmd tea.Cmd
			m.inputs[m.modalFocus], cmd = m.inputs[m.modalFocus].Update(msg)
			return m, cmd
		}

	case modalAddSaf:
		switch k {
		case "enter":
			p := m.inputs[0].Value()
			m.modal = modalNone
			m.inputs = nil
			m.busyCount++
			return m, func() tea.Msg {
				res := data.AddSafRoot(p)
				return cmdDoneMsg{title: "Add SAF Root", res: res, refresh: TabDrives, logLine: "Added SAF " + p}
			}
		default:
			var cmd tea.Cmd
			m.inputs[0], cmd = m.inputs[0].Update(msg)
			return m, cmd
		}

	case modalDiagSearch:
		switch k {
		case "enter":
			m.diagFilter = strings.TrimSpace(m.inputs[0].Value())
			m.expanded["diag_kernel"] = true
			m.modal = modalNone
			m.inputs = nil
			m.rebuildRows()
			return m, nil
		default:
			var cmd tea.Cmd
			m.inputs[0], cmd = m.inputs[0].Update(msg)
			return m, cmd
		}
	}
	return m, nil
}

// --- Cursor & Scroll helpers ---

func (m *Model) currentRow() *viewRow {
	c := m.cursors[m.activeTab]
	if c >= 0 && c < len(m.rows) && m.rows[c].selectable {
		return &m.rows[c]
	}
	return nil
}

func (m *Model) firstSelectable() int {
	for i, r := range m.rows {
		if r.selectable {
			return i
		}
	}
	return 0
}

func (m *Model) lastSelectable() int {
	for i := len(m.rows) - 1; i >= 0; i-- {
		if m.rows[i].selectable {
			return i
		}
	}
	return 0
}

func (m *Model) clampCursor() {
	if len(m.rows) == 0 {
		m.cursors[m.activeTab] = 0
		m.scrolls[m.activeTab] = 0
		return
	}
	c := m.cursors[m.activeTab]
	if c < 0 {
		c = 0
	}
	if c >= len(m.rows) {
		c = len(m.rows) - 1
	}
	if !m.rows[c].selectable {
		found := -1
		for i := c; i < len(m.rows); i++ {
			if m.rows[i].selectable {
				found = i
				break
			}
		}
		if found < 0 {
			for i := c; i >= 0; i-- {
				if m.rows[i].selectable {
					found = i
					break
				}
			}
		}
		if found >= 0 {
			c = found
		}
	}
	m.cursors[m.activeTab] = c
	m.ensureCursorVisible()
}

func (m *Model) moveCursor(delta int) {
	if len(m.rows) == 0 {
		return
	}
	c := m.cursors[m.activeTab]
	if delta > 0 {
		steps := delta
		for i := c + 1; i < len(m.rows) && steps > 0; i++ {
			if m.rows[i].selectable {
				c = i
				steps--
			}
		}
	} else {
		steps := -delta
		for i := c - 1; i >= 0 && steps > 0; i-- {
			if m.rows[i].selectable {
				c = i
				steps--
			}
		}
	}
	m.cursors[m.activeTab] = c
	m.ensureCursorVisible()
}

func (m *Model) ensureCursorVisible() {
	vh := m.bodyRowsH
	if vh < 4 {
		vh = 4
	}
	c := m.cursors[m.activeTab]
	s := m.scrolls[m.activeTab]
	if c < s {
		s = c
	}
	if c >= s+vh {
		s = c - vh + 1
	}
	maxS := len(m.rows) - vh
	if maxS < 0 {
		maxS = 0
	}
	if s > maxS {
		s = maxS
	}
	if s < 0 {
		s = 0
	}
	m.scrolls[m.activeTab] = s
}
