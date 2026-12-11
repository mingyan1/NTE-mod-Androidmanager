#!/usr/bin/env python3
"""发布一个 GitHub Release：推送代码和标签、建 Release、上传 APK。

用法：
    python3 tools/publish.py --notes notes.md

token 从 /root/.config/gh_token 读（600 权限），没有就报错退出。
版本号取自 build.gradle.kts 的 managerVersionName / managerVersionCode。
"""

import argparse
import json
import os
import re
import subprocess
import sys
import urllib.request

REPO = "mingyan1/NTE-mod-Androidmanager"
TOKEN_PATH = "/root/.config/gh_token"
ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))


def token() -> str:
    try:
        with open(TOKEN_PATH) as f:
            return f.read().strip()
    except FileNotFoundError:
        sys.exit(f"缺少 token：{TOKEN_PATH} 不存在，需要重新走一次设备授权")


def api(path: str, data=None, method=None, base="https://api.github.com"):
    body = json.dumps(data).encode() if data is not None else None
    req = urllib.request.Request(
        f"{base}{path}",
        data=body,
        method=method or ("POST" if body else "GET"),
        headers={
            "Authorization": f"Bearer {token()}",
            "Accept": "application/vnd.github+json",
            "Content-Type": "application/json",
        },
    )
    return json.loads(urllib.request.urlopen(req, timeout=120).read().decode())


def version() -> tuple[str, int]:
    with open(os.path.join(ROOT, "build.gradle.kts")) as f:
        text = f.read()
    name = re.search(r'managerVersionName"\] = "([^"]+)"', text).group(1)
    code = re.search(r'managerVersionCode"\] = (\d+)', text).group(1)
    return name, int(code)


def git(*args: str) -> None:
    env = dict(os.environ, GH_TOKEN=token())
    subprocess.run(
        ["git", "-c", "credential.helper=!f() { echo username=x-access-token; "
         'echo "password=$GH_TOKEN"; }; f', *args],
        cwd=ROOT, env=env, check=True,
    )


def main() -> None:
    parser = argparse.ArgumentParser()
    parser.add_argument("--notes", required=True, help="Release 正文的 markdown 文件")
    parser.add_argument("--draft", action="store_true")
    args = parser.parse_args()

    name, code = version()
    tag = f"v{name}"
    apk = os.path.join(ROOT, "app/build/outputs/apk/release", f"NTE_v{name}_{code}-release.apk")
    if not os.path.exists(apk):
        sys.exit(f"找不到安装包：{apk}（先跑 assembleRelease）")

    with open(args.notes, encoding="utf-8") as f:
        body = f.read()

    print(f"推送 {tag} …")
    git("push", "origin", "HEAD:refs/heads/main")
    git("push", "origin", f"refs/tags/{tag}")

    print("创建 Release …")
    release = api(
        f"/repos/{REPO}/releases",
        {"tag_name": tag, "name": f"异环模组管理器 {tag}", "body": body,
         "draft": args.draft, "prerelease": False},
    )

    print("上传 APK …")
    with open(apk, "rb") as f:
        data = f.read()
    req = urllib.request.Request(
        f"https://uploads.github.com/repos/{REPO}/releases/{release['id']}/assets"
        f"?name={os.path.basename(apk)}",
        data=data,
        method="POST",
        headers={
            "Authorization": f"Bearer {token()}",
            "Accept": "application/vnd.github+json",
            "Content-Type": "application/vnd.android.package-archive",
        },
    )
    asset = json.loads(urllib.request.urlopen(req, timeout=600).read().decode())
    print(f"完成：{release['html_url']}")
    print(f"附件：{asset['browser_download_url']}")


if __name__ == "__main__":
    main()
