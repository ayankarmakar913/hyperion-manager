package data

type HomeDeviceInfo struct {
	HasRoot             bool
	Model               string
	Codename            string
	AndroidVersion      string
	SecurityPatch       string
	RomBuild            string
	Arch                string
	SELinux             string
	Uptime              string
	KernelRelease       string
	KernelCompiler      string
	KernelFullVersion   string
	RootProvider        string
	AutoMountModule     string
	KsuEnabled          string
	SusfsEnabled        string
	NoMountEnabled      string
	WireGuardEnabled    string
	DmCryptEnabled      string
	RamUsage            string
	DataStorage         string
	ExternalMountsCount int
	ActiveHidSummary    string
	EnabledSafCount     int
	AutoMountEnabled    bool
}

type BlockDevice struct {
	Name        string
	Path        string
	SizeBytes   int64
	SizeHuman   string
	IsPartition bool
	ReadOnly    bool
	FSType      string
	Label       string
	UUID        string
	Mounts      []string
}

func (d BlockDevice) IsLuks() bool {
	return d.FSType == "crypto_LUKS" || d.FSType == "crypto_luks" || d.FSType == "crypt_luks"
}

type ExternalMount struct {
	Source  string
	Target  string
	FSType  string
	Options string
}

type SafRootEntry struct {
	Path    string
	Enabled bool
}

type HelperStatus struct {
	Binary      string
	TermuxPkg   string
	Description string
	Path        string
}

func (h HelperStatus) Installed() bool {
	return h.Path != ""
}

type HidStatus struct {
	ConfigfsMounted bool
	AvailableUDC    string
	ActiveGadget    string
	IsStandalone    bool
	BoundUDC        string
	Functions       []string
	Hidg0Present    bool
	Hidg1Present    bool
	KbdLinked       bool
	MouseLinked     bool
	KbdNode         string
	MouseNode       string
}

type ConfigEntry struct {
	Group string
	Key   string
	Value string
}

func (e ConfigEntry) Status() string {
	switch e.Value {
	case "y":
		return "ON"
	case "m":
		return "MOD"
	default:
		return "OFF"
	}
}

type RuntimeCheck struct {
	Label  string
	OK     bool
	Detail string
}

type KernelDiagnostics struct {
	Uname         string
	ConfigError   string
	RuntimeChecks []RuntimeCheck
	ConfigEntries []ConfigEntry
}

type UsbDeviceInfo struct {
	BusID      string
	VidPid     string
	Name       string
	Drivers    []string
	HasUnbound bool
}

type NetInterfaceInfo struct {
	Name   string
	State  string
	Driver string
	IsWifi bool
}

type FirmwareMessage struct {
	Line      string
	IsWarning bool
}

type HardwareDiagnostics struct {
	USBDevices       []UsbDeviceInfo
	NetInterfaces    []NetInterfaceInfo
	ACMDevices       []string
	Gamepads         []string
	UnboundWarnings  []string
	FirmwareMessages []FirmwareMessage
}

type LuksVolumeInfo struct {
	Device     string
	UUID       string
	Mapper     string
	MountPoint string
	LinkPath   string
	Label      string
	FSType     string
}

type CryptsetupStatus struct {
	Path   string
	Usable bool
	Detail string
}

type ReleaseInfo struct {
	TagName      string
	Title        string
	Changelog    string
	HTMLURL      string
	APKName      string
	APKSizeBytes int64
	IsNewer      bool
}
