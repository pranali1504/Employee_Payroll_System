# 💼 Employee Payroll Management System

A console-based Employee Payroll Management System developed using **Core Java**, **JDBC**, and **MySQL**. The application helps manage employees, salary components, payroll processing, payslip generation, and reports.

## 🚀 Features

* Add and view employees
* Add salary components (Earnings & Deductions)
* Run monthly payroll
* Generate employee payslips
* Monthly payroll summary report
* Department-wise salary report
* Automatic tax (TDS) calculation
* JDBC Transaction support
* DAO Design Pattern

## 🛠️ Tech Stack

* Java 17
* JDBC
* MySQL 8
* Eclipse IDE

## 🏗️ Project Architecture

```text
Main
 ↓
Service Layer
 ↓
DAO Layer
 ↓
MySQL Database
```

## ▶️ How to Run

1. Clone the repository
2. Open the project in Eclipse
3. Add MySQL Connector JAR to Referenced Libraries
4. Create the database and tables in MySQL
5. Update database credentials in `DBConnection.java`
6. Run `Main.java` as Java Application

## 💰 Payroll Formula

```text
Gross Salary = Basic Salary + Earnings

Net Salary = Gross Salary - (Deductions + Tax)
```

## 📌 Design Patterns Used

* DAO Pattern
* Singleton Pattern

## 👩‍💻 Author

**Pranali Raikar**

