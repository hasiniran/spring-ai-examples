# Tutorial: Building a Resilient Weather Assistant with Spring AI and Ollama

This sample demonstrates how to integrate existing Java services as "Tools" into an AI-powered assistant using Spring AI and local Ollama models.

### 🎯 Project Goal

The objective is to move beyond simple chat interactions and build a Weather Assistant that can:

* Understand Intent: Recognize when a user is asking for weather data.
* 
* Tool Chaining: Dynamically resolve a city name to coordinates (Geocoding) and then fetch real-time weather.
* 
* Resilience: Handle API failures gracefully using SRE-inspired error handling.
* 
* Guardrails: Use system prompts to prevent the AI from discussing non-weather topics.

### 🏗️ Architecture & Flow

This project bridges the gap between natural language and structured API calls.

1. **User Prompt:** "What is the weather in Atlanta?"
2. **Model Analysis:** The LLM (Llama 3.2) identifies the weatherFunction is needed and extracts "Atlanta" as the city parameter.
3. **Java Execution:** Spring AI invokes the registered @Bean function.
   * Phase A: Call Geocoding API to get Lat/Long.
   * Phase B: Call Open-Meteo API for real-time temperature.
4. **Synthesis:** The LLM receives the raw data and formats a human-friendly response.

   <img width="798" height="1525" alt="Untitled diagram-2026-01-31-184445" src="https://github.com/user-attachments/assets/d5ba2ff4-023e-4af3-aea6-f5fbc0313dac" />


### 🛠️ Prerequisites

* Java 21 (LTS)
* Ollama installed and running locally.
* Model: This tutorial requires a model with robust tool-calling capabilities.

    `Bash ollama run llama3.2:3b`
    (Note: 1B models may fail to correctly trigger tool calls or extract parameters.)

### 🚀 Getting Started
1. Configure the Application
   Ensure your application.properties points to your local Ollama instance:

        `spring.ai.ollama.base-url=http://localhost:11434
        spring.ai.ollama.chat.options.model=llama3.2:3b`
2. Run the Application
   Navigate to the module directory and run:

        ./mvnw spring-boot:run
   3. Test with Postman
      Endpoint: `POST http://localhost:8080/api/assistant/chat`

      ####  Scenario A: In-Domain (Success)
    
       JSON
      ` { "message": "What is the weather in Atlanta?" }`
       _Expected: Natural language response with real temperature._
    
      ####  Scenario B: Out-of-Domain (Guardrail Test)
    
       JSON
       `{ "message": "Who won the last Super Bowl?" }`
       _Expected: Polite refusal to answer non-weather questions._

### 🔍 SRE & Observability

This sample includes the SimpleLoggerAdvisor. Watch your IntelliJ console to see the "hidden" work of the AI:

* Request: See the tool definition being sent to the LLM.
* Tool Call: Watch the LLM request the weatherFunction with extracted JSON parameters.
* Response: Observe how the raw Java WeatherResponse is integrated back into the chat.

### Key Code Highlights

**Records as Contracts:** Using Java Records for WeatherRequest and WeatherResponse provides immutable, clean data schemas for the AI.

**Functional Beans:** The tool is defined as a java.util.function.Function bean, making it easily discoverable by Spring AI.

**Graceful Degradation:** The tool includes a try-catch block that returns a "safe" error response to the AI instead of crashing the request.


### Troubleshooting & Common Pitfalls

You may encounter issues due to the nature of local LLMs and the evolving Spring AI API. Below are the most common speed bumps and how to fix them.

##### 1. AI Responds with JSON Text

**Issue:** Instead of a natural language weather report, your Postman response shows raw JSON like {"name": "weatherFunction", "parameters": {"city": "Atlanta"}}.

**Cause:** The LLM is "hallucinating" the tool call as a text response instead of triggering the actual tool-calling metadata. This is extremely common with smaller models like Llama 3.2:1b.

**Solution:**

Upgrade Your Model: Switch to a minimum of Llama 3.2:3b or Llama 3.1:8b. These larger models have better reasoning capabilities to correctly populate the tool_calls array.

Refine the System Prompt: Be more aggressive in your instructions. Example: "IMPORTANT: You MUST NOT output JSON yourself. You MUST trigger the tool 'weatherFunction' when a city is mentioned.".

##### 2. The "Null Parameter" Mystery

**Issue:** Your Java logs show AI is calling weather service for null, meaning the WeatherRequest was received but the city field is empty.

**Cause:** The LLM successfully identified the tool but failed to extract the specific argument from the user's prompt.

**Solution:**

Add Parameter Metadata: Use @JsonPropertyDescription on your record fields to give the LLM a clearer hint of what you need.

Use Explicit Naming: Ensure your record field names (e.g., city) are simple and match the terminology used in your @Description.

##### 3. Compilation Error: cannot find symbol defaultToolNames

**Issue:** Maven fails with a "cannot find symbol" error for defaultToolNames or defaultFunctions.

**Cause:** The Spring AI API is evolving rapidly. The method name changed from defaultFunctions (in early M5) to defaultToolNames (in later milestones/M6+).

**Solution:** Check your spring-ai.version in the pom.xml.

For 1.0.0-M5: Use .defaultFunctions("beanName").

For 1.0.0-M6+: Use .defaultToolNames("beanName").

