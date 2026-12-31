package data

import (
	"encoding/json"
	"path"
	"sort"
	"strings"

	"hyperion-tui/internal/root"
)

const StateJSONPath = "/data/adb/hyperion-ctl/state.json"

func readStateMap() map[string]any {
	res := root.Exec("cat " + root.ShQuote(StateJSONPath) + " 2>/dev/null || true")
	raw := res.Text()
	if raw == "" {
		return map[string]any{}
	}
	var obj map[string]any
	if err := json.Unmarshal([]byte(raw), &obj); err != nil || obj == nil {
		return map[string]any{}
	}
	return obj
}

func writeStateMap(obj map[string]any) root.CmdResult {
	dir := path.Dir(StateJSONPath)
	raw, err := json.MarshalIndent(obj, "", "  ")
	if err != nil {
		return root.CmdResult{Code: 1, Out: []string{err.Error()}, Success: false}
	}
	raw = append(raw, '\n')
	tmp := StateJSONPath + ".tmp"
	script := "mkdir -p " + root.ShQuote(dir) +
		" && printf '%s' " + root.ShQuote(string(raw)) +
		" > " + root.ShQuote(tmp) +
		" && mv -f " + root.ShQuote(tmp) + " " + root.ShQuote(StateJSONPath)
	return root.Exec(script)
}

func readPathArray(obj map[string]any, key string) []string {
	v, ok := obj[key]
	if !ok || v == nil {
		return nil
	}
	arr, ok := v.([]any)
	if !ok {
		return nil
	}
	seen := make(map[string]struct{}, len(arr))
	var out []string
	for _, item := range arr {
		s, ok := item.(string)
		if !ok {
			continue
		}
		clean := strings.TrimRight(strings.TrimSpace(s), "/")
		if !strings.HasPrefix(clean, "/") || clean == "" {
			continue
		}
		if _, dup := seen[clean]; !dup {
			seen[clean] = struct{}{}
			out = append(out, clean)
		}
	}
	return out
}

func putPathArray(obj map[string]any, key string, items []string) {
	seen := make(map[string]struct{}, len(items))
	uniq := make([]string, 0, len(items))
	for _, s := range items {
		clean := strings.TrimRight(strings.TrimSpace(s), "/")
		if !strings.HasPrefix(clean, "/") || clean == "" {
			continue
		}
		if _, dup := seen[clean]; !dup {
			seen[clean] = struct{}{}
			uniq = append(uniq, clean)
		}
	}
	obj[key] = uniq
}

func GetAutoMountEnabled() bool {
	obj := readStateMap()
	v, ok := obj["automount"]
	if !ok {
		return true
	}
	b, ok := v.(bool)
	if !ok {
		return true
	}
	return b
}

func SetAutoMountEnabled(enabled bool) root.CmdResult {
	obj := readStateMap()
	obj["automount"] = enabled
	return writeStateMap(obj)
}

func GetSafRoots() []string {
	return readPathArray(readStateMap(), "saf_roots")
}

func GetSafEntries() []SafRootEntry {
	obj := readStateMap()
	enabled := readPathArray(obj, "saf_roots")
	enabledSet := make(map[string]struct{}, len(enabled))
	entries := make([]SafRootEntry, 0, len(enabled))
	for _, p := range enabled {
		enabledSet[p] = struct{}{}
		entries = append(entries, SafRootEntry{Path: p, Enabled: true})
	}
	for _, p := range readPathArray(obj, "saf_disabled_roots") {
		if _, exists := enabledSet[p]; !exists {
			entries = append(entries, SafRootEntry{Path: p, Enabled: false})
		}
	}
	sort.Slice(entries, func(i, j int) bool {
		return strings.ToLower(entries[i].Path) < strings.ToLower(entries[j].Path)
	})
	return entries
}

func AddSafRoot(rawPath string) root.CmdResult {
	clean := strings.TrimRight(strings.TrimSpace(rawPath), "/")
	if clean == "" || !strings.HasPrefix(clean, "/") {
		return root.CmdResult{Code: 1, Out: []string{"SAF directory must be an absolute path starting with /."}}
	}
	obj := readStateMap()
	enabled := readPathArray(obj, "saf_roots")
	disabled := readPathArray(obj, "saf_disabled_roots")
	found := false
	for _, p := range enabled {
		if p == clean {
			found = true
			break
		}
	}
	if !found {
		enabled = append(enabled, clean)
	}
	nextDisabled := make([]string, 0, len(disabled))
	for _, p := range disabled {
		if p != clean {
			nextDisabled = append(nextDisabled, p)
		}
	}
	putPathArray(obj, "saf_roots", enabled)
	putPathArray(obj, "saf_disabled_roots", nextDisabled)
	return writeStateMap(obj)
}

func SetSafRootEnabled(rawPath string, enabledFlag bool) root.CmdResult {
	clean := strings.TrimRight(strings.TrimSpace(rawPath), "/")
	if clean == "" || !strings.HasPrefix(clean, "/") {
		return root.CmdResult{Code: 1, Out: []string{"SAF directory must be an absolute path starting with /."}}
	}
	obj := readStateMap()
	enabled := readPathArray(obj, "saf_roots")
	disabled := readPathArray(obj, "saf_disabled_roots")
	if enabledFlag {
		nextDisabled := make([]string, 0, len(disabled))
		for _, p := range disabled {
			if p != clean {
				nextDisabled = append(nextDisabled, p)
			}
		}
		found := false
		for _, p := range enabled {
			if p == clean {
				found = true
				break
			}
		}
		if !found {
			enabled = append(enabled, clean)
		}
		disabled = nextDisabled
	} else {
		nextEnabled := make([]string, 0, len(enabled))
		for _, p := range enabled {
			if p != clean {
				nextEnabled = append(nextEnabled, p)
			}
		}
		found := false
		for _, p := range disabled {
			if p == clean {
				found = true
				break
			}
		}
		if !found {
			disabled = append(disabled, clean)
		}
		enabled = nextEnabled
	}
	putPathArray(obj, "saf_roots", enabled)
	putPathArray(obj, "saf_disabled_roots", disabled)
	return writeStateMap(obj)
}

func RemoveSafRoot(rawPath string) root.CmdResult {
	clean := strings.TrimRight(strings.TrimSpace(rawPath), "/")
	obj := readStateMap()
	enabled := readPathArray(obj, "saf_roots")
	disabled := readPathArray(obj, "saf_disabled_roots")
	nextEn := make([]string, 0, len(enabled))
	for _, p := range enabled {
		if p != clean {
			nextEn = append(nextEn, p)
		}
	}
	nextDis := make([]string, 0, len(disabled))
	for _, p := range disabled {
		if p != clean {
			nextDis = append(nextDis, p)
		}
	}
	putPathArray(obj, "saf_roots", nextEn)
	putPathArray(obj, "saf_disabled_roots", nextDis)
	return writeStateMap(obj)
}
