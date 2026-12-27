import re, subprocess, time
def adb(*a): return subprocess.run(["adb", *a], capture_output=True).stdout
def find(word, click=True):
    for _ in range(6):
        adb("shell", "uiautomator", "dump", "/sdcard/u.xml"); x = adb("exec-out", "cat", "/sdcard/u.xml").decode(errors="replace")
        for n in re.findall(r"<node[^>]*>", x):
            if f'text="{word}"' in n or f'content-desc="{word}"' in n:
                if not click: return
                a, b, c, d = map(int, re.search(r'bounds="\[(\d+),(\d+)\]\[(\d+),(\d+)\]"', n).groups())
                adb("shell", "input", "tap", str((a + c) // 2), str((b + d) // 2)); time.sleep(3); return
        adb("shell", "input", "swipe", "500", "1500", "500", "700"); time.sleep(1)
    raise SystemExit("not on the screen: " + word)
def shot(n): open(n + ".png", "wb").write(adb("exec-out", "screencap", "-p"))
find("Settings"); shot("2-settings"); find("Unlimited snippets"); shot("3-unlock"); find("Unlock")
# Check that a pairing was issued without publishing its code in pictures or logs.
find("Continue on slashtype.co", click=False)
