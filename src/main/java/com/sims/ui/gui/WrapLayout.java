package com.sims.ui.gui;
import java.awt.*;

/** FlowLayout whose preferred height follows actual wrapping, including HiDPI controls. */
final class WrapLayout extends FlowLayout {
    WrapLayout() { super(LEFT,10,4); }
    @Override public Dimension preferredLayoutSize(Container target) {
        synchronized (target.getTreeLock()) {
            int available=target.getWidth();
            if (available<=0 && target.getParent()!=null) available=target.getParent().getWidth();
            if (available<=0) return super.preferredLayoutSize(target);
            Insets in=target.getInsets();
            int limit=Math.max(1,available-in.left-in.right-2*getHgap());
            int rowWidth=0,rowHeight=0,height=2*getVgap();
            for (Component c:target.getComponents()) if (c.isVisible()) {
                Dimension d=c.getPreferredSize();
                if (rowWidth>0 && rowWidth+getHgap()+d.width>limit) {
                    height+=rowHeight+getVgap(); rowWidth=0; rowHeight=0;
                }
                rowWidth+=(rowWidth==0?0:getHgap())+d.width;
                rowHeight=Math.max(rowHeight,d.height);
            }
            return new Dimension(available,height+rowHeight+in.top+in.bottom);
        }
    }
}
