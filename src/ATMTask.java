import javafx.concurrent.Task;

public class ATMTask<T> extends Task<T> {

    private final TaskOperation<T> operation;

    public ATMTask(TaskOperation<T> operation) {
        this.operation = operation;
    }

    @Override
    protected T call() throws Exception {
        return operation.execute();
    }

    public interface TaskOperation<T> {
        T execute() throws Exception;
    }
}
