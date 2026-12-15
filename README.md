# ADNU ERC Simulation System

![Java](https://img.shields.io/badge/Java-17%2B-blue?logo=openjdk&logoColor=white) ![Interface](https://img.shields.io/badge/Interface-Console-lightgrey)

## Overview

The **ADNU Electronic Resources Center (ERC) Simulation System** is a Java console application that models selected day-to-day operations of the Electronic Resources Center of Ateneo de Naga University. It allows an operator to manage computer resources, student sessions, document services, and related transactions through an interactive menu.

The project was developed as a final requirement for **CSMC211 – Object-Oriented Programming & Design**. It demonstrates how object-oriented concepts can be applied to a real-world-inspired system.

## Features

- **Resource Management** – Monitor 32 computer seats and one printer, and change available resources to maintenance status or restore them to availability.
- **Session Management** – Start, renew, transfer, and end computer sessions; view active sessions and session history.
- **Document Services** – Simulate printing, scanning, photocopying, and paper bundle purchases with automatic cost calculation.
- **Transaction Processing** – Validate payments, calculate change, display receipts, and record transaction status.
- **Penalty Settlement** – Calculate overtime penalties, record unpaid penalties when sessions end, and settle them through simulated payments.
- **System Reports** – View computer session records, collected and outstanding penalties, document service records, paper purchases, and revenue summaries.
- **Simulation Clock** – Use Philippine local time or a fixed starting date and time, and advance the clock manually to demonstrate time-dependent operations.

## Getting Started

### Requirements

- Java Development Kit (JDK) 17 or newer
- A terminal or command prompt; an ANSI-compatible terminal is recommended for the live dashboard
- Git (optional, for cloning the repository)

### Installation

Clone the repository and open its root directory:

```bash
git clone https://github.com/vonjjustin/adnu-erc-simulation.git
cd adnu-erc-simulation
```

Alternatively, download the repository using **Code → Download ZIP** on GitHub, extract it, and open a terminal in the extracted project directory.

### Compile and Run

Check that the Java compiler and runtime are installed:

```bash
java -version
javac -version
```

From the repository root, compile all Java source files:

```bash
javac --release 17 -encoding UTF-8 -d out app/*.java resources/*.java services/*.java sessions/*.java transactions/*.java
```

The command works in common terminals with `javac` available on the PATH. It creates an `out/` directory for compiled class files.

Run the application:

```bash
java -cp out app.ERCSystem
```

For terminals that do not display ANSI colors or cursor positioning correctly, use plain mode:

```bash
java -cp out app.ERCSystem --plain
```

For a demonstration at a fixed time during ERC operating hours, run:

```bash
java -cp out app.ERCSystem --plain --start=2026-12-10T09:00
```

Remove `--plain` or use `--live` instead to display the live dashboard. The fixed starting time remains unchanged until the clock is manually advanced. Use `--start=YYYY-MM-DDTHH:MM` to choose another starting time.

## Main Menu

| Option | Function |
| --- | --- |
| `1` | Computer Sessions |
| `2` | Document Services |
| `3` | Penalty Settlement |
| `4` | Resource Management |
| `5` | System Reports |
| `6` | Advance Clock |
| `0` | Exit System |

Enter the corresponding number and press Enter. Follow the prompts in each submenu. Press Enter again when prompted to continue. Most submenus provide `0` to go back or cancel an operation.

## Simulation Parameters

### Computer Sessions

| Parameter | Implemented rule |
| --- | --- |
| Computer seats | 32 (numbered 1–32) |
| Printer | 1 |
| Operating hours | Monday–Saturday, 9:00 AM–6:00 PM (Philippine time); closed Sunday |
| Standard session | 120 minutes, capped at closing time |
| Renewal | Before the current deadline; extends to up to 120 minutes from renewal time, capped at closing |
| Seat transfer | Before the current deadline; starts a new seat-use interval, capped at closing, within the same session record |
| Overtime penalty | PHP 10 once overdue, plus PHP 10 for every full hour beyond the deadline |

The dashboard distinguishes available, occupied, maintenance, and overdue seats. A seat remains occupied until its session is ended. At the exact deadline, there is no overtime charge, but renewal and transfer are no longer allowed.

For example, a session starting at 9:00 AM has a deadline of 11:00 AM. Ending it at 11:30 AM incurs PHP 10; ending it at 12:00 PM incurs PHP 20.

### Document Service Rates

All amounts are in Philippine pesos (PHP).

| Service | Type | Rate per page |
| --- | --- | ---: |
| Printing | Black and white | 2.00 |
| Printing | Colored – minimum coverage | 3.00 |
| Printing | Colored – half coverage | 6.00 |
| Printing | Colored – full coverage | 10.00 |
| Scanning | Document scanning | 10.00 |
| Photocopy | Black and white | 3.00 |
| Photocopy | Colored | 10.00 |

Photocopying supports short and A4 paper. The document service menu also offers paper purchases:

| Paper size | Sheets per bundle | Price per bundle (PHP) |
| --- | ---: | ---: |
| Short (8.5 × 11) | 7 | 5.00 |
| Long (8.5 × 13) | 6 | 5.00 |
| A4 | 6 | 5.00 |

These values describe the implemented simulation, not independently verified current ERC policies or prices.

## Project Structure

```text
adnu-erc-simulation/
├── app/
│   ├── Dashboard.java
│   ├── ERCMenu.java
│   └── ERCSystem.java
├── resources/
│   ├── Computer.java
│   ├── ComputerInventory.java
│   ├── ERCResource.java
│   ├── Printer.java
│   └── Student.java
├── services/
│   ├── DocumentService.java
│   ├── PhotocopyService.java
│   ├── PrintingService.java
│   └── ScanningService.java
├── sessions/
│   ├── ComputerSession.java
│   ├── SeatTransfer.java
│   ├── SessionAction.java
│   └── SessionRenewal.java
├── transactions/
│   ├── Charge.java
│   ├── PaperPurchase.java
│   ├── Penalty.java
│   └── Transaction.java
├── uml-diagrams/
│   ├── app.png
│   ├── overall.png
│   ├── resources.png
│   ├── services.png
│   ├── sessions.png
│   └── transactions.png
├── .gitattributes
├── .gitignore
├── manuscript.pdf
├── README.md
└── TESTING.md
```

| Package | Responsibility |
| --- | --- |
| [`app`](app/) | Program entry point, system coordination, dashboard, and menu-based operations |
| [`resources`](resources/) | Computer inventory, resource availability, printer, and student identity |
| [`services`](services/) | Document service types, page quantities, and rates |
| [`sessions`](sessions/) | Session lifecycle, time limits, renewals, and seat transfers |
| [`transactions`](transactions/) | Charge calculation, paper purchases, penalties, payments, and transaction records |

The system contains 20 Java source files: 16 concrete classes, 4 abstract classes, 1 interface, and 6 nested enums.

## UML Class Diagrams

| Package | Diagram |
| --- | --- |
| `overall` | [overall.png](uml-diagrams/overall.png) |
| `app` | [app.png](uml-diagrams/app.png) |
| `resources` | [resources.png](uml-diagrams/resources.png) |
| `services` | [services.png](uml-diagrams/services.png) |
| `sessions` | [sessions.png](uml-diagrams/sessions.png) |
| `transactions` | [transactions.png](uml-diagrams/transactions.png) |

## Object-Oriented Design

| OOP concept | Application in the system |
| --- | --- |
| Encapsulation | Private fields and controlled methods manage resource status, session details, and transaction state. |
| Inheritance | `Computer` and `Printer` extend `ERCResource`; document service subclasses extend `DocumentService`, which extends `Charge`. |
| Polymorphism | `Charge.calculateCost()` and `DocumentService.getRate()` allow different charge and service types to provide their own calculations. `SessionAction` also supports different session operations. |
| Abstraction | Abstract classes such as `ERCResource`, `DocumentService`, `SessionAction`, and `Charge` define shared behavior; the `Chargeable` interface defines a cost-calculation contract. |
| Object relationships | A `ComputerSession` links a `Student` and a `Computer`; a `Transaction` links a `Student` and owns a collection of charges. |

## Testing

See [TESTING.md](TESTING.md) for a quick demonstration and manual test scenarios covering sessions, resource availability, service rates, payments, penalties, and reports. All 20 manual test cases passed when run against the compiled program in `--plain` mode with a fixed `--start` time.

## Scope and Limitations

- The system is an academic simulation, not an official or production-ready ERC application.
- All records are stored in memory and reset when the program exits.
- Document services and payments are simulated; no actual printer, scanner, payment gateway, or university database is connected.
- Operations are performed manually through the console. There is no login system or multi-user interface.
- Page counts, bundle quantities, and payment amounts have no upper limit.

See Chapter 5 of [manuscript.pdf](manuscript.pdf) for the full discussion of limitations and planned improvements.

## Academic Context

**Course:** CSMC211 – Object-Oriented Programming & Design  
**Institution:** Ateneo de Naga University  
**Project:** ADNU ERC Simulation System  
**Development:** Created by the Project Team (Dave Joshua P. Esperida, Von Justin L. Estayani, Jared Matthieu D. Flores, Tresha Mae B. Labrador)
