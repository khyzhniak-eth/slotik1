# Slotik Backend
Spring Boot backend application for Slotik booking system.
## Setup
1. Clone the repository
2. Copy `src/main/resources/application.properties.example` to `src/main/resources/application.properties`
3. Fill in your configuration values in `application.properties`
4. Run the application
## Configuration
Create `application.properties` from the example file and configure:
- Google OAuth credentials
- Telegram bot token
- Database connection
- Phantom wallet settings
## Build
```bash
./mvnw clean install
```
## Run
```bash
./mvnw spring-boot:run
```
