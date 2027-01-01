package com.librarymas.agents;
import com.librarymas.Db; import jade.lang.acl.ACLMessage; import jade.core.behaviours.TickerBehaviour;

public class NotificationAgent extends ServiceAgent {
    public NotificationAgent(Db db) { super(db); }
    @Override protected void setup() {
        super.setup();
        remind();
        addBehaviour(new TickerBehaviour(this, 3_600_000) { protected void onTick() { remind(); } });
    }
    private void remind() {
        try {
            db.update("""
              INSERT INTO notifications(member_id,message)
              SELECT member_id, msg FROM (SELECT member_id, CASE WHEN due<date('now','localtime') THEN 'OVERDUE: loan #' ELSE 'Due soon: loan #' END||id||' (due '||due||')' AS msg
                FROM loans WHERE returned IS NULL AND due<=date('now','localtime','+2 days'))
              WHERE NOT EXISTS(SELECT 1 FROM notifications n WHERE n.message=msg)""");
        } catch (Exception e) { e.printStackTrace(); }
    }
    @Override protected void serve(ACLMessage m, String action, String[] a) throws Exception {
        switch (action) {
            case "list" -> { remind(); done(m, db.query("SELECT n.id,m.name,message,created,CASE WHEN message LIKE 'OVERDUE%' THEN 'Overdue' WHEN message LIKE 'Due soon%' THEN 'Reminder' WHEN message LIKE 'Reserved%' THEN 'Reservation' WHEN message LIKE 'Borrowing%' THEN 'Borrowing' ELSE 'System' END FROM notifications n JOIN members m ON m.id=member_id WHERE m.name||' '||message LIKE ? ORDER BY n.id DESC", "%" + a[1] + "%")); }
            case "send" -> { db.update("INSERT INTO notifications(member_id,message) VALUES(?,?)", a[1], a[2]); done(m, "Sent"); }
            default -> super.serve(m, action, a);
        }
    }
}
