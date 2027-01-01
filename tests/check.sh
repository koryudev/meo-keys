#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
work_dir="$(mktemp -d)"
trap 'rm -rf "$work_dir"' EXIT
javac_bin="${JAVA_HOME:+$JAVA_HOME/bin/}javac"
java_bin="${JAVA_HOME:+$JAVA_HOME/bin/}java"
"$javac_bin" -encoding UTF-8 --release 17 -d "$work_dir" \
    android/app/src/main/java/dev/koryu/meokeys/Telex.java tests/TelexCheck.java
"$java_bin" -cp "$work_dir" dev.koryu.meokeys.TelexCheck tests/telex.tsv
swiftc ios/Keyboard/Telex.swift tests/TelexCheck.swift -o "$work_dir/telex-swift"
"$work_dir/telex-swift" tests/telex.tsv
node tests/telex-check.cjs tests/telex.tsv
"$java_bin" -cp "$work_dir" dev.koryu.meokeys.TelexCheck tests/telex-context.tsv context
"$work_dir/telex-swift" tests/telex-context.tsv context
node tests/telex-check.cjs tests/telex-context.tsv context

node tests/telex-probe.cjs > "$work_dir/probe.tsv"
"$java_bin" -cp "$work_dir" dev.koryu.meokeys.TelexCheck "$work_dir/probe.tsv" context trace > "$work_dir/java.out"
"$work_dir/telex-swift" "$work_dir/probe.tsv" context trace > "$work_dir/swift.out"
node tests/telex-check.cjs "$work_dir/probe.tsv" context trace > "$work_dir/web.out"
diff -u "$work_dir/java.out" "$work_dir/swift.out"
diff -u "$work_dir/java.out" "$work_dir/web.out"
printf 'Cross-platform parity: %s context/key probes.\n' "$(wc -l < "$work_dir/probe.tsv" | tr -d ' ')"
