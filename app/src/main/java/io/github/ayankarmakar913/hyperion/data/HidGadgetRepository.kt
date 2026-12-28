package io.github.ayankarmakar913.hyperion.data

import io.github.ayankarmakar913.hyperion.root.CmdResult
import io.github.ayankarmakar913.hyperion.root.RootShell

object HidGadgetRepository {
    private const val CONFIGFS_ROOT = "/config"
    private const val GADGET_ROOT = "/config/usb_gadget"
    private const val STANDALONE_NAME = "hyperion_hid"

    // Standard USB HID Boot Keyboard report descriptor (63 bytes, report_length=8).
    private const val HID_KBD_DESC_B64 =
        "BQEJBqEBBQcZ4CnnFQAlAXUBlQiBApUBdQiBA5UFdQEFCBkBKQWRApUBdQORA5UGdQgVACVlBQcZACllgQDA"

    // Standard USB HID Boot Mouse report descriptor (52 bytes, report_length=4).
    private const val HID_MOUSE_DESC_B64 =
        "BQEJAqEBCQGhAAUJGQEpAxUAJQGVA3UBgQKVAXUFgQMFAQkwCTEJOBWBJX91CJUDgQbAwA=="

    suspend fun getStatus(): HidStatus {
        val script = """
            cfg=0
            grep -q " $CONFIGFS_ROOT configfs " /proc/mounts 2>/dev/null && cfg=1
            udc=$(ls /sys/class/udc 2>/dev/null | sort | head -n 1)
            gadget=""
            standalone=0
            if [ -d "$GADGET_ROOT/$STANDALONE_NAME" ]; then
              gadget="$GADGET_ROOT/$STANDALONE_NAME"
              standalone=1
            elif [ -d "$GADGET_ROOT/g1" ]; then
              gadget="$GADGET_ROOT/g1"
            elif [ -d "$GADGET_ROOT" ]; then
              first=$(ls -d "$GADGET_ROOT"/* 2>/dev/null | sort | head -n 1)
              [ -n "${'$'}first" ] && gadget="${'$'}first"
            fi
            bound=""
            funcs=""
            kbd_link=0
            mouse_link=0
            kbd_node=""
            mouse_node=""
            if [ -n "${'$'}gadget" ]; then
              bound=$(cat "${'$'}gadget/UDC" 2>/dev/null || true)
              cfgdir="${'$'}gadget/configs/b.1"
              [ -d "${'$'}cfgdir" ] || cfgdir=$(ls -d "${'$'}gadget/configs"/* 2>/dev/null | sort | head -n 1)
              if [ -n "${'$'}cfgdir" ] && [ -d "${'$'}cfgdir" ]; then
                funcs=$(ls "${'$'}cfgdir" 2>/dev/null | sort | tr '\n' ',')
                if [ -L "${'$'}cfgdir/hid.usb0" ]; then
                  kbd_link=1
                  d=$(cat "${'$'}gadget/functions/hid.usb0/dev" 2>/dev/null || true)
                  m="${'$'}{d#*:}"
                  [ -n "${'$'}m" ] && [ -e "/dev/hidg${'$'}m" ] && kbd_node="/dev/hidg${'$'}m"
                fi
                if [ -L "${'$'}cfgdir/hid.usb1" ]; then
                  mouse_link=1
                  d=$(cat "${'$'}gadget/functions/hid.usb1/dev" 2>/dev/null || true)
                  m="${'$'}{d#*:}"
                  [ -n "${'$'}m" ] && [ -e "/dev/hidg${'$'}m" ] && mouse_node="/dev/hidg${'$'}m"
                fi
              fi
            fi
            h0=0; [ -e /dev/hidg0 ] && h0=1
            h1=0; [ -e /dev/hidg1 ] && h1=1
            echo "CFG=${'$'}cfg"
            echo "UDC=${'$'}udc"
            echo "GADGET=${'$'}gadget"
            echo "STANDALONE=${'$'}standalone"
            echo "BOUND=${'$'}bound"
            echo "FUNCS=${'$'}funcs"
            echo "H0=${'$'}h0"
            echo "H1=${'$'}h1"
            echo "KBD_LINK=${'$'}kbd_link"
            echo "MOUSE_LINK=${'$'}mouse_link"
            echo "KBD_NODE=${'$'}kbd_node"
            echo "MOUSE_NODE=${'$'}mouse_node"
        """.trimIndent()
        val res = RootShell.exec(script)
        val map = res.out.mapNotNull { line ->
            val idx = line.indexOf('=')
            if (idx > 0) line.substring(0, idx) to line.substring(idx + 1).trim() else null
        }.toMap()

        return HidStatus(
            configfsMounted = map["CFG"] == "1",
            availableUdc = map["UDC"].orEmpty(),
            activeGadget = map["GADGET"].orEmpty(),
            isStandalone = map["STANDALONE"] == "1",
            boundUdc = map["BOUND"].orEmpty(),
            functions = map["FUNCS"].orEmpty().split(',').filter { it.isNotBlank() },
            hidg0Present = map["H0"] == "1",
            hidg1Present = map["H1"] == "1",
            kbdLinked = map["KBD_LINK"] == "1",
            mouseLinked = map["MOUSE_LINK"] == "1",
            kbdNode = map["KBD_NODE"].orEmpty(),
            mouseNode = map["MOUSE_NODE"].orEmpty(),
        )
    }

    /**
     * Atomically configures USB HID keyboard/mouse functions on configfs without
     * double-cycling the UDC (which races Android init on sys.usb.ffs.ready=1).
     *
     * Note: Linux f_hid assigns minor numbers dynamically (e.g. when only hid.usb1
     * mouse is enabled, it gets /dev/hidg0, NOT /dev/hidg1). Always resolve each
     * function's real node from functions/hid.usb{0,1}/dev.
     */
    suspend fun setEnabled(keyboard: Boolean, mouse: Boolean): CmdResult {
        val wantKbd = if (keyboard) "1" else "0"
        val wantMouse = if (mouse) "1" else "0"
        val script = """
            (
            KBD=$wantKbd
            MOUSE=$wantMouse
            if [ ! -d "$GADGET_ROOT" ]; then
              echo "Error: $GADGET_ROOT does not exist. Ensure configfs and CONFIG_USB_CONFIGFS_F_HID=y."
              exit 1
            fi
            UDC=$(ls /sys/class/udc 2>/dev/null | sort | head -n 1)
            if [ -z "${'$'}UDC" ]; then
              echo "Error: No USB Device Controller found under /sys/class/udc."
              exit 1
            fi
            STANDALONE=0
            if [ -d "$GADGET_ROOT/$STANDALONE_NAME" ]; then
              GADGET="$GADGET_ROOT/$STANDALONE_NAME"
              STANDALONE=1
            elif [ -d "$GADGET_ROOT/g1" ]; then
              GADGET="$GADGET_ROOT/g1"
            else
              GADGET=$(ls -d "$GADGET_ROOT"/* 2>/dev/null | sort | head -n 1)
            fi
            if [ -z "${'$'}GADGET" ]; then
              if [ "${'$'}KBD" = 0 ] && [ "${'$'}MOUSE" = 0 ]; then
                echo "No active USB gadget found."
                exit 0
              fi
              GADGET="$GADGET_ROOT/$STANDALONE_NAME"
              STANDALONE=1
              mkdir -p "${'$'}GADGET/strings/0x409" "${'$'}GADGET/configs/b.1/strings/0x409"
              echo 0x1d6b > "${'$'}GADGET/idVendor"
              echo 0x0104 > "${'$'}GADGET/idProduct"
              echo 0x0100 > "${'$'}GADGET/bcdDevice"
              echo 0x0200 > "${'$'}GADGET/bcdUSB"
              echo "hyperion-hid-01" > "${'$'}GADGET/strings/0x409/serialnumber"
              echo "Hyperion Kernel" > "${'$'}GADGET/strings/0x409/manufacturer"
              echo "Hyperion USB HID" > "${'$'}GADGET/strings/0x409/product"
              echo "HID Config" > "${'$'}GADGET/configs/b.1/strings/0x409/configuration"
              echo 250 > "${'$'}GADGET/configs/b.1/MaxPower"
            fi
            CFG_DIR="${'$'}GADGET/configs/b.1"
            if [ ! -d "${'$'}CFG_DIR" ]; then
              CFG_DIR=$(ls -d "${'$'}GADGET/configs"/* 2>/dev/null | sort | head -n 1)
            fi
            if [ -z "${'$'}CFG_DIR" ]; then
              echo "Error: No config directory found under ${'$'}GADGET/configs."
              exit 1
            fi

            # Pre-create and configure unlinked HID function directories BEFORE unbinding UDC
            # so the unbind -> symlink -> rebind window stays sub-millisecond and beats init.
            if [ "${'$'}KBD" = 1 ] && [ ! -L "${'$'}CFG_DIR/hid.usb0" ]; then
              f="${'$'}GADGET/functions/hid.usb0"
              if ! (mkdir -p "${'$'}f" && echo 1 > "${'$'}f/protocol" && echo 1 > "${'$'}f/subclass" && echo 8 > "${'$'}f/report_length" && printf '%s' '$HID_KBD_DESC_B64' | base64 -d > "${'$'}f/report_desc"); then
                echo "Error: Failed to configure hid.usb0 (is CONFIG_USB_CONFIGFS_F_HID=y?)."
                exit 1
              fi
            fi
            if [ "${'$'}MOUSE" = 1 ] && [ ! -L "${'$'}CFG_DIR/hid.usb1" ]; then
              f="${'$'}GADGET/functions/hid.usb1"
              if ! (mkdir -p "${'$'}f" && echo 2 > "${'$'}f/protocol" && echo 1 > "${'$'}f/subclass" && echo 4 > "${'$'}f/report_length" && printf '%s' '$HID_MOUSE_DESC_B64' | base64 -d > "${'$'}f/report_desc"); then
                echo "Error: Failed to configure hid.usb1 (is CONFIG_USB_CONFIGFS_F_HID=y?)."
                exit 1
              fi
            fi

            SUCCESS=0
            LAST_ERR=""
            for attempt in 1 2 3; do
              echo "" > "${'$'}GADGET/UDC" 2>/dev/null || true
              if [ "${'$'}KBD" = 1 ]; then
                [ -L "${'$'}CFG_DIR/hid.usb0" ] || ln -s "${'$'}GADGET/functions/hid.usb0" "${'$'}CFG_DIR/hid.usb0" 2>/dev/null || true
              else
                rm -f "${'$'}CFG_DIR/hid.usb0" 2>/dev/null || true
                rmdir "${'$'}GADGET/functions/hid.usb0" 2>/dev/null || true
              fi
              if [ "${'$'}MOUSE" = 1 ]; then
                [ -L "${'$'}CFG_DIR/hid.usb1" ] || ln -s "${'$'}GADGET/functions/hid.usb1" "${'$'}CFG_DIR/hid.usb1" 2>/dev/null || true
              else
                rm -f "${'$'}CFG_DIR/hid.usb1" 2>/dev/null || true
                rmdir "${'$'}GADGET/functions/hid.usb1" 2>/dev/null || true
              fi

              if [ "${'$'}KBD" = 0 ] && [ "${'$'}MOUSE" = 0 ] && [ "${'$'}STANDALONE" = 1 ]; then
                rmdir "${'$'}GADGET/configs/b.1/strings/0x409" 2>/dev/null || true
                rmdir "${'$'}GADGET/configs/b.1" 2>/dev/null || true
                rmdir "${'$'}GADGET/strings/0x409" 2>/dev/null || true
                rmdir "${'$'}GADGET" 2>/dev/null || true
                SUCCESS=1
                break
              fi

              BIND_OUT=$(echo "${'$'}UDC" > "${'$'}GADGET/UDC" 2>&1 || true)
              [ -n "${'$'}BIND_OUT" ] && LAST_ERR="${'$'}BIND_OUT"

              # Wait briefly for kdevtmpfs/ueventd and verify using each function's real dev major:minor.
              for poll in 1 2 3 4 5 6 7 8 9 10 11 12; do
                ok=1
                [ "$(cat "${'$'}GADGET/UDC" 2>/dev/null)" != "${'$'}UDC" ] && ok=0
                if [ "${'$'}KBD" = 1 ]; then
                  [ -L "${'$'}CFG_DIR/hid.usb0" ] || ok=0
                  kd=$(cat "${'$'}GADGET/functions/hid.usb0/dev" 2>/dev/null || true)
                  km="${'$'}{kd#*:}"
                  [ -n "${'$'}km" ] && [ -e "/dev/hidg${'$'}km" ] || ok=0
                else
                  [ -L "${'$'}CFG_DIR/hid.usb0" ] && ok=0
                fi
                if [ "${'$'}MOUSE" = 1 ]; then
                  [ -L "${'$'}CFG_DIR/hid.usb1" ] || ok=0
                  md=$(cat "${'$'}GADGET/functions/hid.usb1/dev" 2>/dev/null || true)
                  mm="${'$'}{md#*:}"
                  [ -n "${'$'}mm" ] && [ -e "/dev/hidg${'$'}mm" ] || ok=0
                else
                  [ -L "${'$'}CFG_DIR/hid.usb1" ] && ok=0
                fi
                if [ "${'$'}KBD" = 0 ] && [ "${'$'}MOUSE" = 0 ]; then
                  [ -e /dev/hidg0 ] || [ -e /dev/hidg1 ] && ok=0
                fi
                if [ "${'$'}ok" = 1 ]; then
                  SUCCESS=1
                  break
                fi
                sleep 0.1
              done
              [ "${'$'}SUCCESS" = 1 ] && break
              sleep 0.15
            done

            if [ "${'$'}SUCCESS" != 1 ]; then
              echo "Error: Failed to apply HID state (kbd=${'$'}KBD mouse=${'$'}MOUSE) on ${'$'}GADGET (UDC=$(cat "${'$'}GADGET/UDC" 2>/dev/null))."
              [ -n "${'$'}LAST_ERR" ] && echo "Detail: ${'$'}LAST_ERR"
              echo "Active links: $(ls "${'$'}CFG_DIR" 2>/dev/null | tr '\n' ' ')"
              echo "hidg nodes: $(ls /dev/hidg* 2>/dev/null | tr '\n' ' ')"
              exit 1
            fi
            echo "Applied HID (kbd=${'$'}KBD mouse=${'$'}MOUSE) on ${'$'}GADGET (UDC=${'$'}UDC)."
            )
        """.trimIndent()
        return RootShell.exec(script)
    }

    suspend fun enable(keyboard: Boolean, mouse: Boolean): CmdResult {
        if (!keyboard && !mouse) {
            return CmdResult(1, listOf("Select at least keyboard or mouse."), false)
        }
        return setEnabled(keyboard, mouse)
    }

    suspend fun disable(): CmdResult = setEnabled(keyboard = false, mouse = false)
}
