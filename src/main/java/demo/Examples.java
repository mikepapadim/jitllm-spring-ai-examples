package demo;

import java.util.List;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.advisor.MessageChatMemoryAdvisor;
import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.ai.chat.memory.MessageWindowChatMemory;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.messages.part.ReasoningPart;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;

@SpringBootApplication
public class Examples {

	public static void main(String[] args) {
		SpringApplication.run(Examples.class, args).close();
	}

	record City(String name, String country, int population) {
	}

	static class Tools {

		@Tool(description = "Returns the current weather in a city")
		String getWeather(String city) {
			System.out.println("   [tool called] getWeather(\"" + city + "\")");
			return "Sunny, 21 degrees Celsius in " + city + ".";
		}

		@Tool(description = "Converts an amount in euros to US dollars")
		double eurToUsd(double euros) {
			System.out.println("   [tool called] eurToUsd(" + euros + ")");
			return euros * 1.17;
		}

	}

	static String reasoning(AssistantMessage message) {
		StringBuilder text = new StringBuilder();
		for (ReasoningPart part : message.getReasoning()) {
			if (part.text() != null) {
				text.append(part.text());
			}
		}
		return text.toString();
	}

	static void header(String title) {
		System.out.println("\n=== " + title + " ===");
	}

	@Bean
	CommandLineRunner run(ChatClient.Builder builder) {
		return args -> {
			ChatClient client = builder.build();

			header("1. Chat");
			ChatResponse r = client.prompt().user("Explain what a GPU is in two sentences.").call().chatResponse();
			System.out.println(r.getResult().getOutput().getText());
			System.out.printf("   [%s, %d prompt / %d generated tokens, %.0f tok/s, finish=%s, reasoning=%d chars]%n",
					r.getMetadata().getModel(), r.getMetadata().getUsage().getPromptTokens(),
					r.getMetadata().getUsage().getCompletionTokens(),
					(double) r.getMetadata().get("generated-tokens-per-second"),
					r.getResult().getMetadata().getFinishReason(),
					reasoning(r.getResult().getOutput()).length());

			header("2. Streaming");
			client.prompt().user("Write a haiku about Java.").stream().content().doOnNext(System.out::print).blockLast();
			System.out.println();

			header("3. System prompt");
			System.out.println(client.prompt()
				.system("You are a pirate. Always answer like a pirate, in one sentence.")
				.user("What is the capital of Greece?")
				.call()
				.content());

			header("4. Chat memory (two turns)");
			ChatMemory memory = MessageWindowChatMemory.builder().build();
			ChatClient withMemory = builder.clone().defaultAdvisors(MessageChatMemoryAdvisor.builder(memory).build()).build();
			System.out.println("> My name is Michalis and I work on GPU compilers.");
			System.out.println(withMemory.prompt().advisors(a -> a.param(ChatMemory.CONVERSATION_ID, "demo")).user("My name is Michalis and I work on GPU compilers.").call().content());
			System.out.println("> What is my name and what do I work on?");
			System.out.println(withMemory.prompt().advisors(a -> a.param(ChatMemory.CONVERSATION_ID, "demo")).user("What is my name and what do I work on?").call().content());

			header("5. Tools");
			System.out.println(client.prompt()
				.user("What is the weather in Athens right now, and how much is 50 euros in dollars? Use the tools.")
				.tools(new Tools())
				.call()
				.content());

			header("6. Structured output");
			List<City> cities = client.prompt()
				.user("List the three largest cities in Europe by population.")
				.call()
				.entity(new org.springframework.core.ParameterizedTypeReference<List<City>>() {
				});
			cities.forEach(c -> System.out.println(" - " + c));

			header("7. Reasoning, streamed apart from the answer");
			// A reasoning model (Qwen 3, say) streams its <think> content as ReasoningPart chunks;
			// a model without a reasoning phase streams only the answer.
			boolean[] reasoned = { false };
			client.prompt()
				.user("How many r's are in the word strawberry? Answer in one sentence.")
				.stream()
				.chatResponse()
				.doOnNext(chunk -> {
					AssistantMessage message = chunk.getResult().getOutput();
					String thought = reasoning(message);
					if (!thought.isEmpty()) {
						System.out.print("\u001b[2m" + thought + "\u001b[0m");
						reasoned[0] = true;
					}
					if (message.getText() != null && !message.getText().isEmpty()) {
						if (reasoned[0]) {
							System.out.println("\n");
							reasoned[0] = false;
						}
						System.out.print(message.getText());
					}
				})
				.blockLast();
			System.out.println();
		};
	}

}
