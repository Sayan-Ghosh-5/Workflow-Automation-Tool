# PR Summarizer Service

An AI-powered GitHub PR summarizer microservice built with Spring Boot and Spring AI. This service connects to GitHub to fetch Pull Request details (including diffs) and uses OpenAI via Spring AI to generate concise, readable summaries.

## Tech Stack

*   **Java 21**
*   **Spring Boot 3.4.2**
*   **Spring AI (OpenAI)**
*   **Maven**
*   **Lombok**
*   **Docker**

## Prerequisites

*   Java 21
*   Maven
*   GitHub Personal Access Token (for accessing GitHub APIs)
*   OpenAI API Key (for generating summaries)

## Environment Variables

You need to set up the following environment variables to run this service:

*   `GITHUB_TOKEN`: Your GitHub personal access token
*   `SPRING_AI_OPENAI_API_KEY`: Your OpenAI API Key

You can configure these in your `application.properties` or set them in your environment.

## Running Locally

1.  Clone the repository.
2.  Navigate to the project root.
3.  Set the required environment variables.
4.  Build and run the application using Maven:

```bash
./mvnw spring-boot:run
```

Or build the jar and run it:

```bash
./mvnw clean package
java -jar target/pr-summarizer-service-0.0.1-SNAPSHOT.jar
```

## Running with Docker

You can also build and run the application using Docker.

1.  Build the Docker image:

```bash
docker build -t pr-summarizer-service .
```

2.  Run the container:

```bash
docker run -p 8080:8080 -e GITHUB_TOKEN=your_token -e SPRING_AI_OPENAI_API_KEY=your_key pr-summarizer-service
```
