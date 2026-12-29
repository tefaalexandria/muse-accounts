#!/usr/bin/env bash
# بينزّل مكتبة webkit من جوجل (ProxyController) وحاجاتها، ويحطها في libs/.
set -euo pipefail
cd "$(dirname "$0")"
mkdir -p libs
B=https://dl.google.com/dl/android/maven2
TMP=$(mktemp -d)
trap 'rm -rf "$TMP"' EXIT

get() { curl -sSL --max-time 60 -o "$TMP/$2" "$1"; }

get "$B/androidx/webkit/webkit/1.12.1/webkit-1.12.1.aar" webkit.aar
get "$B/androidx/annotation/annotation-jvm/1.8.1/annotation-jvm-1.8.1.jar" annotation.jar
get "$B/androidx/annotation/annotation-experimental/1.4.1/annotation-experimental-1.4.1.aar" ann-exp.aar
get "$B/androidx/core/core/1.1.0/core-1.1.0.aar" core.aar
get "$B/androidx/collection/collection/1.1.0/collection-1.1.0.jar" collection.jar
get "$B/androidx/lifecycle/lifecycle-common/2.1.0/lifecycle-common-2.1.0.jar" lifecycle-common.jar
get "$B/androidx/lifecycle/lifecycle-runtime/2.1.0/lifecycle-runtime-2.1.0.aar" lifecycle-runtime.aar
get "$B/androidx/versionedparcelable/versionedparcelable/1.1.0/versionedparcelable-1.1.0.aar" versionedparcelable.aar

for a in webkit ann-exp core lifecycle-runtime versionedparcelable; do
  mkdir -p "$TMP/x-$a"
  unzip -oq "$TMP/$a.aar" -d "$TMP/x-$a"
  cp "$TMP/x-$a/classes.jar" "libs/$a.jar"
done
cp "$TMP/annotation.jar" libs/annotation.jar
cp "$TMP/collection.jar" libs/collection.jar
cp "$TMP/lifecycle-common.jar" libs/lifecycle-common.jar
ls -l libs
