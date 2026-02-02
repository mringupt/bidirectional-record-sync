#!/bin/bash
# Compile and run without Maven

cd "$(dirname "$0")"



mkdir -p out

javac -d out src/main/java/syncservice/constants/*.java \
             src/main/java/syncservice/model/*.java \
             src/main/java/syncservice/queue/*.java \
             src/main/java/syncservice/store/*.java \
             src/main/java/syncservice/ratelimit/*.java \
             src/main/java/syncservice/api/*.java \
             src/main/java/syncservice/worker/*.java \
             src/main/java/syncservice/*.java \
              src/main/java/syncservice/dataOrchestrator/*.java \


# Run
java -cp out syncservice.Main

