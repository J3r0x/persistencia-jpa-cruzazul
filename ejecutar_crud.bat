@echo off
rem Compila el proyecto y abre el menu del CRUD (Farmacias Cruz Azul).
chcp 65001 > nul
cd /d "%~dp0"
if exist out rmdir /s /q out
javac -encoding UTF-8 -cp "lib/*" -d out -sourcepath src src/ec/ups/cruzazul/Main.java src/ec/ups/cruzazul/CrudConsola.java src/ec/ups/cruzazul/concurrencia/DemoConcurrencia.java
xcopy /e /i /q src\META-INF out\META-INF > nul
java -Dfile.encoding=UTF-8 -Dstdout.encoding=UTF-8 -cp "out;lib/*" ec.ups.cruzazul.CrudConsola
pause
