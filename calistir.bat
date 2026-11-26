@echo off
REM Derle (AspectJ ile), testleri calistir ve uygulamayi baslat
call mvn -q clean package
if errorlevel 1 exit /b 1
java -jar target\iris-pca-aop.jar %*
