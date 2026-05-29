package fun.nightvisuals.event;

public class Event {
    private boolean cancelled;

    // Проверка
    public boolean isCancelled() {
        return cancelled;
    }
    // Отмена
    public void cancel() {
        this.cancelled = true;
    }
}