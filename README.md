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
