.PHONY: verify up down logs backend-test web-install web-build android-demo android-cloud android-check supabase-start supabase-stop supabase-reset supabase-push package

verify:
	./scripts/verify-repository.sh

up:
	docker compose up --build

down:
	docker compose down

logs:
	docker compose logs -f --tail=200

backend-test:
	cd backend && ./gradlew test

web-install:
	cd web-admin && npm install

web-build:
	cd web-admin && npm install && npm run typecheck && npm run build

android-demo:
	cd android && ./gradlew assembleDemoDebug

android-cloud:
	cd android && ./gradlew assembleCloudDebug -PTHEOS_API_BASE_URL=http://10.0.2.2:8080/api/v1/ -PTHEOS_TENANT_SLUG=bereano

android-check:
	cd android && ./gradlew clean testDemoDebugUnitTest testCloudDebugUnitTest lintDemoDebug lintCloudDebug assembleDemoDebug assembleCloudDebug -PTHEOS_API_BASE_URL=http://10.0.2.2:8080/api/v1/ -PTHEOS_TENANT_SLUG=bereano

supabase-start:
	supabase start

supabase-stop:
	supabase stop

supabase-reset:
	supabase db reset

supabase-push:
	supabase db push

package:
	cd .. && zip -r TheosPlatform-GitHub-Vercel-Supabase.zip TheosPlatform-GitHub-Vercel-Supabase \
		-x '*/.git/*' '*/.gradle/*' '*/build/*' '*/node_modules/*' '*/.next/*' '*/.env' '*/.env.local'
