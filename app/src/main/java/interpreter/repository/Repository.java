package interpreter.repository;

import interpreter.exceptions.MyException;
import interpreter.exceptions.RepositoryException;
import interpreter.model.PrgState;

import java.io.BufferedWriter;
import java.io.FileWriter;
import java.io.IOException;
import java.io.PrintWriter;
import java.util.ArrayList;
import java.util.List;

public class Repository implements IRepository {
    private final List<PrgState> programs = new ArrayList<>();
    private final String logFilePath;

    public Repository(PrgState program, String logFilePath) {
        programs.add(program);
        this.logFilePath = logFilePath;
    }

    @Override
    public List<PrgState> getPrgList() {
        return new ArrayList<>(programs);
    }

    @Override
    public void setPrgList(List<PrgState> prgList) {
        var copy = new ArrayList<>(prgList);
        programs.clear();
        programs.addAll(copy);
    }

    @Override
    public void logPrgStateExec(PrgState state) throws MyException {
        try (var writer = new PrintWriter(
                new BufferedWriter(new FileWriter(logFilePath, true)))) {
            writer.println(state.toLogString());

            if (writer.checkError()) {
                throw new RepositoryException(
                        "Cannot write the log file: " + logFilePath);
            }
        } catch(IOException e) {
            throw new RepositoryException(
                    "Cannot write the log file: " + logFilePath
                            + ": " + e.getMessage());
        }
    }
}
