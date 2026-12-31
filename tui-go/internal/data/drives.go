package data

import (
	"fmt"
	"path"
	"regexp"
	"sort"
	"strconv"
	"strings"

	"hyperion-tui/internal/root"
)

const (
	DefaultMntRoot    = "/mnt/media_rw"
	LinkBase          = "/sdcard/External"
	AutoMountStateDir = "/data/local/tmp/hyperion-automount-state"
	AutoMountLogPath  = "/data/local/tmp/hyperion-automount.log"
)

var (
	internalBlockRe  = regexp.MustCompile(`^(mmcblk0|dm-|zram|ram|loop|nbd|mtd)`)
	removableBlockRe = regexp.MustCompile(`^(mmcblk[1-9]\d*(p\d+)?|sd[a-z]+\d*)$`)
	sanitizeNameRe   = regexp.MustCompile(`[^A-Za-z0-9._-]`)
	blkidTypeRe      = regexp.MustCompile(`TYPE="([^"]+)"`)
	blkidLabelRe     = regexp.MustCompile(`LABEL="([^"]+)"`)
	blkidUUIDRe      = regexp.MustCompile(`(?:^|\s)UUID="([^"]+)"`)
)

type MountOption struct {
	Key   string
	Label string
}

var MountFSOptions = []MountOption{
	{"auto", "auto (let kernel probe)"},
	{"exfat", "exFAT"},
	{"ntfs", "NTFS (kernel driver)"},
	{"ntfs-3g", "NTFS (ntfs-3g FUSE RW)"},
	{"ext4", "ext4"},
	{"f2fs", "F2FS"},
	{"btrfs", "BTRFS"},
	{"hfsplus", "HFS+ (macOS)"},
	{"hfs", "HFS (legacy macOS)"},
	{"iso9660", "ISO9660 (read-only)"},
	{"udf", "UDF (read-only)"},
	{"vfat", "FAT32 / vfat"},
}

type FormatOption struct {
	Key    string
	Binary string
	Pkg    string
	Label  string
}

var FormatFSOptions = []FormatOption{
	{"exfat", "mkfs.exfat", "exfatprogs", "exFAT — best for SD/OTG"},
	{"ntfs", "mkfs.ntfs", "ntfs-3g", "NTFS (-f) — Windows"},
	{"vfat", "mkfs.vfat", "dosfstools", "FAT32 (-F 32) — universal"},
	{"ext4", "mkfs.ext4", "e2fsprogs", "ext4 (-F) — Linux"},
	{"f2fs", "mkfs.f2fs", "f2fs-tools", "F2FS (-f) — flash-friendly"},
	{"btrfs", "mkfs.btrfs", "btrfs-progs", "BTRFS (-f) — Linux SSD"},
	{"hfsplus", "mkfs.hfsplus", "hfsprogs", "HFS+ — macOS"},
}

type helperSpec struct {
	Binary string
	Pkg    string
	Desc   string
}

var helperSpecs = []helperSpec{
	{"ntfs-3g", "ntfs-3g", "NTFS read/write FUSE mount"},
	{"mkfs.ntfs", "ntfs-3g", "NTFS format"},
	{"mkfs.exfat", "exfatprogs", "exFAT format"},
	{"fsck.exfat", "exfatprogs", "exFAT check"},
	{"mkfs.ext4", "e2fsprogs", "ext4 format"},
	{"mkfs.f2fs", "f2fs-tools", "F2FS format"},
	{"mkfs.btrfs", "btrfs-progs", "BTRFS format (optional)"},
	{"mkfs.hfsplus", "hfsprogs", "HFS+ format (optional)"},
	{"mkfs.vfat", "dosfstools", "FAT32 format"},
	{"mount.cifs", "cifs-utils", "CIFS / SMB mount helper"},
	{"mount.nfs", "nfs-utils", "NFS mount helper (optional)"},
	{"cryptsetup", "cryptsetup", "LUKS2 encrypted drive unlock"},
	{"blkid", "util-linux", "UUID / filesystem label detection"},
}

var networkOrExtFS = map[string]bool{
	"cifs": true, "nfs": true, "nfs4": true, "btrfs": true, "exfat": true,
	"ntfs": true, "fuseblk": true, "hfs": true, "hfsplus": true,
	"iso9660": true, "udf": true, "f2fs": true,
}

func SanitizeName(raw string) string {
	return strings.Trim(sanitizeNameRe.ReplaceAllString(raw, "_"), "_")
}

func IsInternalBlock(name string) bool {
	return internalBlockRe.MatchString(name)
}

func HumanSize(bytes int64) string {
	if bytes < 0 {
		bytes = 0
	}
	v := float64(bytes)
	units := []string{"B", "KiB", "MiB", "GiB", "TiB"}
	for _, u := range units {
		if v < 1024.0 || u == "TiB" {
			if u == "B" {
				return fmt.Sprintf("%d B", bytes)
			}
			return fmt.Sprintf("%.1f %s", v, u)
		}
		v /= 1024.0
	}
	return fmt.Sprintf("%d B", bytes)
}

func GetAllMounts() []ExternalMount {
	res := root.Exec("cat /proc/mounts 2>/dev/null")
	if !res.Success {
		return nil
	}
	out := make([]ExternalMount, 0, len(res.Out))
	for _, line := range res.Out {
		fields := strings.Fields(line)
		if len(fields) >= 4 {
			out = append(out, ExternalMount{
				Source:  fields[0],
				Target:  fields[1],
				FSType:  fields[2],
				Options: fields[3],
			})
		}
	}
	return out
}

func GetExternalMounts() []ExternalMount {
	all := GetAllMounts()
	var out []ExternalMount
	for _, m := range all {
		if strings.HasPrefix(m.Target, "/mnt/") ||
			strings.HasPrefix(m.Target, "/storage/") ||
			networkOrExtFS[m.FSType] {
			out = append(out, m)
		}
	}
	return out
}

func GetNetworkMounts() []ExternalMount {
	all := GetAllMounts()
	var out []ExternalMount
	for _, m := range all {
		switch m.FSType {
		case "cifs", "smbfs", "nfs", "nfs4":
			out = append(out, m)
		}
	}
	return out
}

func DetectRemovableBlocks() []BlockDevice {
	mounts := GetAllMounts()
	mntByDev := map[string][]string{}
	for _, m := range mounts {
		base := path.Base(m.Source)
		desc := fmt.Sprintf("%s (%s)", m.Target, m.FSType)
		mntByDev[base] = append(mntByDev[base], desc)
		mntByDev[m.Source] = append(mntByDev[m.Source], desc)
	}

	luksRes := root.Exec("cat " + root.ShQuote(LuksStateDir) + "/* 2>/dev/null || true")
	luksByDev := map[string][]string{}
	luksByUUID := map[string][]string{}
	for _, line := range luksRes.Out {
		parts := strings.Split(line, "|")
		if len(parts) < 4 {
			continue
		}
		lDev := strings.TrimSpace(parts[0])
		lUUID := strings.TrimSpace(parts[1])
		lMapper := strings.TrimSpace(parts[2])
		lMnt := strings.TrimSpace(parts[3])
		mm := mntByDev[lMapper]
		if len(mm) == 0 {
			mm = mntByDev["/dev/mapper/"+lMapper]
		}
		if len(mm) == 0 {
			for _, m := range mounts {
				if m.Target == lMnt {
					mm = append(mm, fmt.Sprintf("%s (%s)", m.Target, m.FSType))
				}
			}
		}
		if len(mm) > 0 {
			if lDev != "" {
				luksByDev[lDev] = mm
				luksByDev[path.Base(lDev)] = mm
			}
			if lUUID != "" {
				luksByUUID[lUUID] = mm
			}
		}
	}

	blkidMap := map[string]string{}
	blkidRes := root.Exec("command -v blkid >/dev/null 2>&1 && blkid 2>/dev/null || true")
	for _, line := range blkidRes.Out {
		if i := strings.IndexByte(line, ':'); i > 0 {
			devBase := path.Base(strings.TrimSpace(line[:i]))
			blkidMap[devBase] = strings.TrimSpace(line[i+1:])
		}
	}

	listScript := `
for d in /sys/class/block/*; do
  [ -e "$d" ] || continue
  name="${d##*/}"
  size=$(cat "$d/size" 2>/dev/null || echo 0)
  ro=$(cat "$d/ro" 2>/dev/null || echo 0)
  part=0; [ -e "$d/partition" ] && part=1
  devp="/dev/block/$name"
  [ -e "$devp" ] || devp="/dev/$name"
  echo "$name|$devp|$size|$part|$ro"
done
`
	res := root.Exec(listScript)
	if !res.Success {
		return nil
	}

	var devs []BlockDevice
	for _, line := range res.Out {
		cols := strings.Split(line, "|")
		if len(cols) != 5 {
			continue
		}
		name := strings.TrimSpace(cols[0])
		if IsInternalBlock(name) || !removableBlockRe.MatchString(name) {
			continue
		}
		devPath := strings.TrimSpace(cols[1])
		sectors, _ := strconv.ParseInt(strings.TrimSpace(cols[2]), 10, 64)
		bytes := sectors * 512
		isPart := strings.TrimSpace(cols[3]) == "1"
		ro := strings.TrimSpace(cols[4]) == "1"
		info := blkidMap[name]
		fsType := "unknown"
		if m := blkidTypeRe.FindStringSubmatch(info); len(m) > 1 {
			fsType = m[1]
		}
		label := ""
		if m := blkidLabelRe.FindStringSubmatch(info); len(m) > 1 {
			label = m[1]
		}
		uuid := ""
		if m := blkidUUIDRe.FindStringSubmatch(info); len(m) > 1 {
			uuid = m[1]
		}
		devMounts := mntByDev[devPath]
		if len(devMounts) == 0 {
			devMounts = mntByDev[name]
		}
		if len(devMounts) == 0 {
			devMounts = luksByDev[devPath]
		}
		if len(devMounts) == 0 {
			devMounts = luksByDev[name]
		}
		if len(devMounts) == 0 && uuid != "" {
			devMounts = luksByUUID[uuid]
		}
		devs = append(devs, BlockDevice{
			Name:        name,
			Path:        devPath,
			SizeBytes:   bytes,
			SizeHuman:   HumanSize(bytes),
			IsPartition: isPart,
			ReadOnly:    ro,
			FSType:      fsType,
			Label:       label,
			UUID:        uuid,
			Mounts:      devMounts,
		})
	}
	sort.Slice(devs, func(i, j int) bool { return devs[i].Name < devs[j].Name })
	return devs
}

func CheckHelpers() []HelperStatus {
	var b strings.Builder
	for _, h := range helperSpecs {
		b.WriteString(fmt.Sprintf("p=$(command -v %s 2>/dev/null || true); echo '%s|'\"$p\"\n", root.ShQuote(h.Binary), h.Binary))
	}
	res := root.Exec(b.String())
	paths := map[string]string{}
	for _, line := range res.Out {
		if i := strings.IndexByte(line, '|'); i > 0 {
			paths[line[:i]] = strings.TrimSpace(line[i+1:])
		}
	}
	out := make([]HelperStatus, 0, len(helperSpecs))
	for _, h := range helperSpecs {
		out = append(out, HelperStatus{
			Binary:      h.Binary,
			TermuxPkg:   h.Pkg,
			Description: h.Desc,
			Path:        paths[h.Binary],
		})
	}
	return out
}

func ensureExternalSymlink(mountPoint string) {
	clean := strings.TrimRight(mountPoint, "/")
	if strings.HasPrefix(clean, DefaultMntRoot+"/") {
		name := path.Base(clean)
		if name != "" && name != "." && name != "/" {
			root.Exec("mkdir -p " + root.ShQuote(LinkBase) + " && ln -sfn " + root.ShQuote(clean) + " " + root.ShQuote(LinkBase+"/"+name))
		}
	}
}

func cleanupMountArtifacts(target string) {
	clean := strings.TrimRight(target, "/")
	script := fmt.Sprintf(`
TGT=%s
if [ -d %s ]; then
  for l in %s/*; do
    [ -L "$l" ] || continue
    dest=$(readlink "$l" 2>/dev/null || true)
    [ "$dest" = "$TGT" ] && rm -f "$l" 2>/dev/null || true
  done
fi
case "$TGT" in
  %s*) rmdir "$TGT" 2>/dev/null || true ;;
esac
if [ -d %s ]; then
  for sf in %s/*; do
    [ -f "$sf" ] || continue
    mdir=$(cut -d'|' -f2 "$sf" 2>/dev/null || true)
    [ "$mdir" = "$TGT" ] && rm -f "$sf" 2>/dev/null || true
  done
fi
`, root.ShQuote(clean), root.ShQuote(LinkBase), root.ShQuote(LinkBase), root.ShQuote(DefaultMntRoot+"/"), root.ShQuote(AutoMountStateDir), root.ShQuote(AutoMountStateDir))
	root.Exec(script)
}

func MountDevice(dev BlockDevice, fsType, mountPoint string, readOnly bool) root.CmdResult {
	if IsInternalBlock(dev.Name) {
		return root.CmdResult{Code: 1, Out: []string{"Blocked: internal/protected device " + dev.Name}}
	}
	cleanMnt := strings.TrimSpace(mountPoint)
	if cleanMnt == "" || !strings.HasPrefix(cleanMnt, "/") {
		return root.CmdResult{Code: 1, Out: []string{"Mountpoint must be an absolute path starting with /."}}
	}
	if fsType == "ntfs-3g" && root.Which("ntfs-3g") == "" {
		return root.CmdResult{Code: 127, Out: []string{"ntfs-3g not found. Install in Termux: pkg install ntfs-3g"}}
	}
	roFlag := ""
	if readOnly || fsType == "iso9660" || fsType == "udf" {
		roFlag = "-o ro"
	}
	var mountCmd string
	if fsType == "ntfs-3g" {
		mountCmd = fmt.Sprintf("ntfs-3g %s %s %s", roFlag, root.ShQuote(dev.Path), root.ShQuote(cleanMnt))
	} else {
		typeFlag := ""
		if fsType != "auto" && fsType != "" {
			typeFlag = "-t " + root.ShQuote(fsType)
		}
		mountCmd = fmt.Sprintf("mount %s %s %s %s", typeFlag, roFlag, root.ShQuote(dev.Path), root.ShQuote(cleanMnt))
	}
	res := root.Exec("mkdir -p " + root.ShQuote(cleanMnt) + " && " + mountCmd)
	if res.Success {
		ensureExternalSymlink(cleanMnt)
	}
	return res
}

func UnmountPath(target string, lazy bool) root.CmdResult {
	flag := ""
	if lazy {
		flag = "-l "
	}
	res := root.Exec("umount " + flag + root.ShQuote(target))
	if res.Success {
		cleanupMountArtifacts(target)
	}
	return res
}

func FormatDevice(dev BlockDevice, fsType string) root.CmdResult {
	if IsInternalBlock(dev.Name) {
		return root.CmdResult{Code: 1, Out: []string{"BLOCKED: refusing to format internal device " + dev.Name}}
	}
	mounts := GetAllMounts()
	for _, m := range mounts {
		if m.Source == dev.Path || path.Base(m.Source) == dev.Name {
			return root.CmdResult{Code: 1, Out: []string{"BLOCKED: " + dev.Path + " is mounted at " + m.Target + ". Unmount first."}}
		}
	}
	var spec *FormatOption
	for i := range FormatFSOptions {
		if FormatFSOptions[i].Key == fsType {
			spec = &FormatFSOptions[i]
			break
		}
	}
	if spec == nil {
		return root.CmdResult{Code: 1, Out: []string{"Unsupported format filesystem: " + fsType}}
	}
	if root.Which(spec.Binary) == "" {
		return root.CmdResult{Code: 127, Out: []string{fmt.Sprintf("Formatter '%s' not found. Run in Termux: pkg install %s", spec.Binary, spec.Pkg)}}
	}
	p := root.ShQuote(dev.Path)
	var cmd string
	switch fsType {
	case "exfat":
		cmd = "mkfs.exfat " + p
	case "ntfs":
		cmd = "mkfs.ntfs -f " + p
	case "vfat":
		cmd = "mkfs.vfat -F 32 " + p
	case "ext4":
		cmd = "mkfs.ext4 -F " + p
	case "f2fs":
		cmd = "mkfs.f2fs -f " + p
	case "btrfs":
		cmd = "mkfs.btrfs -f " + p
	case "hfsplus":
		cmd = "mkfs.hfsplus " + p
	default:
		return root.CmdResult{Code: 1, Out: []string{"Unsupported filesystem: " + fsType}}
	}
	return root.Exec(cmd)
}

func MountCifs(share, mountPoint, username, password, version string) root.CmdResult {
	cleanShare := strings.TrimSpace(share)
	cleanMnt := strings.TrimSpace(mountPoint)
	if !strings.HasPrefix(cleanShare, "//") {
		return root.CmdResult{Code: 1, Out: []string{"Share must look like //192.168.1.10/Share"}}
	}
	if !strings.HasPrefix(cleanMnt, "/") {
		return root.CmdResult{Code: 1, Out: []string{"Mountpoint must start with /"}}
	}
	var opts []string
	if strings.TrimSpace(username) == "" || strings.EqualFold(strings.TrimSpace(username), "guest") {
		opts = append(opts, "guest")
	} else {
		opts = append(opts, "username="+username, "password="+password)
	}
	if strings.TrimSpace(version) != "" {
		opts = append(opts, "vers="+strings.TrimSpace(version))
	}
	res := root.Exec("mkdir -p " + root.ShQuote(cleanMnt) +
		" && mount -t cifs " + root.ShQuote(cleanShare) +
		" " + root.ShQuote(cleanMnt) +
		" -o " + root.ShQuote(strings.Join(opts, ",")))
	if res.Success {
		ensureExternalSymlink(cleanMnt)
	} else if root.Which("mount.cifs") == "" {
		res.Out = append(res.Out, "", "Tip: install cifs-utils in non-root Termux if mount.cifs is missing.")
	}
	return res
}

func MountNfs(exportPath, mountPoint, options string) root.CmdResult {
	cleanExport := strings.TrimSpace(exportPath)
	cleanMnt := strings.TrimSpace(mountPoint)
	if !strings.Contains(cleanExport, ":") {
		return root.CmdResult{Code: 1, Out: []string{"Export must look like 192.168.1.10:/srv/nfs"}}
	}
	if !strings.HasPrefix(cleanMnt, "/") {
		return root.CmdResult{Code: 1, Out: []string{"Mountpoint must start with /"}}
	}
	opts := strings.TrimSpace(options)
	if opts == "" {
		opts = "nolock,vers=3"
	}
	res := root.Exec("mkdir -p " + root.ShQuote(cleanMnt) +
		" && mount -t nfs -o " + root.ShQuote(opts) +
		" " + root.ShQuote(cleanExport) +
		" " + root.ShQuote(cleanMnt))
	if res.Success {
		ensureExternalSymlink(cleanMnt)
	} else {
		res.Out = append(res.Out, "", "Tip: Toybox/BusyBox mount may require nolock,vers=3 or nfs-utils.")
	}
	return res
}

func ReadAutoMountLog(maxLines int) []string {
	if maxLines <= 0 {
		maxLines = 80
	}
	res := root.Exec(fmt.Sprintf("tail -n %d %s 2>/dev/null || echo '(no automount log yet)'", maxLines, root.ShQuote(AutoMountLogPath)))
	return res.Out
}
