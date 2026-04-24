#!/usr/bin/env bash
# =============================================================
# build.sh  –  Compila y ejecuta el proyecto de matrices
# =============================================================
set -e

SRC_DIR="src/main/java"
OUT_DIR="out"
JAR="matmul.jar"
MAIN="co.edu.uniquindio.matmul.Main"

echo "▶  Compilando..."
mkdir -p "$OUT_DIR"

find "$SRC_DIR" -name "*.java" > sources.txt
javac -encoding UTF-8 -d "$OUT_DIR" @sources.txt
rm sources.txt

echo "▶  Empaquetando JAR..."
jar cfe "$JAR" "$MAIN" -C "$OUT_DIR" .

echo "▶  Ejecutando benchmark y generando reporte..."
java -Xmx1g -jar "$JAR"

echo ""
echo "✔  Todo listo. Abra data/results/reporte.html en su navegador."