# LibraryMAS
Java 17, JADE 4.6.1, Swing, SQLite, Maven.

## Run
NetBeans: File > Open Project > LibraryMAS > Run Project. The first run needs internet for Maven.
Data is kept in `<user home>/.librarymas/library.db`.

## Agents
```mermaid
flowchart LR
 GUI -->|O2A queue| Coordinator
 Coordinator --> Book & Member & Loan & Reservation & Notification
 Loan -->|eligible?| Member
 Loan -->|available?| Book
 Loan -->|confirm| Notification
 Loan -->|returned| Reservation --> Notification
```
Messages are FIPA-Request: REQUEST, then INFORM, REFUSE or FAILURE, with a 5 s timeout.
Borrowing: Coordinator > Loan > Member > Book > Notification.
Coordinator forwards GUI calls; Book and Member own their records; Loan handles borrowing, returns, fines, statistics and settings; Reservation runs the FIFO queue; Notification stores messages and due/overdue reminders.

## Database
Tables: books, members, loans, reservations, notifications, settings (schema in `Db.java`).

## Manual test
Register a member, add a one-copy book, lend it, reserve it for another member, return it, then check Notifications. Restart to confirm the data is still there.
