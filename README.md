# jitLLM + Spring AI examples

Six Spring AI examples running a local GGUF model on the GPU with
[jitLLM](https://github.com/beehive-lab/jitllm) and [TornadoVM](https://github.com/beehive-lab/TornadoVM),
using only `spring-ai-starter-model-jitllm` and `ChatClient`:

1. Chat, with usage, token rate, finish reason and thinking metadata
2. Streaming
3. System prompt
4. Chat memory across two turns
5. Tool calling (two `@Tool` methods in one turn)
6. Structured output into Java records

The starter is proposed in [spring-projects/spring-ai#7054](https://github.com/spring-projects/spring-ai/pull/7054)
and is not published yet, so build it from that branch first.

## Prerequisites

* JDK 21, or JDK 22 or newer
* A TornadoVM SDK for the same JDK line (`jdk21` or `jdk22plus`) and your GPU's backend, from
  [tornadovm.org](https://www.tornadovm.org/downloads) or SDKMAN! (`sdk install tornadovm`)
* Maven
* A GGUF model, for example `Llama-3.2-3B-Instruct-Q8_0` or `Qwen3-0.6B-F16`

## Build the Spring AI modules

```bash
git clone -b feat/jitllm-chat-model https://github.com/mikepapadim/spring-ai.git
cd spring-ai
./mvnw -B -pl spring-ai-bom,spring-ai-model install -DskipTests -Dmaven.javadoc.skip=true
./mvnw -B -pl models/spring-ai-jitllm,auto-configurations/models/spring-ai-autoconfigure-model-jitllm,starters/spring-ai-starter-model-jitllm \
  -am install -DskipTests -Dmaven.javadoc.skip=true
```

## Run

```bash
export JAVA_HOME=/path/to/jdk-25
export TORNADOVM_HOME=/path/to/tornadovm-7.0.1-jdk22plus-cuda
export MODEL=/path/to/Llama-3.2-3B-Instruct-Q8_0.gguf
./run.sh
```

On JDK 21 point `TORNADOVM_HOME` at a `jdk21` SDK; `run.sh` then switches to jitLLM's `-jdk21`
artifact and adds `--enable-preview`.

The model and sampling settings are in `src/main/resources/application.properties`
(`spring.ai.jitllm.chat.*`). To run on the CPU with plain `java` instead of `tornado`, set
`spring.ai.jitllm.chat.on-gpu=false` and add `io.github.beehive-lab:tornado-api:7.0.1-jdk22plus`
(`7.0.1-jdk21` on JDK 21) as a `runtime` dependency: jitLLM's jar leaves TornadoVM to the SDK, and
its CPU path still uses TornadoVM's array types.

## Sample output

RTX 4090, JDK 25, TornadoVM 7.0.1 (CUDA), `Llama-3.2-3B-Instruct-Q8_0`:

```
=== 1. Chat ===
A Graphics Processing Unit (GPU) is a specialized electronic circuit designed to quickly manipulate and alter memory to accelerate the creation of images on a display device, ...
   [Llama-3.2-3B-Instruct-Q8_0.gguf, 20 prompt / 76 generated tokens, 115 tok/s, finish=STOP, thinking=0 chars]

=== 2. Streaming ===
Here is a haiku about Java:

Coffee fuels my code
Java's syntax, my delight
Coding's warm delight

=== 3. System prompt ===
Arrr, ye landlubber, the capital o' Greece be Athens, matey!

=== 4. Chat memory (two turns) ===
> My name is Michalis and I work on GPU compilers.
Nice to meet you, Michalis! Working on GPU compilers is a fascinating field, ...
> What is my name and what do I work on?
Your name is Michalis, and you work on GPU compilers.

=== 5. Tools ===
   [tool called] getWeather("Athens")
   [tool called] eurToUsd(50.0)
The current weather in Athens is Sunny, 21 degrees Celsius.
50 euros is equivalent to 58.5 US dollars.

=== 6. Structured output ===
 - City[name=Moscow, country=Russia, population=12192758]
 - City[name=Berlin, country=Germany, population=6031993]
 - City[name=London, country=United Kingdom, population=8986814]
```

The answers are the model's, facts included. Small models vary: `Qwen3-0.6B-F16` (a reasoning
model, whose thinking is returned separately) runs examples 1-5 at about 210 tok/s but returns
the wrong JSON shape for example 6.
