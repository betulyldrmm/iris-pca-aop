#!/usr/bin/env bash
# Derle (AspectJ ile), testleri calistir ve uygulamayi baslat
set -e
mvn -q clean package
java -jar target/iris-pca-aop.jar "$@"
