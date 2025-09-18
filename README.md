## Что реализовано
- CRUD API для задач (`/api/tasks`)
- H2 in-memory database
- Логирование входящих запросов и ответов (метод/URI/статус)
- External GET to `https://api.restful-api.dev/objects` and logs response
- Email notification on task creation (configurable via `application.yml`)
- Basic Authentication (in-memory user, configurable via `application.yml`)
- Redis caching for GET `/api/tasks` (optional)
- Unit tests for TaskService
- Dockerfile