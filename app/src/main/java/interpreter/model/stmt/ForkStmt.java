package interpreter.model.stmt;

import interpreter.model.PrgState;
import interpreter.model.adt.MyStack;

import java.util.Optional;

public record ForkStmt(IStmt body) implements IStmt {
    @Override
    public Optional<PrgState> execute(PrgState parent) {
        PrgState child = new PrgState(
                new MyStack<>(),
                parent.getSymTable().copy(),
                parent.getOut(),
                parent.getFileTable(),
                parent.getHeap(),
                body
        );

        return Optional.of(child);
    }

    @Override
    public String toString() {
        return "fork(" + body + ")";
    }
}
