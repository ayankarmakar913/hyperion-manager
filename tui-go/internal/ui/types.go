package ui

import (
	"hyperion-tui/internal/config"
	"hyperion-tui/internal/data"
	"hyperion-tui/internal/root"
)

type Tab int

const (
	TabHome Tab = iota
	TabDrives
	TabHID
	TabDiag
	TabSettings
)

var TabLabels = []string{"Home", "Drives", "USB HID", "Diagnostics", "Settings"}
var TabShortLabels = []string{"Home", "Drv", "HID", "Diag", "Set"}

type rowAction int

const (
	actNone rowAction = iota
	actToggleSection
	actRefreshNow
	// Drives
	actToggleAutoMount
	actToggleDrive
	actDriveDetail
	actOpenCifs
	actOpenNfs
	actUnmountNet
	actToggleSaf
	actRemoveSaf
	actOpenAddSaf
	actCheckHelpers
	actViewAutoMountLog
	// HID
	actToggleHidKbd
	actToggleHidMouse
	// Diagnostics
	actToggleMissingOnly
	actOpenDiagSearch
	actClearDiagSearch
	// Settings
	actCycleTheme
	actPickToggleColor
	actPickButtonColor
	actPickAccentColor
	actToggleMouse
	actCheckUpdates
	actExportDiag
	actCheckRoot
	actOpenResetConfirm
	actShowRepoURL
)

type viewRow struct {
	text      string
	selectable bool
	action    rowAction
	key       string // section key, dev path, mount target, saf path, etc.
	index     int    // helper index (e.g. device index)
}

type modalKind int

const (
	modalNone modalKind = iota
	modalMount
	modalUnmount
	modalDriveDetail
	modalFormat
	modalLuksUnlock
	modalCifs
	modalNfs
	modalAddSaf
	modalAutoMountLog
	modalDiagSearch
	modalColorPicker
	modalResetConfirm
	modalResult
)

// Async Bubble Tea messages
type homeLoadedMsg struct{ info data.HomeDeviceInfo }
type drivesLoadedMsg struct {
	devices   []data.BlockDevice
	netMounts []data.ExternalMount
	saf       []data.SafRootEntry
	autoMount bool
	hasRoot   bool
}
type helpersLoadedMsg struct{ helpers []data.HelperStatus }
type hidLoadedMsg struct {
	status  data.HidStatus
	hasRoot bool
}
type diagLoadedMsg struct {
	kernel  data.KernelDiagnostics
	hw      data.HardwareDiagnostics
	hasRoot bool
}
type cmdDoneMsg struct {
	title     string
	res       root.CmdResult
	refresh   Tab
	logLine   string
	openAlert bool
}
type luksUnlockMsg struct {
	info data.LuksVolumeInfo
	err  error
}
type autoMountLogMsg struct{ lines []string }
type diagExportMsg struct {
	summary string
	err     error
}
type updateCheckMsg struct {
	rel *data.ReleaseInfo
	err error
}
type rootCheckMsg struct{ hasRoot bool }

// Keep settings import used cleanly in types if needed later
var _ = config.AppVersion
