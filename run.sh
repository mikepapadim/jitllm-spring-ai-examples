#!/usr/bin/env bash
# Builds the examples and runs them on the GPU through TornadoVM.
# Requires JAVA_HOME (JDK 21, or 22+), TORNADOVM_HOME (an SDK for the same JDK line) and MODEL (a GGUF file).
set -euo pipefail
cd "$(dirname "$0")"

: "${JAVA_HOME:?set JAVA_HOME to a JDK 21 or 22+}"
: "${TORNADOVM_HOME:?set TORNADOVM_HOME to a TornadoVM SDK for the same JDK line}"
: "${MODEL:?set MODEL to a GGUF model file}"
export PATH="$JAVA_HOME/bin:$TORNADOVM_HOME/bin:$PATH"

profile=()
preview=""
if java -version 2>&1 | grep -q '"21\.'; then
    # Spring AI's jitllm modules depend on jitllm's JDK 22+ artifact; JDK 21 needs the -jdk21 one.
    profile=(-P jdk21)
    preview="--enable-preview"
fi

mvn -B -q "${profile[@]}" package dependency:build-classpath -Dmdep.outputFile=target/cp.txt

tornado --jvm="-Duse.tornadovm=true $preview --add-modules jdk.incubator.vector -Dtornado.device.memory=20GB -Xmx8g" \
    -cp "target/classes:$(cat target/cp.txt)" demo.Examples
