package io.github.ayankarmakar913.hyperion.data

import io.github.ayankarmakar913.hyperion.root.CmdResult
import io.github.ayankarmakar913.hyperion.root.RootShell
import io.github.ayankarmakar913.hyperion.root.RootShell.shQuote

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
            if [ -n "${'$'}gadget" ]; then
              bound=$(cat "${'$'}gadget/UDC" 2>/dev/null || true)
              if [ -d "${'$'}gadget/functions" ]; then
                funcs=$(ls "${'$'}gadget/functions" 2>/dev/null | sort | tr '\n' ',')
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
        )
    }

    suspend fun enable(keyboard: Boolean, mouse: Boolean): CmdResult {
        if (!keyboard && !mouse) {
            return CmdResult(1, listOf("Select at least keyboard or mouse."), false)
        }
        val kbdBlock = if (keyboard) {
            """
            fdir="${'$'}GADGET/functions/hid.usb0"
            mkdir -p "${'$'}fdir"
            echo 1 > "${'$'}fdir/protocol"
            echo 1 > "${'$'}fdir/subclass"
            echo 8 > "${'$'}fdir/report_length"
            printf '%s' '$HID_KBD_DESC_B64' | base64 -d > "${'$'}fdir/report_desc"
            [ -e "${'$'}CFG_DIR/hid.usb0" ] || [ -L "${'$'}CFG_DIR/hid.usb0" ] || ln -s "${'$'}fdir" "${'$'}CFG_DIR/hid.usb0"
            """.trimIndent()
        } else {
            ""
        }
        val mouseBlock = if (mouse) {
            """
            fdir="${'$'}GADGET/functions/hid.usb1"
            mkdir -p "${'$'}fdir"
            echo 2 > "${'$'}fdir/protocol"
            echo 1 > "${'$'}fdir/subclass"
            echo 4 > "${'$'}fdir/report_length"
            printf '%s' '$HID_MOUSE_DESC_B64' | base64 -d > "${'$'}fdir/report_desc"
            [ -e "${'$'}CFG_DIR/hid.usb1" ] || [ -L "${'$'}CFG_DIR/hid.usb1" ] || ln -s "${'$'}fdir" "${'$'}CFG_DIR/hid.usb1"
            """.trimIndent()
        } else {
            ""
        }
        val script = """
            (
            set -e
            if [ ! -d "$GADGET_ROOT" ]; then
              echo "Error: $GADGET_ROOT does not exist. Ensure configfs and CONFIG_USB_CONFIGFS_F_HID=y."
              exit 1
            fi
            UDC=$(ls /sys/class/udc 2>/dev/null | sort | head -n 1)
            if [ -z "${'$'}UDC" ]; then
              echo "Error: No USB Device Controller found under /sys/class/udc."
              exit 1
            fi
            if [ -d "$GADGET_ROOT/$STANDALONE_NAME" ]; then
              GADGET="$GADGET_ROOT/$STANDALONE_NAME"
            elif [ -d "$GADGET_ROOT/g1" ]; then
              GADGET="$GADGET_ROOT/g1"
            else
              GADGET=$(ls -d "$GADGET_ROOT"/* 2>/dev/null | sort | head -n 1)
            fi
            if [ -z "${'$'}GADGET" ]; then
              GADGET="$GADGET_ROOT/$STANDALONE_NAME"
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
            PREV_UDC=$(cat "${'$'}GADGET/UDC" 2>/dev/null || true)
            if [ -n "${'$'}PREV_UDC" ]; then
              echo "" > "${'$'}GADGET/UDC" || true
            fi
            $kbdBlock
            $mouseBlock
            echo "${'$'}UDC" > "${'$'}GADGET/UDC"
            echo "Enabled HID on ${'$'}GADGET (UDC=${'$'}UDC)."
            )
        """.trimIndent()
        return RootShell.exec(script)
    }

    suspend fun disable(): CmdResult {
        val status = getStatus()
        if (status.activeGadget.isBlank()) {
            return CmdResult(0, listOf("No active USB gadget found."), true)
        }
        val g = shQuote(status.activeGadget)
        val cleanupStandalone = if (status.isStandalone) {
            """
            rmdir "${'$'}GADGET/configs/b.1/strings/0x409" 2>/dev/null || true
            rmdir "${'$'}GADGET/configs/b.1" 2>/dev/null || true
            rmdir "${'$'}GADGET/strings/0x409" 2>/dev/null || true
            rmdir "${'$'}GADGET" 2>/dev/null || true
            """.trimIndent()
        } else {
            """
            RESTORE="${'$'}PREV_UDC"
            [ -n "${'$'}RESTORE" ] || RESTORE=$(ls /sys/class/udc 2>/dev/null | sort | head -n 1)
            [ -n "${'$'}RESTORE" ] && echo "${'$'}RESTORE" > "${'$'}GADGET/UDC" || true
            """.trimIndent()
        }
        val script = """
            GADGET=$g
            PREV_UDC=$(cat "${'$'}GADGET/UDC" 2>/dev/null || true)
            [ -n "${'$'}PREV_UDC" ] && echo "" > "${'$'}GADGET/UDC" || true
            for cdir in "${'$'}GADGET/configs"/*; do
              [ -d "${'$'}cdir" ] || continue
              rm -f "${'$'}cdir/hid.usb0" "${'$'}cdir/hid.usb1" 2>/dev/null || true
            done
            rmdir "${'$'}GADGET/functions/hid.usb0" 2>/dev/null || true
            rmdir "${'$'}GADGET/functions/hid.usb1" 2>/dev/null || true
            $cleanupStandalone
            echo "Disabled Hyperion HID functions on ${'$'}GADGET."
        """.trimIndent()
        return RootShell.exec(script)
    }
}
