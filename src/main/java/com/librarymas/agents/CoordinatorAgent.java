package com.librarymas.agents;
import com.librarymas.Db;
import jade.core.behaviours.CyclicBehaviour;
import java.io.Serializable; import java.util.concurrent.CompletableFuture;

/** Entry point for the GUI: takes calls from the O2A queue and forwards them as ACL requests. */
public class CoordinatorAgent extends ServiceAgent {
    public final java.util.concurrent.CountDownLatch ready = new java.util.concurrent.CountDownLatch(1);
    public record Call(String agent, String[] args, CompletableFuture<Serializable> result) {}
    public CoordinatorAgent(Db db) { super(db); }
    @Override protected void setup() {
        setEnabledO2ACommunication(true, 0);
        ready.countDown();
        addBehaviour(new CyclicBehaviour(this) {
            public void action() {
                Call c = (Call) getO2AObject();
                if (c == null) { block(); return; }
                ask(c.agent(), c.result()::complete, e -> c.result().completeExceptionally(new Exception(e)), c.args());
            }
        });
    }
}
