package data

import (
	"fmt"
	"strings"

	"hyperion-tui/internal/root"
)

const (
	configfsRoot   = "/config"
	gadgetRoot     = "/config/usb_gadget"
	standaloneName = "hyperion_hid"
	// Standard USB HID Boot Keyboard report descriptor (63 bytes, report_length=8).
	hidKbdDescB64 = "BQEJBqEBBQcZ4CnnFQAlAXUBlQiBApUBdQiBA5UFdQEFCBkBKQWRApUBdQORA5UGdQgVACVlBQcZACllgQDA"
	// Standard USB HID Boot Mouse report descriptor (52 bytes, report_length=4).
	hidMouseDescB64 = "BQEJAqEBCQGhAAUJGQEpAxUAJQGVA3UBgQKVAXUFgQMFAQkwCTEJOBWBJX91CJUDgQbAwA=="
)

func GetHidStatus() HidStatus {
	script := fmt.Sprintf(`
cfg=0
grep -q " %s configfs " /proc/mounts 2>/dev/null && cfg=1
udc=$(ls /sys/class/udc 2>/dev/null | sort | head -n 1)
gadget=""
standalone=0
if [ -d "%s/%s" ]; then
  gadget="%s/%s"
  standalone=1
elif [ -d "%s/g1" ]; then
  gadget="%s/g1"
elif [ -d "%s" ]; then
  first=$(ls -d "%s"/* 2>/dev/null | sort | head -n 1)
  [ -n "$first" ] && gadget="$first"
fi
bound=""
funcs=""
kbd_link=0
mouse_link=0
kbd_node=""
mouse_node=""
if [ -n "$gadget" ]; then
  bound=$(cat "$gadget/UDC" 2>/dev/null || true)
  cfgdir="$gadget/configs/b.1"
  [ -d "$cfgdir" ] || cfgdir=$(ls -d "$gadget/configs"/* 2>/dev/null | sort | head -n 1)
  if [ -n "$cfgdir" ] && [ -d "$cfgdir" ]; then
    funcs=$(ls "$cfgdir" 2>/dev/null | sort | tr '\n' ',')
    if [ -L "$cfgdir/hid.usb0" ]; then
      kbd_link=1
      d=$(cat "$gadget/functions/hid.usb0/dev" 2>/dev/null || true)
      m="${d#*:}"
      [ -n "$m" ] && [ -e "/dev/hidg$m" ] && kbd_node="/dev/hidg$m"
    fi
    if [ -L "$cfgdir/hid.usb1" ]; then
      mouse_link=1
      d=$(cat "$gadget/functions/hid.usb1/dev" 2>/dev/null || true)
      m="${d#*:}"
      [ -n "$m" ] && [ -e "/dev/hidg$m" ] && mouse_node="/dev/hidg$m"
    fi
  fi
fi
h0=0; [ -e /dev/hidg0 ] && h0=1
h1=0; [ -e /dev/hidg1 ] && h1=1
echo "CFG=$cfg"
echo "UDC=$udc"
echo "GADGET=$gadget"
echo "STANDALONE=$standalone"
echo "BOUND=$bound"
echo "FUNCS=$funcs"
echo "H0=$h0"
echo "H1=$h1"
echo "KBD_LINK=$kbd_link"
echo "MOUSE_LINK=$mouse_link"
echo "KBD_NODE=$kbd_node"
echo "MOUSE_NODE=$mouse_node"
`, configfsRoot, gadgetRoot, standaloneName, gadgetRoot, standaloneName, gadgetRoot, gadgetRoot, gadgetRoot, gadgetRoot)

	res := root.Exec(script)
	m := parseKV(res.Out)
	var funcs []string
	for _, f := range strings.Split(m["FUNCS"], ",") {
		f = strings.TrimSpace(f)
		if f != "" {
			funcs = append(funcs, f)
		}
	}
	return HidStatus{
		ConfigfsMounted: m["CFG"] == "1",
		AvailableUDC:    m["UDC"],
		ActiveGadget:    m["GADGET"],
		IsStandalone:    m["STANDALONE"] == "1",
		BoundUDC:        m["BOUND"],
		Functions:       funcs,
		Hidg0Present:    m["H0"] == "1",
		Hidg1Present:    m["H1"] == "1",
		KbdLinked:       m["KBD_LINK"] == "1",
		MouseLinked:     m["MOUSE_LINK"] == "1",
		KbdNode:         m["KBD_NODE"],
		MouseNode:       m["MOUSE_NODE"],
	}
}

func SetHidEnabled(keyboard, mouse bool) root.CmdResult {
	wantKbd := "0"
	if keyboard {
		wantKbd = "1"
	}
	wantMouse := "0"
	if mouse {
		wantMouse = "1"
	}
	script := fmt.Sprintf(`(
KBD=%s
MOUSE=%s
if [ ! -d "%s" ]; then
  echo "Error: %s does not exist. Ensure configfs and CONFIG_USB_CONFIGFS_F_HID=y."
  exit 1
fi
UDC=$(ls /sys/class/udc 2>/dev/null | sort | head -n 1)
if [ -z "$UDC" ]; then
  echo "Error: No USB Device Controller found under /sys/class/udc."
  exit 1
fi
STANDALONE=0
if [ -d "%s/%s" ]; then
  GADGET="%s/%s"
  STANDALONE=1
elif [ -d "%s/g1" ]; then
  GADGET="%s/g1"
else
  GADGET=$(ls -d "%s"/* 2>/dev/null | sort | head -n 1)
fi
if [ -z "$GADGET" ]; then
  if [ "$KBD" = 0 ] && [ "$MOUSE" = 0 ]; then
    echo "No active USB gadget found."
    exit 0
  fi
  GADGET="%s/%s"
  STANDALONE=1
  mkdir -p "$GADGET/strings/0x409" "$GADGET/configs/b.1/strings/0x409"
  echo 0x1d6b > "$GADGET/idVendor"
  echo 0x0104 > "$GADGET/idProduct"
  echo 0x0100 > "$GADGET/bcdDevice"
  echo 0x0200 > "$GADGET/bcdUSB"
  echo "hyperion-hid-01" > "$GADGET/strings/0x409/serialnumber"
  echo "Hyperion Kernel" > "$GADGET/strings/0x409/manufacturer"
  echo "Hyperion USB HID" > "$GADGET/strings/0x409/product"
  echo "HID Config" > "$GADGET/configs/b.1/strings/0x409/configuration"
  echo 250 > "$GADGET/configs/b.1/MaxPower"
fi
CFG_DIR="$GADGET/configs/b.1"
if [ ! -d "$CFG_DIR" ]; then
  CFG_DIR=$(ls -d "$GADGET/configs"/* 2>/dev/null | sort | head -n 1)
fi
if [ -z "$CFG_DIR" ]; then
  echo "Error: No config directory found under $GADGET/configs."
  exit 1
fi

if [ "$KBD" = 1 ] && [ ! -L "$CFG_DIR/hid.usb0" ]; then
  f="$GADGET/functions/hid.usb0"
  if ! (mkdir -p "$f" && echo 1 > "$f/protocol" && echo 1 > "$f/subclass" && echo 8 > "$f/report_length" && printf '%%s' '%s' | base64 -d > "$f/report_desc"); then
    echo "Error: Failed to configure hid.usb0 (is CONFIG_USB_CONFIGFS_F_HID=y?)."
    exit 1
  fi
fi
if [ "$MOUSE" = 1 ] && [ ! -L "$CFG_DIR/hid.usb1" ]; then
  f="$GADGET/functions/hid.usb1"
  if ! (mkdir -p "$f" && echo 2 > "$f/protocol" && echo 1 > "$f/subclass" && echo 4 > "$f/report_length" && printf '%%s' '%s' | base64 -d > "$f/report_desc"); then
    echo "Error: Failed to configure hid.usb1 (is CONFIG_USB_CONFIGFS_F_HID=y?)."
    exit 1
  fi
fi

SUCCESS=0
LAST_ERR=""
for attempt in 1 2 3; do
  echo "" > "$GADGET/UDC" 2>/dev/null || true
  if [ "$KBD" = 1 ]; then
    [ -L "$CFG_DIR/hid.usb0" ] || ln -s "$GADGET/functions/hid.usb0" "$CFG_DIR/hid.usb0" 2>/dev/null || true
  else
    rm -f "$CFG_DIR/hid.usb0" 2>/dev/null || true
    rmdir "$GADGET/functions/hid.usb0" 2>/dev/null || true
  fi
  if [ "$MOUSE" = 1 ]; then
    [ -L "$CFG_DIR/hid.usb1" ] || ln -s "$GADGET/functions/hid.usb1" "$CFG_DIR/hid.usb1" 2>/dev/null || true
  else
    rm -f "$CFG_DIR/hid.usb1" 2>/dev/null || true
    rmdir "$GADGET/functions/hid.usb1" 2>/dev/null || true
  fi

  if [ "$KBD" = 0 ] && [ "$MOUSE" = 0 ] && [ "$STANDALONE" = 1 ]; then
    rmdir "$GADGET/configs/b.1/strings/0x409" 2>/dev/null || true
    rmdir "$GADGET/configs/b.1" 2>/dev/null || true
    rmdir "$GADGET/strings/0x409" 2>/dev/null || true
    rmdir "$GADGET" 2>/dev/null || true
    SUCCESS=1
    break
  fi

  BIND_OUT=$(echo "$UDC" > "$GADGET/UDC" 2>&1 || true)
  [ -n "$BIND_OUT" ] && LAST_ERR="$BIND_OUT"

  for poll in 1 2 3 4 5 6 7 8 9 10 11 12; do
    ok=1
    [ "$(cat "$GADGET/UDC" 2>/dev/null)" != "$UDC" ] && ok=0
    if [ "$KBD" = 1 ]; then
      [ -L "$CFG_DIR/hid.usb0" ] || ok=0
      kd=$(cat "$GADGET/functions/hid.usb0/dev" 2>/dev/null || true)
      km="${kd#*:}"
      [ -n "$km" ] && [ -e "/dev/hidg$km" ] || ok=0
    else
      [ -L "$CFG_DIR/hid.usb0" ] && ok=0
    fi
    if [ "$MOUSE" = 1 ]; then
      [ -L "$CFG_DIR/hid.usb1" ] || ok=0
      md=$(cat "$GADGET/functions/hid.usb1/dev" 2>/dev/null || true)
      mm="${md#*:}"
      [ -n "$mm" ] && [ -e "/dev/hidg$mm" ] || ok=0
    else
      [ -L "$CFG_DIR/hid.usb1" ] && ok=0
    fi
    if [ "$KBD" = 0 ] && [ "$MOUSE" = 0 ]; then
      [ -e /dev/hidg0 ] || [ -e /dev/hidg1 ] && ok=0
    fi
    if [ "$ok" = 1 ]; then
      SUCCESS=1
      break
    fi
    sleep 0.1
  done
  [ "$SUCCESS" = 1 ] && break
  sleep 0.15
done

if [ "$SUCCESS" != 1 ]; then
  echo "Error: Failed to apply HID state (kbd=$KBD mouse=$MOUSE) on $GADGET (UDC=$(cat "$GADGET/UDC" 2>/dev/null))."
  [ -n "$LAST_ERR" ] && echo "Detail: $LAST_ERR"
  echo "Active links: $(ls "$CFG_DIR" 2>/dev/null | tr '\n' ' ')"
  echo "hidg nodes: $(ls /dev/hidg* 2>/dev/null | tr '\n' ' ')"
  exit 1
fi
echo "Applied HID (kbd=$KBD mouse=$MOUSE) on $GADGET (UDC=$UDC)."
)`, wantKbd, wantMouse, gadgetRoot, gadgetRoot, gadgetRoot, standaloneName, gadgetRoot, standaloneName, gadgetRoot, gadgetRoot, gadgetRoot, gadgetRoot, standaloneName, hidKbdDescB64, hidMouseDescB64)

	return root.Exec(script)
}
