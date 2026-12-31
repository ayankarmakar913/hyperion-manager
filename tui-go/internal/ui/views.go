package ui

import (
	"fmt"
	"strings"

	"github.com/charmbracelet/lipgloss"
	"hyperion-tui/internal/config"
	"hyperion-tui/internal/data"
)

func (m *Model) contentWidth() int {
	w := m.width - 3 // 1 margin left, 1 scrollbar + 1 margin right
	if w < 26 {
		w = 26
	}
	return w
}

func (m *Model) rebuildRows() {
	cw := m.contentWidth()
	switch m.activeTab {
	case TabHome:
		m.rows = m.buildHomeRows(cw)
	case TabDrives:
		m.rows = m.buildDrivesRows(cw)
	case TabHID:
		m.rows = m.buildHidRows(cw)
	case TabDiag:
		m.rows = m.buildDiagRows(cw)
	case TabSettings:
		m.rows = m.buildSettingsRows(cw)
	}
}

func (m *Model) sectionTitle(label string) viewRow {
	st := lipgloss.NewStyle().Foreground(m.theme.Muted).Bold(true)
	return viewRow{text: st.Render(" " + strings.ToUpper(label))}
}

func (m *Model) infoLine(k, v string, valColor lipgloss.Color, w int) viewRow {
	inner := w - 2
	ks := lipgloss.NewStyle().Foreground(m.theme.Muted)
	vs := lipgloss.NewStyle().Foreground(valColor)
	kr := []rune(k)
	vr := []rune(v)
	avail := inner - len(kr) - 2
	if avail < 6 {
		return viewRow{text: "  " + lipgloss.NewStyle().Foreground(m.theme.Text).Render(truncate(k+": "+v, inner))}
	}
	if len(vr) > avail {
		v = truncate(v, avail)
		vr = []rune(v)
	}
	gap := inner - len(kr) - len(vr)
	if gap < 1 {
		gap = 1
	}
	return viewRow{text: "  " + ks.Render(k) + strings.Repeat(" ", gap) + vs.Render(v)}
}

func (m *Model) collapsibleHeader(key, title, subtitle string, w int) viewRow {
	exp := m.expanded[key]
	chev := "▸"
	if exp {
		chev = "▾"
	}
	ts := lipgloss.NewStyle().Foreground(m.theme.Text).Bold(true)
	ss := lipgloss.NewStyle().Foreground(m.theme.Muted)
	left := chev + " " + title
	right := subtitle
	avail := w - 4 - len([]rune(left))
	if avail <= 4 {
		return viewRow{
			text:       " " + ts.Render(truncate(left, w-2)),
			selectable: true,
			action:     actToggleSection,
			key:        key,
		}
	}
	right = truncate(right, avail)
	gap := w - 2 - len([]rune(left)) - len([]rune(right))
	if gap < 1 {
		gap = 1
	}
	return viewRow{
		text:       " " + ts.Render(left) + strings.Repeat(" ", gap) + ss.Render(right),
		selectable: true,
		action:     actToggleSection,
		key:        key,
	}
}

func (m *Model) toggleRow(title, sub string, on bool, act rowAction, key string, idx, w int) viewRow {
	sw := m.theme.ToggleSwitch(on)
	swW := lipgloss.Width(sw)
	avail := w - swW - 3
	label := title
	if sub != "" && avail > len([]rune(title))+8 {
		label = title + "  " + lipgloss.NewStyle().Foreground(m.theme.Muted).Render(truncate(sub, avail-len([]rune(title))-2))
	} else {
		label = truncate(title, avail)
	}
	used := lipgloss.Width(label) + swW + 2
	gap := w - used
	if gap < 1 {
		gap = 1
	}
	return viewRow{
		text:       " " + lipgloss.NewStyle().Foreground(m.theme.Text).Render(label) + strings.Repeat(" ", gap) + sw,
		selectable: true,
		action:     act,
		key:        key,
		index:      idx,
	}
}

func (m *Model) actionLine(label, right string, color lipgloss.Color, act rowAction, key string, idx, w int) viewRow {
	ls := lipgloss.NewStyle().Foreground(color).Bold(true)
	rs := lipgloss.NewStyle().Foreground(m.theme.Muted)
	rTxt := truncate(right, w/2)
	gap := w - 2 - len([]rune(label)) - len([]rune(rTxt))
	if gap < 1 {
		gap = 1
	}
	return viewRow{
		text:       " " + ls.Render(truncate(label, w-4)) + strings.Repeat(" ", gap) + rs.Render(rTxt),
		selectable: true,
		action:     act,
		key:        key,
		index:      idx,
	}
}

func (m *Model) divider(w int) viewRow {
	return viewRow{text: lipgloss.NewStyle().Foreground(m.theme.Border).Render(" " + strings.Repeat("─", max(4, w-2)))}
}

func (m *Model) emptyRow() viewRow { return viewRow{text: ""} }

// --- Tab 1: Home ---

func (m *Model) buildHomeRows(w int) []viewRow {
	var r []viewRow
	t := m.theme
	info := m.homeInfo
	if info == nil {
		r = append(r, m.sectionTitle("Device"))
		r = append(r, viewRow{text: "  " + lipgloss.NewStyle().Foreground(t.Muted).Render("Loading device & kernel info…")})
		return r
	}
	if !info.HasRoot {
		r = append(r, m.sectionTitle("Root Required"))
		r = append(r, viewRow{text: "  " + t.Badge("ROOT MISSING", t.Red)})
		r = append(r, viewRow{text: "  " + lipgloss.NewStyle().Foreground(t.Muted).Render("Grant root to Termux in KernelSU / Magisk / APatch.")})
		r = append(r, m.actionLine("↻ Refresh & Check Root", "Enter / r", t.Button, actRefreshNow, "", 0, w))
		return r
	}

	r = append(r, m.sectionTitle(fmt.Sprintf("%s (%s)", info.Model, info.Codename)))
	hero := "  " + lipgloss.NewStyle().Foreground(t.Text).Bold(true).Render(truncate(info.KernelRelease, w-4))
	r = append(r, viewRow{text: hero})
	r = append(r, viewRow{text: "  " + lipgloss.NewStyle().Foreground(t.Muted).Render(truncate(info.KernelCompiler, w-4))})
	selColor := t.Amber
	if strings.EqualFold(info.SELinux, "Enforcing") {
		selColor = t.Green
	}
	badges := "  " + t.Badge(strings.ToUpper(info.SELinux), selColor) + " " +
		t.Badge(info.Arch, t.Accent) + " " +
		t.SoftBadge(info.Uptime, t.Muted)
	r = append(r, viewRow{text: badges})
	r = append(r, m.divider(w))

	// 1. Device & OS
	r = append(r, m.collapsibleHeader("home_device", "Device & OS", info.Model, w))
	if m.expanded["home_device"] {
		r = append(r, m.infoLine("Model", info.Model, t.Text, w))
		r = append(r, m.infoLine("Codename", info.Codename, t.Text, w))
		r = append(r, m.infoLine("Android", info.AndroidVersion, t.Text, w))
		r = append(r, m.infoLine("Security Patch", info.SecurityPatch, t.Text, w))
		r = append(r, m.infoLine("ROM Build", info.RomBuild, t.Text, w))
		r = append(r, m.infoLine("Architecture", info.Arch, t.Text, w))
		r = append(r, m.infoLine("SELinux", info.SELinux, selColor, w))
		r = append(r, m.infoLine("Uptime", info.Uptime, t.Text, w))
	}
	r = append(r, m.divider(w))

	// 2. Kernel & Compiler
	r = append(r, m.collapsibleHeader("home_kernel", "Kernel & Compiler", info.KernelRelease, w))
	if m.expanded["home_kernel"] {
		r = append(r, m.infoLine("Release", info.KernelRelease, t.Accent, w))
		r = append(r, m.infoLine("Compiler", info.KernelCompiler, t.Text, w))
		for _, chunk := range wrapText(info.KernelFullVersion, w-4) {
			r = append(r, viewRow{text: "  " + lipgloss.NewStyle().Foreground(t.Muted).Render(chunk)})
		}
	}
	r = append(r, m.divider(w))

	// 3. Hyperion Stack
	r = append(r, m.collapsibleHeader("home_stack", "Hyperion Stack", info.RootProvider, w))
	if m.expanded["home_stack"] {
		r = append(r, m.infoLine("Root Provider", info.RootProvider, t.Green, w))
		r = append(r, m.infoLine("AutoMount Mod", info.AutoMountModule, t.Text, w))
		stack := [][2]string{
			{"KSU / BakaSU", info.KsuEnabled},
			{"SuSFS", info.SusfsEnabled},
			{"NoMount", info.NoMountEnabled},
			{"WireGuard", info.WireGuardEnabled},
			{"dm-crypt (LUKS2)", info.DmCryptEnabled},
		}
		for _, kv := range stack {
			b := t.StatusBadge(kv[1])
			gap := w - 2 - len([]rune(kv[0])) - lipgloss.Width(b)
			if gap < 1 {
				gap = 1
			}
			r = append(r, viewRow{text: "  " + lipgloss.NewStyle().Foreground(t.Muted).Render(kv[0]) + strings.Repeat(" ", gap) + b})
		}
	}
	r = append(r, m.divider(w))

	// 4. Quick Status
	r = append(r, m.collapsibleHeader("home_quick", "Quick Status", "RAM "+info.RamUsage, w))
	if m.expanded["home_quick"] {
		r = append(r, m.infoLine("RAM Usage", info.RamUsage, t.Text, w))
		r = append(r, m.infoLine("/data Storage", info.DataStorage, t.Text, w))
		r = append(r, m.infoLine("External Mounts", fmt.Sprintf("%d", info.ExternalMountsCount), t.Text, w))
		hidCol := t.Muted
		if info.ActiveHidSummary != "off" {
			hidCol = t.Green
		}
		r = append(r, m.infoLine("Active HID Nodes", info.ActiveHidSummary, hidCol, w))
		r = append(r, m.infoLine("SAF Roots (ON)", fmt.Sprintf("%d", info.EnabledSafCount), t.Text, w))
		amTxt, amCol := "OFF", t.Muted
		if info.AutoMountEnabled {
			amTxt, amCol = "ON", t.Green
		}
		r = append(r, m.infoLine("Auto-Mount", amTxt, amCol, w))
	}
	r = append(r, m.divider(w))
	r = append(r, m.actionLine("↻ Refresh & Check Root", "r", t.Accent, actRefreshNow, "", 0, w))
	return r
}

// --- Tab 2: Drives ---

func (m *Model) buildDrivesRows(w int) []viewRow {
	var r []viewRow
	t := m.theme
	if !m.hasRoot {
		r = append(r, m.sectionTitle("Drives"))
		r = append(r, viewRow{text: "  " + t.Badge("ROOT REQUIRED", t.Red)})
		r = append(r, m.actionLine("↻ Refresh & Check Root", "r", t.Button, actRefreshNow, "", 0, w))
		return r
	}

	r = append(r, m.sectionTitle("Settings"))
	r = append(r, m.toggleRow("Auto-Mount on Boot", "shared state.json", m.autoMount, actToggleAutoMount, "", 0, w))
	r = append(r, m.divider(w))

	r = append(r, m.sectionTitle(fmt.Sprintf("External Drives (%d)", len(m.devices))))
	if len(m.devices) == 0 {
		r = append(r, viewRow{text: "  " + lipgloss.NewStyle().Foreground(t.Muted).Render("No SD/USB removable drives detected.")})
	} else {
		for i, dev := range m.devices {
			mounted := len(dev.Mounts) > 0
			tag := dev.FSType
			if dev.IsLuks() {
				tag = "LUKS2"
			}
			sub := fmt.Sprintf("%s · %s", dev.SizeHuman, tag)
			if dev.Label != "" {
				sub += " · " + dev.Label
			}
			if mounted {
				sub += " → " + strings.SplitN(dev.Mounts[0], " (", 2)[0]
			}
			r = append(r, m.toggleRow(dev.Name, sub, mounted, actToggleDrive, dev.Path, i, w))
			r = append(r, m.actionLine("   └ Details / Format", "[d]", t.Muted, actDriveDetail, dev.Path, i, w))
		}
	}
	r = append(r, m.divider(w))

	r = append(r, m.sectionTitle("Network Shares"))
	r = append(r, m.actionLine("+ Mount SMB / CIFS Share", "Enter", t.Button, actOpenCifs, "", 0, w))
	r = append(r, m.actionLine("+ Mount NFS Export", "Enter", t.Button, actOpenNfs, "", 0, w))
	for _, mnt := range m.netMounts {
		r = append(r, m.toggleRow(mnt.Source, mnt.Target+" ("+mnt.FSType+")", true, actUnmountNet, mnt.Target, 0, w))
	}
	r = append(r, m.divider(w))

	r = append(r, m.sectionTitle(fmt.Sprintf("SAF Directories (%d)", len(m.safEntries))))
	if len(m.safEntries) == 0 {
		r = append(r, viewRow{text: "  " + lipgloss.NewStyle().Foreground(t.Muted).Render("No custom SAF roots configured.")})
	} else {
		for _, e := range m.safEntries {
			r = append(r, m.toggleRow(e.Path, "x=remove", e.Enabled, actToggleSaf, e.Path, 0, w))
		}
	}
	r = append(r, m.actionLine("+ Add Directory to SAF", "Enter", t.Button, actOpenAddSaf, "", 0, w))
	r = append(r, m.divider(w))

	r = append(r, m.collapsibleHeader("drv_logs", "Logs & Helpers", fmt.Sprintf("%d logs", len(m.driveLogs)), w))
	if m.expanded["drv_logs"] {
		r = append(r, m.actionLine("⚙ Check Helper Binaries", "13 bins", t.Accent, actCheckHelpers, "", 0, w))
		r = append(r, m.actionLine("☰ View AutoMount Boot Log", "tail 120", t.Accent, actViewAutoMountLog, "", 0, w))
		if len(m.helpers) > 0 {
			var missingPkgs []string
			seen := map[string]bool{}
			for _, h := range m.helpers {
				col := t.Green
				badgeTxt := "OK"
				if !h.Installed() {
					col = t.Amber
					badgeTxt = "pkg:" + h.TermuxPkg
					if !seen[h.TermuxPkg] {
						seen[h.TermuxPkg] = true
						missingPkgs = append(missingPkgs, h.TermuxPkg)
					}
				}
				b := t.SoftBadge(badgeTxt, col)
				gap := w - 2 - len([]rune(h.Binary)) - lipgloss.Width(b)
				if gap < 1 {
					gap = 1
				}
				r = append(r, viewRow{text: "  " + lipgloss.NewStyle().Foreground(t.Text).Render(h.Binary) + strings.Repeat(" ", gap) + b})
			}
			if len(missingPkgs) > 0 {
				tip := "pkg install " + strings.Join(missingPkgs, " ")
				for _, line := range wrapText(tip, w-4) {
					r = append(r, viewRow{text: "  " + lipgloss.NewStyle().Foreground(t.Amber).Render(line)})
				}
			}
		}
		for _, l := range m.driveLogs {
			r = append(r, viewRow{text: "  " + lipgloss.NewStyle().Foreground(t.Muted).Render(truncate("• "+l, w-3))})
		}
	}
	return r
}

// --- Tab 3: USB HID ---

func (m *Model) buildHidRows(w int) []viewRow {
	var r []viewRow
	t := m.theme
	if !m.hasRoot {
		r = append(r, m.sectionTitle("USB HID Gadget"))
		r = append(r, viewRow{text: "  " + t.Badge("ROOT REQUIRED", t.Red)})
		r = append(r, m.actionLine("↻ Refresh & Check Root", "r", t.Button, actRefreshNow, "", 0, w))
		return r
	}
	st := m.hidStatus
	kbdOn := st != nil && st.KbdLinked
	mouseOn := st != nil && st.MouseLinked

	r = append(r, m.sectionTitle("Virtual HID Devices"))
	kbdNode := "off"
	if st != nil && st.KbdNode != "" {
		kbdNode = st.KbdNode
	} else if kbdOn {
		kbdNode = "linked (pending)"
	}
	mouseNode := "off"
	if st != nil && st.MouseNode != "" {
		mouseNode = st.MouseNode
	} else if mouseOn {
		mouseNode = "linked (pending)"
	}
	r = append(r, m.toggleRow("Virtual Keyboard", kbdNode, kbdOn, actToggleHidKbd, "", 0, w))
	r = append(r, m.toggleRow("Virtual Mouse", mouseNode, mouseOn, actToggleHidMouse, "", 0, w))
	r = append(r, m.divider(w))

	r = append(r, m.collapsibleHeader("hid_details", "Status & Details", "configfs / UDC", w))
	if m.expanded["hid_details"] {
		if st == nil {
			r = append(r, viewRow{text: "  " + lipgloss.NewStyle().Foreground(t.Muted).Render("Loading…")})
		} else {
			cfgTxt, cfgCol := "not mounted", t.Red
			if st.ConfigfsMounted {
				cfgTxt, cfgCol = "mounted", t.Green
			}
			r = append(r, m.infoLine("configfs (/config)", cfgTxt, cfgCol, w))
			r = append(r, m.infoLine("Available UDC", nonEmptyStr(st.AvailableUDC, "(none)"), t.Text, w))
			gad := "(none)"
			if st.ActiveGadget != "" {
				mode := "Android"
				if st.IsStandalone {
					mode = "standalone"
				}
				parts := strings.Split(st.ActiveGadget, "/")
				gad = fmt.Sprintf("%s [%s]", parts[len(parts)-1], mode)
			}
			r = append(r, m.infoLine("Active Gadget", gad, t.Text, w))
			r = append(r, m.infoLine("Bound UDC", nonEmptyStr(st.BoundUDC, "(unbound)"), t.Text, w))
			funcs := "(none)"
			if len(st.Functions) > 0 {
				funcs = strings.Join(st.Functions, ", ")
			}
			r = append(r, m.infoLine("Active Links", funcs, t.Text, w))
			r = append(r, m.infoLine("Keyboard (hid.usb0)", kbdNode, statusColor(st.KbdNode != "", t), w))
			r = append(r, m.infoLine("Mouse (hid.usb1)", mouseNode, statusColor(st.MouseNode != "", t), w))
		}
	}
	return r
}

// --- Tab 4: Diagnostics ---

func (m *Model) buildDiagRows(w int) []viewRow {
	var r []viewRow
	t := m.theme
	if !m.hasRoot {
		r = append(r, m.sectionTitle("Diagnostics"))
		r = append(r, viewRow{text: "  " + t.Badge("ROOT REQUIRED", t.Red)})
		r = append(r, m.actionLine("↻ Refresh & Check Root", "r", t.Button, actRefreshNow, "", 0, w))
		return r
	}
	uname := "loading…"
	if m.kernelDiag != nil {
		uname = m.kernelDiag.Uname
	}
	r = append(r, m.sectionTitle("Kernel: "+uname))

	// 1. Kernel Features
	sub := "Enter to inspect"
	if kd := m.kernelDiag; kd != nil {
		if kd.ConfigError != "" {
			sub = kd.ConfigError
		} else {
			onN, offN := 0, 0
			for _, e := range kd.ConfigEntries {
				if e.Status() == "ON" {
					onN++
				} else if e.Status() == "OFF" {
					offN++
				}
			}
			sub = fmt.Sprintf("%d ON · %d off/miss (%d)", onN, offN, len(kd.ConfigEntries))
		}
	}
	r = append(r, m.collapsibleHeader("diag_kernel", "Kernel Features", sub, w))
	if m.expanded["diag_kernel"] && m.kernelDiag != nil {
		kd := m.kernelDiag
		for _, rc := range kd.RuntimeChecks {
			r = append(r, m.infoLine(rc.Label, rc.Detail, statusColor(rc.OK, t), w))
		}
		if kd.ConfigError != "" {
			r = append(r, viewRow{text: "  " + lipgloss.NewStyle().Foreground(t.Red).Render(truncate(kd.ConfigError, w-3))})
		} else {
			r = append(r, m.toggleRow("Missing / OFF only", "key: m", m.missingOnly, actToggleMissingOnly, "", 0, w))
			filterLabel := "none (press /)"
			if m.diagFilter != "" {
				filterLabel = m.diagFilter + " (Esc clear)"
			}
			r = append(r, m.actionLine("⌕ Filter Config Flags", filterLabel, t.Accent, actOpenDiagSearch, "", 0, w))
			if m.diagFilter != "" {
				r = append(r, m.actionLine("× Clear Filter", m.diagFilter, t.Muted, actClearDiagSearch, "", 0, w))
			}
			fLow := strings.ToLower(m.diagFilter)
			curGroup := ""
			count := 0
			for _, e := range kd.ConfigEntries {
				if m.missingOnly && e.Status() != "OFF" {
					continue
				}
				if fLow != "" && !strings.Contains(strings.ToLower(e.Key), fLow) && !strings.Contains(strings.ToLower(e.Group), fLow) {
					continue
				}
				if e.Group != curGroup {
					curGroup = e.Group
					r = append(r, m.sectionTitle(curGroup))
				}
				badgeTxt := e.Status() + "=" + e.Value
				if e.Value == "missing" {
					badgeTxt = "MISS"
				}
				b := t.StatusBadge(e.Status())
				if e.Value == "missing" {
					b = t.StatusBadge("MISS")
				} else if e.Status() != "OFF" {
					b = t.Badge(badgeTxt, func() lipgloss.Color {
						if e.Status() == "ON" {
							return t.Green
						}
						return t.Amber
					}())
				}
				gap := w - 2 - len([]rune(e.Key)) - lipgloss.Width(b)
				if gap < 1 {
					gap = 1
				}
				r = append(r, viewRow{text: "  " + lipgloss.NewStyle().Foreground(t.Text).Render(truncate(e.Key, w-12)) + strings.Repeat(" ", gap) + b})
				count++
			}
			if count == 0 {
				r = append(r, viewRow{text: "  " + lipgloss.NewStyle().Foreground(t.Green).Render("No matching missing flags.")})
			}
		}
	}
	r = append(r, m.divider(w))

	// 2. USB & Network Devices
	usbSub := "Enter to inspect"
	if m.hwDiag != nil {
		usbSub = fmt.Sprintf("%d USB · %d net", len(m.hwDiag.USBDevices), len(m.hwDiag.NetInterfaces))
	}
	r = append(r, m.collapsibleHeader("diag_usbn", "USB & Network Devices", usbSub, w))
	if m.expanded["diag_usbn"] && m.hwDiag != nil {
		if len(m.hwDiag.USBDevices) == 0 {
			r = append(r, viewRow{text: "  " + lipgloss.NewStyle().Foreground(t.Muted).Render("No USB devices detected.")})
		} else {
			for _, u := range m.hwDiag.USBDevices {
				col := t.Accent
				if u.HasUnbound {
					col = t.Amber
				}
				r = append(r, m.infoLine(u.BusID+" "+u.Name, u.VidPid, col, w))
			}
		}
		for _, ni := range m.hwDiag.NetInterfaces {
			lbl := ni.Name
			col := t.Text
			if ni.IsWifi {
				lbl += " [WIFI]"
				col = t.Green
			}
			r = append(r, m.infoLine(lbl, ni.State+" ("+ni.Driver+")", col, w))
		}
	}
	r = append(r, m.divider(w))

	// 3. ACM / Gamepads
	acmSub := "Enter to inspect"
	if m.hwDiag != nil {
		acmSub = fmt.Sprintf("%d ACM · %d js*", len(m.hwDiag.ACMDevices), len(m.hwDiag.Gamepads))
	}
	r = append(r, m.collapsibleHeader("diag_acm", "ACM / Gamepads", acmSub, w))
	if m.expanded["diag_acm"] && m.hwDiag != nil {
		acm := "(none)"
		if len(m.hwDiag.ACMDevices) > 0 {
			acm = strings.Join(m.hwDiag.ACMDevices, ", ")
		}
		js := "(none)"
		if len(m.hwDiag.Gamepads) > 0 {
			js = strings.Join(m.hwDiag.Gamepads, ", ")
		}
		r = append(r, m.infoLine("ACM serial", acm, t.Text, w))
		r = append(r, m.infoLine("Gamepads", js, t.Text, w))
	}
	r = append(r, m.divider(w))

	// 4. Firmware Warnings
	fwSub := "Enter to inspect"
	if m.hwDiag != nil {
		wc := len(m.hwDiag.UnboundWarnings)
		for _, fm := range m.hwDiag.FirmwareMessages {
			if fm.IsWarning {
				wc++
			}
		}
		fwSub = fmt.Sprintf("%d warning(s)", wc)
	}
	r = append(r, m.collapsibleHeader("diag_fw", "Firmware Warnings", fwSub, w))
	if m.expanded["diag_fw"] && m.hwDiag != nil {
		if len(m.hwDiag.UnboundWarnings) == 0 && len(m.hwDiag.FirmwareMessages) == 0 {
			r = append(r, viewRow{text: "  " + lipgloss.NewStyle().Foreground(t.Green).Render("No firmware or unbound USB warnings.")})
		} else {
			for _, u := range m.hwDiag.UnboundWarnings {
				r = append(r, viewRow{text: "  " + lipgloss.NewStyle().Foreground(t.Amber).Render(truncate("Unbound: "+u, w-3))})
			}
			for _, fm := range m.hwDiag.FirmwareMessages {
				col := t.Green
				if fm.IsWarning {
					col = t.Amber
				}
				r = append(r, viewRow{text: "  " + lipgloss.NewStyle().Foreground(col).Render(truncate(fm.Line, w-3))})
			}
		}
	}
	return r
}

// --- Tab 5: Settings ---

func (m *Model) buildSettingsRows(w int) []viewRow {
	var r []viewRow
	t := m.theme

	r = append(r, m.collapsibleHeader("set_appear", "Appearance", string(m.settings.ThemeMode), w))
	if m.expanded["set_appear"] {
		r = append(r, m.actionLine("Theme Mode", strings.ToUpper(string(m.settings.ThemeMode))+" (Enter cycle)", t.Accent, actCycleTheme, "", 0, w))
		r = append(r, m.actionLine("Toggle Color", m.settings.ToggleColorHex, t.Toggle, actPickToggleColor, "", 0, w))
		r = append(r, m.actionLine("Button Color", m.settings.ButtonColorHex, t.Button, actPickButtonColor, "", 0, w))
		r = append(r, m.actionLine("Accent Color", m.settings.AccentColorHex, t.Accent, actPickAccentColor, "", 0, w))
		r = append(r, m.toggleRow("Mouse / Touch Support", "restart to apply", m.settings.MouseEnabled, actToggleMouse, "", 0, w))
	}
	r = append(r, m.divider(w))

	ch := "Stable"
	chCol := t.Green
	if config.IsPrerelease {
		ch = "Beta"
		chCol = t.Amber
	}
	r = append(r, m.collapsibleHeader("set_tools", "Tools & Updates", "v"+config.AppVersion+" · "+ch, w))
	if m.expanded["set_tools"] {
		r = append(r, m.actionLine("↻ Check for Updates", ch+" channel", chCol, actCheckUpdates, "", 0, w))
		r = append(r, m.actionLine("↓ Export Full Diagnostics ZIP", "/sdcard/Download", t.Accent, actExportDiag, "", 0, w))
		r = append(r, m.actionLine("# Check Root Now", func() string {
			if m.hasRoot {
				return "granted"
			}
			return "missing"
		}(), statusColor(m.hasRoot, t), actCheckRoot, "", 0, w))
		r = append(r, m.actionLine("↺ Reset Settings", "defaults", t.Red, actOpenResetConfirm, "", 0, w))
	}
	r = append(r, m.divider(w))

	r = append(r, m.sectionTitle("About"))
	r = append(r, m.infoLine("Version", "v"+config.AppVersion+" · "+ch, t.Text, w))
	r = append(r, m.infoLine("Developer", config.Developer, t.Text, w))
	r = append(r, m.infoLine("License", config.License, t.Text, w))
	r = append(r, m.actionLine("Repository", "Open URL", t.Accent, actShowRepoURL, "", 0, w))
	return r
}

// --- Main View Renderer ---

func (m Model) View() string {
	t := m.theme
	w := m.width
	h := m.height
	if w < 32 {
		w = 32
	}
	if h < 14 {
		h = 14
	}

	// 1. Header Pill (3 lines)
	spin := " "
	if m.busyCount > 0 {
		spin = m.spinner.View()
	}
	rootBadge := t.Badge("NO ROOT", t.Red)
	if m.hasRoot {
		rootBadge = t.Badge("ROOT", t.Green)
	}
	title := lipgloss.NewStyle().Foreground(t.Text).Bold(true).Render("⚡ Hyperion Manager")
	headerInnerW := w - 4
	leftHead := spin + " " + title
	headGap := headerInnerW - lipgloss.Width(leftHead) - lipgloss.Width(rootBadge)
	if headGap < 1 {
		headGap = 1
	}
	header := lipgloss.NewStyle().
		Border(lipgloss.RoundedBorder()).
		BorderForeground(t.Border).
		Background(t.CardBg).
		Width(w - 2).
		Padding(0, 1).
		Render(leftHead + strings.Repeat(" ", headGap) + rootBadge)

	// 2. Floating Pill Tab Bar (3 lines)
	labels := TabLabels
	if w < 56 {
		labels = TabShortLabels
	}
	tabW := w / 5
	tabs := make([]string, 5)
	for i := 0; i < 5; i++ {
		active := Tab(i) == m.activeTab
		tw := tabW
		if i == 4 {
			tw = w - tabW*4
		}
		if tw < 5 {
			tw = 5
		}
		st := lipgloss.NewStyle().
			Width(tw - 2).
			Align(lipgloss.Center).
			Border(lipgloss.RoundedBorder())
		if active {
			st = st.
				BorderForeground(t.Accent).
				Background(t.Accent).
				Foreground(ContrastOn(t.Accent)).
				Bold(true)
		} else {
			st = st.
				BorderForeground(t.Border).
				Background(t.CardBg).
				Foreground(t.Muted)
		}
		tabs[i] = st.Render(truncate(labels[i], tw-2))
	}
	tabBar := lipgloss.JoinHorizontal(lipgloss.Top, tabs...)

	// 3. Footer hint / status bar (2 lines)
	statusText := m.statusMsg
	if statusText == "" {
		statusText = "Ready"
	}
	statusCol := t.Muted
	if m.statusIsErr {
		statusCol = t.Red
	}
	statusLine := lipgloss.NewStyle().
		Width(w).
		Background(t.CardBg).
		Foreground(statusCol).
		Padding(0, 1).
		Render(truncate(statusText, w-2))

	hints := "1-5 tabs · ↑↓ move · ↵ act · r refresh · q quit"
	if m.activeTab == TabDiag {
		hints = "1-5 · ↑↓ · ↵ expand · / filter · m missing · r · q"
	} else if m.activeTab == TabDrives {
		hints = "1-5 · ↑↓ · ↵ toggle · d details · x rm SAF · r · q"
	}
	if w < 46 {
		hints = "1-5 tabs · ↑↓ · ↵ · r refresh · q"
	}
	hintLine := lipgloss.NewStyle().
		Width(w).
		Background(t.Bg).
		Foreground(t.Muted).
		Padding(0, 1).
		Render(truncate(hints, w-2))

	// 4. Scrollable Body with right-side scrollbar thumb
	bodyH := h - 8
	if bodyH < 4 {
		bodyH = 4
	}

	if m.modal != modalNone {
		modalView := m.renderModal(w-4, bodyH)
		centered := lipgloss.Place(w, bodyH, lipgloss.Center, lipgloss.Center, modalView,
			lipgloss.WithWhitespaceBackground(t.Bg))
		return lipgloss.JoinVertical(lipgloss.Left, header, tabBar, centered, statusLine, hintLine)
	}

	cw := m.contentWidth()
	total := len(m.rows)
	start := m.scrolls[m.activeTab]
	if start > total-bodyH && total > bodyH {
		start = total - bodyH
	}
	if start < 0 {
		start = 0
	}
	end := start + bodyH
	if end > total {
		end = total
	}

	showBar := total > bodyH
	thumbStart, thumbLen := 0, 0
	if showBar && total > 0 {
		thumbLen = (bodyH * bodyH) / total
		if thumbLen < 2 {
			thumbLen = 2
		}
		if thumbLen > bodyH {
			thumbLen = bodyH
		}
		maxScroll := total - bodyH
		if maxScroll > 0 {
			thumbStart = (start * (bodyH - thumbLen)) / maxScroll
		}
	}

	var bodyLines []string
	for lineIdx := 0; lineIdx < bodyH; lineIdx++ {
		idx := start + lineIdx
		content := ""
		if idx < end {
			row := m.rows[idx]
			if row.selectable && idx == m.cursors[m.activeTab] {
				content = lipgloss.NewStyle().
					Width(cw).
					Background(t.SelBg).
					Render(row.text)
			} else {
				content = lipgloss.NewStyle().
					Width(cw).
					Background(t.Bg).
					Render(row.text)
			}
		} else {
			content = lipgloss.NewStyle().Width(cw).Background(t.Bg).Render("")
		}
		sbChar := " "
		if showBar {
			if lineIdx >= thumbStart && lineIdx < thumbStart+thumbLen {
				sbChar = lipgloss.NewStyle().Foreground(t.Accent).Background(t.Bg).Render("┃")
			} else {
				sbChar = lipgloss.NewStyle().Foreground(t.Border).Background(t.Bg).Render("│")
			}
		}
		bodyLines = append(bodyLines, lipgloss.NewStyle().Background(t.Bg).Render(" ")+content+" "+sbChar)
	}
	body := strings.Join(bodyLines, "\n")

	return lipgloss.JoinVertical(lipgloss.Left, header, tabBar, body, statusLine, hintLine)
}

func (m Model) renderModal(maxW, maxH int) string {
	t := m.theme
	mw := maxW
	if mw > 60 {
		mw = 60
	}
	if mw < 28 {
		mw = 28
	}
	var b strings.Builder
	titleCol := t.Accent
	if m.modalIsErr || m.modal == modalFormat || m.modal == modalResetConfirm {
		titleCol = t.Red
	}
	b.WriteString(lipgloss.NewStyle().Foreground(titleCol).Bold(true).Render(m.modalTitle))
	b.WriteString("\n\n")

	switch m.modal {
	case modalResult:
		for _, l := range wrapText(m.modalBody, mw-6) {
			b.WriteString(lipgloss.NewStyle().Foreground(t.Text).Render(l) + "\n")
		}
		b.WriteString("\n" + t.ButtonPill("OK", t.Button, true))

	case modalAutoMountLog:
		vh := maxH - 7
		if vh < 5 {
			vh = 5
		}
		start := m.modalLogScroll
		if start > len(m.modalLogLines)-vh {
			start = len(m.modalLogLines) - vh
		}
		if start < 0 {
			start = 0
		}
		end := start + vh
		if end > len(m.modalLogLines) {
			end = len(m.modalLogLines)
		}
		for _, l := range m.modalLogLines[start:end] {
			b.WriteString(lipgloss.NewStyle().Foreground(t.Muted).Render(truncate(l, mw-6)) + "\n")
		}
		b.WriteString("\n" + t.GhostPill("↑↓ scroll · Esc/Enter close", true))

	case modalResetConfirm:
		b.WriteString(lipgloss.NewStyle().Foreground(t.Text).Render("Reset theme, colors, and mouse toggle to defaults?") + "\n\n")
		b.WriteString(t.ButtonPill("Reset", t.Red, m.modalFocus == 0) + "  " + t.GhostPill("Cancel", m.modalFocus == 1))

	case modalColorPicker:
		for i, p := range config.ColorPresets {
			swatch := lipgloss.NewStyle().Background(lipgloss.Color(p.Hex)).Render("   ")
			marker := "  "
			if i == m.modalFocus {
				marker = "▸ "
			}
			line := fmt.Sprintf("%s%s %-10s %s", marker, swatch, p.Name, p.Hex)
			st := lipgloss.NewStyle().Foreground(t.Text)
			if i == m.modalFocus {
				st = st.Bold(true).Background(t.SelBg)
			}
			b.WriteString(st.Render(line) + "\n")
		}
		b.WriteString("\n" + lipgloss.NewStyle().Foreground(t.Muted).Render("↑↓ pick · Enter apply · Esc cancel"))

	case modalDriveDetail:
		if dev := m.modalTargetDev; dev != nil {
			b.WriteString(lipgloss.NewStyle().Foreground(t.Muted).Render(fmt.Sprintf("Path   : %s\nSize   : %s\nFS     : %s\nLabel  : %s\nUUID   : %s\nRO     : %v\nMounts : %s\n",
				dev.Path, dev.SizeHuman, dev.FSType, nonEmptyStr(dev.Label, "-"), nonEmptyStr(dev.UUID, "-"),
				dev.ReadOnly, nonEmptyStr(strings.Join(dev.Mounts, ", "), "(unmounted)"))) + "\n")
		}
		b.WriteString(t.GhostPill("Close", m.modalFocus == 0) + "  " + t.ButtonPill("Format…", t.Red, m.modalFocus == 1))

	case modalUnmount:
		b.WriteString(lipgloss.NewStyle().Foreground(t.Text).Render("Target: "+truncate(m.modalTargetPath, mw-14)) + "\n\n")
		b.WriteString("Lazy unmount (-l): " + t.ToggleSwitch(m.modalLazy) + "\n\n")
		b.WriteString(t.ButtonPill("Unmount", t.Red, m.modalFocus == 1) + "  " + t.GhostPill("Cancel", m.modalFocus == 2))

	case modalMount:
		opt := data.MountFSOptions[m.modalFsIndex]
		fsHint := ""
		if m.modalFocus == 0 {
			fsHint = "  ←/→"
		}
		b.WriteString(lipgloss.NewStyle().Foreground(t.Text).Render("Filesystem: "+opt.Label+fsHint) + "\n\n")
		b.WriteString("Mountpoint:\n" + m.inputs[0].View() + "\n\n")
		b.WriteString("Read-Only : " + t.ToggleSwitch(m.modalReadOnly) + "\n\n")
		b.WriteString(t.ButtonPill("Mount", t.Button, m.modalFocus == 3) + "  " + t.GhostPill("Cancel", m.modalFocus == 4))

	case modalFormat:
		opt := data.FormatFSOptions[m.modalFsIndex]
		b.WriteString(lipgloss.NewStyle().Foreground(t.Red).Bold(true).Render("ALL DATA WILL BE ERASED!") + "\n")
		b.WriteString(lipgloss.NewStyle().Foreground(t.Text).Render("Target FS (←/→): "+opt.Label) + "\n\n")
		b.WriteString(m.inputs[0].View() + "\n\n")
		b.WriteString(t.ButtonPill("Format", t.Red, m.modalFocus == 2) + "  " + t.GhostPill("Cancel", m.modalFocus == 3))

	case modalLuksUnlock:
		b.WriteString(lipgloss.NewStyle().Foreground(t.Muted).Render("Passphrase streams via stdin (never argv/temp file).") + "\n\n")
		b.WriteString(m.inputs[0].View() + "\n\n")
		b.WriteString(lipgloss.NewStyle().Foreground(t.Muted).Render("Enter unlock & mount · Esc cancel"))

	case modalCifs:
		labels := []string{"Share (//ip/share)", "Mountpoint", "Username (or guest)", "Password", "SMB Version"}
		for i, lbl := range labels {
			b.WriteString(lipgloss.NewStyle().Foreground(t.Muted).Render(lbl) + "\n" + m.inputs[i].View() + "\n")
		}
		b.WriteString("\n" + lipgloss.NewStyle().Foreground(t.Muted).Render("Tab next field · Enter mount · Esc cancel"))

	case modalNfs:
		labels := []string{"Export (ip:/path)", "Mountpoint", "Mount Options"}
		for i, lbl := range labels {
			b.WriteString(lipgloss.NewStyle().Foreground(t.Muted).Render(lbl) + "\n" + m.inputs[i].View() + "\n")
		}
		b.WriteString("\n" + lipgloss.NewStyle().Foreground(t.Muted).Render("Tab next field · Enter mount · Esc cancel"))

	case modalAddSaf:
		b.WriteString(lipgloss.NewStyle().Foreground(t.Muted).Render("Directory path to expose in Android SAF:") + "\n\n")
		b.WriteString(m.inputs[0].View() + "\n\n")
		b.WriteString(lipgloss.NewStyle().Foreground(t.Muted).Render("Enter add · Esc cancel"))

	case modalDiagSearch:
		b.WriteString(lipgloss.NewStyle().Foreground(t.Muted).Render("Match CONFIG_ flag or group name:") + "\n\n")
		b.WriteString(m.inputs[0].View() + "\n\n")
		b.WriteString(lipgloss.NewStyle().Foreground(t.Muted).Render("Enter apply · Esc cancel"))
	}

	return lipgloss.NewStyle().
		Border(lipgloss.RoundedBorder()).
		BorderForeground(titleCol).
		Background(t.CardBg).
		Padding(1, 2).
		Width(mw).
		Render(b.String())
}

func wrapText(s string, width int) []string {
	if width < 10 {
		return []string{s}
	}
	var out []string
	for _, para := range strings.Split(s, "\n") {
		words := strings.Fields(para)
		if len(words) == 0 {
			out = append(out, "")
			continue
		}
		line := words[0]
		for _, w := range words[1:] {
			if len([]rune(line))+1+len([]rune(w)) <= width {
				line += " " + w
			} else {
				out = append(out, line)
				line = w
			}
		}
		out = append(out, line)
	}
	return out
}

func nonEmptyStr(s, fb string) string {
	if strings.TrimSpace(s) == "" {
		return fb
	}
	return s
}

func statusColor(ok bool, t Theme) lipgloss.Color {
	if ok {
		return t.Green
	}
	return t.Muted
}

func max(a, b int) int {
	if a > b {
		return a
	}
	return b
}
