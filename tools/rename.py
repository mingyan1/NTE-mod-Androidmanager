#!/usr/bin/env python3
"""把模板的包名 / 应用名换成自己的。

用法:
    python3 tools/rename.py com.yourname.yourapp "你的应用名"

做的事:
  1. 移动 app/src/{main,test,androidTest}/java 下的包目录
  2. 替换所有 Kotlin 文件里的 package / import
  3. 改 app/build.gradle.kts 的 namespace、applicationId、APK 文件名前缀
  4. 改 settings.gradle.kts 的 rootProject.name
  5. 改 strings.xml 的 app_name
  6. 改 docs 里出现的旧包名

可以重复运行: 第二次用新包名当旧包名即可（脚本会从当前状态推断）。
"""

import os
import re
import shutil
import sys

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))

PKG_RE = re.compile(r"^[a-z][a-z0-9_]*(\.[a-z][a-z0-9_]*)+$")


def read(path):
    with open(path, encoding="utf-8") as f:
        return f.read()


def write(path, text):
    with open(path, "w", encoding="utf-8") as f:
        f.write(text)


def detect_current():
    """从 app/build.gradle.kts 里读出当前包名和项目名。"""
    gradle = read(os.path.join(ROOT, "app", "build.gradle.kts"))
    pkg = re.search(r'namespace\s*=\s*"([^"]+)"', gradle).group(1)

    settings = read(os.path.join(ROOT, "settings.gradle.kts"))
    name = re.search(r'rootProject\.name\s*=\s*"([^"]+)"', settings).group(1)

    strings = read(os.path.join(ROOT, "app", "src", "main", "res", "values", "strings.xml"))
    label = re.search(r'<string name="app_name"[^>]*>([^<]*)</string>', strings).group(1)
    return pkg, name, label


def move_package_dirs(old_pkg, new_pkg):
    old_rel = old_pkg.replace(".", os.sep)
    new_rel = new_pkg.replace(".", os.sep)
    moved = []
    for base in ("main", "test", "androidTest"):
        java_root = os.path.join(ROOT, "app", "src", base, "java")
        old_dir = os.path.join(java_root, old_rel)
        new_dir = os.path.join(java_root, new_rel)
        if not os.path.isdir(old_dir):
            continue
        if os.path.abspath(old_dir) == os.path.abspath(new_dir):
            continue
        if os.path.exists(new_dir):
            sys.exit(f"目标目录已存在，先手动处理: {new_dir}")
        os.makedirs(os.path.dirname(new_dir), exist_ok=True)
        shutil.move(old_dir, new_dir)
        moved.append((base, old_dir, new_dir))
        parent = os.path.dirname(old_dir)
        while os.path.abspath(parent) != os.path.abspath(java_root) and os.path.isdir(parent):
            if os.listdir(parent):
                break
            os.rmdir(parent)
            parent = os.path.dirname(parent)
    return moved


def replace_in_file(path, pairs):
    text = read(path)
    for old, new in pairs:
        text = text.replace(old, new)
    if text != read(path):
        write(path, text)
        return True
    return False


def main():
    if len(sys.argv) != 3:
        sys.exit(__doc__)
    new_pkg, new_label = sys.argv[1].strip(), sys.argv[2].strip()

    if not PKG_RE.match(new_pkg):
        sys.exit(f"包名不合法: {new_pkg}（要求小写字母开头，至少两段，如 com.foo.bar）")
    if "com.example" in new_pkg:
        print("提示: 包名里还有 com.example，发布前建议换成自己的域名。\n")

    old_pkg, old_name, old_label = detect_current()
    new_name = re.sub(r"[^A-Za-z0-9_]", "", new_label) or "MyApp"

    print(f"包名: {old_pkg} -> {new_pkg}")
    print(f"项目名: {old_name} -> {new_name}")
    print(f"应用名: {old_label} -> {new_label}\n")

    for base, old_dir, new_dir in move_package_dirs(old_pkg, new_pkg):
        print(f"  移动 {base}: {os.path.relpath(old_dir, ROOT)} -> {os.path.relpath(new_dir, ROOT)}")

    pkg_pairs = [
        (old_pkg, new_pkg),
        (old_pkg.replace(".", "/"), new_pkg.replace(".", "/")),
    ]
    changed = 0
    for dirpath, dirnames, filenames in os.walk(ROOT):
        dirnames[:] = [d for d in dirnames if d not in (".git", "build", ".gradle", ".idea", ".kotlin")]
        for fn in filenames:
            if not fn.endswith((".kt", ".kts", ".md", ".xml", ".pro", ".toml")):
                continue
            if replace_in_file(os.path.join(dirpath, fn), pkg_pairs):
                changed += 1
    print(f"  包名替换: {changed} 个文件")

    replace_in_file(
        os.path.join(ROOT, "settings.gradle.kts"),
        [(f'rootProject.name = "{old_name}"', f'rootProject.name = "{new_name}"')],
    )
    replace_in_file(
        os.path.join(ROOT, "app", "build.gradle.kts"),
        [(f'"{old_name}_v${{managerVersionName}}', f'"{new_name}_v${{managerVersionName}}')],
    )

    strings = os.path.join(ROOT, "app", "src", "main", "res", "values", "strings.xml")
    write(
        strings,
        re.sub(r'(<string name="app_name"[^>]*>)[^<]*(</string>)',
               lambda m: m.group(1) + new_label + m.group(2), read(strings)),
    )

    print("\n完成。检查:")
    print("  ./gradlew :app:assembleDebug")


if __name__ == "__main__":
    main()
