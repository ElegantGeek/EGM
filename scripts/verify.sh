#!/usr/bin/env bash
# EGM（Elegant Geek MCP）M4 一键验收脚本。
# 步骤：cargo build / test（解析 test result 计数）/ doc / package 清单核对 / 叶子 crate 出 .crate；
# Android 产物（AAR / maven / APK）存在性、内含物、基线哈希/大小、POM 坐标与依赖、校验和、
# 权限、.so ELF 元信息与 JNI 符号；证据文件计数与基线比对。
# 用法：
#   scripts/verify.sh              # 全量验收（含 Android 产物核对）
#   scripts/verify.sh --skip-android   # 仅 Rust 侧验收（Android 段全部跳过）
# 退出码：全部硬性检查通过为 0；存在失败为 1。WARN（已知发布约束）不计入失败。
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

# ---------- 基线快照（2026-12-20 23:07 第二轮重建；Android 产物再次重建后须回填） ----------
BASE_AAR_SIZE=2662674
BASE_AAR_SHA="c6dc0ee29b5091e99f29cc1804b07f64f6aae17693a155a2010d8ce89bc6b369"
BASE_APK_SIZE=22660209
BASE_APK_SHA="25ec96856c57fc7e7669ffe3da6343f92832606ae02e7bd11fc68ede146b9edd"
BASE_SO_SIZE=9032464
BASE_TESTS_UNIT_MIN=48
BASE_DOCTEST_MIN=3
BASE_EVIDENCE_TOTAL=604

PASS=0
FAIL=0
WARN=0

ok()   { echo "✅ PASS  $1"; PASS=$((PASS + 1)); }
bad()  { echo "❌ FAIL  $1"; FAIL=$((FAIL + 1)); }
warn() { echo "⚠️  WARN  $1"; WARN=$((WARN + 1)); }

run() {
  # 运行命令并把退出码落到全局 RC；不触发 set -e 退出。
  RC=0
  "$@" || RC=$?
}

dep_block() { # $1=artifactId $2=pom：提取该 <dependency> 块文本（空则未声明）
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
echo " EGM verify — $(date '+%Y-%m-%d %H:%M:%S %Z')"
echo " root: $ROOT"
echo "=========================================================="

# ---------- 1. Rust 构建 ----------
echo
echo "== 1/6 cargo build --workspace --offline =="
run cargo build --workspace --offline
[ "$RC" -eq 0 ] && ok "cargo build --workspace --offline" || bad "cargo build --workspace --offline"

# ---------- 2. Rust 测试（解析 test result 计数） ----------
echo
echo "== 2/6 cargo test --workspace --offline（解析 passed/failed/doctest） =="
TEST_LOG="$TMP_DIR/cargo-test.log"
RC=0
cargo test --workspace --offline >"$TEST_LOG" 2>&1 || RC=$?
cat "$TEST_LOG"
# 解析：Doc-tests 段之后的 test result 计入 doctest；其余计入单测。
read -r UNIT_PASSED DOCTEST_PASSED TEST_FAILED < <(gawk '
  /^[[:space:]]*Doc-tests/ { in_doc=1; next }
  /test result:/ {
    match($0, /[0-9]+ passed/); p=substr($0,RSTART,RLENGTH); gsub(/[^0-9]/,"",p)
    match($0, /[0-9]+ failed/);  f=substr($0,RSTART,RLENGTH); gsub(/[^0-9]/,"",f)
    if (in_doc) doctest+=p; else unit+=p
    fail+=f; in_doc=0
  }
  END { print unit+0, doctest+0, fail+0 }
' "$TEST_LOG")
echo "  解析：单测 passed=$UNIT_PASSED，doctest passed=$DOCTEST_PASSED，failed=$TEST_FAILED"
[ "$RC" -eq 0 ] || bad "cargo test --workspace --offline 退出码非 0"
[ "$TEST_FAILED" -eq 0 ] || bad "cargo test 存在失败用例（failed=$TEST_FAILED）"
[ "$UNIT_PASSED" -ge "$BASE_TESTS_UNIT_MIN" ] || bad "单测 passed=$UNIT_PASSED < 基线 $BASE_TESTS_UNIT_MIN"
[ "$DOCTEST_PASSED" -ge "$BASE_DOCTEST_MIN" ] || bad "doctest passed=$DOCTEST_PASSED < 基线 $BASE_DOCTEST_MIN"
if [ "$RC" -eq 0 ] && [ "$TEST_FAILED" -eq 0 ] && [ "$UNIT_PASSED" -ge "$BASE_TESTS_UNIT_MIN" ] && [ "$DOCTEST_PASSED" -ge "$BASE_DOCTEST_MIN" ]; then
  ok "cargo test：单测 $UNIT_PASSED ≥ $BASE_TESTS_UNIT_MIN，doctest $DOCTEST_PASSED ≥ $BASE_DOCTEST_MIN，failed=0"
fi

# ---------- 3. Rust 文档 ----------
echo
echo "== 3/6 cargo doc --workspace --no-deps --offline =="
run cargo doc --workspace --no-deps --offline
[ "$RC" -eq 0 ] && ok "cargo doc --workspace --no-deps --offline" || bad "cargo doc --workspace --no-deps --offline"

# ---------- 4. 打包清单核对（cargo package --list，不落 .crate） ----------
echo
echo "== 4/6 cargo package --list（清单无多余文件） =="
CRATES=(egm-core egm-middleware egm-host egm-jni egm-demo-server)
for c in "${CRATES[@]}"; do
  run cargo package -p "$c" --no-verify --allow-dirty --offline --registry crates-io --list
  if [ "$RC" -eq 0 ]; then
    ok "cargo package --list $c"
  else
    bad "cargo package --list $c"
  fi
done

# ---------- 5. 实际出 .crate ----------
echo
echo "== 5/6 cargo package（.crate 产物） =="
rm -rf target/package
# 叶子 crate（无内部 sibling 依赖）可离线出 .crate。
for c in egm-middleware egm-host; do
  run cargo package -p "$c" --no-verify --allow-dirty --offline --registry crates-io
  if [ "$RC" -eq 0 ] && ls target/package/${c}-0.1.0.crate >/dev/null 2>&1; then
    ok "cargo package $c → target/package/${c}-0.1.0.crate"
  else
    bad "cargo package $c"
  fi
done
# 内部依赖 crate：打包时 path 被剥离为版本依赖，离线环境 sibling 未发布到注册索引，
# 属 monorepo 发布期约束（先发布叶子与中间 crate 后再打包本 crate），记 WARN 而非失败。
for c in egm-core egm-jni egm-demo-server; do
  run cargo package -p "$c" --no-verify --allow-dirty --offline --registry crates-io
  if [ "$RC" -eq 0 ] && ls target/package/${c}-0.1.0.crate >/dev/null 2>&1; then
    ok "cargo package $c → target/package/${c}-0.1.0.crate"
  else
    warn "cargo package $c：sibling 未在注册索引，离线无法解析（发布期约束，非代码缺陷）"
  fi
done

# ---------- 6. Android 产物核对 ----------
if [ "$SKIP_ANDROID" -eq 1 ]; then
  echo
  echo "== 6/6 Android 产物核对（--skip-android，已跳过） =="
else
  echo
  echo "== 6/6 Android 产物核对 =="
  AAR="android/egm/build/outputs/aar/egm-release.aar"
  MVN_DIR="android/maven/com/elegantgeek/egm/egm/0.1.0"
  MVN_AAR="$MVN_DIR/egm-0.1.0.aar"
  MVN_POM="$MVN_DIR/egm-0.1.0.pom"
  APK="android/demo/build/outputs/apk/debug/demo-debug.apk"

  # 精确条目匹配（不用子串 grep，避免嵌套路径误命中）。
  zip_entry_exists() {
    local archive="$1" entry="$2"
    unzip -l "$archive" 2>/dev/null | awk -v e="$entry" 'NR>3 { if ($4 == e) found=1 } END { exit (found ? 0 : 1) }'
  }

  # 基线硬比对：大小 + sha256。$1=文件 $2=期望大小 $3=期望 sha $4=标签
  check_baseline() {
    local file="$1" exp_size="$2" exp_sha="$3" label="$4"
    local size sha
    size="$(stat -c '%s' "$file")"
    sha="$(sha256sum "$file" | awk '{print $1}')"
    [ "$size" = "$exp_size" ] || { bad "$label 大小 $size ≠ 基线 $exp_size"; return 1; }
    [ "$sha" = "$exp_sha" ] || { bad "$label sha256 $sha ≠ 基线 $exp_sha"; return 1; }
    ok "$label 大小 $size B / sha256 $sha 与基线一致"
  }

  # .so 元信息：大小基线 + ELF64/AArch64/DYN + 6 个 JNI 导出符号。$1=so 文件 $2=标签
  check_so_meta() {
    local so="$1" label="$2"
    local size symbols
    size="$(stat -c '%s' "$so")"
    [ "$size" = "$BASE_SO_SIZE" ] || { bad "$label .so 大小 $size ≠ 基线 $BASE_SO_SIZE"; return 1; }
    local elf_class elf_type elf_machine
    elf_class="$(readelf -h "$so" | awk '/Class:/{print $2}')"
    elf_type="$(readelf -h "$so"  | awk '/Type:/{print $2}')"
    elf_machine="$(readelf -h "$so" | awk '/Machine:/{print $2}')"
    [ "$elf_class" = "ELF64" ]  || { bad "$label .so Class=$elf_class（期望 ELF64）"; return 1; }
    [ "$elf_machine" = "AArch64" ] || { bad "$label .so Machine=$elf_machine（期望 AArch64）"; return 1; }
    [ "$elf_type" = "DYN" ]    || { bad "$label .so Type=$elf_type（期望 DYN）"; return 1; }
    symbols="$(nm -D --defined-only "$so" | grep -c 'Java_com_elegantgeek_egm_EgmNative_' || true)"
    [ "$symbols" -eq 6 ] || { bad "$label .so JNI 符号数 $symbols ≠ 6"; return 1; }
    ok "$label .so：$size B，ELF64 / AArch64 / DYN，6 个 JNI 符号导出"
  }

  extract_so() { # $1=archive $2=zip entry $3=目标路径
    unzip -o -j "$1" "$2" -d "$3" >/dev/null 2>&1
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
      && ok "maven AAR 含 arm64-v8a libegm_jni.so" || bad "maven AAR 缺 arm64-v8a .so"
    check_baseline "$MVN_AAR" "$BASE_AAR_SIZE" "$BASE_AAR_SHA" "maven AAR"
    if [ -f "$AAR" ]; then
      AAR_SUM=$(sha256sum "$AAR" | awk '{print $1}')
      MVN_SUM=$(sha256sum "$MVN_AAR" | awk '{print $1}')
      [ "$AAR_SUM" = "$MVN_SUM" ] && ok "maven AAR 与 release AAR 摘要一致" || bad "maven AAR 与 release AAR 摘要不一致"
    fi
    extract_so "$MVN_AAR" "jni/arm64-v8a/libegm_jni.so" "$TMP_DIR/mvn-so"
    check_so_meta "$TMP_DIR/mvn-so/libegm_jni.so" "maven AAR"
  else
    bad "maven AAR 缺失: $MVN_AAR"
  fi

  # --- POM 坐标 / 依赖 / license 断言 ---
  if [ -f "$MVN_POM" ]; then
    ok "maven POM 存在: $MVN_POM"
    grep -q '<groupId>com.elegantgeek.egm</groupId>' "$MVN_POM" \
      && grep -q '<artifactId>egm</artifactId>' "$MVN_POM" \
      && grep -q '<version>0.1.0</version>' "$MVN_POM" \
      && ok "POM 坐标 com.elegantgeek.egm:egm:0.1.0" \
      || bad "POM 坐标不符（期望 com.elegantgeek.egm:egm:0.1.0）"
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
      ok "POM 依赖 kotlin-stdlib + kotlin-reflect 2.4.20（按 dependency 块逐项绑定 api scope）"
    else
      bad "POM 依赖 kotlin-stdlib / kotlin-reflect 版本 2.4.20 或 api scope 绑定不符"
    fi
    grep -q '<name>Apache-2.0</name>' "$MVN_POM" \
      && ok "POM license Apache-2.0" || bad "POM license 非 Apache-2.0"
  else
    bad "maven POM 缺失: $MVN_POM"
  fi

  # --- maven 校验和：md5 / sha1 / sha256 / sha512 复算比对（AAR + POM） ---
  verify_checksum_file() { # $1=被校验文件 $2=校验和文件 $3=算法 $4=标签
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
      aar) src="$MVN_AAR"; base="egm-0.1.0.aar" ;;
      pom) src="$MVN_POM"; base="egm-0.1.0.pom" ;;
    esac
    [ -f "$src" ] || continue
    verify_checksum_file "$src" "$MVN_DIR/$base.md5"     md5     "$base"
    verify_checksum_file "$src" "$MVN_DIR/$base.sha1"    sha1    "$base"
    verify_checksum_file "$src" "$MVN_DIR/$base.sha256"  sha256  "$base"
    verify_checksum_file "$src" "$MVN_DIR/$base.sha512"   sha512  "$base"
  done

  if [ -f "$APK" ]; then
    ok "demo APK 存在: $APK"
    zip_entry_exists "$APK" "lib/arm64-v8a/libegm_jni.so" \
      && ok "APK 含 lib/arm64-v8a/libegm_jni.so" || bad "APK 缺 arm64-v8a .so"
    # 仅允许 arm64-v8a 原生库，不应夹带其他 ABI / 多余 .so。
    NATIVE_LIBS=$(unzip -l "$APK" | awk '/\.so$/{print $4}')
    OTHER_ABI=$(echo "$NATIVE_LIBS" | grep -v '^lib/arm64-v8a/' || true)
    [ -z "$OTHER_ABI" ] && ok "APK 无多余 ABI / 原生库" || bad "APK 含其他原生库: $OTHER_ABI"
    check_baseline "$APK" "$BASE_APK_SIZE" "$BASE_APK_SHA" "demo APK"
    # APK INTERNET 权限：优先 aapt2，回退 AXML UTF-16LE 字符串池扫描。
    AAPT2="$(command -v aapt2 || true)"
    if [ -z "$AAPT2" ]; then
      AAPT2="$(ls ~/android-sdk/build-tools/*/aapt2 2>/dev/null | tail -1 || true)"
    fi
    if [ -n "$AAPT2" ]; then
      "$AAPT2" dump permissions "$APK" 2>/dev/null | grep -q 'android.permission.INTERNET' \
        && ok "APK 含 INTERNET 权限（aapt2）" || bad "APK 缺 INTERNET 权限（aapt2）"
    else
      unzip -p "$APK" AndroidManifest.xml 2>/dev/null | strings -e l | grep -q 'android.permission.INTERNET' \
        && ok "APK 含 INTERNET 权限（AXML 字符串池）" || bad "APK 缺 INTERNET 权限"
    fi
    extract_so "$APK" "lib/arm64-v8a/libegm_jni.so" "$TMP_DIR/apk-so"
    check_so_meta "$TMP_DIR/apk-so/libegm_jni.so" "APK"
  else
    bad "demo APK 缺失: $APK"
  fi
fi

# ---------- 7. 证据计数（与基线比对） ----------
echo
echo "== 证据文件计数 docs/evidence（基线比对） =="
declare -A BASE_EVIDENCE=(
  [egm-proto]=31 [m2-core]=110 [m2-libs]=7 [interop]=192 [m3]=85 [mt-mcp]=179
)
EVIDENCE_TOTAL=0
for d in docs/evidence/*/; do
  name="$(basename "$d")"
  n="$(find "$d" -type f | wc -l | tr -d ' ')"
  EVIDENCE_TOTAL=$((EVIDENCE_TOTAL + n))
  if [ -n "${BASE_EVIDENCE[$name]:-}" ]; then
    if [ "$n" = "${BASE_EVIDENCE[$name]}" ]; then
      ok "证据 $name: $n 个（基线 ${BASE_EVIDENCE[$name]}）"
    else
      bad "证据 $name: $n 个 ≠ 基线 ${BASE_EVIDENCE[$name]}"
    fi
  else
    echo "    - $name: $n（无基线，仅记录）"
  fi
done
echo "  docs/evidence 合计 $EVIDENCE_TOTAL 个（基线 $BASE_EVIDENCE_TOTAL）"
[ "$EVIDENCE_TOTAL" = "$BASE_EVIDENCE_TOTAL" ] \
  && ok "证据总数 $EVIDENCE_TOTAL 与基线一致" \
  || bad "证据总数 $EVIDENCE_TOTAL ≠ 基线 $BASE_EVIDENCE_TOTAL"

# ---------- 汇总 ----------
echo
echo "=========================================================="
echo " 汇总: PASS=$PASS  FAIL=$FAIL  WARN=$WARN"
echo "=========================================================="
[ "$FAIL" -eq 0 ] && exit 0 || exit 1
