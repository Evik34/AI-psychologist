@echo off
echo === ПРОВЕРКА ОКРУЖЕНИЯ ===

echo.
echo 1. Проверка Java...
java -version >nul 2>&1
if %errorlevel% equ 0 (
    java -version
) else (
    echo ❌ Java не установлена или не в PATH
)

echo.
echo 2. Проверка Maven...
mvn -version >nul 2>&1
if %errorlevel% equ 0 (
    mvn -version
) else (
    echo ❌ Maven не установлен или не в PATH
)

echo.
echo 3. Проверка структуры проекта...
if exist pom.xml (
    echo ✅ pom.xml найден
) else (
    echo ❌ pom.xml не найден
)

if exist src\main\java\com\psychologistai\Main.java (
    echo ✅ Main.java найден
) else (
    echo ❌ Main.java не найден
)

echo.
echo === РЕКОМЕНДАЦИИ ===
if not exist pom.xml (
    echo 1. Создайте pom.xml в корне проекта
)
echo 2. Используйте встроенный Maven в IDEA
echo 3. Или установите Maven: https://maven.apache.org
echo 4. Или используйте скрипты compile.bat/run.bat

pause