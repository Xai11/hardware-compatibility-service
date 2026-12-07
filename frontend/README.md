# Фронтенд «Сопряжение»

React собирается внутри Docker. Nginx обслуживает интерфейс на порту 5173, а Spring Boot запускается локально на порту 8080. Интерфейс, API и Swagger доступны браузеру по одному адресу через Nginx.

## Запуск

Нужны JDK 21, Docker и Docker Compose. Выполняйте команды из корня проекта.

    cd /home/alex/projects/hardware-compatibility-service

Если infra/.env ещё нет, скопируйте infra/.env.example и заполните параметры PostgreSQL по инструкции DB_START.

    docker compose --env-file infra/.env -f infra/compose.yaml up -d --build --wait db frontend
    ./mvnw spring-boot:run

На этой машине при необходимости укажите JDK командой export JAVA_HOME=/home/alex/.jdks/ms-21.0.11. Оставьте Spring Boot на порту 8080 со стандартной привязкой к сетевым интерфейсам. В Docker на Linux контейнер обращается к хосту через host.docker.internal, поэтому привязка Spring Boot только к 127.0.0.1 приведёт к ошибке прокси.

- [Рабочий кабинет](http://localhost:5173/)
- [Swagger UI](http://localhost:5173/swagger-ui.html)

## Обновление фронтенда

    docker compose --env-file infra/.env -f infra/compose.yaml up -d --build --wait frontend

Затем обновите страницу в браузере. Перезапуск Spring Boot при изменении React-кода не требуется.
