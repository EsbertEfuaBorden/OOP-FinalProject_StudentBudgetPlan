# Student Budget & Expense Planner

A JavaFX desktop application that helps students manage their finances by tracking expenses, setting budgets, monitoring spending and viewing financial summaries.

## Features
- Dashboard with financial overview and spending charts.
- Expense tracking and categorisation.
- Monthly and category-based budget management.
- Budget alerts and spending summaries.
- Navigation between Dashboard, Expenses, Budget and Summary.

## Technologies Used
- Java 21
- JavaFX 21.0.6
- Maven
- Git and GitHub

## Prerequisites

Install:
- Java JDK 21
- Apache Maven 3.9 or later
- Git

Check your installed versions:

```bash
java -version
mvn -version
git --version
```

## Getting Started

### 1. Clone the repository

```bash
git clone https://github.com/EsbertEfuaBorden/OOP-FinalProject_StudentBudgetPlan.git
```

### 2. Enter the project directory

```bash
cd OOP-FinalProject_StudentBudgetPlan
```

### 3. Switch to the redesigned UI branch

```bash
git checkout esbert/financial-dashboard
git pull origin esbert/financial-dashboard
```

### 4. Run the application

```bash
mvn clean javafx:run
```

Maven automatically downloads the required dependencies and launches the application.

## Project Structure

- **gui:** JavaFX screens, navigation and visual components.
- **logic:** Financial calculations, wallet management, budgets and summaries.
- **model:** Expenses, categories and alerts.
- **resources:** Application styling and other resources.

## Building the Project

Compile without launching:

```bash
mvn clean compile
```

Launch:

```bash
mvn javafx:run
```

## Team Contributions

Developed collaboratively by Esbert Borden, Luther Sarfo and Latia Iradukunda as part of the Object-Oriented Programming course at Ashesi University.