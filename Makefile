# 로컬 개발 진입점
.PHONY: up down server test swagger

up:            ## postgres/redis/minio 기동
	docker compose up -d

down:
	docker compose down

server:        ## 서버 local 프로파일 기동
	cd server && ./gradlew bootRun --args='--spring.profiles.active=local'

test:
	cd server && ./gradlew test

swagger:       ## Swagger UI 열기
	open http://localhost:8080/swagger-ui
