# Monthly payroll

A web application that works out a month of payroll under Colombian law. You record overtime and leave, each payslip is recalculated on the spot, and closing the month turns it into a record that no longer changes.

**Java 21, Spring Boot 3, Hibernate/JPA, Liquibase, Angular 22.** Runs on H2 with no setup, or on SQL Server.

![A month of payroll with the payslip of one employee](docs/month.png)

## The problem it solves

In July 2026 the law changed twice in the same month:

| From | What changed | Overtime hour, weekday | Overtime hour, Sunday |
|---|---|---:|---:|
| July 1 | Sundays and holidays pay a 90% surcharge, up from 80% | 13,125 | 22,575 |
| July 15 | The week goes from 44 to 42 hours, so a month has 210 hours and not 220 | 13,750 | 23,650 |

<sub>Pesos for one hour, with a monthly salary of 2,310,000.</sub>

One value per year is not enough. Here the legal values have a start date, and each hour is paid with the ones in force **on the day it was worked**. In the screenshot, the hours of July 10 and July 22 are the same kind and pay different amounts.

## Decisions worth a look

- **The calculation is a plain class.** [`PayslipCalculator`](backend/src/main/java/io/github/diegovinascodev/payroll/calculation/PayslipCalculator.java) knows nothing about the database or the web. Money is `BigDecimal`, each line is rounded once, and the totals are the sum of the lines, so a printed payslip always adds up.
- **A closed month is a copy.** Closing stores every line with the name and salary of that day. A later raise changes the open months and leaves the closed ones alone.
- **Nobody can add hours to a month that somebody else is closing.** Both operations lock the same row, so the late one waits and is refused. [A test](backend/src/test/java/io/github/diegovinascodev/payroll/payrun/PayRunApiTest.java) holds the lock and checks it.
- **Laws change through Liquibase.** There is no screen to edit them: each change is a reviewed file that can be undone.
- **The server answers with codes, the screen with sentences.** `SUNDAY_NEEDS_SUNDAY_TYPE` becomes "That day is a Sunday. Choose one of the Sunday types", in English or Spanish.

## Run it

You need Java 21 and Node 24. In one terminal:

```bash
cd backend && ./mvnw spring-boot:run
```

In another one:

```bash
cd frontend && npm install && npm start
```

Open http://localhost:4200. It starts with invented people and an open month, and the data goes back to the start when the server restarts.

<details>
<summary>With SQL Server</summary>

```bash
export DB_PASSWORD='choose a strong one'
docker compose up -d
docker compose exec db /opt/mssql-tools18/bin/sqlcmd -C -S localhost -U sa -P "$DB_PASSWORD" -Q "CREATE DATABASE payroll"
cd backend && SPRING_PROFILES_ACTIVE=sqlserver ./mvnw spring-boot:run
```

</details>

## Tests

```bash
cd backend && ./mvnw test
cd frontend && npm test -- --watch=false
```

The backend tests cover the legal limits one by one (two minimum wages for the transport allowance, each step of the solidarity fund, the 25 wage ceiling) and go through the API with a real database.

## Rules and where they come from

| Rule | Value in 2026 | Source |
|---|---|---|
| Transport allowance | 249,095, up to 2 minimum wages | [Decree 1470 of 2025](https://cancilleria.gov.co/normograma/compilacion/docs/decreto_1470_2025.htm) |
| Sundays and holidays | 80%, then 90% from July 1 | Law 2466 of 2025 |
| Working week | 44 hours, then 42 from July 15 | Law 2101 of 2021 |
| Health and pension | 4% each, on up to 25 minimum wages | Law 1122 of 2007, Law 797 of 2003 |
| Solidarity fund | 1% to 2%, from 4 minimum wages | Law 797 of 2003 |

## What it leaves out

Income tax withholding, employer contributions, severance and bonuses, sick leave, and users with permissions. It is a personal project to show how I work, not a product to pay real people with.

<details>
<summary><b>Leer en español</b></summary>

<br>

Aplicación web que liquida un mes de nómina con las reglas de Colombia. Registras horas extra y licencias, cada desprendible se recalcula al instante, y al cerrar el mes queda como un registro que ya no cambia.

**El problema que resuelve.** En julio de 2026 la ley cambió dos veces en el mismo mes: el 1 de julio el recargo dominical subió del 80 % al 90 %, y el 15 de julio la semana pasó de 44 a 42 horas. Por eso los valores de ley tienen fecha de inicio, y cada hora se paga con los que regían **el día en que se trabajó**.

**Decisiones que vale la pena mirar**

- El cálculo es una clase sola, sin base de datos ni web. El dinero va en `BigDecimal`, cada línea se redondea una vez y los totales son la suma de las líneas.
- Un mes cerrado es una copia. Un aumento posterior cambia los meses abiertos y deja quietos los cerrados.
- Nadie puede agregar horas a un mes que otra persona está cerrando.
- Las leyes cambian por Liquibase, con archivos que se revisan y se pueden deshacer.

**Qué no incluye:** retención en la fuente, aportes del empleador, prestaciones, incapacidades ni usuarios con permisos. Es un proyecto personal para mostrar cómo trabajo.

Para correrlo sigue los comandos de [Run it](#run-it). La pantalla está en español y en inglés.

</details>
