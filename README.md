# jitLLM + Spring AI examples

Seven Spring AI examples running a local GGUF model on the GPU with
[jitLLM](https://github.com/beehive-lab/jitllm) and [TornadoVM](https://github.com/beehive-lab/TornadoVM),
using only jitLLM's Spring Boot starter and `ChatClient`:

1. Chat, with usage, token rate, finish reason and the length of the model's reasoning
2. Streaming
3. System prompt
4. Chat memory across two turns
5. Tool calling (two `@Tool` methods in one turn)
6. Structured output into Java records
7. Reasoning, streamed apart from the answer (`ReasoningPart`s, for a reasoning model such as Qwen 3)

The starter, `io.github.beehive-lab:jitllm-spring-ai-spring-boot-starter`, is released with jitLLM
on Maven Central; its code and documentation live in jitLLM's
[`spring-ai/`](https://github.com/beehive-lab/jitllm/tree/main/spring-ai) directory. It is built and
tested against Spring Boot 4.2.0 and Spring AI 2.1.0, which this project uses.

## Prerequisites

* JDK 21, or JDK 22 or newer
* A TornadoVM SDK for the same JDK line (`jdk21` or `jdk22plus`) and your GPU's backend, from
  [tornadovm.org](https://www.tornadovm.org/downloads) or SDKMAN! (`sdk install tornadovm`)
* Maven
* A GGUF model, for example `Llama-3.2-3B-Instruct-Q8_0` or `Qwen3-4B-Q8_0`

## Run

```bash
export JAVA_HOME=/path/to/jdk-25
export TORNADOVM_HOME=/path/to/tornadovm-8.2.0-jdk22plus-cuda
export MODEL=/path/to/Llama-3.2-3B-Instruct-Q8_0.gguf
./run.sh
```

The pom picks jitLLM's `-jdk22plus` or `-jdk21` artifacts from the JDK that runs Maven, so on
JDK 21 point `TORNADOVM_HOME` at a `jdk21` SDK; `run.sh` then adds `--enable-preview`. Arguments to
`run.sh` go to Maven: `./run.sh -Djitllm.version=X.Y.Z` picks another jitLLM release.
`TORNADO_DEVICE_MEMORY` (default `20GB`) sets TornadoVM's device memory budget.

The model and sampling settings are in `src/main/resources/application.properties`
(`spring.ai.jitllm.chat.*`). A reasoning model spends tokens thinking before it answers, which is
why `max-tokens` is 2048. To run on the CPU with plain `java` instead of `tornado`, set
`spring.ai.jitllm.chat.on-gpu=false` and add `io.github.beehive-lab:tornado-api:8.2.0-jdk22plus`
(`8.2.0-jdk21` on JDK 21) as a `runtime` dependency: jitLLM's jar leaves TornadoVM to the SDK, and
its CPU path still uses TornadoVM's array types.

## Sample output

RTX 4090, JDK 25, TornadoVM 8.2.0 (CUDA), `Llama-3.2-3B-Instruct-Q8_0`:

```
=== 1. Chat ===
A Graphics Processing Unit (GPU) is a specialized electronic circuit designed to quickly manipulate and alter memory to accelerate the creation of images on a display device, ...
   [Llama-3.2-3B-Instruct-Q8_0.gguf, 20 prompt / 75 generated tokens, 180 tok/s, finish=STOP, reasoning=0 chars]

=== 2. Streaming ===
Here is a haiku about Java:

Coffee fuels my code
Java's syntax, my delight
Coding's warm delight

=== 3. System prompt ===
Arrr, ye landlubber, the capital o' Greece be Athens, savvy?

=== 4. Chat memory (two turns) ===
> My name is Michalis and I work on GPU compilers.
Nice to meet you, Michalis! That's a fascinating field you're working in - ...
> What is my name and what do I work on?
Your name is Michalis, and you work on GPU compilers.

=== 5. Tools ===
   [tool called] getWeather("Athens")
   [tool called] eurToUsd(50.0)
The weather in Athens is sunny with a temperature of 21 degrees Celsius. 50 euros is equivalent to 58.5 US dollars.

=== 6. Structured output ===
 - City[name=Moscow, country=Russia, population=12121212]
 - City[name=Berlin, country=Germany, population=8980000]
 - City[name=London, country=United Kingdom, population=8980000]

=== 7. Reasoning, streamed apart from the answer ===
There are 2 r's in the word strawberry.
```

The answers are the model's, facts included: Llama 3.2 3B has no reasoning phase and gets
example 7 wrong. `Qwen3-4B-Q8_0` (150 tok/s on the same GPU) reasons first, and example 7 streams
that reasoning, dimmed, ahead of its answer:

```
=== 7. Reasoning, streamed apart from the answer ===
Okay, the user is asking how many 'r's are in the word "strawberry". Let me start by writing out
the word to visualize it better. S-T-R-A-W-B-E-R-R-Y. ... So the answer should be three.

The word "strawberry" contains three 'r's.
```
