# RescueX - Smart Emergency Response and Ambulance Dispatch System

A console project using **Java (OOP), MySQL (DBMS), JDBC and Multithreading**.

## How to run

You need: JDK 17 or higher, MySQL Server, and MySQL Connector/J.

1. **Start MySQL Server.** The program creates the database, tables and starting data itself.
2. **Add the JDBC driver.** Download Connector/J from https://dev.mysql.com/downloads/connector/j/
   (choose "Platform Independent"), unzip it, and copy the `.jar` file into the `lib` folder.
3. **Set your password.** In `src/DBConnection.java`, change `PASSWORD` to your MySQL password.
4. **Run.** Windows: double-click `run.bat`. Linux/macOS: `sh run.sh`.

In IntelliJ or Eclipse: open the folder, mark `src` as the source folder,
add the jar as a library, and run `Main`.

**If you ran an older version:** the `hospitals` table now has an `area` column, so delete the old
database once in MySQL Workbench (`DROP DATABASE IF EXISTS rescuex;`). The program creates it again.

## Menu

| Option | Work |
|---|---|
| 1 | Add emergency call (choose area, severity, hospital) |
| 2 | Add 5 sample calls |
| 3 | Dispatch ambulances (threads) |
| 4, 5, 6 | View calls, ambulances, hospitals |
| 7 | Reset data (calls cleared, ambulances free, beds back to starting values for the first 2 hospitals) |
| 8 | Search calls by status or by severity |
| 9 | Edit a pending call (location, severity, hospital) |
| 10 | Add a hospital (name, area, beds) |
| 11 | Add an ambulance (vehicle number, type) |
| 12 | Summary report (totals using COUNT, SUM, GROUP BY) |

## Demo steps (for evaluation)

1. Choose `7` (reset data).
2. Choose `2` (add 5 sample calls).
3. Choose `4` (all calls are PENDING).
4. Choose `3` (dispatch). Severity 1 calls go first, 3 ambulances work together.
5. Choose `4` and `6` (calls are COMPLETED, free beds have reduced).
6. Choose `12` (summary report), `8` (search), `10` and `11` (add a hospital and an ambulance).

There are 9 beds in total. When they are used up, new calls stay PENDING. Choose `7` to reset.
Reset also fixes ambulances left busy if you close the program during a dispatch.

## How it works

    Main (menu) --> DispatchCenter (threads) --> RescueDAO (SQL) --> MySQL

1. A call is saved in the database as `PENDING`, with the hospital the patient chose
   (or no hospital if they enter `0`).
2. On dispatch, pending calls go into a priority queue.
3. A thread takes the most critical call, books a free ambulance and a hospital bed.
   If the chosen hospital is full, or no hospital was chosen, the **nearest** hospital with a
   free bed is used. Distance is calculated from the areas (see `Area.java`).
4. Ambulance: `AVAILABLE` -> `EN_ROUTE` -> `BUSY` -> `AVAILABLE`.
5. Call: `PENDING` -> `DISPATCHED` -> `COMPLETED`.

## Files

| File | Work |
|---|---|
| `Main.java` | Menu and user input |
| `DBConnection.java` | Connects Java to MySQL |
| `RescueDAO.java` | All SQL queries |
| `DispatchCenter.java` | Multithreading and dispatch logic |
| `EmergencyCall.java` | One emergency request |
| `Ambulance.java` | Abstract parent class |
| `BasicAmbulance.java`, `AdvancedAmbulance.java` | Child classes |
| `Hospital.java` | Hospital data (name, area, free beds) |
| `Area.java` | List of areas and the distance between two areas |
| `DatabaseSetup.java` | Creates tables and starting data at startup |
| `database.sql` | Optional: same setup as SQL. Running it deletes the old database |

## Where each concept is used

| Concept | Where |
|---|---|
| Class and object | All files |
| Encapsulation | Private fields with getters in `EmergencyCall`, `Hospital` |
| Inheritance | `BasicAmbulance extends Ambulance` |
| Abstraction | `abstract class Ambulance` |
| Polymorphism | `ambulance.getType()` and `getEquipment()` give different answers |
| Interface | `EmergencyCall implements Comparable` |
| Exception handling | `try-catch`, try-with-resources |
| Collections | `ArrayList`, `PriorityBlockingQueue` |
| Multithreading | `ExecutorService` with 3 threads |
| Synchronization | `synchronized assignNext()` |
| Atomic variable | `AtomicInteger completed` |
| JDBC | `Connection`, `PreparedStatement`, `ResultSet` |
| DBMS | Primary key, foreign key, CHECK, LEFT JOIN, transaction |

## Database tables

- `ambulances` (**id**, vehicle_no, type, status)
- `hospitals` (**id**, name, available_beds)
- `emergency_calls` (**id**, patient_name, location, severity, status, *ambulance_id*, *hospital_id*)

Bold = primary key, italic = foreign key.
One ambulance or hospital can appear in many calls (one-to-many).

## Common viva questions

**1. What is JDBC?**
Java Database Connectivity. It is the Java API used to connect to a database and run SQL.

**2. What are the JDBC steps here?**
Get a connection, prepare the statement, set the values, execute, read the result, close.
try-with-resources closes everything automatically.

**3. Why PreparedStatement?**
It is safe from SQL injection and values are easy to fill using `?`.

**4. executeQuery vs executeUpdate?**
`executeQuery` is for SELECT. `executeUpdate` is for INSERT, UPDATE and DELETE.

**5. What is a transaction? Where is it used?**
A group of queries that all succeed or all fail. In `assign()`, using `commit` and `rollback`.

**6. Why synchronized?**
Without it, two threads could book the same ambulance (a race condition).

**7. How is priority decided?**
`compareTo()` puts the smaller severity number first. For equal severity, the older call goes first.

**8. Why PriorityBlockingQueue and not PriorityQueue?**
It is the thread-safe version of PriorityQueue.

**9. Is the travel real?**
No. `Thread.sleep()` simulates travel time. GPS can be added in future.

**10. How is the nearest hospital found?**
`findNearestHospital()` reads every hospital with a free bed, calls `Area.distance()` for each,
and keeps the smallest. If two are equally near, the first one (smaller ID) is kept.

**11. Why can a call be edited only while PENDING?**
After dispatch, an ambulance and a bed are already booked. The `UPDATE` has
`WHERE id = ? AND status = 'PENDING'`, so a dispatched call is never changed.

**12. What do COUNT, SUM and GROUP BY do in the summary?**
`COUNT(*)` counts rows, `SUM()` adds a column, `GROUP BY status` makes one result row per status.

**13. How does `executeUpdate()` help in editing?**
It returns the number of changed rows. 1 means the call was updated, 0 means nothing matched.

## Limitations

- Calls added are dispatched only when you choose option 3.
- A critical call gets the first free ambulance, not always an ADVANCED one.
- Area positions are simple grid numbers, not real GPS. Distance = horizontal gap + vertical gap.
- Reset restores beds only for the first 2 hospitals (the starting ones).
- A bed is reserved only at dispatch, so higher priority calls get it first.
- The nearest ambulance is not chosen, only the nearest hospital.
- Beds are not released automatically (patients are assumed to stay admitted).
