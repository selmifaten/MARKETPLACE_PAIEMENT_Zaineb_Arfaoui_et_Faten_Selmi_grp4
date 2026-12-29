@echo off
rem Lance Kafka avec les reglages necessaires sous Windows. Une seule fenetre suffit : laissez-la ouverte.
setlocal
if not defined KAFKA_DOSSIER set "KAFKA_DOSSIER=C:\kafka"
if not defined KAFKA_DONNEES set "KAFKA_DONNEES=C:\tmp\kraft-combined-logs"

netstat -ano | findstr /R /C:":9092 .*LISTENING" >nul
if not errorlevel 1 (
    echo Kafka tourne deja sur le port 9092. Rien a faire.
    exit /b 0
)

rem Kafka met ses instantanes en lecture seule, puis n'arrive plus a les supprimer au demarrage.
attrib -R "%KAFKA_DONNEES%\__cluster_metadata-0\*.checkpoint" >nul 2>&1

set "KAFKA_HEAP_OPTS=-Xmx512M -Xms256M"

rem Windows refuse de renommer un fichier ouvert, et Kafka s'arrete quand cela arrive.
rem Ces options desactivent donc tout ce qui supprime ou remplace d'anciens fichiers :
rem   log.retention.ms, log.cleaner.enable : messages et positions de lecture
rem   metadata.*                           : fichiers internes, nettoyes sinon toutes les 60 minutes
call "%KAFKA_DOSSIER%\bin\windows\kafka-server-start.bat" "%KAFKA_DOSSIER%\config\server.properties" ^
 --override log.retention.ms=-1 ^
 --override log.cleaner.enable=false ^
 --override metadata.log.max.snapshot.interval.ms=0 ^
 --override metadata.log.max.record.bytes.between.snapshots=9223372036854775807 ^
 --override metadata.max.retention.ms=-1 ^
 --override metadata.max.retention.bytes=-1 %*
