package root

import (
	"bytes"
	"context"
	"os"
	"os/exec"
	"strings"
	"time"
)

const extraPath = "/data/data/com.termux/files/usr/bin:/system/xbin:/system/bin:/sbin:/vendor/bin"
const defaultTermuxLib = "/data/data/com.termux/files/usr/lib"

type CmdResult struct {
	Code    int
	Out     []string
	Success bool
}

func (r CmdResult) Text() string {
	return strings.TrimSpace(strings.Join(r.Out, "\n"))
}

// ShQuote wraps a string in POSIX single quotes safely for shell commands.
func ShQuote(value string) string {
	return "'" + strings.ReplaceAll(value, "'", "'\\''") + "'"
}

func isRootEuid() bool {
	return os.Geteuid() == 0
}

func wrappedCommand(command string) string {
	return `export PATH="` + extraPath + `:$PATH"; export LD_LIBRARY_PATH="` + defaultTermuxLib + `${LD_LIBRARY_PATH:+:$LD_LIBRARY_PATH}"; ` + command
}

func splitLines(raw string) []string {
	raw = strings.ReplaceAll(raw, "\r\n", "\n")
	raw = strings.TrimRight(raw, "\n")
	if raw == "" {
		return nil
	}
	return strings.Split(raw, "\n")
}

// HasRoot performs a live root check (never cached so granting root mid-session takes effect on refresh).
func HasRoot() bool {
	if isRootEuid() {
		return true
	}
	ctx, cancel := context.WithTimeout(context.Background(), 6*time.Second)
	defer cancel()
	cmd := exec.CommandContext(ctx, "su", "-c", "id -u")
	out, err := cmd.Output()
	if err != nil {
		return false
	}
	return strings.TrimSpace(string(out)) == "0"
}

// Exec runs a command with root privileges (directly via sh if already euid 0, else via su -c).
func Exec(command string) CmdResult {
	return ExecTimeout(command, 25*time.Second)
}

// ExecTimeout runs a privileged shell command with an explicit timeout.
func ExecTimeout(command string, timeout time.Duration) CmdResult {
	ctx, cancel := context.WithTimeout(context.Background(), timeout)
	defer cancel()
	wrapped := wrappedCommand(command)
	var cmd *exec.Cmd
	if isRootEuid() {
		cmd = exec.CommandContext(ctx, "sh", "-c", wrapped)
	} else {
		cmd = exec.CommandContext(ctx, "su", "-c", wrapped)
	}
	var buf bytes.Buffer
	cmd.Stdout = &buf
	cmd.Stderr = &buf
	err := cmd.Run()
	code := 0
	if err != nil {
		if exitErr, ok := err.(*exec.ExitError); ok {
			code = exitErr.ExitCode()
		} else {
			code = 1
			if buf.Len() == 0 {
				buf.WriteString(err.Error())
			}
		}
	}
	return CmdResult{
		Code:    code,
		Out:     splitLines(buf.String()),
		Success: code == 0,
	}
}

// ExecMountMasterStdin runs a command inside the global mount namespace (`su -mm -c`)
// streaming sensitive bytes strictly over stdin (never argv or temp files).
func ExecMountMasterStdin(command string, stdinBytes []byte, timeout time.Duration) CmdResult {
	ctx, cancel := context.WithTimeout(context.Background(), timeout)
	defer cancel()
	wrapped := wrappedCommand(command)
	var cmd *exec.Cmd
	if isRootEuid() {
		cmd = exec.CommandContext(ctx, "sh", "-c", wrapped)
	} else {
		cmd = exec.CommandContext(ctx, "su", "-mm", "-c", wrapped)
	}
	if stdinBytes != nil {
		cmd.Stdin = bytes.NewReader(stdinBytes)
	}
	var buf bytes.Buffer
	cmd.Stdout = &buf
	cmd.Stderr = &buf
	err := cmd.Run()
	code := 0
	if err != nil {
		if exitErr, ok := err.(*exec.ExitError); ok {
			code = exitErr.ExitCode()
		} else {
			code = 1
			if buf.Len() == 0 {
				buf.WriteString(err.Error())
			}
		}
	}
	return CmdResult{
		Code:    code,
		Out:     splitLines(buf.String()),
		Success: code == 0,
	}
}

// ExecMountMaster runs a command inside the global mount namespace without stdin.
func ExecMountMaster(command string) CmdResult {
	return ExecMountMasterStdin(command, nil, 30*time.Second)
}

// Which resolves a binary path inside the root environment (including Termux bin).
func Which(binary string) string {
	res := Exec("command -v " + ShQuote(binary) + " 2>/dev/null")
	if !res.Success || len(res.Out) == 0 {
		return ""
	}
	return strings.TrimSpace(res.Out[0])
}
