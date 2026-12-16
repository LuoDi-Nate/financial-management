"""Check the published handbook, its repository copy and the page inventory together."""
from html.parser import HTMLParser
from pathlib import Path
import re

ROOT = Path(__file__).resolve().parents[1]
RES = ROOT / "src/main/resources"
TPL = RES / "templates"


class Handbook(HTMLParser):
    def __init__(self):
        super().__init__()
        self.links = []
        self.chapters = {}
        self.current = None
        self.field = None

    def handle_starttag(self, tag, attrs):
        a = dict(attrs)
        if tag == "a" and a.get("class") == "toc-card":
            self.links.append(a["href"].removeprefix("#"))
        if tag == "section" and "chapter" in a.get("class", "").split():
            key = a["id"]
            assert key not in self.chapters, key
            self.current = {"h2": [], "li": [], "img": [], "goto": []}
            self.chapters[key] = self.current
        if self.current is None:
            return
        if tag in ("h2", "li"):
            self.field = tag
            self.current[tag].append("")
        if tag == "figure":
            self.field = None
        if tag == "img":
            assert a["alt"].strip() and a["loading"] == "lazy"
            src = a["th:src"].removeprefix("@{/").removesuffix("}")
            assert src.startswith("img/manual/guide/") and (RES / "static" / src).is_file(), src
            self.current["img"].append(src)
        if a.get("class") == "goto":
            self.current["goto"].append(a["th:href"].split("}")[0].removeprefix("@{"))

    def handle_data(self, data):
        if self.field:
            self.current[self.field][-1] += data

    def handle_endtag(self, tag):
        if tag == self.field:
            self.field = None
        if tag == "section":
            self.current = None


guide = Handbook()
guide.feed((TPL / "help/how-to-use.html").read_text())
guide.close()
assert guide.links == list(guide.chapters), "目录与正文不一致"
for prefix, count in (("ch", 5), ("a", 6), ("b", 9), ("c", 4), ("d", 3)):
    for n in range(1, count + 1):
        assert prefix + str(n) in guide.chapters, "旧书签失效"

md = (ROOT / "docs/how-to-use.md").read_text()
blocks = re.split(r'^<a id="([a-z0-9]+)"></a>$', md, flags=re.M)
assert blocks[1::2] == guide.links, "仓库手册与站内目录不同步"
for key, section in zip(blocks[1::2], blocks[2::2]):
    chapter = guide.chapters[key]
    assert chapter["h2"] == re.findall(r"^### (.+)$", section, re.M), key
    steps = re.findall(r"^\d+\. (.+)$", section.replace("**", ""), re.M)
    assert len(steps) >= 3 and steps == [s.strip() for s in chapter["li"]], key
    images = re.findall(r"!\[.*?\]\(\.\./src/main/resources/static/(.*?)\)", section)
    assert images and images == chapter["img"], key
    assert chapter["goto"] and "`" + chapter["goto"][0] in section, key

coverage = (ROOT / "docs/manual-coverage.md").read_text()
pages = {str(p.relative_to(TPL)) for p in TPL.rglob("*.html")
         if not p.name.startswith("_") and "fragments" not in p.parts}
listed = re.findall(r"^\| `([\w/-]+\.html)`", coverage, re.M)
assert len(set(listed)) == len(listed)
assert pages == set(listed), pages.symmetric_difference(listed)
for line in coverage.splitlines():
    if line.startswith("| `") and "退役" not in line:
        assert re.search(r"how-to-use\.md#([a-z0-9]+)", line)[1] in guide.chapters, line
for path in re.findall(r"href:'(/[^']+)'", (TPL / "admin/_sidebar.html").read_text()):
    assert f"`{path}`" in coverage or f"`{path}、" in coverage, path
for file in ("how-to-use.md", "manual-coverage.md", "how-to-record.md"):
    for key in re.findall(r"\]\((?:how-to-use\.md)?#([a-z0-9]+)\)", (ROOT / "docs" / file).read_text()):
        assert key in guide.chapters, (file, key)
print(f"PASS #45 · {len(pages)} 个模板，{len(guide.chapters)} 个图文章节，目录、步骤、配图和书签一致")
