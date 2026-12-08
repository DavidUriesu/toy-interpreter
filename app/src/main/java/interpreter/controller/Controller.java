package interpreter.controller;

import interpreter.exceptions.MyException;
import interpreter.model.PrgState;
import interpreter.repository.IRepository;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.stream.Collectors;

public class Controller {
    private final IRepository repo;
    private final boolean displayFlag;

    public Controller(IRepository repo, boolean displayFlag) {
        this.repo = repo;
        this.displayFlag = displayFlag;
    }

    List<PrgState> removeCompletedPrg(List<PrgState> states) {
        return states.stream()
                .filter(PrgState::isNotCompleted)
                .collect(Collectors.toCollection(ArrayList::new));
    }

    private void oneStepForAllPrg(List<PrgState> states, ExecutorService executor)
            throws MyException, InterruptedException {
        for (PrgState state : states) {
            repo.logPrgStateExec(state);
        }

        List<Callable<Optional<PrgState>>> tasks = new ArrayList<>();
        for (PrgState state : states) {
            tasks.add(state::oneStep);
        }

        List<PrgState> children = new ArrayList<>();
        for (var result : executor.invokeAll(tasks)) {
            try {
                result.get().ifPresent(children::add);
            } catch (ExecutionException e) {
                if (e.getCause() instanceof MyException interpreterError) {
                    throw interpreterError;
                }
                throw new MyException("Unexpected execution error: " + e.getCause());
            }
        }

        states.addAll(children);

        for (PrgState state : states) {
            repo.logPrgStateExec(state);
            display(state);
        }
        repo.setPrgList(states);
    }

    private void collectGarbage(List<PrgState> states) {
        var values = states.stream()
                .flatMap(state -> state.getSymTable().toMap().values().stream())
                .toList();
        var roots = GarbageCollector.getAddrFromSymTable(values);
        var heap = states.getFirst().getHeap();
        heap.setContent(GarbageCollector.safeGarbageCollector(roots, heap.getContent()));
    }

    public void allStep() throws MyException, InterruptedException {
        var executor = Executors.newFixedThreadPool(2);
        try {
            var states = removeCompletedPrg(repo.getPrgList());
            while (!states.isEmpty()) {
                collectGarbage(states);
                oneStepForAllPrg(states, executor);
                states = removeCompletedPrg(repo.getPrgList());
            }
        } finally {
            executor.shutdownNow();
        }
    }

    private void display(PrgState state) {
        if (displayFlag) {
            System.out.println(state);
            System.out.println();
        }
    }
}