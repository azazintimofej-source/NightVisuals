package fun.nightvisuals.utils;

public class Draggable {
    public int x, y, width, height;
    private int dragX, dragY;
    private boolean dragging;

    private static Draggable activeDraggable = null;

    public Draggable(int x, int y, int width, int height) {
        this.x = x;
        this.y = y;
        this.width = width;
        this.height = height;
    }

    public void onRender(int mouseX, int mouseY) {
        if (dragging) {
            x = mouseX - dragX;
            y = mouseY - dragY;
        }
    }

    public void onClick(double mouseX, double mouseY, int button) {
        if (activeDraggable != null && activeDraggable != this) return;

        if (button == 0 && isHovered(mouseX, mouseY)) {
            dragX = (int) (mouseX - x);
            dragY = (int) (mouseY - y);
            dragging = true;
            activeDraggable = this;
        }
    }

    public void onRelease() {
        dragging = false;
        if (activeDraggable == this) activeDraggable = null;
    }

    public boolean isHovered(double mouseX, double mouseY) {
        return mouseX >= x && mouseX <= x + width && mouseY >= y && mouseY <= y + height;
    }
}