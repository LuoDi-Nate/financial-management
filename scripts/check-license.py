"""Check the license shipped to users, optionally including a packaged Spring Boot JAR."""
import argparse
import hashlib
from pathlib import Path
from xml.etree import ElementTree
from zipfile import ZipFile

ROOT = Path(__file__).resolve().parents[1]
ID = "LicenseRef-MITNC-1.0"
FILES = ("LICENSE", "NOTICE", "LICENSES/Apache-2.0.txt")


def check(ok, message):
    if not ok:
        raise SystemExit(message)


def require(path, *terms):
    text = (ROOT / path).read_text(encoding="utf-8")
    for term in terms:
        check(term in text, f"{path} missing {term}")
    return text


def check_sources():
    # LuoDi-Nate/mitnc@c60939f0 with the project's copyright line.
    for path, digest in {
        "LICENSE": "3fb5cb7f3db60a8711fd38fabc157420a908fd7b81cea27e9c873180dab10322",
        "LICENSES/Apache-2.0.txt": "e7ec041aeb37a41f8eda00757e7d49c9593ecad633b174512a24f4bc1a5613d6",
    }.items():
        content = (ROOT / path).read_text(encoding="utf-8").encode()
        check(hashlib.sha256(content).hexdigest() == digest, f"Unexpected license text in {path}")
    require("NOTICE", ID, "v1.36.0", "Apache-2.0", "v1.36.1", "v1.45.11",
            "AGPL-3.0-only", "v1.45.12", "Huanyu", "f1eabc4", "freeman-m", "29dbf69c")
    readme = require("README.md", "License-MITNC--1.0", ID, "](LICENSE)", "](NOTICE)")
    check("License-AGPL" not in readme, "Outdated README badge")
    require("CONTRIBUTING.md", "贡献者授权", "按 MITNC-1.0", "under MITNC-1.0")
    landing = require("src/main/resources/templates/landing.html", "MITNC-1.0", "/blob/master/LICENSE")
    check("AGPL" not in landing, "Outdated landing page license")

    pom = ElementTree.parse(ROOT / "pom.xml")
    check("MITNC-1.0" in pom.findtext("{*}licenses/{*}license/{*}name", ""), "Wrong POM license")
    includes = pom.findall("{*}build/{*}resources/{*}resource/{*}includes/{*}include")
    check(set(FILES) <= {node.text for node in includes}, "Missing Maven license resources")
    for path in ("Dockerfile", "docker/futu-opend/Dockerfile"):
        require(path, f'org.opencontainers.image.licenses="{ID}"',
                "COPY LICENSE NOTICE ./", "COPY LICENSES/Apache-2.0.txt ./LICENSES/")
    require(".github/workflows/docker-publish.yml", f"org.opencontainers.image.licenses={ID}")


def check_jar(path):
    with ZipFile(path) as jar:
        for name in FILES:
            check(jar.read("META-INF/" + name) == (ROOT / name).read_bytes(),
                  f"{name} differs in {path}")


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("jar", type=Path, nargs="?")
    args = parser.parse_args()
    check_sources()
    if args.jar:
        check_jar(args.jar)
    print("PASS", ID, args.jar or "source")
