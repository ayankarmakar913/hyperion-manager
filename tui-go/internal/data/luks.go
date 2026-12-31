package data

import (
	"fmt"
	"path"
	"regexp"
	"strings"
	"time"

	"hyperion-tui/internal/root"
)

const (
	LuksStateDir     = "/data/local/tmp/hyperion-luks-state"
	LuksPromptedDir  = "/data/local/tmp/hyperion-luks-prompted"
	moduleCryptsetup = "/data/adb/modules/hyperion-automount/bin/cryptsetup"
	termuxCryptsetup = "/data/data/com.termux/files/usr/bin/cryptsetup"
	termuxLib        = "/data/data/com.termux/files/usr/lib"
)

const cryptsetupShellFn = `
run_cryptsetup() {
  if [ -x "` + moduleCryptsetup + `" ]; then
    "` + moduleCryptsetup + `" "$@"
  elif [ -x "` + termuxCryptsetup + `" ]; then
    LD_LIBRARY_PATH="` + termuxLib + `${LD_LIBRARY_PATH:+:$LD_LIBRARY_PATH}" "` + termuxCryptsetup + `" "$@"
  else
    cryptsetup "$@"
  fi
}
`

var mapperCleanRe = regexp.MustCompile(`[^a-z0-9]`)

func LuksStateKey(uuid, device string) string {
	u := strings.TrimSpace(uuid)
	if u != "" {
		return u
	}
	return path.Base(strings.TrimSpace(device))
}

func DefaultMapperName(uuid string) string {
	clean := mapperCleanRe.ReplaceAllString(strings.ToLower(strings.TrimSpace(uuid)), "")
	if len(clean) >= 8 {
		return "luks_" + clean[:8]
	}
	return "luks_vol"
}

func FindCryptsetup() string {
	res := root.Exec(`
if [ -x "` + moduleCryptsetup + `" ]; then echo "` + moduleCryptsetup + `"
elif [ -x "` + termuxCryptsetup + `" ]; then echo "` + termuxCryptsetup + `"
else command -v cryptsetup 2>/dev/null || true
fi`)
	if len(res.Out) == 0 {
		return ""
	}
	return strings.TrimSpace(res.Out[0])
}

func CheckCryptsetupStatus() CryptsetupStatus {
	found := FindCryptsetup()
	if found == "" {
		return CryptsetupStatus{
			Usable: false,
			Detail: "cryptsetup not found. Run in Termux: pkg install cryptsetup",
		}
	}
	probe := root.Exec(cryptsetupShellFn + "\nrun_cryptsetup --version 2>&1")
	if probe.Success {
		detail := found
		if len(probe.Out) > 0 && strings.TrimSpace(probe.Out[0]) != "" {
			detail = strings.TrimSpace(probe.Out[0])
		}
		return CryptsetupStatus{Path: found, Usable: true, Detail: detail}
	}
	return CryptsetupStatus{Path: found, Usable: false, Detail: "Found " + found + ", failed: " + probe.Text()}
}

// UnlockAndMount streams passphraseBytes strictly via stdin to `su -mm -c` -> cryptsetup open
// and zeroes passphraseBytes in memory before returning.
func UnlockAndMount(device, uuid string, passphraseBytes []byte) (LuksVolumeInfo, error) {
	defer func() {
		for i := range passphraseBytes {
			passphraseBytes[i] = 0
		}
	}()

	cleanDev := strings.TrimSpace(device)
	devBase := path.Base(cleanDev)
	if !strings.HasPrefix(cleanDev, "/dev/") || IsInternalBlock(devBase) {
		return LuksVolumeInfo{}, fmt.Errorf("blocked invalid or internal device: %s", cleanDev)
	}
	if FindCryptsetup() == "" {
		return LuksVolumeInfo{}, fmt.Errorf("cryptsetup not found (pkg install cryptsetup or install Hyperion AutoMount module)")
	}
	if strings.TrimSpace(uuid) == "" {
		uRes := root.Exec("blkid -s UUID -o value " + root.ShQuote(cleanDev) + " 2>/dev/null | head -n 1")
		if len(uRes.Out) > 0 {
			uuid = strings.TrimSpace(uRes.Out[0])
		}
	}

	key := LuksStateKey(uuid, cleanDev)
	mapper := DefaultMapperName(uuid)

	openScript := cryptsetupShellFn +
		"if [ -e /dev/mapper/" + root.ShQuote(mapper) + " ]; then echo 'MAPPER_EXISTS'; exit 0; fi; " +
		"run_cryptsetup --disable-locks open --key-file - " + root.ShQuote(cleanDev) + " " + root.ShQuote(mapper)
	openRes := root.ExecMountMasterStdin(openScript, passphraseBytes, 45*time.Second)
	if !openRes.Success {
		msg := openRes.Text()
		if msg == "" {
			msg = fmt.Sprintf("cryptsetup open failed (exit %d). Wrong passphrase?", openRes.Code)
		}
		return LuksVolumeInfo{}, fmt.Errorf("%s", msg)
	}

	mappedPath := "/dev/mapper/" + mapper
	probeScript := fmt.Sprintf(`
t=$(blkid -s TYPE -o value %s 2>/dev/null | head -n 1)
[ -z "$t" ] && t=$(blkid %s 2>/dev/null | sed -n 's/.*TYPE="\([^"]*\)".*/\1/p' | head -n 1)
l=$(blkid -s LABEL -o value %s 2>/dev/null | head -n 1)
[ -z "$l" ] && l=$(blkid %s 2>/dev/null | sed -n 's/.*LABEL="\([^"]*\)".*/\1/p' | head -n 1)
echo "$t|$l"
`, root.ShQuote(mappedPath), root.ShQuote(mappedPath), root.ShQuote(mappedPath), root.ShQuote(mappedPath))
	probeRes := root.Exec(probeScript)
	probeLine := ""
	if len(probeRes.Out) > 0 {
		probeLine = probeRes.Out[0]
	}
	parts := strings.SplitN(probeLine, "|", 2)
	fsType := strings.TrimSpace(parts[0])
	if fsType == "" {
		fsType = "ext4"
	}
	rawLabel := ""
	if len(parts) > 1 {
		rawLabel = strings.TrimSpace(parts[1])
	}
	cleanName := SanitizeName(rawLabel)
	if cleanName == "" {
		cleanName = mapper
	}
	mntDir := DefaultMntRoot + "/" + cleanName
	linkPath := LinkBase + "/" + cleanName

	existing := root.Exec("awk -v m=" + root.ShQuote(mappedPath) + " '$1 == m { print $2; exit }' /proc/mounts 2>/dev/null || true").Text()
	if existing != "" {
		root.Exec("mkdir -p " + root.ShQuote(LuksStateDir) +
			fmt.Sprintf(" && printf '%%s|%%s|%%s|%%s|%%s\\n' %s %s %s %s %s > %s",
				root.ShQuote(cleanDev), root.ShQuote(uuid), root.ShQuote(mapper),
				root.ShQuote(existing), root.ShQuote(linkPath), root.ShQuote(LuksStateDir+"/"+key)))
		return LuksVolumeInfo{Device: cleanDev, UUID: uuid, Mapper: mapper, MountPoint: existing, LinkPath: linkPath, Label: cleanName, FSType: fsType}, nil
	}

	mntOpts := "noatime"
	switch fsType {
	case "ext4", "f2fs":
		mntOpts = "rw,noatime,nodev,nosuid"
	case "btrfs":
		mntOpts = "rw,noatime,compress=zstd"
	case "ntfs":
		mntOpts = "rw,noatime,umask=0000,utf8"
	case "exfat":
		mntOpts = "rw,noatime,umask=0000"
	case "iso9660", "udf", "hfs", "hfsplus", "squashfs":
		mntOpts = "ro,noatime"
	}

	mountScript := fmt.Sprintf(`
mkdir -p %s %s %s
mount -t %s -o %s %s %s || mount -o noatime %s %s
rc=$?
if [ $rc -eq 0 ]; then
  ln -sfn %s %s 2>/dev/null || true
  printf '%%s|%%s|%%s|%%s|%%s\n' %s %s %s %s %s > %s
fi
[ $rc -eq 0 ]
`, root.ShQuote(mntDir), root.ShQuote(LinkBase), root.ShQuote(LuksStateDir),
		root.ShQuote(fsType), root.ShQuote(mntOpts), root.ShQuote(mappedPath), root.ShQuote(mntDir),
		root.ShQuote(mappedPath), root.ShQuote(mntDir),
		root.ShQuote(mntDir), root.ShQuote(linkPath),
		root.ShQuote(cleanDev), root.ShQuote(uuid), root.ShQuote(mapper), root.ShQuote(mntDir), root.ShQuote(linkPath),
		root.ShQuote(LuksStateDir+"/"+key))
	mountRes := root.Exec(mountScript)
	if !mountRes.Success {
		root.Exec(cryptsetupShellFn + "\nrmdir " + root.ShQuote(mntDir) + " 2>/dev/null || true\nrun_cryptsetup --disable-locks close " + root.ShQuote(mapper) + " 2>/dev/null || true")
		return LuksVolumeInfo{}, fmt.Errorf("unlocked, but mount failed: %s", mountRes.Text())
	}
	return LuksVolumeInfo{
		Device:     cleanDev,
		UUID:       uuid,
		Mapper:     mapper,
		MountPoint: mntDir,
		LinkPath:   linkPath,
		Label:      cleanName,
		FSType:     fsType,
	}, nil
}

func LockAndEject(uuid, mapper, mountPoint string) root.CmdResult {
	key := LuksStateKey(uuid, mapper)
	cleanMnt := strings.TrimRight(strings.TrimSpace(mountPoint), "/")
	linkName := path.Base(cleanMnt)
	linkPath := ""
	if strings.HasPrefix(cleanMnt, DefaultMntRoot+"/") && linkName != "" && linkName != "." {
		linkPath = LinkBase + "/" + linkName
	}
	script := fmt.Sprintf(`%s
sync
if [ -n %s ] && grep -Fq %s /proc/mounts 2>/dev/null; then
  umount %s || exit $?
fi
run_cryptsetup --disable-locks close %s || exit $?
if [ -n %s ] && [ -L %s ]; then
  rm -f %s 2>/dev/null || true
fi
if [ -n %s ]; then
  rmdir %s 2>/dev/null || true
fi
rm -f %s %s
echo "Locked and ejected %s."
`, cryptsetupShellFn,
		root.ShQuote(cleanMnt), root.ShQuote(" "+cleanMnt+" "), root.ShQuote(cleanMnt),
		root.ShQuote(mapper),
		root.ShQuote(linkPath), root.ShQuote(linkPath), root.ShQuote(linkPath),
		root.ShQuote(cleanMnt), root.ShQuote(cleanMnt),
		root.ShQuote(LuksStateDir+"/"+key), root.ShQuote(LuksPromptedDir+"/"+key),
		mapper)
	return root.ExecMountMaster(script)
}
