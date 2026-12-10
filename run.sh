#!/usr/bin/env bash
# Builds the examples and runs them on the GPU through TornadoVM.
# Requires JAVA_HOME (JDK 21, or 22+), TORNADOVM_HOME (an SDK for the same JDK line) and MODEL (a GGUF file).
# Extra arguments go to Maven, for example -Djitllm.version=3.1.1.
set -euo pipefail
cd "$(dirname "$0")"

: "${JAVA_HOME:?set JAVA_HOME to a JDK 21 or 22+}"
: "${TORNADOVM_HOME:?set TORNADOVM_HOME to a TornadoVM SDK for the same JDK line}"
: "${MODEL:?set MODEL to a GGUF model file}"
export PATH="$JAVA_HOME/bin:$TORNADOVM_HOME/bin:$PATH"

# The pom picks jitLLM's -jdk21 or -jdk22plus artifacts from the JDK; JDK 21 also needs preview.
preview=""
if java -version 2>&1 | grep -q '"21\.'; then
    preview="--enable-preview"
fi

# tornado-api comes from the SDK, so it is left off the classpath.
mvn -B -q package dependency:build-classpath -Dmdep.outputFile=target/cp.txt \
    -Dmdep.excludeArtifactIds=tornado-api "$@"

tornado --jvm="-Duse.tornadovm=true $preview --add-modules jdk.incubator.vector -Dtornado.device.memory=${TORNADO_DEVICE_MEMORY:-20GB} -Xmx8g" \
    -cp "target/classes:$(cat target/cp.txt)" demo.Examples
