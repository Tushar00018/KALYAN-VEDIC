@echo off
echo =======================================
echo 🚀 Opening Windows Terminal with Microservices...
echo =======================================

wt -w 0 ^
  new-tab -p "Command Prompt" --title "CONFIG SERVICE" --startingDirectory "%cd%\config-service" cmd /k "mvn spring-boot:run" ^
  ; new-tab -p "Command Prompt" --title "API GATEWAY" --startingDirectory "%cd%\api-gateway" cmd /k "mvn spring-boot:run" ^
  ; new-tab -p "Command Prompt" --title "EUREKA SERVER" --startingDirectory "%cd%\eureka-service" cmd /k "mvn spring-boot:run" ^
  ; new-tab -p "Command Prompt" --title "AUTH SERVICE" --startingDirectory "%cd%\auth-service" cmd /k "mvn spring-boot:run"

pause
