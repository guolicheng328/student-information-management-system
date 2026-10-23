package com.sims.ui.gui;

import javax.swing.*;
import javax.swing.border.AbstractBorder;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.util.Set;
import java.util.HashSet;
import java.text.DecimalFormat;


public final class UiKit {

    private UiKit() {
    }


    public static DefaultTableModel tableModel(String[] columns) {
        return new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
    }

    public static JTable table(DefaultTableModel model) {
        JTable table = new JTable(model) {
            @Override protected void paintComponent(Graphics graphics) {
                super.paintComponent(graphics);
                if (getRowCount() == 0) {
                    graphics.setColor(UiTheme.MUTED);
                    graphics.setFont(UiTheme.FONT_BASE);
                    String message = "No records. Change the filters or add data.";
                    int width = graphics.getFontMetrics().stringWidth(message);
                    graphics.drawString(message, Math.max(16, (getWidth() - width) / 2), 85);
                }
            }
        };
        table.setFont(UiTheme.FONT_BASE);
        table.setRowHeight(46);
        table.getTableHeader().setFont(UiTheme.FONT_BOLD);
        table.getTableHeader().setBackground(new Color(0xF7F9FC));
        table.getTableHeader().setForeground(UiTheme.TEXT);
        table.getTableHeader().setReorderingAllowed(false);
        table.setSelectionBackground(UiTheme.SELECTION);
        table.setSelectionForeground(UiTheme.TEXT);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setFillsViewportHeight(true);
        table.setShowHorizontalLines(true);
        table.setShowVerticalLines(false);
        table.setGridColor(UiTheme.GRID);
        table.setIntercellSpacing(new Dimension(0, 1));
        table.setBackground(Color.WHITE);
        table.setForeground(UiTheme.TEXT);
        table.setDefaultRenderer(Object.class, new DefaultTableCellRenderer() {
            @Override public Component getTableCellRendererComponent(JTable t, Object value,
                    boolean selected, boolean focused, int row, int column) {
                super.getTableCellRendererComponent(t, value, selected, focused, row, column);
                setBorder(BorderFactory.createEmptyBorder(0, 12, 0, 8));
                setForeground(UiTheme.TEXT);
                setBackground(selected ? UiTheme.SELECTION : Color.WHITE);
                setFont(column == 0 ? UiTheme.FONT_BOLD : UiTheme.FONT_BASE);
                setToolTipText(value == null ? null : value.toString());
                String name = t.getColumnName(column);
                setHorizontalAlignment(name.contains("credits") || name.equals("Grade") || name.equals("Grade point")
                        || name.equals("Gender") || name.equals("Admission year") ? CENTER : LEFT);
                if ("Passed".equals(value) || "Completed".equals(value) || "Completed".equals(value)) setForeground(UiTheme.GREEN);
                if ("Failed".equals(value)) setForeground(UiTheme.RED);
                if ("Not completed".equals(value) || "Not completed".equals(value)) setForeground(UiTheme.ACCENT);
                return this;
            }
        });
        for (int i = 0; i < table.getColumnCount(); i++) {
            int width = switch (table.getColumnName(i)) {
                case "Student ID" -> 112;
                case "Name" -> 70;
                case "Gender" -> 50;
                case "Major" -> 174;
                case "Class" -> 90;
                case "College", "Teaching college" -> 120;
                case "Contact" -> 122;
                case "Admission year" -> 86;
                case "Semester", "Offered semester" -> 118;
                case "Course ID" -> 86;
                case "Course name" -> 145;
                case "Instructor" -> 88;
                case "Schedule" -> 100;
                case "credits" -> 60;
                case "Grade", "Grade point" -> 64;
                case "Category", "Status" -> 68;
                case "Course category" -> 80;
                case "Completed credits", "Remaining credits", "Incomplete credits", "Planned credits" -> 110;
                default -> 86;
            };
            table.getColumnModel().getColumn(i).setMinWidth(width);
            table.getColumnModel().getColumn(i).setPreferredWidth(width);
        }
        return table;
    }

    public static JScrollPane scroll(JTable table) {
        JScrollPane sp = new JScrollPane(table);
        sp.setBorder(BorderFactory.createEmptyBorder());
        sp.getViewport().setBackground(Color.WHITE);
        return sp;
    }


    public static JButton button(String text) {
        return button(text, UiTheme.PRIMARY);
    }

    public static JButton button(String text, Color bg) {
        JButton b = new JButton(text);
        b.setFont(UiTheme.FONT_BASE);
        b.setBackground(bg);
        b.setForeground(Color.WHITE);
        b.putClientProperty("FlatLaf.style", "arc: 8");
        b.setMargin(new Insets(7, 16, 7, 16));
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        return b;
    }


    public static JButton ghostButton(String text) {
        JButton b = new JButton(text);
        b.setFont(UiTheme.FONT_BASE);
        b.setBackground(Color.WHITE);
        b.setForeground(UiTheme.TEXT);
        b.setMargin(new Insets(7, 16, 7, 16));
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        return b;
    }

    public static JButton dangerButton(String text) {
        JButton b = ghostButton(text);
        b.setForeground(UiTheme.RED);
        b.putClientProperty("FlatLaf.style", "borderColor: #E8C8C8; hoverBackground: #FFF3F3; focusedBorderColor: #C34242");
        return b;
    }


    public static void stylePanel(JComponent c) {
        c.setBackground(UiTheme.BACKGROUND);
        c.setBorder(BorderFactory.createEmptyBorder());
    }

    public static JScrollPane box(JComponent content) {
        class WidthTrackingPanel extends JPanel implements Scrollable {
            WidthTrackingPanel() { super(new BorderLayout());add(content); }
            public Dimension getPreferredScrollableViewportSize() { return getPreferredSize(); }
            public int getScrollableUnitIncrement(Rectangle r,int orientation,int direction) { return 20; }
            public int getScrollableBlockIncrement(Rectangle r,int orientation,int direction) { return Math.max(20,r.height-20); }
            public boolean getScrollableTracksViewportWidth() { return true; }
            public boolean getScrollableTracksViewportHeight() { return false; }
        }
        JScrollPane sp = new JScrollPane(new WidthTrackingPanel());
        sp.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        sp.setBorder(null);
        sp.getVerticalScrollBar().setUnitIncrement(16);
        return sp;
    }

    public static FlowLayout flowLeft() {
        return new WrapLayout();
    }

    public static JPanel row() {
        JPanel row = new JPanel(new WrapLayout());
        row.setOpaque(false);
        return row;
    }

    public static JPanel toolbar(JPanel filters, JPanel actions) {
        JPanel top = new JPanel(new BorderLayout(0, 12));
        top.setOpaque(false);
        filters.setOpaque(true);
        filters.setBackground(Color.WHITE);
        filters.setBorder(BorderFactory.createCompoundBorder(new CardBorder(),
                BorderFactory.createEmptyBorder(10, 8, 10, 8)));
        top.add(filters, BorderLayout.NORTH);
        top.add(actions, BorderLayout.SOUTH);
        top.setBorder(BorderFactory.createEmptyBorder(0, 0, 12, 0));
        return top;
    }

    public static JPanel card(String title, JComponent content) {
        JPanel card = new JPanel(new BorderLayout());
        card.setBackground(Color.WHITE);
        card.setBorder(new CardBorder());
        JLabel heading = new JLabel(title);
        heading.setFont(UiTheme.FONT_BOLD);
        heading.setBorder(BorderFactory.createEmptyBorder(15, 16, 15, 16));
        card.add(heading, BorderLayout.NORTH);
        card.add(content, BorderLayout.CENTER);
        return card;
    }

    public static JPanel tableCard(String title, JTable table) {
        JPanel card = card(title, scroll(table));
        JLabel count = new JLabel();
        count.setFont(UiTheme.FONT_SMALL);
        count.setForeground(UiTheme.MUTED);
        count.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 0, 0, UiTheme.GRID),
                BorderFactory.createEmptyBorder(12, 16, 12, 16)));
        Runnable update = () -> count.setText("Total " + table.getRowCount() + " records"
                + (table.getSelectedRow() < 0 ? "" : "    ·    1 selected"));
        table.getModel().addTableModelListener(e -> update.run());
        table.getSelectionModel().addListSelectionListener(e -> update.run());
        update.run();
        card.add(count, BorderLayout.SOUTH);
        return card;
    }

    public static void placeholder(JTextField field, String text) {
        field.putClientProperty("JTextField.placeholderText", text);
        field.setToolTipText(text);
    }

    public static JComboBox<String> semesterBox(java.util.List<String> terms) {
        JComboBox<String> box=new JComboBox<>(terms.toArray(String[]::new));
        box.setEditable(true);
        box.setSelectedItem("");
        box.setToolTipText("Choose a semester or enter one, for example 2026-2027-1");
        box.setPrototypeDisplayValue("2026-2027-1   ");
        if (box.getEditor().getEditorComponent() instanceof JTextField input)
            placeholder(input,"For example, 2026-2027-1");
        return box;
    }

    public static String semesterValue(JComboBox<String> box) {
        Object value=box.isEditable()?box.getEditor().getItem():box.getSelectedItem();
        return com.sims.service.SemesterRules.normalize(value==null?"":value.toString());
    }

    public static void linkCoursesToSemester(JComboBox<String> courses,JComboBox<String> terms,
            java.util.List<com.sims.model.Course> all) {
        boolean[] updating={false};
        Runnable populate=() -> {
            if (updating[0]) return;
            updating[0]=true;
            Object selected=courses.getSelectedItem();
            String previous=selected==null?"":selected.toString().split("\\s+")[0];
            Object term=terms.getEditor().getItem();
            courses.removeAllItems();
            for (var c:all) if (term==null || term.toString().isBlank() || term.toString().equals(c.getSemester())) {
                String item=c.getCourseId()+"  "+c.getCourseName()+"("+c.getCredit()+" credits)";
                courses.addItem(item);
                if (c.getCourseId().equals(previous)) courses.setSelectedItem(item);
            }
            updating[0]=false;
        };
        terms.addActionListener(e -> populate.run());
        courses.addActionListener(e -> {
            if (updating[0] || courses.getSelectedItem()==null) return;
            String id=courses.getSelectedItem().toString().split("\\s+")[0];
            all.stream().filter(c -> c.getCourseId().equals(id)).findFirst().ifPresent(c -> terms.setSelectedItem(c.getSemester()));
        });
        populate.run();
        if (courses.getSelectedItem()!=null) {
            String id=courses.getSelectedItem().toString().split("\\s+")[0];
            all.stream().filter(c -> c.getCourseId().equals(id)).findFirst().ifPresent(c -> terms.setSelectedItem(c.getSemester()));
        }
    }

    public static void requireSelection(JTable table, JButton... buttons) {
        Runnable update=() -> { for (JButton button:buttons) button.setEnabled(table.getSelectedRow()>=0); };
        table.getSelectionModel().addListSelectionListener(e -> update.run());
        for (JButton button:buttons) button.setToolTipText("Select a record first.");
        update.run();
    }
    public static JButton exportButton(JTable table,String filename) {
        JButton button=ghostButton("Export CSV");
        button.addActionListener(e -> {
            com.sims.service.CsvExportService.Mode mode=chooseCsvExportMode(table);
            if (mode==null) return;
            JFileChooser chooser=new JFileChooser(); chooser.setSelectedFile(new java.io.File(filename));
            if (chooser.showSaveDialog(table)!=JFileChooser.APPROVE_OPTION) return;
            java.nio.file.Path path=chooser.getSelectedFile().toPath();
            if (!confirmExportOverwrite(table,java.util.List.of(path.toFile()))) return;
            java.util.List<java.util.List<String>> rows=new java.util.ArrayList<>();
            java.util.List<String> headers=new java.util.ArrayList<>();
            for (int c=0;c<table.getColumnCount();c++) headers.add(table.getColumnName(c)); rows.add(headers);
            for (int r=0;r<table.getRowCount();r++) {
                java.util.List<String> values=new java.util.ArrayList<>();
                for (int c=0;c<table.getColumnCount();c++) values.add(java.util.Objects.toString(table.getValueAt(r,c),""));
                rows.add(values);
            }
            button.setEnabled(false);
            new SwingWorker<Void,Void>() {
                protected Void doInBackground() { com.sims.service.CsvExportService.write(path,rows,mode); return null; }
                protected void done() {
                    try { get(); JOptionPane.showMessageDialog(table,"Exported "+(rows.size()-1)+" records"); }
                    catch (Exception ex) { JOptionPane.showMessageDialog(table,ex.getCause()==null?ex.getMessage():ex.getCause().getMessage(),"Export failed",JOptionPane.ERROR_MESSAGE); }
                    finally { button.setEnabled(true); }
                }
            }.execute();
        });
        return button;
    }

    /** Select one consistent policy for every GUI CSV export. */
    public static com.sims.service.CsvExportService.Mode chooseCsvExportMode(Component owner) {
        Object[] options={"Excel-safe (recommended)","Original data","Cancel"};
        int selected=JOptionPane.showOptionDialog(owner,
                "Excel-safe mode prefixes potential formulas with a tab for viewing in Excel. Original data mode preserves field values for importing into other programs.",
                "Choose CSV export format",JOptionPane.DEFAULT_OPTION,JOptionPane.QUESTION_MESSAGE,null,options,options[0]);
        return switch (selected) {
            case 0 -> com.sims.service.CsvExportService.Mode.EXCEL_SAFE;
            case 1 -> com.sims.service.CsvExportService.Mode.RAW;
            default -> null;
        };
    }

    /** Ask before dispatching any file writes; cancelling or closing the dialog preserves all targets. */
    public static boolean confirmExportOverwrite(Component owner,java.util.List<java.io.File> files) {
        java.util.List<java.io.File> existing=files.stream().filter(java.io.File::exists).toList();
        if (existing.isEmpty()) return true;
        String paths=existing.stream().map(java.io.File::getAbsolutePath).collect(java.util.stream.Collectors.joining("\n"));
        return JOptionPane.showConfirmDialog(owner,"These export files already exist:\n"+paths+"\n\nOverwrite them? Cancel keeps the existing files.",
                "Confirm overwrite",JOptionPane.OK_CANCEL_OPTION,JOptionPane.WARNING_MESSAGE)==JOptionPane.OK_OPTION;
    }

    public static void save(JDialog dialog,JButton save,java.util.function.Supplier<?> task,Runnable success) {
        if (Boolean.TRUE.equals(dialog.getRootPane().getClientProperty("sims.saving"))) return;
        clearFieldErrors(dialog);
        java.util.Map<JButton,Boolean> enabled=new java.util.LinkedHashMap<>();
        collectButtons(dialog,enabled);
        enabled.keySet().forEach(b -> b.setEnabled(false));
        int closing=dialog.getDefaultCloseOperation();
        dialog.setDefaultCloseOperation(JDialog.DO_NOTHING_ON_CLOSE);
        dialog.getRootPane().putClientProperty("sims.saving",true);
        dialog.setCursor(Cursor.getPredefinedCursor(Cursor.WAIT_CURSOR));
        new SwingWorker<Object,Void>() {
            protected Object doInBackground() { return task.get(); }
            protected void done() {
                try { get(); success.run(); }
                catch (Exception ex) {
                    Throwable cause=ex instanceof java.util.concurrent.ExecutionException ? ex.getCause():ex;
                    showError(dialog,cause);
                } finally {
                    enabled.forEach(JButton::setEnabled);
                    dialog.setDefaultCloseOperation(closing);
                    dialog.getRootPane().putClientProperty("sims.saving",false);
                    dialog.setCursor(Cursor.getDefaultCursor());
                }
            }
        }.execute();
    }

    /** A single mutation/export per view. Capture all Swing input before calling this method. */
    public static <T> boolean run(JComponent owner,AbstractButton trigger,String processing,
            java.util.concurrent.Callable<T> task,java.util.function.Consumer<T> success) {
        return run(owner,trigger,processing,task,success,cause ->
                JOptionPane.showMessageDialog(owner,cause.getMessage(),"Operation failed",JOptionPane.ERROR_MESSAGE));
    }
    public static <T> boolean run(JComponent owner,AbstractButton trigger,String processing,
            java.util.concurrent.Callable<T> task,java.util.function.Consumer<T> success,
            java.util.function.Consumer<Throwable> failure) {
        if (Boolean.TRUE.equals(owner.getClientProperty("sims.busy"))) return false;
        java.util.Map<Component,Boolean> enabled=new java.util.LinkedHashMap<>();
        collectControls(owner,enabled);enabled.keySet().forEach(c -> c.setEnabled(false));
        String text=trigger.getText();trigger.setText(processing);
        owner.putClientProperty("sims.busy",true);owner.putClientProperty("sims.lastError",null);
        owner.setCursor(Cursor.getPredefinedCursor(Cursor.WAIT_CURSOR));
        new SwingWorker<T,Void>() {
            protected T doInBackground() throws Exception { return task.call(); }
            protected void done() {
                T value=null;Throwable error=null;
                try { value=get(); }
                catch (Exception ex) { error=ex instanceof java.util.concurrent.ExecutionException?ex.getCause():ex; }
                enabled.forEach(Component::setEnabled);trigger.setText(text);
                owner.setCursor(Cursor.getDefaultCursor());owner.putClientProperty("sims.busy",false);
                if (error==null) success.accept(value);
                else { owner.putClientProperty("sims.lastError",error.getMessage());failure.accept(error); }
            }
        }.execute();return true;
    }
    private static void collectControls(Container owner,java.util.Map<Component,Boolean> enabled) {
        for (Component c:owner.getComponents()) {
            if (c instanceof AbstractButton || c instanceof JComboBox<?> || c instanceof JTable
                    || c instanceof javax.swing.text.JTextComponent) enabled.put(c,c.isEnabled());
            if (c instanceof Container child) collectControls(child,enabled);
        }
    }
    private static void clearFieldErrors(Container owner) {
        for (Component c:owner.getComponents()) {
            if (c instanceof JComponent j && "error".equals(j.getClientProperty("JComponent.outline"))) j.putClientProperty("JComponent.outline",null);
            if (c instanceof Container child) clearFieldErrors(child);
        }
    }
    public static void showError(JDialog dialog,Throwable cause) {
        showError(dialog,cause.getMessage());
        if (cause instanceof com.sims.service.FieldValidationException field) focusField(dialog,field.field(),cause.getMessage());
    }
    private static boolean focusField(Container owner,String name,String message) {
        for (Component c:owner.getComponents()) {
            if (c instanceof JComponent j && name.equals(j.getName())) {
                j.putClientProperty("JComponent.outline","error");j.setToolTipText(message);j.requestFocusInWindow();
                if (j instanceof JTextField input) input.selectAll();return true;
            }
            if (c instanceof Container child && focusField(child,name,message)) return true;
        }
        return false;
    }
    private static void collectButtons(Container parent,java.util.Map<JButton,Boolean> result) {
        for (Component c:parent.getComponents()) {
            if (c instanceof JButton b) result.put(b,b.isEnabled());
            if (c instanceof Container container) collectButtons(container,result);
        }
    }
    public static void showError(JDialog dialog,String message) {
        JTextArea error=(JTextArea)dialog.getRootPane().getClientProperty("sims.error");
        if (error!=null) { error.setText("Check input: "+message); dialog.pack(); return; }
        error=new JTextArea("Check input: "+message);
        dialog.getRootPane().putClientProperty("sims.error",error);
        error.setName("validationError");
        error.setEditable(false); error.setLineWrap(true); error.setWrapStyleWord(true);
        error.setForeground(UiTheme.RED); error.setBackground(new Color(0xFFF3F3));
        error.setBorder(BorderFactory.createEmptyBorder(12,20,12,20));
        dialog.add(error,BorderLayout.NORTH); dialog.pack();
    }

    /** Keeps slow reads off the EDT, and ignores stale results after another query. */
    public static final class Loader {
        private long generation;
        public <T> void load(JComponent owner,java.util.function.Supplier<T> task,java.util.function.Consumer<T> apply) {
            long ticket=++generation;
            owner.putClientProperty("sims.loading",true);
            owner.setCursor(Cursor.getPredefinedCursor(Cursor.WAIT_CURSOR));
            new SwingWorker<T,Void>() {
                protected T doInBackground() { return task.get(); }
                protected void done() {
                    if (ticket!=generation) return;
                    try { apply.accept(get()); }
                    catch (Exception ex) {
                        Throwable cause=ex instanceof java.util.concurrent.ExecutionException ? ex.getCause():ex;
                        JOptionPane.showMessageDialog(owner,cause.getMessage(),"Loading failed",JOptionPane.ERROR_MESSAGE);
                    } finally {
                        owner.putClientProperty("sims.loading",false);
                        owner.setCursor(Cursor.getDefaultCursor());
                    }
                }
            }.execute();
        }
    }

    /** Convert existing label/input pairs into an aligned, comfortable dialog form. */
    public static void prepareForm(JDialog dialog, JPanel form) {
        Component[] fields = form.getComponents();
        for (int i=1;i<fields.length;i+=2) if (fields[i-1] instanceof JLabel label && fields[i] instanceof JComponent input) {
            String name=label.getText().replace("*","").trim();
            input.setName(name); input.getAccessibleContext().setAccessibleName(name); label.setLabelFor(input);
            if (input instanceof JTextField text) {
                String hint=switch(name) {
                    case "Date of birth","Date" -> "YYYY-MM-DD, e.g. 2005-02-03 (optional)";
                    case "Admission year" -> "Four-digit year, e.g. 2024 (optional)";
                    case "Academic year" -> "E.g. 2024-2025 (optional)";
                    default -> null;
                };
                if (hint!=null) placeholder(text,hint);
            }
        }
        form.removeAll();
        form.setLayout(new GridBagLayout());
        form.setBorder(BorderFactory.createEmptyBorder(24, 24, 18, 24));
        for (int i = 0; i < fields.length; i++) {
            GridBagConstraints g = new GridBagConstraints();
            g.gridx = i % 2;
            g.gridy = i / 2;
            g.anchor = GridBagConstraints.WEST;
            g.insets = new Insets(0, 0, 12, i % 2 == 0 ? 24 : 0);
            if (i % 2 == 1) {
                g.fill = GridBagConstraints.HORIZONTAL;
                g.weightx = 1;
                fields[i].setPreferredSize(new Dimension(320, 36));
            }
            form.add(fields[i], g);
        }
        dialog.setMinimumSize(new Dimension(550, 0));
        dialog.getRootPane().registerKeyboardAction(e -> {
                    if (!Boolean.TRUE.equals(dialog.getRootPane().getClientProperty("sims.saving"))) dialog.dispose();
                },
                KeyStroke.getKeyStroke("ESCAPE"), JComponent.WHEN_IN_FOCUSED_WINDOW);
    }

    public static final class CardBorder extends AbstractBorder {
        @Override public Insets getBorderInsets(Component c) { return new Insets(1, 1, 1, 1); }
        @Override public Insets getBorderInsets(Component c, Insets insets) {
            insets.set(1, 1, 1, 1); return insets;
        }
        @Override public void paintBorder(Component c, Graphics g, int x, int y, int w, int h) {
            Graphics2D copy = (Graphics2D) g.create();
            copy.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            copy.setColor(UiTheme.GRID);
            copy.drawRoundRect(x, y, w - 1, h - 1, 8, 8);
            copy.dispose();
        }
    }
public static DefaultTableModel tableModel(String[] columns, int[] numericColumns) {
        Set<Integer> num = new HashSet<>();
        for (int c : numericColumns) {
            num.add(c);
        }
        return new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }

            @Override
            public Class<?> getColumnClass(int columnIndex) {
                return num.contains(columnIndex) ? Double.class : Object.class;
            }
        };
    }
public static void enableSort(JTable table) {
        table.setAutoCreateRowSorter(true);
    }
public static void renderNumbers(JTable table, int... columns) {
        final DecimalFormat fmt = new DecimalFormat("#.##");
        DefaultTableCellRenderer renderer = new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable t, Object value, boolean isSelected,
                                                           boolean hasFocus, int row, int column) {
                Component c = super.getTableCellRendererComponent(t, value, isSelected, hasFocus, row, column);
                if (value instanceof Number) {
                    setText(fmt.format(((Number) value).doubleValue()));
                }
                setHorizontalAlignment(SwingConstants.RIGHT);
                return c;
            }
        };
        for (int col : columns) {
            if (col >= 0 && col < table.getColumnCount()) {
                table.getColumnModel().getColumn(col).setCellRenderer(renderer);
            }
        }
    }
    public static JPanel field(String title,JComponent input) {
        JPanel group=new JPanel(new FlowLayout(FlowLayout.LEFT,4,0));group.setOpaque(false);
        JLabel label=new JLabel(title);label.setLabelFor(input);group.add(label);group.add(input);return group;
    }
}
