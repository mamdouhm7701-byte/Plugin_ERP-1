/* شرح الملف: يرتب كروت الإعداد رأسيًا بعرض المساحة المتاحة، ويمنع الفراغات الجانبية عند التمرير بالعربية. */
package SuiteSupport;

import java.awt.*;
import javax.swing.*;

class DesktopColumnPanel extends JPanel implements Scrollable {
    DesktopColumnPanel() {
        setOpaque(false);
        setLayout(
                new LayoutManager() {
                    public void addLayoutComponent(String name, Component component) {}

                    public void removeLayoutComponent(Component component) {}

                    public Dimension preferredLayoutSize(Container parent) {
                        int width = 0, height = 0;
                        for (Component item : parent.getComponents())
                            if (item.isVisible()) {
                                var size = item.getPreferredSize();
                                width = Math.max(width, size.width);
                                height += size.height;
                            }
                        var insets = parent.getInsets();
                        return new Dimension(
                                width + insets.left + insets.right,
                                height + insets.top + insets.bottom);
                    }

                    public Dimension minimumLayoutSize(Container parent) {
                        return preferredLayoutSize(parent);
                    }

                    public void layoutContainer(Container parent) {
                        var insets = parent.getInsets();
                        int y = insets.top;
                        for (Component item : parent.getComponents())
                            if (item.isVisible()) {
                                int height = item.getPreferredSize().height;
                                item.setBounds(
                                        insets.left,
                                        y,
                                        Math.max(0, parent.getWidth() - insets.left - insets.right),
                                        height);
                                y += height;
                            }
                    }
                });
    }

    public Dimension getPreferredScrollableViewportSize() {
        return getPreferredSize();
    }

    public int getScrollableUnitIncrement(Rectangle visible, int orientation, int direction) {
        return 24;
    }

    public int getScrollableBlockIncrement(Rectangle visible, int orientation, int direction) {
        return Math.max(48, visible.height - 48);
    }

    public boolean getScrollableTracksViewportWidth() {
        return true;
    }

    public boolean getScrollableTracksViewportHeight() {
        return false;
    }
}
