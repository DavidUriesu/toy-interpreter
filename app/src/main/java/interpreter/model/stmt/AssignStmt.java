package interpreter.model.stmt;

import interpreter.exceptions.MyException;
import interpreter.exceptions.StatementException;
import interpreter.model.PrgState;
import interpreter.model.exp.IExp;
import interpreter.model.value.IValue;

import java.util.Optional;

public record AssignStmt(String id, IExp exp) implements IStmt {
    @Override
    public Optional<PrgState> execute(PrgState state) throws MyException {
        var symTable = state.getSymTable();

        if (!symTable.isDefined(id)) {
            throw new StatementException("Variable " + id + " was not declared");
        }

        IValue value = exp.eval(symTable, state.getHeap());

        if (!value.getType().equals(symTable.lookup(id).getType())) {
            throw new StatementException("Assigned value does not match the type of variable " + id);
        }

        symTable.update(id, value);
        return Optional.empty();
    }

    @Override
    public String toString() {
        return id + " = " + exp;
    }
}
