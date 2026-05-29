package fun.nightvisuals.gui.layout;

import fun.nightvisuals.gui.components.Component;
import java.util.ArrayList;
import java.util.List;

public class LayoutManager {
    private final List<Component> children = new ArrayList<>();
    private final float gap;

    public LayoutManager(float gap) {
        this.gap = gap;
    }

    public void add(Component c) { children.add(c); }

    public void clear() { children.clear(); }

    public List<Component> getChildren() { return children; }

    public void updatePositions(float startX, float startY) {
        float currentY = startY;
        for (Component c : children) {
            c.setPos(startX, currentY);
            currentY += (c.height + gap);
        }
    }
}