#!/usr/bin/env bash
# 编译 egm-jni：host x86_64 cdylib（JVM 冒烟用）+ Android NDK 交叉编译（AAR jniLibs）。
#
# 用法：
#   ./build-rust.sh                          # host debug + arm64-v8a release
#   ABIS="arm64-v8a" ./build-rust.sh         # 显式指定 ABI（空格分隔）
#   RUST_RELEASE=0 ./build-rust.sh           # Android 侧也编 debug
#   ANDROID_NDK_HOME=/path/to/ndk ./build-rust.sh
set -euo pipefail

ROOT="$(cd "$(dirname "$0")/.." && pwd)"
JNI="$ROOT/egm-jni"
JLIBS="$ROOT/android/egm/src/main/jniLibs"

export PATH="$HOME/.cargo/bin:$PATH"

# NDK 路径优先取环境变量，回退到本机默认；缺失时给出明确报错。
NDK_HOME="${ANDROID_NDK_HOME:-/home/user/android-sdk/ndk/27.2.12479018}"
if [ ! -d "$NDK_HOME" ]; then
    echo "ERROR: NDK 目录不存在: $NDK_HOME；请设置 ANDROID_NDK_HOME 环境变量指向 NDK r27c 安装路径。" >&2
    exit 1
fi
export ANDROID_NDK_HOME="$NDK_HOME"
export ANDROID_NDK_ROOT="$NDK_HOME"

# 本期仅出 arm64-v8a；追加其他 ABI 用 ABIS 环境变量覆盖。
ABIS="${ABIS:-arm64-v8a}"
RUST_RELEASE="${RUST_RELEASE:-1}"

echo "==> [1/2] host debug cdylib（JVM 冒烟，不进 AAR）"
cargo build -p egm-jni --manifest-path "$JNI/Cargo.toml"

echo "==> [2/2] Android NDK 交叉编译: $ABIS"
NDK_RELEASE=()
[ "$RUST_RELEASE" = "1" ] && NDK_RELEASE=(--release)
for abi in $ABIS; do
  cargo ndk -t "$abi" --manifest-path "$JNI/Cargo.toml" build "${NDK_RELEASE[@]}"
done

# 归档 .so 到 AAR jniLibs
TARGET="$ROOT/target"
RELEASE_DIR="debug"
[ "$RUST_RELEASE" = "1" ] && RELEASE_DIR="release"
mkdir -p "$JLIBS"
for abi in $ABIS; do
  case "$abi" in
    arm64-v8a)    triple="aarch64-linux-android" ;;
    armeabi-v7a)  triple="armv7-linux-androideabi" ;;
    x86_64)       triple="x86_64-linux-android" ;;
    *)            triple="$abi" ;;
  esac
  src="$TARGET/$triple/$RELEASE_DIR/libegm_jni.so"
  dst="$JLIBS/$abi/libegm_jni.so"
  if [ ! -f "$src" ]; then
    echo "ERROR: 交叉编译产物缺失: $src（ABI=$abi）" >&2
    exit 1
  fi
  mkdir -p "$JLIBS/$abi"
  cp -f "$src" "$dst"
  echo "    $abi <- $src"
done

echo "==> 完成。host so: $TARGET/debug/libegm_jni.so"
