# Seraph Model (Fabric 1.20.1, клиент + сервер)

## Команды
  /seraph | /seraph on | /seraph off  - модель серафима (видят все игроки с модом)
  /credits       - титры для вас
  /credits all   - титры для всех игроков на сервере (только операторы)

Мод и Fabric API 1.20.1 должны стоять на сервере и у каждого игрока.

## Сборка через GitHub
1. Создайте репозиторий на github.com и загрузите в него содержимое этой папки
   (git init; git add .; git commit -m "init"; git remote add origin <url>; git push -u origin main).
2. Откройте вкладку Actions - сборка запустится сама. Готовый jar:
   Actions -> последний запуск -> Artifacts -> seraph-model.
3. Для релиза создайте тег: git tag v1.0.0 && git push origin v1.0.0
   jar появится на странице Releases.
Локально: gradle wrapper && ./gradlew build -> build/libs/
