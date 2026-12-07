#!/bin/sh
# 用 GITHUB_TOKEN 建空仓库 → 注册本机 SSH key → 首次推送
# 用法: GITHUB_TOKEN=xxx sh scripts/publish_to_github.sh [仓库名] [private|public]
set -eu

REPO="${1:-tomato-shell}"
VIS="${2:-private}"
: "${GITHUB_TOKEN:?需要 GITHUB_TOKEN 环境变量（classic PAT 勾选 repo + workflow）}"

API=https://api.github.com
AUTH="Authorization: Bearer $GITHUB_TOKEN"
ACCEPT="Accept: application/vnd.github+json"
PROJECT_DIR="$(cd "$(dirname "$0")/.." && pwd)"

say() { printf '\n==> %s\n' "$*"; }

say "读取账号信息"
LOGIN=$(curl -sS -H "$AUTH" -H "$ACCEPT" "$API/user" | jq -r '.login // empty')
[ -n "$LOGIN" ] || { echo "token 无效或没有 user 权限"; exit 1; }
echo "账号: $LOGIN"

say "创建仓库 $LOGIN/$REPO ($VIS)"
CODE=$(curl -sS -o /tmp/repo_create.json -w '%{http_code}' \
  -H "$AUTH" -H "$ACCEPT" -X POST "$API/user/repos" \
  -d "$(jq -n --arg n "$REPO" --arg d "番茄壳 · Material 3 Expressive 番茄小说客户端" \
        --argjson p "$( [ "$VIS" = "private" ] && echo true || echo false )" \
        '{name:$n, description:$d, private:$p, auto_init:false, has_issues:true}')")
case "$CODE" in
  201) echo "已创建";;
  422) echo "仓库已存在，继续使用";;
  *) echo "创建失败 HTTP $CODE"; cat /tmp/repo_create.json; exit 1;;
esac

say "注册 SSH 公钥"
PUB=$(cat "$HOME/.ssh/id_ed25519.pub")
CODE=$(curl -sS -o /tmp/key_create.json -w '%{http_code}' \
  -H "$AUTH" -H "$ACCEPT" -X POST "$API/user/keys" \
  -d "$(jq -n --arg k "$PUB" '{title:"minis-tomato-shell", key:$k, read_only:false}')")
case "$CODE" in
  201) echo "公钥已添加";;
  422) echo "公钥已存在";;
  *) echo "添加公钥失败 HTTP $CODE"; cat /tmp/key_create.json;;
esac

say "配置 remote 并推送"
cd "$PROJECT_DIR"
git remote remove origin 2>/dev/null || true
git remote add origin "git@github.com:$LOGIN/$REPO.git"

ok=0
for i in 1 2 3 4 5; do
  if git push -u origin main; then ok=1; break; fi
  echo "推送失败，等待公钥生效后重试 ($i/5)"; sleep 4
done
[ "$ok" = "1" ] || { echo "推送失败：确认仓库名/权限后重试"; exit 1; }

echo
echo "完成: https://github.com/$LOGIN/$REPO"
echo "Actions: https://github.com/$LOGIN/$REPO/actions"
