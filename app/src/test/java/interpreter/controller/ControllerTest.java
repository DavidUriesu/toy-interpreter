package interpreter.controller;

import interpreter.exceptions.MyException;
import interpreter.exceptions.StatementException;
import interpreter.model.PrgState;
import interpreter.model.exp.ReadHeapExp;
import interpreter.model.exp.ValueExp;
import interpreter.model.exp.VarExp;
import interpreter.model.stmt.*;
import interpreter.model.type.IntType;
import interpreter.model.type.RefType;
import interpreter.model.value.IValue;
import interpreter.model.value.IntValue;
import interpreter.model.value.RefValue;
import interpreter.repository.Repository;
import interpreter.view.Examples;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import java.nio.file.Path;
import interpreter.exceptions.RepositoryException;
import java.nio.file.Files;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ControllerTest {
    @TempDir
    Path dir;

    private static PrgState createState(IStmt program) {
        return PrgState.of(program);
    }

    @Test
    void repositoryReturnsProvidedState() {
        PrgState state = createState(new NopStmt());
        Repository repository = new Repository(state, dir.resolve("log.txt").toString());

        assertEquals(List.of(state), repository.getPrgList());
    }

    @Test
    void oneStepPopsAndExecutesStatement() throws MyException {
        PrgState state = createState(
                new VarDeclStmt("x", new IntType())
        );

        assertTrue(state.oneStep().isEmpty());

        assertTrue(state.getExeStack().isEmpty());
        assertEquals(new IntValue(0), state.getSymTable().lookup("x"));
    }

    @Test
    void oneStepOnEmptyStackThrows() throws MyException {
        PrgState state = createState(new NopStmt());
        state.getExeStack().pop();

        assertThrows(
                StatementException.class,
                state::oneStep
        );
    }

    @Test
    void oneStepExpandsCompositionWithoutExecutingItsChildren()
            throws MyException {

        IStmt first = new VarDeclStmt("x", new IntType());
        IStmt second = new PrintStmt(new VarExp("x"));

        PrgState state = createState(new CompStmt(first, second));

        state.oneStep();

        assertFalse(state.getSymTable().isDefined("x"));
        assertEquals(0, state.getOut().size());
        assertSame(first, state.getExeStack().pop());
        assertSame(second, state.getExeStack().pop());
        assertTrue(state.getExeStack().isEmpty());
    }

    @Test
    void allStepExecutesDeclarationAssignmentAndPrint()
            throws MyException, InterruptedException {

        IStmt program = new CompStmt(
                new VarDeclStmt("v", new IntType()),
                new CompStmt(
                        new AssignStmt(
                                "v", new ValueExp(new IntValue(2))
                        ),
                        new PrintStmt(new VarExp("v"))
                )
        );

        PrgState state = createState(program);

        Controller controller = new Controller(
                new Repository(state, dir.resolve("log.txt").toString()), false
        );

        controller.allStep();

        assertTrue(state.getExeStack().isEmpty());
        assertEquals(new IntValue(2), state.getSymTable().lookup("v"));
        assertEquals(1, state.getOut().size());
        assertEquals(new IntValue(2), state.getOut().get(0));
    }

    @Test
    void executionErrorStopsBeforeFollowingStatement() {
        IStmt program = new CompStmt(
                new AssignStmt(
                        "missing", new ValueExp(new IntValue(10))
                ),
                new PrintStmt(new ValueExp(new IntValue(99)))
        );

        PrgState state = createState(program);

        Controller controller = new Controller(
                new Repository(state, dir.resolve("log.txt").toString()), false
        );

        assertThrows(
                StatementException.class,
                () -> controller.allStep()
        );

        assertEquals(0, state.getOut().size());
        assertFalse(state.getSymTable().isDefined("missing"));
        assertFalse(state.getExeStack().isEmpty());
    }

    @Test
    void logsInitialStateAndEveryStepWithDisplayDisabled() throws Exception {
        IStmt program = new CompStmt(
                new VarDeclStmt("x", new IntType()),
                new PrintStmt(new VarExp("x"))
        );

        PrgState state = createState(program);
        Path log = dir.resolve("log.txt");

        Controller controller = new Controller(
                new Repository(state, log.toString()), false);

        controller.allStep();

        String contents = Files.readString(log);

        // Initial state + composition + declaration + print = four states.
        assertEquals(6, contents.lines()
                .filter(line -> line.equals("ExeStack:"))
                .count());

        int stack = contents.indexOf("ExeStack:");
        int symbols = contents.indexOf("SymTable:");
        int output = contents.indexOf("Out:");
        int files = contents.indexOf("FileTable:");

        assertTrue(stack >= 0 && stack < symbols
                && symbols < output && output < files);

        assertTrue(contents.endsWith(
                state.toLogString() + System.lineSeparator()));
    }

    @Test
    void loggingAppendsInsteadOfOverwriting() throws Exception {
        PrgState state = createState(new NopStmt());
        Path log = dir.resolve("log.txt");
        Repository repository = new Repository(state, log.toString());

        repository.logPrgStateExec(state);
        String firstWrite = Files.readString(log);

        repository.logPrgStateExec(state);

        assertEquals(firstWrite + firstWrite, Files.readString(log));
    }

    @Test
    void invalidLogPathThrowsRepositoryException() {
        PrgState state = createState(new NopStmt());

        // A directory cannot be opened as a regular log file.
        Repository repository = new Repository(state, dir.toString());

        assertThrows(RepositoryException.class,
                () -> repository.logPrgStateExec(state));
    }

    @Test
    void example6PrintsReferences() throws MyException, InterruptedException {
        var intType = new IntType();

        assertExampleOutput(Examples.example6(), List.of(
                new RefValue(1, intType),
                new RefValue(2, new RefType(intType))
        ));
    }

    @Test
    void example7ReadsNestedReferences() throws MyException, InterruptedException {
        assertExampleOutput(Examples.example7(), List.of(
                new IntValue(20), new IntValue(25)
        ));
    }

    @Test
    void example8ReadsTheUpdatedHeapValue() throws MyException, InterruptedException {
        assertExampleOutput(Examples.example8(), List.of(
                new IntValue(20), new IntValue(35)
        ));
    }

    @Test
    void example9KeepsIndirectlyReachableValues() throws MyException, InterruptedException {
        assertExampleOutput(Examples.example9(), List.of(new IntValue(20)));
    }

    @Test
    void example10CountsDownToZero() throws MyException, InterruptedException {
        assertExampleOutput(Examples.example10(), List.of(
                new IntValue(4), new IntValue(3), new IntValue(2),
                new IntValue(1), new IntValue(0)
        ));
    }

    private void assertExampleOutput(IStmt program, List<IValue> expected)
            throws MyException, InterruptedException {
        PrgState state = createState(program);
        var repository = new Repository(state, dir.resolve("example.log").toString());
        var controller = new Controller(repository, false);

        controller.allStep();

        assertEquals(expected, state.getOut().toList());
    }

    @Test
    void removeCompletedPrgKeepsOnlyRunningStates() throws Exception {
        var finished = createState(new NopStmt());
        finished.oneStep();
        var running = createState(new NopStmt());

        var repository = new Repository(running, dir.resolve("filter.log").toString());
        var controller = new Controller(repository, false);

        assertEquals(List.of(running),
                controller.removeCompletedPrg(List.of(finished, running)));
    }

    @Test
    void garbageCollectorKeepsCellReachableByChildAfterParentFinishes()
            throws Exception {
        var readX = new ReadHeapExp(new VarExp("x"));
        var program = new CompStmt(
                new VarDeclStmt("x", new RefType(new IntType())),
                new CompStmt(
                        new NewStmt("x", new ValueExp(new IntValue(42))),
                        new ForkStmt(new PrintStmt(readX))
                )
        );
        var parent = createState(program);
        var repository = new Repository(parent, dir.resolve("child-gc.log").toString());
        var controller = new Controller(repository, false);

        controller.allStep();

        assertEquals(List.of(new IntValue(42)), parent.getOut().toList());
    }
}