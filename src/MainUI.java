import dao.EmployeeDAO;
import dao.SalaryComponentDAO;
import model.Employee;
import model.SalaryComponent;
import service.PayrollService;
import service.ReportService;
import util.DBConnection;

import javax.swing.*;
import javax.swing.border.*;
import javax.swing.table.*;
import java.awt.*;
import java.awt.event.*;
import java.sql.*;
import java.time.LocalDate;
import java.util.*;
import java.util.List;

/**
 * MainUI.java — Swing GUI for the Employee Payroll Management System
 *
 * FIX 1: Department dropdown loaded from DB — no more FK constraint errors.
 * FIX 2: Sidebar widened to 230px; nav button text never clips on hover.
 *
 * Compile (no Maven):
 *   javac -cp lib/mysql-connector-java-8.x.x.jar src/**‌/*.java -d out/
 *   java  -cp out:lib/mysql-connector-java-8.x.x.jar MainUI
 *
 * With Maven:
 *   mvn compile
 *   mvn exec:java -Dexec.mainClass=MainUI
 */
public class MainUI {

    // ── Colour palette ───────────────────────────────────────────────
    private static final Color BG_DARK       = new Color(18, 24, 38);
    private static final Color BG_PANEL      = new Color(28, 36, 56);
    private static final Color BG_CARD       = new Color(36, 46, 72);
    private static final Color ACCENT_BLUE   = new Color(64, 132, 255);
    private static final Color ACCENT_GREEN  = new Color(52, 211, 153);
    private static final Color ACCENT_RED    = new Color(251, 100, 100);
    private static final Color ACCENT_YELLOW = new Color(251, 191, 36);
    private static final Color TEXT_PRIMARY  = new Color(240, 244, 255);
    private static final Color TEXT_MUTED    = new Color(130, 148, 190);
    private static final Color TABLE_HEADER  = new Color(48, 62, 96);
    private static final Color TABLE_ALT     = new Color(32, 42, 64);

    // ── DAO / Service singletons ─────────────────────────────────────
    private static final EmployeeDAO        empDAO  = new EmployeeDAO();
    private static final SalaryComponentDAO compDAO = new SalaryComponentDAO();
    private static final PayrollService     payroll = new PayrollService();
    private static final ReportService      reports = new ReportService();

    // ── Main frame ───────────────────────────────────────────────────
    private JFrame frame;
    private JPanel contentPanel;
    private CardLayout cardLayout;
    private JLabel statusBar;

    // ── Table models ─────────────────────────────────────────────────
    private DefaultTableModel employeeTableModel;
    private DefaultTableModel reportTableModel;

    // ── Department cache: "ID – Name" → dept_id ─────────────────────
    // Used to populate the dropdown in Add Employee form
    private final Map<String, Integer> deptMap = new LinkedHashMap<>();

    // ── Dept combo reference — refreshed when Add Employee opens ─────
    private JComboBox<String> deptCombo;

    // ─────────────────────────────────────────────────────────────────
    public static void main(String[] args) {
        try { UIManager.setLookAndFeel(UIManager.getCrossPlatformLookAndFeelClassName()); }
        catch (Exception ignored) {}
        SwingUtilities.invokeLater(() -> new MainUI().launch());
    }

    // ── Build and show the application ───────────────────────────────
    private void launch() {
        frame = new JFrame("Employee Payroll Management System");
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frame.setSize(1150, 720);
        frame.setMinimumSize(new Dimension(950, 600));
        frame.setLocationRelativeTo(null);
        frame.getContentPane().setBackground(BG_DARK);
        frame.setLayout(new BorderLayout(0, 0));

        frame.add(buildSidebar(),   BorderLayout.WEST);
        frame.add(buildMainArea(),  BorderLayout.CENTER);
        frame.add(buildStatusBar(), BorderLayout.SOUTH);

        frame.addWindowListener(new WindowAdapter() {
            @Override public void windowClosing(WindowEvent e) { DBConnection.close(); }
        });

        frame.setVisible(true);
        showCard("employees");
        refreshEmployeeTable();
        setStatus("Connected — ready.", ACCENT_GREEN);
    }

    // ════════════════════════════════════════════════════════════════
    // SIDEBAR
    // ════════════════════════════════════════════════════════════════
    private JPanel buildSidebar() {
        // FIX 2 ▸ Width increased from 210 → 230 so full button text is always visible
        JPanel sidebar = new JPanel();
        sidebar.setPreferredSize(new Dimension(230, 0));
        sidebar.setBackground(BG_PANEL);
        sidebar.setLayout(new BoxLayout(sidebar, BoxLayout.Y_AXIS));
        sidebar.setBorder(BorderFactory.createMatteBorder(0, 0, 0, 1, new Color(50, 65, 100)));

        // Logo
        JPanel logoPanel = new JPanel(new BorderLayout());
        logoPanel.setBackground(BG_PANEL);
        logoPanel.setMaximumSize(new Dimension(230, 80));
        logoPanel.setBorder(new EmptyBorder(24, 20, 20, 20));
        JLabel logo = new JLabel("PayrollPro");
        logo.setForeground(ACCENT_BLUE);
        logo.setFont(new Font("SansSerif", Font.BOLD, 16));
        JLabel sub = new JLabel("Payroll Management");
        sub.setForeground(TEXT_MUTED);
        sub.setFont(new Font("SansSerif", Font.PLAIN, 11));
        logoPanel.add(logo, BorderLayout.NORTH);
        logoPanel.add(sub,  BorderLayout.SOUTH);
        sidebar.add(logoPanel);

        // Nav
        sidebar.add(sidebarSection("EMPLOYEES"));
        sidebar.add(navButton("Employees",            "employees",    ACCENT_BLUE));
        sidebar.add(navButton("Add Employee",         "addEmployee",  ACCENT_BLUE));
        sidebar.add(navButton("Add Salary Component", "addComponent", ACCENT_BLUE));
        sidebar.add(Box.createVerticalStrut(12));
        sidebar.add(sidebarSection("PAYROLL"));
        sidebar.add(navButton("Run Payroll",          "runPayroll",   ACCENT_GREEN));
        sidebar.add(navButton("View Payslip",         "viewPayslip",  ACCENT_GREEN));
        sidebar.add(Box.createVerticalStrut(12));
        sidebar.add(sidebarSection("REPORTS"));
        sidebar.add(navButton("Monthly Report",       "monthly",      ACCENT_YELLOW));
        sidebar.add(navButton("Dept Report",          "department",   ACCENT_YELLOW));
        sidebar.add(Box.createVerticalGlue());
        return sidebar;
    }

    private JLabel sidebarSection(String text) {
        JLabel lbl = new JLabel(text);
        lbl.setForeground(TEXT_MUTED);
        lbl.setFont(new Font("SansSerif", Font.BOLD, 10));
        lbl.setBorder(new EmptyBorder(10, 20, 4, 0));
        lbl.setAlignmentX(Component.LEFT_ALIGNMENT);
        // FIX 2 ▸ Ensure label never exceeds sidebar width
        lbl.setMaximumSize(new Dimension(230, 24));
        return lbl;
    }

    private JButton navButton(String text, String card, Color accent) {
        JButton btn = new JButton(text);
        // FIX 2 ▸ Match exact sidebar width; text is never wider than this
        btn.setMaximumSize(new Dimension(230, 42));
        btn.setPreferredSize(new Dimension(230, 42));
        btn.setMinimumSize(new Dimension(230, 42));
        btn.setAlignmentX(Component.LEFT_ALIGNMENT);
        btn.setHorizontalAlignment(SwingConstants.LEFT);
        // FIX 2 ▸ Generous left padding; no right clipping
        btn.setBorder(new EmptyBorder(0, 18, 0, 12));
        btn.setBackground(BG_PANEL);
        btn.setForeground(TEXT_PRIMARY);
        // FIX 2 ▸ Slightly smaller font so longest label ("Add Salary Component") fits
        btn.setFont(new Font("SansSerif", Font.PLAIN, 13));
        btn.setFocusPainted(false);
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btn.setOpaque(true);
        btn.setBorderPainted(false);
        // FIX 2 ▸ Hover: keep the original background colour unchanged so text stays readable
        btn.addMouseListener(new MouseAdapter() {
            @Override public void mouseEntered(MouseEvent e) {
                btn.setBackground(new Color(
                    Math.min(BG_PANEL.getRed()   + 18, 255),
                    Math.min(BG_PANEL.getGreen() + 22, 255),
                    Math.min(BG_PANEL.getBlue()  + 40, 255)
                ));
                btn.setForeground(accent);
            }
            @Override public void mouseExited(MouseEvent e) {
                btn.setBackground(BG_PANEL);
                btn.setForeground(TEXT_PRIMARY);
            }
        });
        btn.addActionListener(e -> {
            showCard(card);
            if ("employees".equals(card))   refreshEmployeeTable();
            if ("addEmployee".equals(card)) refreshDeptCombo();
        });
        return btn;
    }

    // ════════════════════════════════════════════════════════════════
    // MAIN CONTENT AREA
    // ════════════════════════════════════════════════════════════════
    private JPanel buildMainArea() {
        cardLayout   = new CardLayout();
        contentPanel = new JPanel(cardLayout);
        contentPanel.setBackground(BG_DARK);

        contentPanel.add(buildEmployeePanel(),     "employees");
        contentPanel.add(buildAddEmployeePanel(),  "addEmployee");
        contentPanel.add(buildAddComponentPanel(), "addComponent");
        contentPanel.add(buildRunPayrollPanel(),   "runPayroll");
        contentPanel.add(buildPayslipPanel(),      "viewPayslip");
        contentPanel.add(buildMonthlyPanel(),      "monthly");
        contentPanel.add(buildDeptPanel(),         "department");

        return contentPanel;
    }

    private JPanel buildStatusBar() {
        JPanel bar = new JPanel(new BorderLayout());
        bar.setBackground(new Color(14, 19, 32));
        bar.setBorder(new EmptyBorder(4, 16, 4, 16));
        statusBar = new JLabel("Initialising…");
        statusBar.setForeground(TEXT_MUTED);
        statusBar.setFont(new Font("SansSerif", Font.PLAIN, 11));
        bar.add(statusBar, BorderLayout.WEST);
        return bar;
    }

    // ════════════════════════════════════════════════════════════════
    // PANEL 1 — Employee List
    // ════════════════════════════════════════════════════════════════
    private JPanel buildEmployeePanel() {
        JPanel p = darkPanel();
        p.setLayout(new BorderLayout(0, 16));
        p.setBorder(new EmptyBorder(28, 28, 28, 28));
        p.add(pageHeader("Employees", "All active employees in the system"), BorderLayout.NORTH);

        String[] cols = {"ID", "Name", "Email", "Designation", "Dept ID", "Basic Salary", "Status"};
        employeeTableModel = new DefaultTableModel(cols, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        JTable table = styledTable(employeeTableModel);
        p.add(styledScroll(table), BorderLayout.CENTER);

        JButton refresh = accentButton("Refresh", ACCENT_BLUE);
        refresh.addActionListener(e -> refreshEmployeeTable());
        JPanel bottom = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        bottom.setOpaque(false);
        bottom.add(refresh);
        p.add(bottom, BorderLayout.SOUTH);
        return p;
    }

    private void refreshEmployeeTable() {
        employeeTableModel.setRowCount(0);
        try {
            List<Employee> list = empDAO.findAll();
            for (Employee e : list) {
                employeeTableModel.addRow(new Object[]{
                    e.getEmpId(), e.getName(), e.getEmail(),
                    e.getDesignation(), e.getDeptId(),
                    String.format("₹%,.0f", e.getBasicSalary()),
                    e.getStatus()
                });
            }
            setStatus("Loaded " + list.size() + " employees.", ACCENT_GREEN);
        } catch (SQLException ex) {
            setStatus("Error: " + ex.getMessage(), ACCENT_RED);
        }
    }

    // ════════════════════════════════════════════════════════════════
    // PANEL 2 — Add Employee
    // FIX 1 ▸ Dept ID is now a JComboBox loaded from DB — no FK error
    // ════════════════════════════════════════════════════════════════
    private JPanel buildAddEmployeePanel() {
        JPanel p = darkPanel();
        p.setLayout(new BorderLayout(0, 20));
        p.setBorder(new EmptyBorder(28, 28, 28, 28));
        p.add(pageHeader("Add Employee", "Register a new employee record"), BorderLayout.NORTH);

        JPanel form = formCard();
        form.setLayout(new GridBagLayout());
        GridBagConstraints gc = formGbc();

        JTextField fName   = styledField("e.g. Anjali Sharma");
        JTextField fEmail  = styledField("e.g. anjali@company.com");
        JTextField fDesig  = styledField("e.g. Senior Developer");
        JTextField fSalary = styledField("e.g. 80000");
        JTextField fDate   = styledField("YYYY-MM-DD  e.g. 2022-01-15");

        // FIX 1 ▸ Department ComboBox instead of raw text field
        deptCombo = styledCombo(new String[]{"Loading departments…"});

        Object[][] rows = {
            {"Name:",              fName},
            {"Email:",             fEmail},
            {"Designation:",       fDesig},
            {"Department:",        deptCombo},   // ← ComboBox here
            {"Basic Salary (₹):",  fSalary},
            {"Joining Date:",      fDate},
        };

        for (int i = 0; i < rows.length; i++) {
            gc.gridx = 0; gc.gridy = i; gc.weightx = 0.32;
            form.add(formLabel(rows[i][0].toString()), gc);
            gc.gridx = 1; gc.weightx = 0.68;
            form.add((Component) rows[i][1], gc);
        }

        // Hint label under the date field
        gc.gridx = 1; gc.gridy = rows.length; gc.gridwidth = 1;
        JLabel hint = new JLabel("Format: YYYY-MM-DD");
        hint.setForeground(TEXT_MUTED);
        hint.setFont(new Font("SansSerif", Font.ITALIC, 11));
        form.add(hint, gc);

        JButton save = accentButton("Save Employee", ACCENT_GREEN);
        save.addActionListener(e -> {
            String deptLabel = (String) deptCombo.getSelectedItem();
            if (deptLabel == null || deptCombo.getItemCount() == 0
                    || deptLabel.startsWith("Loading") || deptLabel.startsWith("No dept")) {
                showError("Please select a valid department.\nMake sure the department table has rows.");
                return;
            }
            try {
                Employee emp = new Employee();
                emp.setName(fName.getText().trim());
                emp.setEmail(fEmail.getText().trim());
                emp.setDesignation(fDesig.getText().trim());
                emp.setDeptId(deptMap.get(deptLabel));   // ← safe integer from map
                emp.setBasicSalary(Double.parseDouble(fSalary.getText().trim()));
                emp.setJoiningDate(LocalDate.parse(fDate.getText().trim()));
                emp.setStatus("ACTIVE");
                int id = empDAO.save(emp);
                showSuccess("Employee saved successfully!\nAssigned ID: " + id);
                setStatus("Employee '" + emp.getName() + "' added (ID " + id + ").", ACCENT_GREEN);
                fName.setText(""); fEmail.setText(""); fDesig.setText("");
                fSalary.setText(""); fDate.setText("");
            } catch (NumberFormatException nfe) {
                showError("Basic Salary must be a number (e.g. 75000).");
            } catch (java.time.format.DateTimeParseException dte) {
                showError("Invalid date format. Use YYYY-MM-DD (e.g. 2023-06-15).");
            } catch (Exception ex) {
                showError(ex.getMessage());
                setStatus("Error adding employee: " + ex.getMessage(), ACCENT_RED);
            }
        });

        gc.gridx = 0; gc.gridy = rows.length + 1; gc.gridwidth = 2;
        gc.anchor = GridBagConstraints.EAST; gc.fill = GridBagConstraints.NONE;
        gc.insets = new Insets(18, 8, 8, 8);
        form.add(save, gc);

        JScrollPane scroll = new JScrollPane(form);
        scroll.setBorder(null);
        scroll.getViewport().setBackground(BG_DARK);
        p.add(scroll, BorderLayout.CENTER);
        return p;
    }

    /**
     * FIX 1 — Loads department rows from DB and populates the combo.
     * Called every time the "Add Employee" sidebar button is clicked,
     * so new departments inserted later are always reflected.
     */
    private void refreshDeptCombo() {
        deptMap.clear();
        deptCombo.removeAllItems();
        try {
            String sql = "SELECT dept_id, name FROM department ORDER BY dept_id";
            try (Statement st = DBConnection.getConnection().createStatement();
                 ResultSet rs = st.executeQuery(sql)) {
                while (rs.next()) {
                    int    id   = rs.getInt("dept_id");
                    String name = rs.getString("name");
                    String label = id + " – " + name;
                    deptMap.put(label, id);
                    deptCombo.addItem(label);
                }
            }
            if (deptCombo.getItemCount() == 0) {
                deptCombo.addItem("No departments found — add one in DB first");
            }
        } catch (SQLException ex) {
            deptCombo.addItem("Error loading departments");
            setStatus("Could not load departments: " + ex.getMessage(), ACCENT_RED);
        }
    }

    // ════════════════════════════════════════════════════════════════
    // PANEL 3 — Add Salary Component
    // ════════════════════════════════════════════════════════════════
    private JPanel buildAddComponentPanel() {
        JPanel p = darkPanel();
        p.setLayout(new BorderLayout(0, 20));
        p.setBorder(new EmptyBorder(28, 28, 28, 28));
        p.add(pageHeader("Add Salary Component", "Attach an earning or deduction to an employee"), BorderLayout.NORTH);

        JPanel form = formCard();
        form.setLayout(new GridBagLayout());
        GridBagConstraints gc = formGbc();

        JTextField fEmpId = styledField("e.g. 1");
        JTextField fName  = styledField("e.g. HRA");
        JTextField fAmt   = styledField("e.g. 40");
        JComboBox<String> fType = styledCombo(new String[]{"EARNING", "DEDUCTION"});
        JCheckBox fPct = new JCheckBox("Is percentage of basic salary?");
        fPct.setBackground(BG_CARD);
        fPct.setForeground(TEXT_PRIMARY);
        fPct.setFont(new Font("SansSerif", Font.PLAIN, 13));

        Object[][] rows = {
            {"Employee ID:",  fEmpId},
            {"Type:",         fType},
            {"Component Name:", fName},
            {"Amount:",       fAmt},
            {"",              fPct},
        };

        for (int i = 0; i < rows.length; i++) {
            gc.gridx = 0; gc.gridy = i; gc.weightx = 0.35;
            form.add(formLabel(rows[i][0].toString()), gc);
            gc.gridx = 1; gc.weightx = 0.65;
            form.add((Component) rows[i][1], gc);
        }

        JButton save = accentButton("Save Component", ACCENT_GREEN);
        save.addActionListener(e -> {
            try {
                SalaryComponent sc = new SalaryComponent();
                sc.setEmpId(Integer.parseInt(fEmpId.getText().trim()));
                sc.setType(fType.getSelectedItem().toString());
                sc.setName(fName.getText().trim());
                sc.setAmount(Double.parseDouble(fAmt.getText().trim()));
                sc.setPercentage(fPct.isSelected());
                compDAO.save(sc);
                showSuccess("Salary component saved.");
                setStatus("Component '" + sc.getName() + "' saved for emp #" + sc.getEmpId() + ".", ACCENT_GREEN);
                fEmpId.setText(""); fName.setText(""); fAmt.setText(""); fPct.setSelected(false);
            } catch (NumberFormatException nfe) {
                showError("Employee ID and Amount must be numbers.");
            } catch (Exception ex) {
                showError(ex.getMessage());
                setStatus("Error: " + ex.getMessage(), ACCENT_RED);
            }
        });

        gc.gridx = 0; gc.gridy = rows.length; gc.gridwidth = 2;
        gc.anchor = GridBagConstraints.EAST; gc.fill = GridBagConstraints.NONE;
        gc.insets = new Insets(18, 8, 8, 8);
        form.add(save, gc);

        JPanel wrap = new JPanel(new FlowLayout(FlowLayout.LEFT));
        wrap.setOpaque(false);
        wrap.add(form);
        p.add(wrap, BorderLayout.CENTER);
        return p;
    }

    // ════════════════════════════════════════════════════════════════
    // PANEL 4 — Run Monthly Payroll
    // ════════════════════════════════════════════════════════════════
    private JPanel buildRunPayrollPanel() {
        JPanel p = darkPanel();
        p.setLayout(new BorderLayout(0, 20));
        p.setBorder(new EmptyBorder(28, 28, 28, 28));
        p.add(pageHeader("Run Monthly Payroll", "Process payroll for all active employees"), BorderLayout.NORTH);

        JPanel form = formCard();
        form.setLayout(new GridBagLayout());
        GridBagConstraints gc = formGbc();

        LocalDate now = LocalDate.now();
        JTextField fMonth = styledField(String.valueOf(now.getMonthValue()));
        JTextField fYear  = styledField(String.valueOf(now.getYear()));
        JTextArea  log    = new JTextArea(10, 40);
        log.setEditable(false);
        log.setBackground(new Color(14, 19, 32));
        log.setForeground(ACCENT_GREEN);
        log.setFont(new Font("Monospaced", Font.PLAIN, 12));
        log.setBorder(new EmptyBorder(10, 12, 10, 12));

        gc.gridx = 0; gc.gridy = 0; gc.weightx = 0.3;
        form.add(formLabel("Month (1–12):"), gc);
        gc.gridx = 1; gc.weightx = 0.7;
        form.add(fMonth, gc);
        gc.gridx = 0; gc.gridy = 1; gc.weightx = 0.3;
        form.add(formLabel("Year:"), gc);
        gc.gridx = 1; gc.weightx = 0.7;
        form.add(fYear, gc);
        gc.gridx = 0; gc.gridy = 2; gc.gridwidth = 2;
        gc.weightx = 1.0; gc.fill = GridBagConstraints.BOTH; gc.weighty = 1.0;
        gc.insets = new Insets(14, 8, 8, 8);
        form.add(styledScroll(log), gc);
        gc.weighty = 0; gc.fill = GridBagConstraints.HORIZONTAL;

        JButton run = accentButton("Run Payroll", ACCENT_GREEN);
        run.addActionListener(e -> {
            try {
                int m = Integer.parseInt(fMonth.getText().trim());
                int y = Integer.parseInt(fYear.getText().trim());
                log.setText("Processing payroll for " + m + "/" + y + "...\n");
                setStatus("Running payroll…", ACCENT_YELLOW);
                java.io.ByteArrayOutputStream baos = new java.io.ByteArrayOutputStream();
                java.io.PrintStream oldOut = System.out;
                System.setOut(new java.io.PrintStream(baos));
                try { payroll.runPayroll(m, y); } finally { System.setOut(oldOut); }
                log.append(baos.toString());
                log.append("\n✅  Done.\n");
                setStatus("Payroll for " + m + "/" + y + " completed.", ACCENT_GREEN);
            } catch (NumberFormatException nfe) {
                log.append("\n❌  Month and Year must be numbers.\n");
            } catch (Exception ex) {
                log.append("\n❌  ERROR: " + ex.getMessage() + "\n");
                setStatus("Payroll failed: " + ex.getMessage(), ACCENT_RED);
            }
        });

        gc.gridx = 0; gc.gridy = 3; gc.gridwidth = 2;
        gc.anchor = GridBagConstraints.EAST; gc.fill = GridBagConstraints.NONE;
        gc.insets = new Insets(12, 8, 8, 8);
        form.add(run, gc);
        p.add(form, BorderLayout.CENTER);
        return p;
    }

    // ════════════════════════════════════════════════════════════════
    // PANEL 5 — View Payslip
    // ════════════════════════════════════════════════════════════════
    private JPanel buildPayslipPanel() {
        JPanel p = darkPanel();
        p.setLayout(new BorderLayout(0, 20));
        p.setBorder(new EmptyBorder(28, 28, 28, 28));
        p.add(pageHeader("View Payslip", "Fetch an individual employee payslip"), BorderLayout.NORTH);

        JPanel form = formCard();
        form.setLayout(new GridBagLayout());
        GridBagConstraints gc = formGbc();

        JTextField fEmpId = styledField("e.g. 1");
        JTextField fMonth = styledField(String.valueOf(LocalDate.now().getMonthValue()));
        JTextField fYear  = styledField(String.valueOf(LocalDate.now().getYear()));

        JPanel slipCard = new JPanel(new GridLayout(0, 2, 0, 8));
        slipCard.setBackground(new Color(20, 28, 50));
        slipCard.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(new Color(50, 70, 120), 1),
            new EmptyBorder(20, 24, 20, 24)
        ));
        slipCard.setVisible(false);

        String[] labels = {"Employee ID:", "Month (1–12):", "Year:"};
        JTextField[] flds = {fEmpId, fMonth, fYear};
        for (int i = 0; i < labels.length; i++) {
            gc.gridx = 0; gc.gridy = i; gc.weightx = 0.35;
            form.add(formLabel(labels[i]), gc);
            gc.gridx = 1; gc.weightx = 0.65;
            form.add(flds[i], gc);
        }

        JButton fetch = accentButton("Fetch Payslip", ACCENT_BLUE);
        fetch.addActionListener(e -> {
            slipCard.setVisible(false);
            slipCard.removeAll();
            try {
                int eid = Integer.parseInt(fEmpId.getText().trim());
                int m   = Integer.parseInt(fMonth.getText().trim());
                int y   = Integer.parseInt(fYear.getText().trim());
                java.io.ByteArrayOutputStream baos = new java.io.ByteArrayOutputStream();
                java.io.PrintStream oldOut = System.out;
                System.setOut(new java.io.PrintStream(baos));
                try { reports.printPayslip(eid, m, y); } finally { System.setOut(oldOut); }
                String raw = baos.toString().trim();
                if (raw.contains("No payslip found")) {
                    showError("No payslip found for employee " + eid + " in " + m + "/" + y
                        + ".\nRun payroll first.");
                    setStatus("No payslip found.", ACCENT_YELLOW);
                    return;
                }
                for (String line : raw.split("\n")) {
                    String l = line.trim();
                    if (l.contains(":") && !l.startsWith("╔") && !l.startsWith("╚")
                            && !l.startsWith("╠") && !l.startsWith("║") && !l.startsWith("─")) {
                        String[] parts = l.split(":", 2);
                        if (parts.length == 2) {
                            JLabel key = new JLabel(parts[0].trim());
                            key.setForeground(TEXT_MUTED);
                            key.setFont(new Font("SansSerif", Font.PLAIN, 13));
                            JLabel val = new JLabel(parts[1].trim());
                            val.setForeground(TEXT_PRIMARY);
                            val.setFont(new Font("SansSerif", Font.BOLD, 13));
                            slipCard.add(key);
                            slipCard.add(val);
                        }
                    }
                }
                slipCard.setVisible(true);
                slipCard.revalidate();
                slipCard.repaint();
                setStatus("Payslip loaded for employee #" + eid + ".", ACCENT_GREEN);
            } catch (NumberFormatException nfe) {
                showError("Employee ID, Month, and Year must be numbers.");
            } catch (Exception ex) {
                showError(ex.getMessage());
                setStatus("Error: " + ex.getMessage(), ACCENT_RED);
            }
        });

        gc.gridx = 0; gc.gridy = labels.length; gc.gridwidth = 2;
        gc.anchor = GridBagConstraints.EAST; gc.fill = GridBagConstraints.NONE;
        gc.insets = new Insets(16, 8, 8, 8);
        form.add(fetch, gc);

        JPanel center = new JPanel();
        center.setOpaque(false);
        center.setLayout(new BoxLayout(center, BoxLayout.Y_AXIS));
        center.add(form);
        center.add(Box.createVerticalStrut(20));
        JPanel slipWrap = new JPanel(new FlowLayout(FlowLayout.LEFT));
        slipWrap.setOpaque(false);
        slipWrap.add(slipCard);
        center.add(slipWrap);

        JScrollPane scroll = new JScrollPane(center);
        scroll.setBorder(null);
        scroll.getViewport().setBackground(BG_DARK);
        p.add(scroll, BorderLayout.CENTER);
        return p;
    }

    // ════════════════════════════════════════════════════════════════
    // PANEL 6 — Monthly Summary Report
    // ════════════════════════════════════════════════════════════════
    private JPanel buildMonthlyPanel() {
        JPanel p = darkPanel();
        p.setLayout(new BorderLayout(0, 20));
        p.setBorder(new EmptyBorder(28, 28, 28, 28));
        p.add(pageHeader("Monthly Summary Report", "Aggregate payroll figures for a given month"), BorderLayout.NORTH);

        JPanel form = formCard();
        form.setLayout(new GridBagLayout());
        GridBagConstraints gc = formGbc();

        JTextField fMonth = styledField(String.valueOf(LocalDate.now().getMonthValue()));
        JTextField fYear  = styledField(String.valueOf(LocalDate.now().getYear()));
        JTextArea  output = new JTextArea(12, 50);
        output.setEditable(false);
        output.setBackground(new Color(14, 19, 32));
        output.setForeground(ACCENT_GREEN);
        output.setFont(new Font("Monospaced", Font.PLAIN, 13));
        output.setBorder(new EmptyBorder(12, 14, 12, 14));

        gc.gridx = 0; gc.gridy = 0; gc.weightx = 0.35;
        form.add(formLabel("Month (1–12):"), gc);
        gc.gridx = 1; gc.weightx = 0.65;
        form.add(fMonth, gc);
        gc.gridx = 0; gc.gridy = 1; gc.weightx = 0.35;
        form.add(formLabel("Year:"), gc);
        gc.gridx = 1; gc.weightx = 0.65;
        form.add(fYear, gc);
        gc.gridx = 0; gc.gridy = 2; gc.gridwidth = 2; gc.weightx = 1.0;
        gc.fill = GridBagConstraints.BOTH; gc.weighty = 1.0;
        gc.insets = new Insets(14, 8, 8, 8);
        form.add(styledScroll(output), gc);
        gc.weighty = 0; gc.fill = GridBagConstraints.HORIZONTAL;

        JButton run = accentButton("Generate Report", ACCENT_YELLOW);
        run.addActionListener(e -> {
            try {
                int m = Integer.parseInt(fMonth.getText().trim());
                int y = Integer.parseInt(fYear.getText().trim());
                java.io.ByteArrayOutputStream baos = new java.io.ByteArrayOutputStream();
                java.io.PrintStream oldOut = System.out;
                System.setOut(new java.io.PrintStream(baos));
                try { reports.monthlyReport(m, y); } finally { System.setOut(oldOut); }
                output.setText(baos.toString());
                setStatus("Monthly report for " + m + "/" + y + " generated.", ACCENT_GREEN);
            } catch (NumberFormatException nfe) {
                showError("Month and Year must be numbers.");
            } catch (Exception ex) {
                output.setText("Error: " + ex.getMessage());
                setStatus("Error: " + ex.getMessage(), ACCENT_RED);
            }
        });

        gc.gridx = 0; gc.gridy = 3; gc.gridwidth = 2;
        gc.anchor = GridBagConstraints.EAST; gc.fill = GridBagConstraints.NONE;
        gc.insets = new Insets(12, 8, 8, 8);
        form.add(run, gc);
        p.add(form, BorderLayout.CENTER);
        return p;
    }

    // ════════════════════════════════════════════════════════════════
    // PANEL 7 — Department-wise Report
    // ════════════════════════════════════════════════════════════════
    private JPanel buildDeptPanel() {
        JPanel p = darkPanel();
        p.setLayout(new BorderLayout(0, 20));
        p.setBorder(new EmptyBorder(28, 28, 28, 28));
        p.add(pageHeader("Department-wise Report", "Payroll cost broken down by department"), BorderLayout.NORTH);

        JPanel form = formCard();
        form.setLayout(new GridBagLayout());
        GridBagConstraints gc = formGbc();

        JTextField fMonth = styledField(String.valueOf(LocalDate.now().getMonthValue()));
        JTextField fYear  = styledField(String.valueOf(LocalDate.now().getYear()));

        String[] cols = {"Department", "Headcount", "Gross Salary", "Net Salary"};
        reportTableModel = new DefaultTableModel(cols, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        JTable table = styledTable(reportTableModel);

        gc.gridx = 0; gc.gridy = 0; gc.weightx = 0.35;
        form.add(formLabel("Month (1–12):"), gc);
        gc.gridx = 1; gc.weightx = 0.65;
        form.add(fMonth, gc);
        gc.gridx = 0; gc.gridy = 1; gc.weightx = 0.35;
        form.add(formLabel("Year:"), gc);
        gc.gridx = 1; gc.weightx = 0.65;
        form.add(fYear, gc);
        gc.gridx = 0; gc.gridy = 2; gc.gridwidth = 2; gc.weightx = 1.0;
        gc.fill = GridBagConstraints.BOTH; gc.weighty = 1.0;
        gc.insets = new Insets(14, 8, 8, 8);
        form.add(styledScroll(table), gc);
        gc.weighty = 0; gc.fill = GridBagConstraints.HORIZONTAL;

        JButton run = accentButton("Generate Report", ACCENT_YELLOW);
        run.addActionListener(e -> {
            try {
                int m = Integer.parseInt(fMonth.getText().trim());
                int y = Integer.parseInt(fYear.getText().trim());
                reportTableModel.setRowCount(0);
                java.io.ByteArrayOutputStream baos = new java.io.ByteArrayOutputStream();
                java.io.PrintStream oldOut = System.out;
                System.setOut(new java.io.PrintStream(baos));
                try { reports.departmentReport(m, y); } finally { System.setOut(oldOut); }
                for (String line : baos.toString().split("\n")) {
                    line = line.trim();
                    if (!line.isEmpty() && !line.startsWith("=") && !line.startsWith("-")
                            && !line.startsWith("Dept") && !line.startsWith("Department")) {
                        String[] parts = line.split("\\s{2,}");
                        if (parts.length >= 4) {
                            reportTableModel.addRow(new Object[]{parts[0], parts[1], parts[2], parts[3]});
                        }
                    }
                }
                setStatus("Department report for " + m + "/" + y + " loaded.", ACCENT_GREEN);
            } catch (NumberFormatException nfe) {
                showError("Month and Year must be numbers.");
            } catch (Exception ex) {
                showError(ex.getMessage());
                setStatus("Error: " + ex.getMessage(), ACCENT_RED);
            }
        });

        gc.gridx = 0; gc.gridy = 3; gc.gridwidth = 2;
        gc.anchor = GridBagConstraints.EAST; gc.fill = GridBagConstraints.NONE;
        gc.insets = new Insets(12, 8, 8, 8);
        form.add(run, gc);
        p.add(form, BorderLayout.CENTER);
        return p;
    }

    // ════════════════════════════════════════════════════════════════
    // HELPERS
    // ════════════════════════════════════════════════════════════════
    private JPanel darkPanel() {
        JPanel p = new JPanel();
        p.setBackground(BG_DARK);
        return p;
    }

    private JPanel formCard() {
        JPanel p = new JPanel();
        p.setBackground(BG_CARD);
        p.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(new Color(50, 70, 120), 1),
            new EmptyBorder(20, 24, 20, 24)
        ));
        return p;
    }

    private JPanel pageHeader(String title, String subtitle) {
        JPanel h = new JPanel(new BorderLayout(0, 4));
        h.setOpaque(false);
        h.setBorder(new EmptyBorder(0, 0, 10, 0));
        JLabel t = new JLabel(title);
        t.setForeground(TEXT_PRIMARY);
        t.setFont(new Font("SansSerif", Font.BOLD, 22));
        JLabel s = new JLabel(subtitle);
        s.setForeground(TEXT_MUTED);
        s.setFont(new Font("SansSerif", Font.PLAIN, 13));
        h.add(t, BorderLayout.NORTH);
        h.add(s, BorderLayout.SOUTH);
        return h;
    }

    private JTextField styledField(String placeholder) {
        JTextField f = new JTextField(placeholder, 22);
        f.setBackground(new Color(24, 32, 52));
        f.setForeground(TEXT_PRIMARY);
        f.setCaretColor(TEXT_PRIMARY);
        f.setFont(new Font("SansSerif", Font.PLAIN, 13));
        f.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(new Color(50, 70, 120), 1),
            new EmptyBorder(7, 10, 7, 10)
        ));
        return f;
    }

    private JComboBox<String> styledCombo(String[] items) {
        JComboBox<String> cb = new JComboBox<>(items);
        cb.setBackground(new Color(24, 32, 52));
        cb.setForeground(TEXT_PRIMARY);
        cb.setFont(new Font("SansSerif", Font.PLAIN, 13));
        return cb;
    }

    private JLabel formLabel(String text) {
        JLabel l = new JLabel(text);
        l.setForeground(TEXT_MUTED);
        l.setFont(new Font("SansSerif", Font.PLAIN, 13));
        return l;
    }

    private JButton accentButton(String text, Color color) {
        JButton b = new JButton(text);
        b.setBackground(color);
        b.setForeground(Color.WHITE);
        b.setFont(new Font("SansSerif", Font.BOLD, 13));
        b.setBorder(new EmptyBorder(9, 22, 9, 22));
        b.setFocusPainted(false);
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        b.setOpaque(true);
        b.setBorderPainted(false);
        Color hover = color.darker();
        b.addMouseListener(new MouseAdapter() {
            @Override public void mouseEntered(MouseEvent e) { b.setBackground(hover); }
            @Override public void mouseExited(MouseEvent e)  { b.setBackground(color); }
        });
        return b;
    }

    private JTable styledTable(DefaultTableModel model) {
        JTable t = new JTable(model);
        t.setBackground(BG_PANEL);
        t.setForeground(TEXT_PRIMARY);
        t.setFont(new Font("SansSerif", Font.PLAIN, 13));
        t.setRowHeight(32);
        t.setShowGrid(false);
        t.setIntercellSpacing(new Dimension(0, 0));
        t.setSelectionBackground(ACCENT_BLUE.darker());
        t.setSelectionForeground(Color.WHITE);

        JTableHeader header = t.getTableHeader();
        header.setBackground(TABLE_HEADER);
        header.setForeground(TEXT_MUTED);
        header.setFont(new Font("SansSerif", Font.BOLD, 12));
        header.setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, new Color(50, 65, 100)));

        t.setDefaultRenderer(Object.class, new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable tbl, Object val,
                    boolean sel, boolean fcs, int row, int col) {
                super.getTableCellRendererComponent(tbl, val, sel, fcs, row, col);
                setBorder(new EmptyBorder(0, 12, 0, 12));
                if (!sel) setBackground(row % 2 == 0 ? BG_PANEL : TABLE_ALT);
                return this;
            }
        });
        return t;
    }

    private <T extends Component> JScrollPane styledScroll(T component) {
        JScrollPane sp = new JScrollPane(component);
        sp.setBorder(BorderFactory.createLineBorder(new Color(40, 55, 90), 1));
        sp.getViewport().setBackground(BG_PANEL);
        sp.setBackground(BG_PANEL);
        return sp;
    }

    private GridBagConstraints formGbc() {
        GridBagConstraints gc = new GridBagConstraints();
        gc.insets  = new Insets(7, 8, 7, 8);
        gc.fill    = GridBagConstraints.HORIZONTAL;
        gc.anchor  = GridBagConstraints.WEST;
        return gc;
    }

    private void showCard(String name) { cardLayout.show(contentPanel, name); }

    private void setStatus(String msg, Color color) {
        statusBar.setText("  " + msg);
        statusBar.setForeground(color);
    }

    private void showSuccess(String msg) {
        JOptionPane.showMessageDialog(frame, msg, "Success", JOptionPane.INFORMATION_MESSAGE);
    }

    private void showError(String msg) {
        JOptionPane.showMessageDialog(frame, msg, "Error", JOptionPane.ERROR_MESSAGE);
    }
}