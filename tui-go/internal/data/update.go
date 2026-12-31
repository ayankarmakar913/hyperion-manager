package data

import (
	"encoding/json"
	"fmt"
	"net/http"
	"strconv"
	"strings"
	"time"

	"hyperion-tui/internal/config"
)

const (
	latestReleaseAPI = "https://api.github.com/repos/ayankarmakar913/hyperion-manager/releases/latest"
	allReleasesAPI   = "https://api.github.com/repos/ayankarmakar913/hyperion-manager/releases?per_page=30"
)

type ghAsset struct {
	Name string `json:"name"`
	Size int64  `json:"size"`
}

type ghRelease struct {
	TagName    string    `json:"tag_name"`
	Name       string    `json:"name"`
	Body       string    `json:"body"`
	HTMLURL    string    `json:"html_url"`
	Draft      bool      `json:"draft"`
	Prerelease bool      `json:"prerelease"`
	Assets     []ghAsset `json:"assets"`
}

func CheckLatestRelease() (*ReleaseInfo, error) {
	client := &http.Client{Timeout: 10 * time.Second}
	url := latestReleaseAPI
	if config.IsPrerelease {
		url = allReleasesAPI
	}
	req, err := http.NewRequest(http.MethodGet, url, nil)
	if err != nil {
		return nil, err
	}
	req.Header.Set("Accept", "application/vnd.github+json")
	req.Header.Set("User-Agent", "HyperionTUI/"+config.AppVersion)
	resp, err := client.Do(req)
	if err != nil {
		return nil, fmt.Errorf("no internet connection or GitHub unreachable (%v)", err)
	}
	defer resp.Body.Close()
	if resp.StatusCode == http.StatusNotFound {
		return nil, nil
	}
	if resp.StatusCode < 200 || resp.StatusCode >= 300 {
		return nil, fmt.Errorf("GitHub API returned HTTP %d", resp.StatusCode)
	}

	var chosen *ghRelease
	if !config.IsPrerelease {
		var rel ghRelease
		if err := json.NewDecoder(resp.Body).Decode(&rel); err != nil {
			return nil, err
		}
		if rel.Draft || rel.Prerelease {
			return nil, nil
		}
		chosen = &rel
	} else {
		var rels []ghRelease
		if err := json.NewDecoder(resp.Body).Decode(&rels); err != nil {
			return nil, err
		}
		for i := range rels {
			r := &rels[i]
			if r.Draft || !r.Prerelease || strings.TrimSpace(r.TagName) == "" {
				continue
			}
			if chosen == nil || CompareVersions(r.TagName, chosen.TagName) > 0 {
				chosen = r
			}
		}
	}
	if chosen == nil {
		return nil, nil
	}
	info := &ReleaseInfo{
		TagName:   strings.TrimSpace(chosen.TagName),
		Title:     nonEmpty(chosen.Name, chosen.TagName),
		Changelog: nonEmpty(chosen.Body, "(No release notes)"),
		HTMLURL:   nonEmpty(chosen.HTMLURL, config.RepoURL+"/releases"),
		IsNewer:   CompareVersions(chosen.TagName, config.SemVersion) > 0,
	}
	for _, a := range chosen.Assets {
		if strings.HasSuffix(strings.ToLower(a.Name), ".apk") &&
			(info.APKName == "" || strings.Contains(strings.ToLower(a.Name), "hyperionmanager")) {
			info.APKName = a.Name
			info.APKSizeBytes = a.Size
		}
	}
	return info, nil
}

type parsedVersion struct {
	core []int
	pre  []string
}

func parseVersion(raw string) parsedVersion {
	clean := strings.TrimSpace(raw)
	clean = strings.TrimPrefix(strings.TrimPrefix(clean, "v"), "V")
	if i := strings.IndexByte(clean, '+'); i >= 0 {
		clean = clean[:i]
	}
	coreStr := clean
	preStr := ""
	if i := strings.IndexByte(clean, '-'); i >= 0 {
		coreStr = clean[:i]
		preStr = clean[i+1:]
	}
	var core []int
	for _, p := range strings.Split(coreStr, ".") {
		n, _ := strconv.Atoi(p)
		core = append(core, n)
	}
	var pre []string
	if preStr != "" {
		for _, p := range strings.FieldsFunc(preStr, func(r rune) bool { return r == '.' || r == '-' }) {
			if p != "" {
				pre = append(pre, p)
			}
		}
	}
	return parsedVersion{core: core, pre: pre}
}

func CompareVersions(remote, local string) int {
	r := parseVersion(remote)
	l := parseVersion(local)
	maxCore := len(r.core)
	if len(l.core) > maxCore {
		maxCore = len(l.core)
	}
	for i := 0; i < maxCore; i++ {
		rv, lv := 0, 0
		if i < len(r.core) {
			rv = r.core[i]
		}
		if i < len(l.core) {
			lv = l.core[i]
		}
		if rv < lv {
			return -1
		}
		if rv > lv {
			return 1
		}
	}
	if len(r.pre) == 0 && len(l.pre) == 0 {
		return 0
	}
	if len(r.pre) == 0 {
		return 1
	}
	if len(l.pre) == 0 {
		return -1
	}
	maxPre := len(r.pre)
	if len(l.pre) > maxPre {
		maxPre = len(l.pre)
	}
	for i := 0; i < maxPre; i++ {
		if i >= len(r.pre) {
			return -1
		}
		if i >= len(l.pre) {
			return 1
		}
		rn, errR := strconv.Atoi(r.pre[i])
		ln, errL := strconv.Atoi(l.pre[i])
		if errR == nil && errL == nil {
			if rn < ln {
				return -1
			}
			if rn > ln {
				return 1
			}
		} else if errR == nil {
			return -1
		} else if errL == nil {
			return 1
		} else {
			c := strings.Compare(strings.ToLower(r.pre[i]), strings.ToLower(l.pre[i]))
			if c != 0 {
				return c
			}
		}
	}
	return 0
}
