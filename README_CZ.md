# Bobíkův Client — Fabric 1.21.11

Červený ClickGUI prototyp pro Minecraft Java 1.21.11 + Fabric.

## Co projekt obsahuje
- Otevření GUI klávesou **Right Shift**
- Kategorie PVP, Donut, Base Finding, Render, Movement, Utility a Configs
- Červené/černé rozhraní ve stylu Bobík
- Přepínatelné položky modulů a stav ON/OFF

## Důležité
Tohle je zatím **funkční GUI prototyp**, ne hotový cheat. Přepínače ukládají pouze lokální stav v menu. Neprovádí automatické útoky, obcházení anti-cheatu, skenování DonutSMP ani hledání cizích základen. Názvy Crystal Aura, Anchor Aura, Base Finder a Sus Chunk jsou v této verzi pouze položky rozhraní.

## Požadavky
- Minecraft Java 1.21.11
- Fabric Loader 0.18.1 nebo novější kompatibilní verze
- Java JDK 21
- Gradle 8.14+ (pokud nemáš wrapper)

## Sestavení
Ve složce projektu spusť:

```bash
gradle build
```

Výsledný mod bude v `build/libs/` jako `bobikuv-client-1.0.0.jar`.

## Instalace
Zkopíruj výsledný JAR do složky `.minecraft/mods`. Ve hře stiskni **Right Shift**.

Verze závislostí vychází z dokumentace Fabric pro Minecraft 1.21.11.
