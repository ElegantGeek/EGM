#!/usr/bin/env bash
# EGM（Elegant Geek MCP Server SDK）0.13.0 纯 SDK 验收脚本。
# 步骤：Rust build / test（计数基线）/ doc / fmt+clippy / package；
# Android AAR 与本地 maven（POM、校验和、metadata、AAR 公共类收敛、.so ELF/JNI 符号）；
# Android JVM 测试结果；纯 SDK 发布集与 SHA-256 校验单；文档 / 版本 / skill 双副本一致性。
# 用法：
#   scripts/verify.sh                 # 全量纯 SDK 验收（需先完成构建与 package-release.sh）
#   scripts/verify.sh --skip-android  # 仅 Rust 侧验收
# 退出码：全部硬性检查通过为 0；存在失败为 1。WARN（离线 .crate 发布期约束/外部 skill 副本缺失）不计入失败。
set -euo pipefail

export PATH="$HOME/.cargo/bin:$PATH"

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$ROOT"

SKIP_ANDROID=0
for arg in "$@"; do
  case "$arg" in
    --skip-android) SKIP_ANDROID=1 ;;
    *) echo "未知参数: $arg" >&2; exit 2 ;;
  esac
done

# ---------- 0.13.0 基线快照（2027-01-02：动态工具重构 + 0.12 review 遗留修复） ----------
VERSION="0.13.0"
SKILL_VERSION="$(sed -n 's/^  version: "\(.*\)"/\1/p' skills/egm/SKILL.md | head -1)"
[ -n "$SKILL_VERSION" ] || { echo "ERROR: 无法从 skills/egm/SKILL.md 读取 version" >&2; exit 2; }
BASE_AAR_SIZE=3824351
BASE_AAR_SHA="abc7eba34aac146cbab22d6f54dac9251c966461465713e8b85c7d3539cb51e5"
BASE_POM_SIZE=1088
BASE_POM_SHA="450fbdf75320d40ca060ced4b9ffac27391e18d990a7907da4ea587f6924406f"
BASE_SO_SIZE=12245696
BASE_SO_SHA="893f846843e3f118eae85717745e494aaab5f62a1a02cd8547d69f11721d0802"
BASE_TESTS_UNIT_MIN=134
BASE_DOCTEST_MIN=3
BASE_JVM_TESTS_MIN=75

PASS=0
FAIL=0
WARN=0

ok()   { echo "✅ PASS  $1"; PASS=$((PASS + 1)); }
bad()  { echo "❌ FAIL  $1"; FAIL=$((FAIL + 1)); }
warn() { echo "⚠️  WARN  $1"; WARN=$((WARN + 1)); }

run() {
  RC=0
  "$@" || RC=$?
}

dep_block() { # $1=artifactId $2=pom
  awk -v a="$1" '
    /<dependency>/ { buf=$0; inblk=1; next }
    inblk { buf=buf "\n" $0 }
    /<\/dependency>/ {
      if (inblk && buf ~ "<artifactId>" a "</artifactId>") print buf
      inblk=0; buf=""
    }
  ' "$2"
}

TMP_DIR="$(mktemp -d "${TMPDIR:-/tmp}/egm-verify-XXXXXX")"
trap 'rm -rf "$TMP_DIR"' EXIT

echo "=========================================================="
echo " EGM verify (pure SDK) — $(date '+%Y-%m-%d %H:%M:%S %Z')"
echo " root: $ROOT"
echo "=========================================================="

# ---------- 1. Rust 构建 ----------
echo
echo "== 1/9 cargo build --workspace --offline =="
run cargo build --workspace --offline
[ "$RC" -eq 0 ] && ok "cargo build --workspace --offline" || bad "cargo build --workspace --offline"
run cargo check -p egm-core --offline --no-default-features
[ "$RC" -eq 0 ] && ok "cargo check -p egm-core --no-default-features（纯核心 feature 边界）" || bad "cargo check -p egm-core --no-default-features"
run cargo check -p egm-host --offline --no-default-features
[ "$RC" -eq 0 ] && ok "cargo check -p egm-host --no-default-features（host 纯核心）" || bad "cargo check -p egm-host --no-default-features"

# ---------- 2. Rust 测试 ----------
echo
echo "== 2/9 cargo test --workspace --offline（解析 passed/failed/doctest） =="
TEST_LOG="$TMP_DIR/cargo-test.log"
RC=0
cargo test --workspace --offline >"$TEST_LOG" 2>&1 || RC=$?
cat "$TEST_LOG"
EVAL_OUT="$(python3 - "$TEST_LOG" <<'PYTEST'
import re, sys
text = open(sys.argv[1], encoding="utf-8", errors="replace").read()
unit = doc = fail = 0
in_doc = False
for line in text.splitlines():
    if re.match(r"^\s*Doc-tests", line):
        in_doc = True
        continue
    m = re.search(r"test result:\s+(\w+)\.\s+(\d+) passed;\s+(\d+) failed;", line)
    if m:
        passed, failed = int(m.group(2)), int(m.group(3))
        if in_doc:
            doc += passed
        else:
            unit += passed
        fail += failed
        in_doc = False
print(f"UNIT_PASSED={unit} DOCTEST_PASSED={doc} TEST_FAILED={fail}")
PYTEST
)"
eval "$EVAL_OUT"
echo "  解析：单测/集成 passed=$UNIT_PASSED，doctest passed=$DOCTEST_PASSED，failed=$TEST_FAILED"
[ "$RC" -eq 0 ] || bad "cargo test --workspace --offline 退出码非 0"
[ "$TEST_FAILED" -eq 0 ] || bad "cargo test 存在失败用例（failed=$TEST_FAILED）"
[ "$UNIT_PASSED" -ge "$BASE_TESTS_UNIT_MIN" ] || bad "单测 passed=$UNIT_PASSED < 基线 $BASE_TESTS_UNIT_MIN"
[ "$DOCTEST_PASSED" -ge "$BASE_DOCTEST_MIN" ] || bad "doctest passed=$DOCTEST_PASSED < 基线 $BASE_DOCTEST_MIN"
if [ "$RC" -eq 0 ] && [ "$TEST_FAILED" -eq 0 ] && [ "$UNIT_PASSED" -ge "$BASE_TESTS_UNIT_MIN" ] && [ "$DOCTEST_PASSED" -ge "$BASE_DOCTEST_MIN" ]; then
  ok "cargo test：单测/集成 $UNIT_PASSED ≥ $BASE_TESTS_UNIT_MIN，doctest $DOCTEST_PASSED ≥ $BASE_DOCTEST_MIN，failed=0"
fi

# ---------- 3. Rust 文档 ----------
echo
echo "== 3/9 cargo doc --workspace --no-deps --offline =="
run cargo doc --workspace --no-deps --offline
[ "$RC" -eq 0 ] && ok "cargo doc --workspace --no-deps --offline" || bad "cargo doc --workspace --no-deps --offline"

# ---------- 4. 格式与 lint ----------
echo
echo "== 4/9 cargo fmt --check / cargo clippy =="
run cargo fmt --all -- --check
[ "$RC" -eq 0 ] && ok "cargo fmt --all -- --check" || bad "cargo fmt --all -- --check"
CLIPPY_LOG="$TMP_DIR/clippy.log"
RC=0
cargo clippy --workspace --offline --all-targets >"$CLIPPY_LOG" 2>&1 || RC=$?
CLIPPY_ERR="$(grep -c '^error' "$CLIPPY_LOG" || true)"
CLIPPY_WARN="$(grep -c '^warning: ' "$CLIPPY_LOG" || true)"
if [ "$RC" -eq 0 ] && [ "$CLIPPY_ERR" -eq 0 ]; then
  ok "cargo clippy --workspace --offline --all-targets（0 error，$CLIPPY_WARN 条 warning）"
else
  bad "cargo clippy 失败（rc=$RC, error=$CLIPPY_ERR）"
  tail -30 "$CLIPPY_LOG"
fi

# ---------- 5. 打包清单与 .crate ----------
echo
echo "== 5/9 cargo package（清单 + .crate） =="
CRATES=(egm-core egm-host egm-jni)
for c in "${CRATES[@]}"; do
  run cargo package -p "$c" --no-verify --allow-dirty --offline --registry crates-io --list
  if [ "$RC" -eq 0 ]; then
    ok "cargo package --list $c"
  else
    bad "cargo package --list $c"
  fi
done
rm -rf target/package
# egm-host 无内部 sibling 依赖，可离线出 .crate。
run cargo package -p egm-host --no-verify --allow-dirty --offline --registry crates-io
if [ "$RC" -eq 0 ] && ls target/package/egm-host-$VERSION.crate >/dev/null 2>&1; then
  ok "cargo package egm-host → target/package/egm-host-$VERSION.crate"
else
  bad "cargo package egm-host"
fi
# egm-core / egm-jni 依赖内部 sibling，离线注册索引无法解析（发布期约束）。
for c in egm-core egm-jni; do
  run cargo package -p "$c" --no-verify --allow-dirty --offline --registry crates-io
  if [ "$RC" -eq 0 ] && ls target/package/${c}-$VERSION.crate >/dev/null 2>&1; then
    ok "cargo package $c → target/package/${c}-$VERSION.crate"
  else
    warn "cargo package $c：sibling 未在注册索引，离线无法解析（发布期约束，非代码缺陷）"
  fi
done

# ---------- 6. Android AAR / maven / POM / 摘要 ----------
if [ "$SKIP_ANDROID" -eq 1 ]; then
  echo
  echo "== 6/9 Android AAR / maven 核对（--skip-android，已跳过） =="
  echo "== 7/9 Android JVM 测试结果（--skip-android，已跳过） =="
  echo "== 8/9 发布集与校验单（--skip-android，已跳过） =="
else
  echo
  echo "== 6/9 Android AAR / maven / POM / 摘要核对 =="
  AAR="android/egm/build/outputs/aar/egm-release.aar"
  MVN_DIR="android/maven/com/elegantgeek/egm/egm/$VERSION"
  MVN_AAR="$MVN_DIR/egm-$VERSION.aar"
  MVN_POM="$MVN_DIR/egm-$VERSION.pom"
  MVN_META="android/maven/com/elegantgeek/egm/egm/maven-metadata.xml"

  zip_entry_exists() {
    local archive="$1" entry="$2"
    unzip -l "$archive" 2>/dev/null | awk -v e="$entry" 'NR>3 { if ($4 == e) found=1 } END { exit (found ? 0 : 1) }'
  }

  check_baseline() { # $1=file $2=exp_size $3=exp_sha $4=label
    local file="$1" exp_size="$2" exp_sha="$3" label="$4"
    local size sha
    size="$(stat -c '%s' "$file")"
    sha="$(sha256sum "$file" | awk '{print $1}')"
    [ "$size" = "$exp_size" ] || { bad "$label 大小 $size ≠ 基线 $exp_size"; return 1; }
    [ "$sha" = "$exp_sha" ] || { bad "$label sha256 $sha ≠ 基线 $exp_sha"; return 1; }
    ok "$label 大小 $size B / sha256 $sha 与基线一致"
  }

  check_so_meta() { # $1=so $2=label
    local so="$1" label="$2"
    local size sha symbols elf_class elf_type elf_machine
    size="$(stat -c '%s' "$so")"
    sha="$(sha256sum "$so" | awk '{print $1}')"
    [ "$size" = "$BASE_SO_SIZE" ] || { bad "$label .so 大小 $size ≠ 基线 $BASE_SO_SIZE"; return 1; }
    [ "$sha" = "$BASE_SO_SHA" ] || { bad "$label .so sha256 $sha ≠ 基线 $BASE_SO_SHA"; return 1; }
    elf_class="$(readelf -h "$so" | awk '/Class:/{print $2}')"
    elf_type="$(readelf -h "$so"  | awk '/Type:/{print $2}')"
    elf_machine="$(readelf -h "$so" | awk '/Machine:/{print $2}')"
    [ "$elf_class" = "ELF64" ]   || { bad "$label .so Class=$elf_class（期望 ELF64）"; return 1; }
    [ "$elf_machine" = "AArch64" ] || { bad "$label .so Machine=$elf_machine（期望 AArch64）"; return 1; }
    [ "$elf_type" = "DYN" ]      || { bad "$label .so Type=$elf_type（期望 DYN）"; return 1; }
    symbols="$(nm -D --defined-only "$so" | grep -c 'Java_com_elegantgeek_egm_EgmNative_' || true)"
    [ "$symbols" -eq 14 ] || { bad "$label .so JNI 符号数 $symbols ≠ 14"; return 1; }
    ok "$label .so：$size B，ELF64 / AArch64 / DYN，14 个 JNI 符号导出"
  }

  extract_so() {
    unzip -o -j "$1" "$2" -d "$3" >/dev/null 2>&1
  }

  check_aar_classes() { # $1=classes.jar $2=label
    local jar="$1" label="$2" c missing=0
    unzip -Z1 "$jar" > "$TMP_DIR/classes.txt"
    for c in EgmServer EgmServer\$Builder EgmNetworks EgmNetworkAddress EgmNetworkInterface EgmClientPrompt EgmStatus EgmToken EgmToolInfo EgmDynamicTool EgmToolHandler ToolRegistry EgmTool EgmToolParam EgmResource EgmPrompt; do
      if grep -qx "com/elegantgeek/egm/$c.class" "$TMP_DIR/classes.txt"; then
        :
      else
        bad "$label classes.jar 缺公共类 $c"; missing=1
      fi
    done
    [ "$missing" -eq 0 ] && ok "$label classes.jar 含核心公共类型（EgmServer/Builder/EgmNetworks/EgmNetworkAddress/EgmNetworkInterface/EgmClientPrompt/EgmStatus/EgmToken/EgmToolInfo/ToolRegistry/EgmTool/EgmToolParam）"
    if grep -qE 'EgmTargetProcess|EgmNetworkMode' "$TMP_DIR/classes.txt"; then
      bad "$label classes.jar 仍含已移除类型 EgmTargetProcess / EgmNetworkMode（0.6.0 已删除网络模式概念）"
    else
      ok "$label classes.jar 已收敛（无 EgmNetworkMode 网络模式概念与已移除辅助类型）"
    fi
    if grep -qE 'EgmPrincipal|EgmOAuthProtectedResource' "$TMP_DIR/classes.txt"; then
      bad "$label classes.jar 仍含 0.11.0 已移除企业类型 EgmPrincipal / EgmOAuthProtectedResource"
    else
      ok "$label classes.jar 已移除 0.11.0 企业专用类型 EgmPrincipal / EgmOAuthProtectedResource"
    fi
    if unzip -p "$jar" com/elegantgeek/egm/EgmNetworkAddress.class 2>/dev/null | grep -aq "isLoopback"; then
      bad "$label EgmNetworkAddress 仍含已移除的 isLoopback 字段（0.7.0 已删除回环专用展示标记）"
    else
      ok "$label EgmNetworkAddress 已无 isLoopback 回环专用字段"
    fi
    if unzip -p "$jar" com/elegantgeek/egm/EgmNetworks.class 2>/dev/null | grep -aq "validateBindAddresses"; then
      ok "$label EgmNetworks 含 0.9.0 公共前置校验方法 validateBindAddresses"
    else
      bad "$label EgmNetworks 缺 0.9.0 公共前置校验方法 validateBindAddresses"
    fi
    if unzip -p "$jar" com/elegantgeek/egm/EgmServer.class 2>/dev/null | grep -aq "listTools"; then
      ok "$label EgmServer 含工具列表方法 listTools"
    else
      bad "$label EgmServer 缺工具列表方法 listTools"
    fi
    if unzip -p "$jar" com/elegantgeek/egm/EgmServer.class 2>/dev/null | grep -aq "validate"; then
      ok "$label EgmServer 含 0.11.0 native 配置校验方法 validate"
    else
      bad "$label EgmServer 缺 0.11.0 配置校验方法 validate"
    fi
    for m in upsertTool unregisterTool setToolEnabled; do
      if unzip -p "$jar" com/elegantgeek/egm/EgmServer.class 2>/dev/null | grep -aq "$m"; then
        ok "$label EgmServer 含 0.13.0 动态工具方法 $m"
      else
        bad "$label EgmServer 缺 0.13.0 动态工具方法 $m"
      fi
    done
    if unzip -p "$jar" com/elegantgeek/egm/EgmServer.class 2>/dev/null | grep -aq "auditTail"; then
      bad "$label EgmServer 仍含已移除方法 auditTail"
    else
      ok "$label EgmServer 已移除 auditTail（企业审计不再占用公开 API）"
    fi
    if unzip -p "$jar" com/elegantgeek/egm/EgmServer\$Builder.class 2>/dev/null | grep -aq "advancedConfigJson"; then
      ok "$label EgmServer\$Builder 含 advancedConfigJson 企业配置透传"
    else
      bad "$label EgmServer\$Builder 缺 advancedConfigJson"
    fi
    if unzip -p "$jar" com/elegantgeek/egm/EgmServer\$Builder.class 2>/dev/null | grep -aq "listTools"; then
      ok "$label EgmServer\$Builder 含工具列表方法 listTools"
    else
      bad "$label EgmServer\$Builder 缺工具列表方法 listTools"
    fi
    if unzip -p "$jar" com/elegantgeek/egm/EgmStatus.class 2>/dev/null | grep -aEq "getCapabilities|getMetrics|getAudit|getSecurity"; then
      bad "$label EgmStatus 仍含已移除企业扩展属性 getCapabilities/getMetrics/getAudit/getSecurity"
    else
      ok "$label EgmStatus 已收敛为核心字段（无企业扩展 map 属性）"
    fi
    if unzip -p "$jar" com/elegantgeek/egm/EgmNative.class 2>/dev/null | grep -aq "validateConfig"; then
      ok "$label EgmNative 含 0.11.0 validateConfig JNI 入口"
    else
      bad "$label EgmNative 缺 0.11.0 validateConfig JNI 入口"
    fi
    if unzip -p "$jar" com/elegantgeek/egm/EgmNative.class 2>/dev/null | grep -aq "auditTail"; then
      bad "$label EgmNative 仍含已移除 JNI 方法 auditTail"
    else
      ok "$label EgmNative 已移除 auditTail JNI 入口"
    fi
    for m in upsertTool unregisterTool setToolEnabled listTools; do
      if unzip -p "$jar" com/elegantgeek/egm/EgmNative.class 2>/dev/null | grep -aq "$m"; then
        ok "$label EgmNative 含 0.13.0 JNI 入口 $m"
      else
        bad "$label EgmNative 缺 0.13.0 JNI 入口 $m"
      fi
    done
    if unzip -p "$jar" com/elegantgeek/egm/EgmToolInfo.class 2>/dev/null | grep -aq "getOutputSchema"; then
      ok "$label EgmToolInfo 含 0.10.0 输出 schema 元数据 getOutputSchema"
    else
      bad "$label EgmToolInfo 缺 0.10.0 输出 schema 元数据 getOutputSchema"
    fi
    if unzip -p "$jar" com/elegantgeek/egm/EgmToolInfo.class 2>/dev/null | grep -aq "getEnabled"; then
      ok "$label EgmToolInfo 含 0.13.0 enabled 字段 getEnabled"
    else
      bad "$label EgmToolInfo 缺 0.13.0 enabled 字段 getEnabled"
    fi
    if unzip -p "$jar" com/elegantgeek/egm/EgmStatus.class 2>/dev/null | grep -aq "getDisabledTools"; then
      ok "$label EgmStatus 含 0.13.0 disabledTools 字段 getDisabledTools"
    else
      bad "$label EgmStatus 缺 0.13.0 disabledTools 字段 getDisabledTools"
    fi
  }

  if [ -f "$AAR" ]; then
    ok "release AAR 存在: $AAR"
    zip_entry_exists "$AAR" "classes.jar" \
      && ok "AAR 含 classes.jar" || bad "AAR 缺 classes.jar"
    zip_entry_exists "$AAR" "jni/arm64-v8a/libegm_jni.so" \
      && ok "AAR 含 jni/arm64-v8a/libegm_jni.so" || bad "AAR 缺 arm64-v8a libegm_jni.so"
    if unzip -p "$AAR" AndroidManifest.xml 2>/dev/null | grep -q 'android.permission.INTERNET'; then
      ok "AAR 清单合并 INTERNET 权限"
    else
      bad "AAR 清单缺 INTERNET 权限"
    fi
    check_baseline "$AAR" "$BASE_AAR_SIZE" "$BASE_AAR_SHA" "release AAR"
    if unzip -p "$AAR" classes.jar > "$TMP_DIR/aar-classes.jar" 2>/dev/null; then
      check_aar_classes "$TMP_DIR/aar-classes.jar" "AAR"
    else
      bad "无法读取 AAR classes.jar"
    fi
    extract_so "$AAR" "jni/arm64-v8a/libegm_jni.so" "$TMP_DIR/aar-so"
    check_so_meta "$TMP_DIR/aar-so/libegm_jni.so" "AAR"
  else
    bad "release AAR 缺失: $AAR"
  fi

  if [ -f "$MVN_AAR" ]; then
    ok "maven AAR 存在: $MVN_AAR"
    zip_entry_exists "$MVN_AAR" "classes.jar" \
      && ok "maven AAR 含 classes.jar" || bad "maven AAR 缺 classes.jar"
    zip_entry_exists "$MVN_AAR" "jni/arm64-v8a/libegm_jni.so" \
      && ok "maven AAR 含 arm64-v8a libegm_jni.so" || bad "maven AAR 缺 arm64-v8a libegm_jni.so"
    check_baseline "$MVN_AAR" "$BASE_AAR_SIZE" "$BASE_AAR_SHA" "maven AAR"
    if [ -f "$AAR" ]; then
      AAR_SUM=$(sha256sum "$AAR" | awk '{print $1}')
      MVN_SUM=$(sha256sum "$MVN_AAR" | awk '{print $1}')
      [ "$AAR_SUM" = "$MVN_SUM" ] && ok "maven AAR 与 release AAR 摘要一致" || bad "maven AAR 与 release AAR 摘要不一致"
    fi
    if unzip -p "$MVN_AAR" classes.jar > "$TMP_DIR/mvn-classes.jar" 2>/dev/null; then
      check_aar_classes "$TMP_DIR/mvn-classes.jar" "maven AAR"
    else
      bad "无法读取 maven AAR classes.jar"
    fi
    extract_so "$MVN_AAR" "jni/arm64-v8a/libegm_jni.so" "$TMP_DIR/mvn-so"
    check_so_meta "$TMP_DIR/mvn-so/libegm_jni.so" "maven AAR"
  else
    bad "maven AAR 缺失: $MVN_AAR"
  fi

  if [ -f "$MVN_POM" ]; then
    ok "maven POM 存在: $MVN_POM"
    check_baseline "$MVN_POM" "$BASE_POM_SIZE" "$BASE_POM_SHA" "maven POM"
    grep -q '<groupId>com.elegantgeek.egm</groupId>' "$MVN_POM" \
      && grep -q '<artifactId>egm</artifactId>' "$MVN_POM" \
      && grep -q "<version>$VERSION</version>" "$MVN_POM" \
      && ok "POM 坐标 com.elegantgeek.egm:egm:$VERSION" \
      || bad "POM 坐标不符（期望 com.elegantgeek.egm:egm:$VERSION）"
    pom_dep_ok=0
    for dep in kotlin-stdlib kotlin-reflect; do
      blk="$(dep_block "$dep" "$MVN_POM")"
      if [ -n "$blk" ] \
        && echo "$blk" | grep -q '<version>2.4.20</version>' \
        && echo "$blk" | grep -q '<scope>api</scope>'; then
        :
      else
        pom_dep_ok=1
      fi
    done
    if [ "$pom_dep_ok" -eq 0 ]; then
      ok "POM 依赖 kotlin-stdlib + kotlin-reflect 2.4.20（api scope）"
    else
      bad "POM 依赖 kotlin-stdlib / kotlin-reflect 版本 2.4.20 或 api scope 绑定不符"
    fi
    grep -q '<name>Apache-2.0</name>' "$MVN_POM" \
      && ok "POM license Apache-2.0" || bad "POM license 非 Apache-2.0"
  else
    bad "maven POM 缺失: $MVN_POM"
  fi

  if [ -f "$MVN_META" ]; then
    if grep -q "<latest>$VERSION</latest>" "$MVN_META" \
      && grep -q "<release>$VERSION</release>" "$MVN_META" \
      && grep -q "<version>$VERSION</version>" "$MVN_META"; then
      ok "maven-metadata latest/release/versions 含 $VERSION"
    else
      bad "maven-metadata 未指向 $VERSION"
    fi
  else
    bad "maven-metadata.xml 缺失"
  fi

  EXTRA_MVN="$(find android/maven/com/elegantgeek/egm/egm -mindepth 1 -maxdepth 1 -type d ! -name "$VERSION" -printf '%f ' 2>/dev/null || true)"
  if [ -z "$EXTRA_MVN" ]; then
    ok "maven 目录仅含当前版本 $VERSION（无历史版本残留）"
  else
    bad "maven 目录含历史版本残留: $EXTRA_MVN"
  fi
  if [ -f "$MVN_META" ] && [ "$(grep -c '<version>' "$MVN_META" || true)" -eq 1 ]; then
    ok "maven-metadata versions 仅含当前版本 $VERSION"
  else
    bad "maven-metadata versions 含历史版本或缺失"
  fi

  verify_checksum_file() { # $1=file $2=sumfile $3=algo $4=label
    local file="$1" sumfile="$2" algo="$3" label="$4"
    [ -f "$sumfile" ] || { bad "$label 缺校验和文件 $(basename "$sumfile")"; return 1; }
    local expect actual
    expect="$(tr -d ' \r\n\t' < "$sumfile")"
    actual="$(openssl dgst -"$algo" "$file" | awk '{print $NF}')"
    [ "$expect" = "$actual" ] && ok "$label $algo 校验和一致" \
      || bad "$label $algo 校验和不一致（文件 $expect，复算 $actual）"
  }
  for art in aar pom; do
    case "$art" in
      aar) src="$MVN_AAR"; base="egm-$VERSION.aar" ;;
      pom) src="$MVN_POM"; base="egm-$VERSION.pom" ;;
    esac
    [ -f "$src" ] || continue
    verify_checksum_file "$src" "$MVN_DIR/$base.md5"     md5     "$base"
    verify_checksum_file "$src" "$MVN_DIR/$base.sha1"    sha1    "$base"
    verify_checksum_file "$src" "$MVN_DIR/$base.sha256"  sha256  "$base"
    verify_checksum_file "$src" "$MVN_DIR/$base.sha512"  sha512  "$base"
  done

  # ---------- 7. Android JVM 测试结果 ----------
  echo
  echo "== 7/9 Android JVM 测试结果（JUnit XML） =="
  JVM_DIR="android/egm/build/test-results/testDebugUnitTest"
  JVM_XMLS=("$JVM_DIR"/TEST-*.xml)
  if [ ! -f "${JVM_XMLS[0]}" ]; then
    bad "未找到 JVM 测试结果: $JVM_DIR/TEST-*.xml"
  else
    JVM_SUMMARY="$(python3 - "${JVM_XMLS[@]}" <<'PYJVM'
import re, sys
tests = failures = errors = skipped = suites = 0
for path in sys.argv[1:]:
    head = open(path, encoding="utf-8", errors="replace").read(4096)
    m = re.search(r'<testsuite\b[^>]*\btests="(\d+)"[^>]*\bskipped="(\d+)"[^>]*\bfailures="(\d+)"[^>]*\berrors="(\d+)"', head)
    if not m:
        m = re.search(r'<testsuite\b[^>]*\btests="(\d+)"[^>]*\bfailures="(\d+)"[^>]*\berrors="(\d+)"', head)
        if m:
            tests += int(m.group(1)); failures += int(m.group(2)); errors += int(m.group(3)); suites += 1
        continue
    tests += int(m.group(1)); skipped += int(m.group(2)); failures += int(m.group(3)); errors += int(m.group(4)); suites += 1
print(f"JVM_TESTS={tests} JVM_FAIL={failures} JVM_ERR={errors} JVM_SKIP={skipped} JVM_SUITES={suites}")
PYJVM
)"
    eval "$JVM_SUMMARY"
    echo "  解析：suites=$JVM_SUITES，tests=$JVM_TESTS，failures=$JVM_FAIL，errors=$JVM_ERR，skipped=$JVM_SKIP"
    if [ "$JVM_SUITES" -ge 5 ] && [ "$JVM_TESTS" -ge "$BASE_JVM_TESTS_MIN" ] && [ "$JVM_FAIL" -eq 0 ] && [ "$JVM_ERR" -eq 0 ]; then
      ok "JVM 测试：$JVM_TESTS 例 ≥ $BASE_JVM_TESTS_MIN，failures=0，errors=0"
    else
      bad "JVM 测试未达标（tests=$JVM_TESTS < $BASE_JVM_TESTS_MIN 或有失败/错误）"
    fi
    if [ -f "$JVM_DIR/TEST-com.elegantgeek.egm.JvmSmokeTest.xml" ] \
      && grep -q '\[smoke\] PASS' "$JVM_DIR/TEST-com.elegantgeek.egm.JvmSmokeTest.xml"; then
      ok "JvmSmokeTest 记录 [smoke] PASS"
    else
      bad "JvmSmokeTest 缺少 [smoke] PASS 标记"
    fi
  fi

  # ---------- 8. 纯 SDK 发布集与校验单 ----------
  echo
  echo "== 8/9 发布集与校验单 =="
  DIST="$ROOT/dist"
  DIST_AAR="$DIST/EGM-$VERSION.aar"
  DIST_MZIP="$DIST/EGM-$VERSION-maven.zip"
  DIST_SRC="$DIST/EGM-$VERSION-src.tar.gz"
  DIST_NOTE="$DIST/EGM-CHANGELOG-v$VERSION.md"
  DIST_SUMS="$DIST/EGM-SHA256SUMS-v$VERSION.txt"
  EXPECTED="EGM-$VERSION.aar EGM-$VERSION-maven.zip EGM-$VERSION-src.tar.gz EGM-CHANGELOG-v$VERSION.md EGM-SHA256SUMS-v$VERSION.txt"
  if [ ! -d "$DIST" ]; then
    bad "发布目录缺失: $DIST（先执行 bash scripts/package-release.sh）"
  else
    ACTUAL="$(cd "$DIST" && ls -1 | sort | tr '\n' ' ' | sed 's/ $//')"
    EXPECTED_SORTED="$(printf '%s\n' $EXPECTED | sort | tr '\n' ' ' | sed 's/ $//')"
    if [ "$ACTUAL" = "$EXPECTED_SORTED" ]; then
      ok "dist 恰好包含 5 件纯 SDK 发布资产"
    else
      bad "dist 文件集不符（期望: $EXPECTED_SORTED；实际: $ACTUAL）"
    fi
    if [ -f "$DIST_SUMS" ] && (cd "$DIST" && sha256sum -c "EGM-SHA256SUMS-v$VERSION.txt" >/dev/null 2>&1); then
      ok "EGM-SHA256SUMS-v$VERSION.txt 校验全部通过"
    else
      bad "SHA-256 校验单校验失败"
    fi
    if [ -f "$DIST_AAR" ] && [ -f "$AAR" ]; then
      D_SUM=$(sha256sum "$DIST_AAR" | awk '{print $1}')
      A_SUM=$(sha256sum "$AAR" | awk '{print $1}')
      [ "$D_SUM" = "$A_SUM" ] && ok "dist AAR 与 release AAR 摘要一致" || bad "dist AAR 与 release AAR 不一致"
    else
      bad "dist AAR 缺失"
    fi
    if [ -f "$DIST_MZIP" ]; then
      MZ_OK=1
      for e in "com/elegantgeek/egm/egm/$VERSION/egm-$VERSION.aar" \
               "com/elegantgeek/egm/egm/$VERSION/egm-$VERSION.pom" \
               "com/elegantgeek/egm/egm/$VERSION/egm-$VERSION.aar.sha256" \
               "com/elegantgeek/egm/egm/$VERSION/egm-$VERSION.pom.sha256" \
               "com/elegantgeek/egm/egm/maven-metadata.xml"; do
        zip_entry_exists "$DIST_MZIP" "$e" || { bad "maven zip 缺条目: $e"; MZ_OK=0; }
      done
      [ "$MZ_OK" -eq 1 ] && ok "maven zip 含 $VERSION AAR/POM/校验和与 metadata"
      if unzip -tq "$DIST_MZIP" >/dev/null 2>&1; then ok "maven zip 完整性通过"; else bad "maven zip 损坏"; fi
    else
      bad "maven zip 缺失"
    fi
    if [ -f "$DIST_SRC" ]; then
      tar -tzf "$DIST_SRC" > "$TMP_DIR/dist-src-list.txt"
      if grep -v '^EGM/' "$TMP_DIR/dist-src-list.txt" | grep -q .; then
        bad "源码包存在非 EGM/ 顶层条目"
      else
        ok "源码包单一根 EGM/ 正确"
      fi
      if grep -Eq 'EGM/(RELEASE\.md|\.egr-cloud\.json)$|EGM/(\.git|target|dist)/|EGM/android/(\.gradle|\.kotlin|build)/|EGM/android/egm/build/' "$TMP_DIR/dist-src-list.txt"; then
        bad "源码包含私有材料或构建产物"
      else
        ok "源码包无私有材料 / 构建产物"
      fi
      for need in 'EGM/README\.md$' 'EGM/CHANGELOG\.md$' 'EGM/Cargo\.toml$' 'EGM/skills/egm/SKILL\.md$' 'EGM/android/egm/src/main/jniLibs/arm64-v8a/libegm_jni\.so$'; do
        grep -Eq "$need" "$TMP_DIR/dist-src-list.txt" || bad "源码包缺必要文件: $need"
      done
      ok "源码包关键文件清单检查完成"
    else
      bad "源码包缺失"
    fi
    if [ -f "$DIST_NOTE" ] && grep -q "EGM $VERSION 发布说明" "$DIST_NOTE"; then
      ok "发布说明 EGM-CHANGELOG-v$VERSION.md 存在"
    else
      bad "发布说明缺失或格式不符"
    fi
  fi
fi

# ---------- 9. 文档 / 版本 / skill ----------
echo
echo "== 9/9 文档 / 版本 / skill 双副本一致性 =="
REQUIRED_DOCS=(
  README.md CHANGELOG.md
  docs/SPEC.md docs/CORE-API.md docs/ANDROID.md docs/NETWORK-ACCESS.md docs/AUDIT-ARCHITECTURE.md
  egm-core/README.md egm-host/README.md egm-jni/README.md
  android/egm/README.md skills/egm/SKILL.md
)
missing_docs=0
for f in "${REQUIRED_DOCS[@]}"; do
  if [ ! -f "$f" ]; then bad "缺少必需文档: $f"; missing_docs=1; fi
done
[ "$missing_docs" -eq 0 ] && ok "必需文档清单齐全（${#REQUIRED_DOCS[@]} 个）"

LEGACY_RE='信封|nextActions|middleware|中间件|三模式|乐观锁|preview|EgmTargetProcess|MT-MCP|MT MCP|MT 管理器|docs/evidence|docs/review|interop/|M3-ANDROID|MIDDLEWARE-HOST|INTERFACES\.md|ENV-REPORT|SKILL-DEV|ACCEPTANCE\.md|REVIEW\.md|RELEASE\.md|\.egr-cloud\.json'
LEGACY_HITS="$(grep -rnE "$LEGACY_RE" \
  README.md docs/*.md egm-core/README.md egm-host/README.md egm-jni/README.md \
  android/egm/README.md skills/egm/SKILL.md 2>/dev/null || true)"
if [ -z "$LEGACY_HITS" ]; then
  ok "对外文档 / skill 无已移除能力与历史项目引用"
else
  bad "对外文档 / skill 仍含已移除能力或历史引用："
  echo "$LEGACY_HITS" | head -20
fi

# 已移除概念守卫：对外文档 / skill 不再出现过期网络模式、旧字段或回环专用标记。
REMOVED_API_RE='EgmNetworkMode|network\.mode|networkMode|selectedIps|listen_all|listen_selected|NetworkMode|isLoopback'
REMOVED_HITS="$(grep -rnE "$REMOVED_API_RE" \
  README.md docs/*.md egm-core/README.md egm-host/README.md egm-jni/README.md \
  android/egm/README.md skills/egm/SKILL.md 2>/dev/null || true)"
if [ -z "$REMOVED_HITS" ]; then
  ok "对外文档 / skill 无过期网络模式/旧字段/回环专用标记引用"
else
  bad "对外文档 / skill 仍含过期网络模式/旧字段/回环专用标记引用："
  echo "$REMOVED_HITS" | head -20
fi

# 0.12.0 宿主契约修正守卫（0.13.0 继续保留）：空地址列表合法（0 项、不自动回填）、保存空列表自动停止且不弹窗阻塞、UI 二级页面折叠指导。
HOST_CONTRACT_DOCS=(README.md docs/SPEC.md docs/ANDROID.md docs/NETWORK-ACCESS.md android/egm/README.md skills/egm/SKILL.md)
host_contract_ok=1
for f in "${HOST_CONTRACT_DOCS[@]}"; do
  for needle in '空列表' '二级页面' '不弹窗报错、不阻止保存' 'validateBindAddresses([])' ; do
    if ! grep -qF "$needle" "$f"; then
      bad "宿主契约文档 $f 缺少 0.12.0 关键口径: $needle"
      host_contract_ok=0
    fi
  done
done
# validateBindAddresses([]) 的确切写法在部分文档中写作“空列表返回 []”，但关键行为词必须齐全。
[ "$host_contract_ok" -eq 1 ] && ok "0.12.0 宿主契约文档口径齐全（空列表合法 / 保存空自动停止不弹窗 / UI 二级页面折叠，0.13.0 保留）"

# 0.13.0 动态工具文档守卫：核心公共文档与 skill 必须写明动态 API / enabled / tool_disabled / 不持久化。
DYNAMIC_DOCS=(README.md docs/SPEC.md docs/CORE-API.md docs/ANDROID.md android/egm/README.md skills/egm/SKILL.md)
dynamic_doc_ok=1
for f in "${DYNAMIC_DOCS[@]}"; do
  for needle in 'EgmDynamicTool' 'upsertTool' 'tool_disabled' 'enabled' '不持久化' ; do
    if ! grep -qF "$needle" "$f"; then
      bad "0.13.0 动态工具文档 $f 缺少关键口径: $needle"
      dynamic_doc_ok=0
    fi
  done
done
[ "$dynamic_doc_ok" -eq 1 ] && ok "0.13.0 动态工具文档口径齐全（EgmDynamicTool / upsertTool / tool_disabled / enabled / 不持久化）"

if grep -q "^version = \"$VERSION\"" Cargo.toml \
  && grep -q "version = \"$VERSION\"" android/egm/build.gradle.kts \
  && grep -q "V$SKILL_VERSION" skills/egm/SKILL.md \
  && grep -q "version: \"$SKILL_VERSION\"" skills/egm/SKILL.md \
  && grep -q "V$SKILL_VERSION" README.md \
  && grep -q "V$SKILL_VERSION" CHANGELOG.md; then
  ok "版本口径一致：workspace / AAR $VERSION、skill V$SKILL_VERSION、README/CHANGELOG"
else
  bad "版本口径不一致（期望 workspace/AAR $VERSION、skill V$SKILL_VERSION、README/CHANGELOG 同步）"
fi

LINK_OUT="$(python3 - <<'PYLINK'
import pathlib, re
root = pathlib.Path('.')
files = [root/'README.md', root/'CHANGELOG.md', *root.glob('docs/*.md'), *root.glob('egm-*/README.md'),
         root/'android/egm/README.md']
bad = []
for f in files:
    txt = f.read_text(encoding='utf-8')
    for m in re.finditer(r'\[[^\]]*\]\(([^)]+)\)', txt):
        t = m.group(1).split('#')[0].strip()
        if not t or t.startswith(('http://', 'https://', 'mailto:')):
            continue
        if not (f.parent / t).resolve().exists():
            bad.append(f"{f}: {t}")
print("\n".join(bad))
PYLINK
)"
if [ -z "$LINK_OUT" ]; then
  ok "Markdown 相对链接全部有效"
else
  bad "Markdown 存在坏链："
  echo "$LINK_OUT" | head -10
fi

REPO_SKILL="skills/egm/SKILL.md"
# 已安装副本路径：支持 EGM_USER_SKILL 覆盖；默认相对用户 HOME 推导，不写死绝对路径。
USER_SKILL="${EGM_USER_SKILL:-${HOME:-}/.doubao/agent_mode/workspace/.user_skills/egm/SKILL.md}"
if [ -f "$USER_SKILL" ]; then
  if cmp -s "$REPO_SKILL" "$USER_SKILL"; then
    ok "skill 双副本字节一致（$(wc -c < "$REPO_SKILL") B，sha256 $(sha256sum "$REPO_SKILL" | awk '{print $1}')）"
  else
    bad "skill 双副本不一致: $REPO_SKILL vs $USER_SKILL"
  fi
  REPO_EGMCTL="skills/egm/egmctl.py"
  USER_EGMCTL="$(dirname "$USER_SKILL")/egmctl.py"
  if [ -f "$REPO_EGMCTL" ] && [ -f "$USER_EGMCTL" ] && cmp -s "$REPO_EGMCTL" "$USER_EGMCTL"; then
    ok "skill CLI 双副本字节一致（$(wc -c < "$REPO_EGMCTL") B，sha256 $(sha256sum "$REPO_EGMCTL" | awk '{print $1}')）"
  else
    bad "skill CLI 缺失或双副本不一致: $REPO_EGMCTL vs $USER_EGMCTL"
  fi
else
  warn "外部 skill 副本不存在（$USER_SKILL），仅校验仓库内副本"
fi

# ---------- 汇总 ----------
echo
echo "=========================================================="
echo " 汇总: PASS=$PASS  FAIL=$FAIL  WARN=$WARN"
echo "=========================================================="
[ "$FAIL" -eq 0 ] && exit 0 || exit 1
