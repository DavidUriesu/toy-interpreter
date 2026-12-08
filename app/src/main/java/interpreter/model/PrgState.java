package interpreter.model;

import interpreter.exceptions.MyException;
import interpreter.exceptions.StatementException;
import interpreter.model.adt.*;
import interpreter.model.stmt.IStmt;
import interpreter.model.value.IValue;
import interpreter.model.value.StringValue;

import java.io.BufferedReader;
import java.util.Optional;
import java.util.TreeMap;

public class PrgState {
    private IStack<IStmt> exeStack;
    private IDictionary<String, IValue> symTable;
    private IList<IValue> out;
    private IDictionary<StringValue, BufferedReader> fileTable;

    private final IStmt originalProgram;
    private final IHeap heap;

    private static int nextId = 1;
    private final int id;

    public PrgState(IStack<IStmt> exeStack,
                     IDictionary<String, IValue> symTable,
                     IList<IValue> out,
                     IDictionary<StringValue, BufferedReader> fileTable,
                     IHeap heap,
                     IStmt program) {
        this.exeStack = exeStack;
        this.symTable = symTable;
        this.out = out;
        this.fileTable = fileTable;
        this.heap = heap;
        this.originalProgram = program;

        this.id = newId();

        exeStack.push(program);
    }

    public IStack<IStmt> getExeStack() {
        return exeStack;
    }

    public void setExeStack(IStack<IStmt> exeStack) {
        this.exeStack = exeStack;
    }

    public IDictionary<String, IValue> getSymTable() {
        return symTable;
    }

    public void setSymTable(IDictionary<String, IValue> symTable) {
        this.symTable = symTable;
    }

    public IList<IValue> getOut() {
        return out;
    }

    public void setOut(IList<IValue> out) {
        this.out = out;
    }

    public IStmt getOriginalProgram() {
        return originalProgram;
    }

    public static PrgState of(IStmt program) {
        return new PrgState(
                new MyStack<>(),
                new MyDictionary<>(),
                new MyList<>(),
                new MyDictionary<>(),
                new MyHeap(),
                program
        );
    }

    public IDictionary<StringValue, BufferedReader> getFileTable() {
        return fileTable;
    }

    public void setFileTable(IDictionary<StringValue, BufferedReader> fileTable) {
        this.fileTable = fileTable;
    }

    @Override
    public String toString() {
        return "Id: " + id
                + "\nExeStack: " + exeStack
                + "\nSymTable: " + symTable
                + "\nOut: " + out
                + "\nFileTable: " + fileTable;
    }

    public String toLogString() {
        var sb = new StringBuilder();

        sb.append("Id: ").append(id).append("\n");

        sb.append("ExeStack:\n");
        for (var statement : exeStack.toList()) {
            sb.append(statement).append("\n");
        }

        sb.append("SymTable:\n");
        for (var entry : symTable.toMap().entrySet()) {
            sb.append(entry.getKey()).append(" --> ").append(entry.getValue()).append("\n");
        }

        sb.append("Out:\n");
        for (var value : out.toList()) {
            sb.append(value).append("\n");
        }

        sb.append("FileTable:\n");
        for (var fileName : fileTable.toMap().keySet()) {
            sb.append(fileName.val()).append("\n");
        }

        sb.append("Heap:\n");
        for (var entry : new TreeMap<>(heap.getContent()).entrySet()) {
            sb.append(entry.getKey()).append(" --> ").append(entry.getValue()).append("\n");
        }

        return sb.toString();
    }

    public IHeap getHeap() {
        return heap;
    }

    private static synchronized int newId() {
        return nextId++;
    }

    public int getId() {
        return id;
    }

    public boolean isNotCompleted() {
        return !exeStack.isEmpty();
    }

    public Optional<PrgState> oneStep() throws MyException {
        if (exeStack.isEmpty()) {
            throw new StatementException("Execution stack is empty");
        }

        IStmt statement = exeStack.pop();
        return statement.execute(this);
    }

}
