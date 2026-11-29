#!/usr/bin/env bash
# 示例改前/改后对照：同一组测试先在基线（BASE_REF，默认 baseline-dcaa93b3）运行，再在当前示例分支运行。
# 用法：SDC/compare.sh <示例编号>        例：SDC/compare.sh E3-01
# 参数取自 SDC/<实验>/outputs/<编号>/compare.env：
#   MODULE=mall-portal              被测 Maven 模块
#   TESTS=SDCE301Test               离线/内存库测试类，逗号分隔
#   EXPECT_BASE=fail                改前预期：fail（仅断言失败且 Errors=0）| pass | absent（编译缺失）
#   BASE_REF=baseline-dcaa93b3      可选：改前基线提交/分支（如 E7 用 exp/E7，H2 切片可用 exp/E2 或 exp/E4）
#   HEAD_ONLY_TESTS=                可选：仅改后运行的测试类（如新增接缝装配测试）
#   DB_TESTS=                       可选：需 13306 MySQL / 27018 Mongo 的外部中间件测试；REQUIRE_DB=1 或本机端口可达时自动并入
#   MVN_EXTRA_PROPS=                可选：附加 Maven 属性
set -uo pipefail
ID=$1
DIR=SDC/${ID%%-*}/outputs/$ID
ROOT=$(git rev-parse --show-toplevel)
source "$ROOT/$DIR/compare.env"

BASE_REF=${BASE_REF:-baseline-dcaa93b3}
HEAD_ONLY_TESTS=${HEAD_ONLY_TESTS:-}
DB_TESTS=${DB_TESTS:-}
MVN_EXTRA_PROPS=${MVN_EXTRA_PROPS:-}

resolve_ref() {
  for cand in "$1" "origin/$1" "refs/heads/$1" "refs/tags/$1"; do
    if git -C "$ROOT" rev-parse --verify -q "$cand^{commit}" >/dev/null 2>&1; then
      echo "$cand"
      return 0
    fi
  done
  return 1
}

BASE=$(resolve_ref "$BASE_REF") || { echo "无法解析 BASE_REF=$BASE_REF" >&2; exit 2; }
HEAD_SHA=$(git -C "$ROOT" log -1 --format=%h -- . ':!SDC/*/outputs/*' ':!SDC/*/evaluation/*' ':!SDC/compare.sh' ':!.github/*' ':!SDC/CONTEXT.md' ':!SDC/*/说明.md')
[ -n "$HEAD_SHA" ] || HEAD_SHA=$(git -C "$ROOT" rev-parse --short HEAD)

AGENT_JAR=""
if [ -d "$HOME/.m2/repository/net/bytebuddy/byte-buddy-agent" ]; then
  AGENT_JAR=$(find "$HOME/.m2/repository/net/bytebuddy/byte-buddy-agent" -name "byte-buddy-agent-*.jar" ! -name "*-sources.jar" ! -name "*-javadoc.jar" 2>/dev/null | sort -V | tail -1)
fi

DB_UP=0
if [ "${REQUIRE_DB:-0}" = "1" ]; then
  DB_UP=1
elif [ -n "$DB_TESTS" ]; then
  DB_UP=$(python3 -c '
import socket
up = False
for p in (13306, 27018):
    s = socket.socket(); s.settimeout(0.4)
    if s.connect_ex(("127.0.0.1", p)) == 0:
        up = True
    s.close()
print("1" if up else "0")
')
fi

ACTIVE_BASE_TESTS="$TESTS"
DEFERRED_DB=""
if [ -n "$DB_TESTS" ]; then
  if [ "$DB_UP" = "1" ]; then
    ACTIVE_BASE_TESTS="${ACTIVE_BASE_TESTS:+${ACTIVE_BASE_TESTS},}${DB_TESTS}"
  else
    DEFERRED_DB="$DB_TESTS"
  fi
fi

ACTIVE_HEAD_TESTS="$ACTIVE_BASE_TESTS"
if [ -n "$HEAD_ONLY_TESTS" ]; then
  ACTIVE_HEAD_TESTS="${ACTIVE_HEAD_TESTS:+${ACTIVE_HEAD_TESTS},}${HEAD_ONLY_TESTS}"
fi

TMP=$(mktemp -d)
WT_PARENT=$(mktemp -d)
WT="$WT_PARENT/base"
cleanup() {
  git -C "$ROOT" worktree remove --force "$WT" >/dev/null 2>&1 || true
  rm -rf "$TMP" "$WT_PARENT"
}
trap cleanup EXIT

mvn_test() {
  local tlist=$1
  local args=(-B)
  if [ -n "${MVN_OFFLINE--o}" ]; then args+=("${MVN_OFFLINE--o}"); fi
  args+=(-pl "$MODULE" -am -DskipTests=false "-Dtest=$tlist" -Dsurefire.failIfNoSpecifiedTests=false)
  if [ -n "$AGENT_JAR" ]; then args+=("-DargLine=-javaagent:$AGENT_JAR"); fi
  if [ -n "$MVN_EXTRA_PROPS" ]; then
    for prop in $MVN_EXTRA_PROPS; do args+=("$prop"); done
  fi
  args+=(test)
  mvn "${args[@]}"
}

git -C "$ROOT" worktree add -q --detach "$WT" "$BASE"
# 仅把本示例相对 BASE_REF 新增或修改的测试带入改前基线（排除 HEAD_ONLY_TESTS 与未开启的 DB_TESTS）
git -C "$ROOT" diff --name-only "$BASE" HEAD -- '*/src/test/*' | while read -r f; do
  [ -f "$ROOT/$f" ] || continue
  cls=$(basename "$f" .java)
  case ",$HEAD_ONLY_TESTS," in *",$cls,"*) continue ;; esac
  if [ "$DB_UP" != "1" ] && [ -n "$DB_TESTS" ]; then
    case ",$DB_TESTS," in *",$cls,"*) continue ;; esac
  fi
  mkdir -p "$WT/$(dirname "$f")" && cp "$ROOT/$f" "$WT/$f"
done
if [ -d "$ROOT/SDC/environment" ]; then
  mkdir -p "$WT/SDC" && rm -rf "$WT/SDC/environment" && cp -R "$ROOT/SDC/environment" "$WT/SDC/"
fi
# E7 evaluation json fixtures if added under SDC/E7/evaluation
if [ -d "$ROOT/SDC/E7/evaluation" ]; then
  mkdir -p "$WT/SDC/E7" && rm -rf "$WT/SDC/E7/evaluation" && cp -R "$ROOT/SDC/E7/evaluation" "$WT/SDC/E7/"
fi

(cd "$WT" && mvn_test "$ACTIVE_BASE_TESTS" >"$TMP/base.log" 2>&1); BASE_EXIT=$?
(cd "$ROOT" && mvn_test "$ACTIVE_HEAD_TESTS" >"$TMP/head.log" 2>&1); HEAD_EXIT=$?

analyze() {
  python3 - "$1" "$2" <<'PY'
import re, sys
raw = open(sys.argv[1], encoding="utf-8", errors="replace").read()
rc = int(sys.argv[2])
# Parse per-class result lines: "Tests run: X, Failures: Y, Errors: Z, Skipped: W, Time elapsed: ... -- in ..."
class_lines = re.findall(r"Tests run:\s*(\d+),\s*Failures:\s*(\d+),\s*Errors:\s*(\d+),\s*Skipped:\s*(\d+)[^\n]*-- in ", raw)
if class_lines:
    runs = sum(int(x[0]) for x in class_lines)
    fails = sum(int(x[1]) for x in class_lines)
    errs = sum(int(x[2]) for x in class_lines)
    skips = sum(int(x[3]) for x in class_lines)
else:
    # Fallback to non-"-- in" summary lines inside Results:
    sum_lines = [m for m in re.finditer(r"Tests run:\s*(\d+),\s*Failures:\s*(\d+),\s*Errors:\s*(\d+),\s*Skipped:\s*(\d+)(?![^\n]*-- in )", raw)]
    runs = sum(int(m.group(1)) for m in sum_lines)
    fails = sum(int(m.group(2)) for m in sum_lines)
    errs = sum(int(m.group(3)) for m in sum_lines)
    skips = sum(int(m.group(4)) for m in sum_lines)

if skips > 0:
    status = "skipped"
elif errs > 0:
    status = "error"
elif fails > 0:
    status = "fail"
elif "COMPILATION ERROR" in raw:
    status = "absent"
elif rc == 0 and runs > 0:
    status = "pass"
else:
    status = "error"

summary = f"[INFO] Tests run: {runs}, Failures: {fails}, Errors: {errs}, Skipped: {skips}"
print(f"{status}\t{summary}")
PY
}

B_RES=$(analyze "$TMP/base.log" "$BASE_EXIT")
B=${B_RES%%$'\t'*}
B_SUM=${B_RES#*$'\t'}
H_RES=$(analyze "$TMP/head.log" "$HEAD_EXIT")
H=${H_RES%%$'\t'*}
H_SUM=${H_RES#*$'\t'}

details() { grep -E '^\[ERROR\] +[A-Za-z0-9_.]+:[0-9]+|^\[ERROR\] /.*\.java:\[' "$1" | head -20; }
[ "$B" = "$EXPECT_BASE" ] && [ "$H" = pass ] && VERDICT=符合 || VERDICT=不符合

mkdir -p "$ROOT/$DIR/evidence"
{
  echo "示例：${ID}  模块：${MODULE}  基线：${BASE_REF}  测试：${ACTIVE_BASE_TESTS}${HEAD_ONLY_TESTS:+  仅改后：${HEAD_ONLY_TESTS}}"
  if [ -n "$DEFERRED_DB" ]; then
    echo "外部库用例（本地未连 13306/27018，已留待 CI REQUIRE_DB=1 强制运行）：${DEFERRED_DB}"
  fi
  echo "改前 ${BASE_REF}：${B}（预期 ${EXPECT_BASE}）  ${B_SUM}"
  details "$TMP/base.log"
  echo "改后 ${HEAD_SHA}：${H}（预期 pass）  ${H_SUM}"
  details "$TMP/head.log"
  echo "结论：${VERDICT}"
} | tee "$ROOT/$DIR/evidence/compare.txt"
[ "$VERDICT" = 符合 ]
