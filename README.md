#PROMPTSHIELD: A MULTI-MODEL, CONTEXT-AWARE PRIVACY
PROTECTION GATEWAY FOR GENERATIVE AI APPLICATIONS


ABSTRACT

The increasing use of Generative Artificial Intelligence (AI) applications such as ChatGPT, Claude, Gemini
and Grok has raised concerns about the privacy of personal information shared through user prompts. Users
may unintentionally expose sensitive details such as names, phone numbers, email addresses and
identification numbers while interacting with these services. This project proposes PromptShield – A
Multi-Model, Context-Aware Privacy Protection Gateway for Generative AI Applications to reduce
such privacy risks through automatic detection and masking of sensitive information.
The proposed system uses Natural Language Processing (NLP), Regular Expressions and contextual
analysis to identify Personally Identifiable Information (PII) in user prompts. Detected information is
replaced with unique placeholders before being sent to the AI model selected by the user. The original
values are securely stored in a temporary encrypted mapping, allowing optional local restoration in the
generated response with user authorization.
The application will be developed using React.js, Java Spring Boot, Python, NLP libraries and PostgreSQL.
It provides a unified chat interface for multiple AI models, automatic data masking and secure response
processing. The system aims to reduce accidental exposure of personal information while maintaining the
usefulness of prompts.


Objectives: (i) Automatically detect sensitive information using NLP and pattern-based techniques. (ii)
Mask PII before transmitting prompts to AI models. (iii) Integrate multiple AI providers through a unified
interface. (iv) Provide secure and optional restoration of original information.
Technology Stack: React.js, Java Spring Boot, Python, NLP, Regular Expressions, spaCy/Presidio,
PostgreSQL and AES-GCM Encryption.


Innovation: Context-aware PII detection and automatic privacy protection across multiple AI model
providers through a unified gateway.


Expected Outcome: A multi-model AI chat application that protects sensitive personal information
through automatic detection and masking before prompts are transmitted to external AI services.




### PromptShield – Complete Project Architecture, Modules & Workflow

Your final-year project, PromptShield, should be designed as a privacy-protection middleware gateway between users and multiple Generative AI providers.

The important thing is that PromptShield is not simply an AI chatbot with a masking feature. It is a system that intercepts prompts, detects sensitive information, protects that information, communicates with external AI models, and manages the response.

I'll break it down into a structure that you can use for:

* Final-year project development.

* Explaining the project to your guide and coordinator.

* Dividing work among team members.

* Preparing architecture and UML diagrams.

* Building the application module by module.

### 1\. Overall project architecture

USER

Register / Login / Select AI model / Enter prompt

PRESENTATION LAYER React.js Frontend

Chat UI · Model selector · Privacy dashboard · Settings

APPLICATION LAYER Java Spring Boot Backend

Authentication · API gateway · Session management · Orchestration

PRIVACY PROTECTION ENGINE

Python service · Regex · Presidio · spaCy

PII Detection

Find sensitive information

Risk Analysis

Identify sensitive entities

Data Masking

Replace with placeholders

Token Mapping

Maintain reversible mappings

AI PROVIDER ROUTER

Select provider · Build request · Handle response · Error handling

OpenAI GPT

Google Gemini

Anthropic Claude

xAI Grok

RESPONSE PROCESSING

Optional placeholder restoration · Response validation · Display

USER RECEIVES AI RESPONSE

Supporting infrastructure

PostgreSQL · AES-256-GCM encryption · Secure configuration · Audit metadata · Monitoring

This architecture separates the user interface, backend logic, privacy engine and AI integrations. That makes the system easier to develop, test and maintain.

### 2\. Breakdown into project modules

I recommend dividing PromptShield into 12 major modules. Some are essential for the first working version, while others can be added after the core application works.

### Module 1 – User Authentication and Account Management

Purpose: Manage users securely.

Features:

* User registration.

* Login and logout.

* Password hashing.

* JWT-based authentication.

* User profile management.

* Session management.

Technology: React.js, Spring Security, JWT, PostgreSQL.

Example: A user logs into PromptShield and gets access to their chat history and privacy settings.

### Module 2 – AI Chat Interface

Purpose: Provide a common interface for chatting with different AI models.

Features:

* New conversation.

* Send and receive messages.

* Conversation history.

* Model selection.

* Display selected AI provider.

* Loading indicators and error messages.

* Copy AI response.

Technology: React.js.

Important: Users should not have to open ChatGPT, Claude or Gemini separately. They interact with all supported providers through PromptShield.

### Module 3 – AI Model Selection and Provider Management

Purpose: Allow users to select their preferred AI provider.

### Select AI providerp
OpenAI GPT

Provider 1

Google Gemini

Provider 2
Anthropic Claude

Provider 3
xAI Grok

Provider 4

Illustrative provider selection interface, not live API connections.

Features:

* Select provider.

* Select an available model.

* Store provider configurations.

* Manage API credentials securely.

* Handle provider-specific API formats.

Technology: Spring Boot, REST APIs, provider SDKs or HTTP clients.

Important implementation decision: For the first version, use your own API keys stored securely on the backend. You do not need to integrate users' existing ChatGPT or Claude subscriptions. Those subscriptions generally do not provide API access automatically.

### Module 4 – Prompt Processing Module

Purpose: Receive and prepare the user's prompt before privacy analysis.

When a user sends a message, the backend should:

* Receive the original prompt.

* Validate the request.

* Check the user's selected provider.

* Assign a request/session ID.

* Forward the prompt to the Privacy Protection Engine.

Example:

Original input:

```text
My name is Ameer.
My email is ameer123@gmail.com.
I live in Hyderabad.
Please write a job application email.
```

The original prompt is passed to the detection engine. It must not be sent directly to the external AI provider.

Technology: Java Spring Boot.

### Module 5 – PII Detection Engine

Core project module

Purpose: Identify personally identifiable information (PII) inside user prompts.

PII means information that can identify a particular individual.

Examples:

| PII category       | Example                         |
| ------------------ | ------------------------------- |
| Person name        | Ameer Basha                     |
| Email              | ameer@gmail.com                 |
| Phone number       | 9876543210                      |
| Address            | Hyderabad                       |
| Aadhaar number     | Sensitive identification number |
| Credit card number | Card details                    |
| IP address         | 192.168.1.10                    |

### How detection works

Use two detection approaches:

A. Regular Expressions (Regex)

Useful for predictable patterns:

* Email addresses.

* Phone numbers.

* Certain identification number formats.

* IP addresses.

B. Microsoft Presidio and spaCy

Useful for identifying contextual information:

* Person names.

* Locations.

* Organizations.

* Other named entities.

Detection example

My name is Ameer and my email is ameer@gmail.com.

Detection engine output

| Detected text   | Entity type |
| --------------- | ----------- |
| Ameer           | PERSON      |
| ameer@gmail.com | EMAIL       |

The detection engine should return the detected text, entity category, start position, end position and confidence score where available.

Technology: Python, Microsoft Presidio, spaCy, Regex.

### Module 6 – Risk Assessment and Privacy Settings

Purpose: Decide what action should be taken with detected sensitive information.

Possible privacy modes:

| Mode     | Action                             |
| -------- | ---------------------------------- |
| Strict   | Mask all configured PII            |
| Balanced | Mask selected sensitive categories |
| Custom   | User chooses categories            |
| Off      | Do not mask, with explicit warning |

Example:

A user may want to mask their email and phone number but keep general city information.

The system should also allow users to review detected information before sending the sanitized prompt.

Recommended feature: A privacy preview screen.

### Module 7 – Data Masking and Placeholder Management

Core project module

Purpose: Replace sensitive information with placeholders before sending the prompt to the AI provider.

Example:

ORIGINAL PROMPT

My name is Ameer. My email is ameer@gmail.com. Contact me at 9876543210.

MASKED PROMPT

My name is \[PERSON_1\]. My email is \[EMAIL_1\]. Contact me at \[PHONE_1\].

### Placeholder mapping

The application maintains a mapping during the conversation:

| Original information | Placeholder |
| -------------------- | ----------- |
| Ameer                | PERSON_1    |
| ameer@gmail.com      | EMAIL_1     |
| 9876543210           | PHONE_1     |

This mapping is needed if you want to restore placeholders locally in the AI response.

Important design rule: Do not store original PII in ordinary chat logs or send the mapping to external AI providers. Keep mappings temporary, encrypted if persisted, and scoped to the user and conversation.

Technology: Python or Java masking service, secure in-memory storage, AES-GCM when encrypted storage is required.

### Module 8 – Secure Communication and Encryption

Purpose: Protect sensitive information inside the application.

Features:

* Encrypt sensitive placeholder mappings.

* Secure API key storage.

* HTTPS communication.

* Secure authentication.

* Prevent unauthorized access.

* Delete temporary mappings after their retention period.

Technology:

* AES-GCM for authenticated encryption.

* Spring Security.

* HTTPS/TLS.

* Secure key management.

One distinction: AES-GCM protects data stored or transmitted within your controlled system; it does not prevent an external AI provider from processing the sanitized prompt.

### Module 9 – AI Provider Integration Gateway

Core project module

Purpose: Forward the sanitized prompt to the selected AI model.

Example:

The user selects Google Gemini.

The flow:

* Receive the sanitized prompt.

* Identify the selected provider.

* Convert the request into that provider's expected format.

* Authenticate using the backend's API key.

* Send the request to the provider.

* Receive the AI response.

* Handle errors, rate limits and timeouts.

The same process applies to other providers.

Technology: Java Spring Boot, REST APIs, provider-specific SDKs.

Why have a gateway?

Because different providers have different API formats. Your backend provides one common interface to the frontend and handles those differences internally.

### Module 10 – AI Response Processing

Purpose: Process the response received from the external AI provider.

There are two possible approaches.

Approach A – Keep placeholders

The response may contain `[PERSON_1]`, `[EMAIL_1]`, etc.

Advantages:

* Maximum privacy.

* No restoration of original PII.

Disadvantage:

\- The response may look less natural.

Approach B – Restore placeholders locally

The backend uses the temporary mapping to replace placeholders in the AI response before displaying it.

Example:

AI response:

```text
Dear [PERSON_1],

Your application has been received.
```

Displayed response:

```text
Dear Ameer,

Your application has been received.
```

The restoration must happen inside your controlled application, never by sending the original mapping to the external AI model.

My recommendation is to make restoration configurable, with placeholders retained as the default privacy-preserving option.

### Module 11 – Database and Conversation Management

Purpose: Store application data and manage conversations.

Technology: PostgreSQL.

Suggested database tables:

| Table            | Purpose                               |
| ---------------- | ------------------------------------- |
| users            | User account details                  |
| conversations    | Chat session details                  |
| messages         | User and AI messages                  |
| provider_configs | Provider/model configuration metadata |
| privacy_settings | User masking preferences              |
| request_metadata | Request status and processing details |

Do not store original prompts containing PII by default. If chat history is enabled, store sanitized prompts and sanitized responses. Avoid storing temporary mappings in permanent chat history.

### Module 12 – Privacy Dashboard and Monitoring

Purpose: Help users understand how PromptShield protects their data.

Features:

* Total prompts processed.

* Number of sensitive entities detected.

* Number of entities masked.

* Selected AI provider.

* Privacy settings.

* Request status.

* Error history.

Example dashboard:

Privacy Dashboard

### 120

Prompts processed

### 85

Entities masked

### 3

AI providers used

### Strict

Privacy mode

Illustrative dashboard with sample values, not actual project statistics.

### 3\. Complete end-to-end project flow

This is the most important part of your project. You should understand this workflow well enough to explain it without looking at documentation.

### PromptShield – Complete execution flow

* User login

    User authenticates and opens the chat interface.

* Select AI provider

    User selects GPT, Gemini, Claude or Grok and an available model.

* Enter prompt

    User types a question containing potentially sensitive information.

* Backend receives prompt

    Spring Boot validates the request and passes it to the privacy engine.

* PII detection

    Python identifies personal information using Regex and Presidio.

* Privacy decision

    Apply the user's privacy preferences and identify what needs masking.

* Masking

    Replace sensitive information with unique placeholders and create a temporary mapping.

* User confirmation (optional)

    Show the sanitized prompt for review if preview mode is enabled.

* AI gateway

    Spring Boot routes the sanitized prompt to the selected AI provider.

* External AI processing

    The selected provider generates an answer using the sanitized prompt.

* Response processing

    Validate the response and optionally restore placeholders locally.

* Display and cleanup

    Show the response, save permitted sanitized conversation data and expire temporary mappings.

### Example: Complete execution

Suppose the user enters:

```text
My name is Ameer.
My email is ameer@gmail.com.
I am applying for a Java Developer position.
Write an application email.
```

| Stage               | Output                                                                                     |
| ------------------- | ------------------------------------------------------------------------------------------ |
| Original input      | Full prompt containing PII                                                                 |
| Detection           | PERSON and EMAIL                                                                           |
| Masking             | Replace both with placeholders                                                             |
| Sanitized input     | My name is [PERSON_1]. My email is [EMAIL_1]. I am applying for a Java Developer position. |
| Provider            | Gemini                                                                                     |
| AI processing       | Generates an application email                                                             |
| Response processing | Optionally restores placeholders locally                                                   |
| Final output        | Application email displayed to user                                                        |

The external AI provider only receives the sanitized prompt, not the original personal information.

### 4\. Backend API architecture

Your React frontend should communicate with Spring Boot through REST APIs. Spring Boot should communicate with the Python privacy service and external AI providers.

Here is a suggested API design.

| Method | Endpoint                   | Purpose                         |
| ------ | -------------------------- | ------------------------------- |
| POST   | /api/auth/register         | Register user                   |
| POST   | /api/auth/login            | Login                           |
| GET    | /api/providers             | Get available AI providers      |
| GET    | /api/providers/{id}/models | Get available models            |
| POST   | /api/chat                  | Submit prompt for AI processing |
| GET    | /api/conversations         | Get chat history                |
| GET    | /api/conversations/{id}    | Get conversation messages       |
| DELETE | /api/conversations/{id}    | Delete conversation             |
| POST   | /api/privacy/analyze       | Analyze prompt for PII          |
| GET    | /api/privacy/settings      | Get privacy preferences         |
| PUT    | /api/privacy/settings      | Update privacy preferences      |
| GET    | /api/dashboard             | Get privacy statistics          |

### Internal Python service APIs

These endpoints are used by Spring Boot, not directly by the user's browser.

| Method | Endpoint             | Purpose                    |
| ------ | -------------------- | -------------------------- |
| POST   | /internal/pii/detect | Detect sensitive entities  |
| POST   | /internal/pii/mask   | Mask detected information  |
| GET    | /internal/health     | Check service availability |

You can combine detection and masking into one internal endpoint initially. Separate endpoints are useful when you want to test and maintain the services independently.

### Example API request

Frontend sends this to Spring Boot:

```json
{
  "conversationId": "conv_101",
  "provider": "gemini",
  "model": "selected-model",
  "message": "My email is ameer@gmail.com",
  "privacyMode": "strict"
}
```

The backend processes the prompt and sends only the sanitized content to the selected provider.

The provider's API key must never be sent to React.

### 5\. Database architecture

I recommend starting with six PostgreSQL tables.

### Database relationship overview

USERS

user_id (PK), email, password_hash, created_at

CONVERSATIONS

conversation_id (PK), user_id (FK), title, created_at

PRIVACY_SETTINGS

setting_id (PK), user_id (FK), mode, enabled_categories

MESSAGES

message_id (PK), conversation_id (FK), role, sanitized_content, provider, created_at

PROVIDER_CONFIGS

provider_id, provider_name, enabled

REQUEST_METADATA

request_id, status, entity_count, processing_time

### Important database design decisions

* Store password hashes, never plaintext passwords.

* Do not store raw PII-containing prompts by default.

* Do not store API keys in plaintext database columns.

* Store only necessary request metadata.

* Do not log original prompts in application logs.

* Delete conversations and related data when requested.

* Use temporary encrypted mappings with expiration rather than permanent PII mappings.

### 6\. Complete technology stack and responsibilities

| Layer            | Technology            | Responsibility                |
| ---------------- | --------------------- | ----------------------------- |
| Frontend         | React.js              | Chat interface                |
| Styling          | CSS / Tailwind CSS    | UI design                     |
| Backend          | Java Spring Boot      | Main application logic        |
| Security         | Spring Security + JWT | Authentication                |
| Privacy service  | Python                | PII processing                |
| Detection        | Microsoft Presidio    | PII identification            |
| NLP              | spaCy                 | Contextual entity recognition |
| Pattern matching | Regex                 | Structured data detection     |
| Database         | PostgreSQL            | Application data              |
| Encryption       | AES-GCM               | 
