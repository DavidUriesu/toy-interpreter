package interpreter.controller;

import interpreter.exceptions.MyException;
import interpreter.model.PrgState;
import interpreter.repository.IRepository;


public class Controller {
    private final IRepository repo;
    private final boolean displayFlag;

    public Controller(IRepository repo, boolean displayFlag) {
        this.repo = repo;
        this.displayFlag = displayFlag;
    }

    public void allStep() throws MyException {
        PrgState state = repo.getCrtPrg();

        repo.logPrgStateExec();
        display(state);

        while (state.isNotCompleted()) {
            state.oneStep();
            repo.logPrgStateExec();

            var heap = state.getHeap();
            var roots = GarbageCollector.getAddrFromSymTable(
                    state.getSymTable().toMap().values());
            heap.setContent(GarbageCollector.safeGarbageCollector(roots, heap.getContent()));

            repo.logPrgStateExec();
            display(state);
        }
    }

    private void display(PrgState state) {
        if (displayFlag) {
            System.out.println(state);
            System.out.println();
        }
    }
}
