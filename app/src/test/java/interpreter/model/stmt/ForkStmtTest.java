package interpreter.model.stmt;

import interpreter.exceptions.MyException;
import interpreter.model.PrgState;
import interpreter.model.exp.ValueExp;
import interpreter.model.value.IntValue;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ForkStmtTest {
    @Test
    void forkCopiesVariablesAndSharesProgramResources() throws MyException {
        var body = new AssignStmt("v", new ValueExp(new IntValue(32)));
        var parent = PrgState.of(new ForkStmt(body));
        parent.getSymTable().put("v", new IntValue(10));

        PrgState child = parent.oneStep().orElseThrow();

        assertNotEquals(parent.getId(), child.getId());
        assertNotSame(parent.getExeStack(), child.getExeStack());
        assertNotSame(parent.getSymTable(), child.getSymTable());
        assertSame(parent.getHeap(), child.getHeap());
        assertSame(parent.getOut(), child.getOut());
        assertSame(parent.getFileTable(), child.getFileTable());

        assertEquals(new IntValue(10), child.getSymTable().lookup("v"));
        child.oneStep();

        assertEquals(new IntValue(32), child.getSymTable().lookup("v"));
        assertEquals(new IntValue(10), parent.getSymTable().lookup("v"));
    }
}