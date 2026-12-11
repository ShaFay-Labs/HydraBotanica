# HydraBotanica

A Java Swing and Object-Oriented Programming (OOP) plant care and watering automation application featuring an AI-assisted plant advisor, photo-scan schedule population, reminder tracking, priority filtering, and persistent local storage.

**Repository:** [https://github.com/Shafay-Labs/HydraBotanica](https://github.com/Shafay-Labs/HydraBotanica)  
**Latest Release:** `HydraBotanica v1.0.0`

---

## Overview

**HydraBotanica** is a desktop application built with Java (100% Java codebase) and Swing UI that helps users organize plant care schedules, watering intervals, and reminders. Designed around OOP principles and modular service/engine layers, it models distinct plant types, automates care suggestions and scan-based schedule calculations, and persists plant/schedule records locally.

---

## Core Features & Functionality

* **Object-Oriented Plant Hierarchy:** Dedicated plant classes such as `FoliagePlant`, `VegetablePlant`, `FernPlant`, and `ShrubPlant` to represent different plant types and care characteristics.
* **AI Plant Advisor & Photo-Scan Auto-Population:** `AiPlantAdvisorService` and `PlantCareAdvice` handle species/common name identification, growth type/species details, watering frequency days, care guidance, and full-cycle reminder date and time calculations (`LocalDateTime.now().plusDays(waterEveryDays)`).
* **Care Automation & Reminder Engine:** `CareConstants`, `CareController`, and `Main` manage reminder scheduling, sample/plan initialization, care rules, and application workflows.
* **Swing Desktop User Interface:** Interactive UI views and controls for managing plants, reviewing schedules, applying priority filtering, and viewing advisor guidance.
* **Persistent Local Storage:** Saves and loads application data through `hydrabotanica_data.txt` so care plans and schedules persist across sessions.
* **Packaged Release & Executable JAR:** Includes the built `HydraBotanica.jar` artifact and `HydraBotanica v1.0.0` release for running the application directly.

---

## Project Structure

```text
HydraBotanica/
├── .idea/                                      # IntelliJ IDEA project configuration
├── HydraBotanica.app/
│   └── HydraBotanica_jar/
│       ├── HydraBotanica.jar                   # Built executable JAR file
│       └── hydrabotanica_data.txt              # Persistent data file alongside JAR
├── META-INF/                                   # JAR manifest and metadata
├── src/
│   └── hydrabotanica/
│       ├── ai/
│       │   ├── AiPlantAdvisorService.java      # Plant scan & full-cycle reminder logic
│       │   └── PlantCareAdvice.java            # Plant care advice & recommendations
│       ├── engine/
│       │   ├── CareConstants.java              # Care thresholds & constants
│       │   ├── CareController.java             # Core care & schedule controller
│       │   └── Main.java                       # Application entry point & setup
│       └── ...                                 # Plant subclasses, UI panels, & models
├── HydraBotanica.iml                           # IntelliJ module configuration
└── hydrabotanica_data.txt                      # Root persistent data file
Running the Application
Using the Packaged JAR (HydraBotanica.jar)
Ensure Java (JDK/JRE) is installed on your machine.

Open a terminal or command prompt inside the folder containing HydraBotanica.jar (such as HydraBotanica.app/HydraBotanica_jar).

Run:

Bash
java -jar HydraBotanica.jar
When launched from a directory, the application reads and updates hydrabotanica_data.txt in that folder.

Contributors & Maintainers
ShaFay-Labs (Muhammad Shaffay)

SaifullahJamshed (Saifullah Jamshed)
