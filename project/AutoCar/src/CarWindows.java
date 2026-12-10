/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/GUIForms/JFrame.java to edit this template
 */

/**
 *
 * @author ENG0NASR
 */

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import javax.swing.JOptionPane;
import javax.swing.table.DefaultTableModel;
public class CarWindows extends javax.swing.JFrame {
    
    private static final java.util.logging.Logger logger = java.util.logging.Logger.getLogger(CarWindows.class.getName());
private int selectedCarId = -1;
private int selectedUserId = -1;
private int selectedCustomerId = -1;
private String currentRole = "Admin";
private java.util.List<Integer> rentalCustomerIds = new java.util.ArrayList<>();
    private java.util.List<Integer> rentalCarIds = new java.util.ArrayList<>();
    private java.util.List<Double> rentalCarRates = new java.util.ArrayList<>();
    private java.util.List<Integer> returnRentalIds = new java.util.ArrayList<>();
    private java.util.List<Integer> returnCarIds = new java.util.ArrayList<>();
    private java.util.List<java.time.LocalDate> returnDueDates = new java.util.ArrayList<>();
    private java.util.List<Double> returnDailyRates = new java.util.ArrayList<>();
    /**
     * Creates new form CarWindows
     */
    public CarWindows() {
        initComponents();
        loadHomeData();
        loadCarsData();
    }
   public CarWindows(String username, String role) {
        this();
        if (role != null && !role.isEmpty()) {
            this.currentRole = role.trim();
        }
        if (username != null && !username.isEmpty()) {
            Admin.setText(username + (role != null && !role.isEmpty() ? " (" + role + ")" : ""));
            jLabel1.setText("Welcome, " + username + "!");
        }
        applyRolePermissions(this.currentRole);
    }

    private void applyRolePermissions(String role) {
        String normalizedRole = role == null ? "" : role.trim();
        boolean isAdmin = normalizedRole.equalsIgnoreCase("Admin")
                || normalizedRole.equalsIgnoreCase("Administrator")
                || normalizedRole.equalsIgnoreCase("Manager");

        if (!isAdmin) {
            Users.setEnabled(false);
            Reports.setEnabled(false);

            btnDeleteCar.setEnabled(false);
            btnDeleteCustomer.setEnabled(false);
            btnDeleteUser.setEnabled(false);
        }
    }
    
    
    private void loadCarsData() {
        DefaultTableModel model = (DefaultTableModel) tblCars.getModel();
        model.setRowCount(0);
        String sql = "SELECT CarID, Model, PlateNo, DailyRate, Status FROM Cars ORDER BY CarID DESC";

        try (Connection con = DBConnection.getConnection();
             PreparedStatement pst = con.prepareStatement(sql);
             ResultSet rs = pst.executeQuery()) {

            while (rs.next()) {
                model.addRow(new Object[]{
                    rs.getInt("CarID"),
                    rs.getString("Model"),
                    rs.getString("PlateNo"),
                    rs.getDouble("DailyRate"),
                    rs.getString("Status")
                });
            }
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "خطأ في تحميل بيانات السيارات:\n" + ex.getMessage());
        }
    }
    private void loadCustomersData() {
        DefaultTableModel model = (DefaultTableModel) tblCustomers.getModel();
        model.setRowCount(0);
        String sql = "SELECT CustomerID, FullName, Phone, LicenseNo FROM Customers ORDER BY CustomerID DESC";

        try (Connection con = DBConnection.getConnection();
             PreparedStatement pst = con.prepareStatement(sql);
             ResultSet rs = pst.executeQuery()) {

            while (rs.next()) {
                model.addRow(new Object[]{
                    rs.getInt("CustomerID"),
                    rs.getString("FullName"),
                    rs.getString("Phone"),
                    rs.getString("LicenseNo")
                });
            }
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "خطأ في تحميل بيانات العملاء:\n" + ex.getMessage());
        }
    }
    private void loadRentalCombos() {
        cmbRentalCustomer.removeAllItems();
        rentalCustomerIds.clear();

        String sqlCustomers = "SELECT CustomerID, FullName FROM Customers ORDER BY FullName";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement pst = con.prepareStatement(sqlCustomers);
             ResultSet rs = pst.executeQuery()) {

            while (rs.next()) {
                rentalCustomerIds.add(rs.getInt("CustomerID"));
                cmbRentalCustomer.addItem(rs.getString("FullName"));
            }
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "خطأ في تحميل قائمة العملاء:\n" + ex.getMessage());
        }

        cmbRentalCar.removeAllItems();
        rentalCarIds.clear();
        rentalCarRates.clear();

        String sqlCars = "SELECT CarID, Model, PlateNo, DailyRate FROM Cars WHERE Status = 'Available' ORDER BY Model";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement pst = con.prepareStatement(sqlCars);
             ResultSet rs = pst.executeQuery()) {

            while (rs.next()) {
                rentalCarIds.add(rs.getInt("CarID"));
                double rate = rs.getDouble("DailyRate");
                rentalCarRates.add(rate);
                cmbRentalCar.addItem(rs.getString("Model") + " (" + rs.getString("PlateNo") + ") - " + rate + "/day");
            }
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "خطأ في تحميل السيارات المتاحة:\n" + ex.getMessage());
        }

        calculateRentalCost();
    }

   private void calculateRentalCost() {
        int carIdx = cmbRentalCar.getSelectedIndex();
        if (carIdx < 0 || carIdx >= rentalCarRates.size()) {
            lblTotalCostValue.setText("0 EGP");
            return;
        }

        try {
            java.time.LocalDate start = java.time.LocalDate.parse(txtStartDate.getText().trim());
            java.time.LocalDate end = java.time.LocalDate.parse(txtReturnDate.getText().trim());
            long days = java.time.temporal.ChronoUnit.DAYS.between(start, end);

            if (days <= 0) {
                lblTotalCostValue.setText("0 EGP");
                return;
            }

            double total = days * rentalCarRates.get(carIdx);
            lblTotalCostValue.setText(String.format(java.util.Locale.US, "%,.0f EGP", total));
        } catch (Exception ex) {
            lblTotalCostValue.setText("0 EGP");
        }
    }
    private void loadRentalsData() {
        DefaultTableModel model = (DefaultTableModel) tblRentals.getModel();
        model.setRowCount(0);

        String sql =
            "SELECT r.RentalID, c.FullName, ca.Model, r.StartDate, r.DueDate, r.TotalCost, r.Status " +
            "FROM Rentals r " +
            "JOIN Customers c ON r.CustomerID = c.CustomerID " +
            "JOIN Cars ca ON r.CarID = ca.CarID " +
            "ORDER BY r.RentalID DESC";

        try (Connection con = DBConnection.getConnection();
             PreparedStatement pst = con.prepareStatement(sql);
             ResultSet rs = pst.executeQuery()) {

            while (rs.next()) {
                model.addRow(new Object[]{
                    rs.getInt("RentalID"),
                    rs.getString("FullName"),
                    rs.getString("Model"),
                    rs.getDate("StartDate"),
                    rs.getDate("DueDate"),
                    rs.getBigDecimal("TotalCost") + " EGP",
                    rs.getString("Status")
                });
            }
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "خطأ في تحميل الحجوزات:\n" + ex.getMessage());
        }
    }
    private void loadReturnCombos() {
        cmbReturnRental.removeAllItems();
        returnRentalIds.clear();
        returnCarIds.clear();
        returnDueDates.clear();
        returnDailyRates.clear();

        String sql =
            "SELECT r.RentalID, c.FullName, ca.CarID, ca.Model, ca.PlateNo, ca.DailyRate, r.DueDate " +
            "FROM Rentals r " +
            "JOIN Customers c ON r.CustomerID = c.CustomerID " +
            "JOIN Cars ca ON r.CarID = ca.CarID " +
            "WHERE r.Status = 'Active' " +
            "ORDER BY r.RentalID DESC";

        try (Connection con = DBConnection.getConnection();
             PreparedStatement pst = con.prepareStatement(sql);
             ResultSet rs = pst.executeQuery()) {

            while (rs.next()) {
                returnRentalIds.add(rs.getInt("RentalID"));
                returnCarIds.add(rs.getInt("CarID"));
                returnDueDates.add(rs.getDate("DueDate").toLocalDate());
                returnDailyRates.add(rs.getDouble("DailyRate"));

                cmbReturnRental.addItem("#" + rs.getInt("RentalID") + " - " + rs.getString("FullName"));
            }
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "خطأ في تحميل الحجوزات النشطة:\n" + ex.getMessage());
        }

        updateReturnSelectionDetails();
    }

    private void updateReturnSelectionDetails() {
        int idx = cmbReturnRental.getSelectedIndex();
        if (idx < 0 || idx >= returnRentalIds.size()) {
            txtReturnCustomer.setText("");
            txtReturnCarModel.setText("");
            txtDelayDays.setText("0");
            txtLateFee.setText("0 EGP");
            return;
        }

        String itemText = cmbReturnRental.getSelectedItem().toString();
        String customerName = itemText.contains(" - ") ? itemText.substring(itemText.indexOf(" - ") + 3) : itemText;
        txtReturnCustomer.setText(customerName);

        int carId = returnCarIds.get(idx);
        try (Connection con = DBConnection.getConnection();
             PreparedStatement pst = con.prepareStatement("SELECT Model, PlateNo FROM Cars WHERE CarID = ?")) {
            pst.setInt(1, carId);
            try (ResultSet rs = pst.executeQuery()) {
                if (rs.next()) {
                    txtReturnCarModel.setText(rs.getString("Model") + " (" + rs.getString("PlateNo") + ")");
                }
            }
        } catch (Exception ex) {
            txtReturnCarModel.setText("");
        }

        calculateDelayAndFee();
    }

    private void calculateDelayAndFee() {
        int idx = cmbReturnRental.getSelectedIndex();
        if (idx < 0 || idx >= returnDueDates.size()) {
            txtDelayDays.setText("0");
            txtLateFee.setText("0 EGP");
            return;
        }

        try {
            java.time.LocalDate dueDate = returnDueDates.get(idx);
            java.time.LocalDate actualReturn = java.time.LocalDate.parse(txtActualReturnDate.getText().trim());
            long delay = java.time.temporal.ChronoUnit.DAYS.between(dueDate, actualReturn);
            if (delay < 0) {
                delay = 0;
            }

            double lateFeePerDay = returnDailyRates.get(idx) * 0.5;
            double totalFee = delay * lateFeePerDay;

            txtDelayDays.setText(String.valueOf(delay));
            txtLateFee.setText(String.format("%,.0f EGP", totalFee));
        } catch (Exception ex) {
            txtDelayDays.setText("0");
            txtLateFee.setText("0 EGP");
        }
    }

    private void loadReturnsData() {
        DefaultTableModel model = (DefaultTableModel) tblReturns.getModel();
        model.setRowCount(0);

        String sql =
            "SELECT ret.ReturnID, ret.RentalID, c.FullName, ca.Model, ret.DelayDays, ret.LateFee, r.Status " +
            "FROM Returns ret " +
            "JOIN Rentals r ON ret.RentalID = r.RentalID " +
            "JOIN Customers c ON r.CustomerID = c.CustomerID " +
            "JOIN Cars ca ON r.CarID = ca.CarID " +
            "ORDER BY ret.ReturnID DESC";

        try (Connection con = DBConnection.getConnection();
             PreparedStatement pst = con.prepareStatement(sql);
             ResultSet rs = pst.executeQuery()) {

            while (rs.next()) {
                model.addRow(new Object[]{
                    rs.getInt("ReturnID"),
                    rs.getInt("RentalID"),
                    rs.getString("FullName"),
                    rs.getString("Model"),
                    rs.getInt("DelayDays"),
                    rs.getBigDecimal("LateFee") + " EGP",
                    rs.getString("Status")
                });
            }
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "خطأ في تحميل سجل المرتجعات:\n" + ex.getMessage());
        }
    }
    private void loadReportsData() {
        String fromStr = txtRepFromDate.getText().trim();
        String toStr = txtRepToDate.getText().trim();

        java.sql.Date sqlFrom;
        java.sql.Date sqlTo;
        try {
            sqlFrom = java.sql.Date.valueOf(java.time.LocalDate.parse(fromStr));
            sqlTo = java.sql.Date.valueOf(java.time.LocalDate.parse(toStr));
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "صيغة التاريخ يجب أن تكون YYYY-MM-DD (مثال: 2026-11-01).");
            return;
        }

        String baseSql =
            "SELECT COUNT(*), ISNULL(SUM(TotalCost), 0) " +
            "FROM Rentals " +
            "WHERE StartDate BETWEEN ? AND ?";

        String lateSql =
            "SELECT ISNULL(SUM(ret.LateFee), 0) " +
            "FROM Returns ret " +
            "JOIN Rentals r ON ret.RentalID = r.RentalID " +
            "WHERE r.StartDate BETWEEN ? AND ?";

        try (Connection con = DBConnection.getConnection()) {
            int totalRentals = 0;
            double baseRevenue = 0;
            double lateFees = 0;

            try (PreparedStatement ps1 = con.prepareStatement(baseSql)) {
                ps1.setDate(1, sqlFrom);
                ps1.setDate(2, sqlTo);
                try (ResultSet rs1 = ps1.executeQuery()) {
                    if (rs1.next()) {
                        totalRentals = rs1.getInt(1);
                        baseRevenue = rs1.getDouble(2);
                    }
                }
            }

            try (PreparedStatement ps2 = con.prepareStatement(lateSql)) {
                ps2.setDate(1, sqlFrom);
                ps2.setDate(2, sqlTo);
                try (ResultSet rs2 = ps2.executeQuery()) {
                    if (rs2.next()) {
                        lateFees = rs2.getDouble(1);
                    }
                }
            }

            double netTotal = baseRevenue + lateFees;

            lblRepCompletedRentals.setText(String.valueOf(totalRentals));
            lblRepMonthlyRevenue.setText(String.format(java.util.Locale.US, "%,.0f EGP", netTotal));
            lblRepLateFees.setText(String.format(java.util.Locale.US, "%,.0f EGP", lateFees));

            DefaultTableModel model = (DefaultTableModel) tblReports.getModel();
            model.setRowCount(0);

            String periodLabel = fromStr.substring(0, 7);
            model.addRow(new Object[]{
                periodLabel,
                totalRentals,
                String.format(java.util.Locale.US, "%,.0f EGP", baseRevenue),
                String.format(java.util.Locale.US, "%,.0f EGP", lateFees),
                String.format(java.util.Locale.US, "%,.0f EGP", netTotal)
            });
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "خطأ في تحميل التقرير:\n" + ex.getMessage());
        }
    }
    private void loadUsersData() {
        DefaultTableModel model = (DefaultTableModel) tblUsers.getModel();
        model.setRowCount(0);

        String sql = "SELECT UserID, Username, Role, Status FROM Users ORDER BY UserID DESC";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement pst = con.prepareStatement(sql);
             ResultSet rs = pst.executeQuery()) {

            while (rs.next()) {
                model.addRow(new Object[]{
                    rs.getInt("UserID"),
                    rs.getString("Username"),
                    rs.getString("Role"),
                    rs.getString("Status"),
                    "-"
                });
            }
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "خطأ في تحميل بيانات المستخدمين:\n" + ex.getMessage());
        }
    }

    private void clearUserForm() {
        txtUsername.setText("");
        txtUserPassword.setText("");
        if (cmbUserRole.getItemCount() > 0) {
            cmbUserRole.setSelectedIndex(0);
        }
        if (cmbUserStatus.getItemCount() > 0) {
            cmbUserStatus.setSelectedIndex(0);
        }
        selectedUserId = -1;
        tblUsers.clearSelection();
    }
private void loadHomeData() {
        try (Connection con = DBConnection.getConnection()) {
            // 1. تحديث الكروت الأربعة
            valTotalCars.setText(getSingleValue(con, "SELECT COUNT(*) FROM Cars"));
            valActiveRentals.setText(getSingleValue(con, "SELECT COUNT(*) FROM Rentals WHERE Status = 'Active'"));
            valCustomers.setText(getSingleValue(con, "SELECT COUNT(*) FROM Customers"));
            valTotalRevenue.setText(getSingleValue(con, "SELECT ISNULL(SUM(TotalCost), 0) FROM Rentals"));

            // 2. جدول Recent Rentals
            DefaultTableModel rentalsModel = (DefaultTableModel) tblRecentRentals.getModel();
            rentalsModel.setRowCount(0);
            String qRentals =
                "SELECT r.RentalID, c.FullName, ca.Model, r.StartDate, r.Status " +
                "FROM Rentals r " +
                "JOIN Customers c ON r.CustomerID = c.CustomerID " +
                "JOIN Cars ca ON r.CarID = ca.CarID";
            try (PreparedStatement ps = con.prepareStatement(qRentals);
                 ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    rentalsModel.addRow(new Object[]{
                        rs.getInt("RentalID"),
                        rs.getString("FullName"),
                        rs.getString("Model"),
                        rs.getDate("StartDate"),
                        rs.getString("Status")
                    });
                }
            }

            // 3. جدول Available Vehicles
            DefaultTableModel carsModel = (DefaultTableModel) tblAvailableVehicles.getModel();
            carsModel.setRowCount(0);
            String qCars = "SELECT CarID, Model, PlateNo, DailyRate, Status FROM Cars WHERE Status = 'Available'";
            try (PreparedStatement ps = con.prepareStatement(qCars);
                 ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    carsModel.addRow(new Object[]{
                        rs.getInt("CarID"),
                        rs.getString("Model"),
                        rs.getString("PlateNo"),
                        rs.getBigDecimal("DailyRate") + " EGP",
                        rs.getString("Status")
                    });
                }
            }
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "خطأ في الاتصال بقاعدة البيانات:\n" + ex.getMessage());
        }
    }

    private String getSingleValue(Connection con, String sql) throws Exception {
        try (PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            return rs.next() ? rs.getString(1) : "0";
        }
    }
    /**
     * This method is called from within the constructor to initialize the form.
     * WARNING: Do NOT modify this code. The content of this method is always
     * regenerated by the Form Editor.
     */
    @SuppressWarnings("unchecked")
    // <editor-fold defaultstate="collapsed" desc="Generated Code">//GEN-BEGIN:initComponents
    private void initComponents() {

        sidebarPanel = new javax.swing.JPanel();
        AutoRent = new javax.swing.JLabel();
        Home = new javax.swing.JButton();
        Cars = new javax.swing.JButton();
        Customers = new javax.swing.JButton();
        Rentals = new javax.swing.JButton();
        Reports = new javax.swing.JButton();
        Returns = new javax.swing.JButton();
        Users = new javax.swing.JButton();
        Logout = new javax.swing.JButton();
        topBarPanel = new javax.swing.JPanel();
        Dashboard = new javax.swing.JLabel();
        Admin = new javax.swing.JLabel();
        mainContentPanel = new javax.swing.JPanel();
        homeCard = new javax.swing.JPanel();
        jLabel1 = new javax.swing.JLabel();
        jLabel2 = new javax.swing.JLabel();
        lblTotalCars = new javax.swing.JPanel();
        lblActiveRentals = new javax.swing.JLabel();
        valActiveRentals = new javax.swing.JLabel();
        lblTotalCars1 = new javax.swing.JPanel();
        lblCustomers = new javax.swing.JLabel();
        valCustomers = new javax.swing.JLabel();
        lblTotalCars2 = new javax.swing.JPanel();
        jLabel7 = new javax.swing.JLabel();
        valTotalCars = new javax.swing.JLabel();
        lblTotalCars3 = new javax.swing.JPanel();
        lblTotalRevenue = new javax.swing.JLabel();
        valTotalRevenue = new javax.swing.JLabel();
        jLabel3 = new javax.swing.JLabel();
        jScrollPane1 = new javax.swing.JScrollPane();
        tblRecentRentals = new javax.swing.JTable();
        jLabel5 = new javax.swing.JLabel();
        scrollAvailableVehicles = new javax.swing.JScrollPane();
        tblAvailableVehicles = new javax.swing.JTable();
        carsPanel = new javax.swing.JPanel();
        lblCarsTitle = new javax.swing.JLabel();
        carFormPanel = new javax.swing.JPanel();
        lblCarModel = new javax.swing.JLabel();
        txtCarModel = new javax.swing.JTextField();
        lblPlateNo = new javax.swing.JLabel();
        txtPlateNo = new javax.swing.JTextField();
        lblDailyRate = new javax.swing.JLabel();
        txtDailyRate = new javax.swing.JTextField();
        lblCarStatus = new javax.swing.JLabel();
        cmbCarStatus = new javax.swing.JComboBox<>();
        btnAddCar = new javax.swing.JButton();
        btnUpdateCar = new javax.swing.JButton();
        btnDeleteCar = new javax.swing.JButton();
        btnClearCar = new javax.swing.JButton();
        jScrollPane3 = new javax.swing.JScrollPane();
        tblCars = new javax.swing.JTable();
        customersPanel = new javax.swing.JPanel();
        lblCustomersTitle = new javax.swing.JLabel();
        customerFormPanel = new javax.swing.JPanel();
        jLabel4 = new javax.swing.JLabel();
        txtCustomerName = new javax.swing.JTextField();
        jLabel6 = new javax.swing.JLabel();
        txtCustomerPhone = new javax.swing.JTextField();
        jLabel8 = new javax.swing.JLabel();
        txtCustomerLicense = new javax.swing.JTextField();
        btnAddCustomer = new javax.swing.JButton();
        btnUpdateCustomer = new javax.swing.JButton();
        btnDeleteCustomer = new javax.swing.JButton();
        btnClearCustomer = new javax.swing.JButton();
        jTable1 = new javax.swing.JScrollPane();
        tblCustomers = new javax.swing.JTable();
        rentalsPanel = new javax.swing.JPanel();
        lblRentalsTitle = new javax.swing.JLabel();
        rentalFormPanel = new javax.swing.JPanel();
        jLabel9 = new javax.swing.JLabel();
        cmbRentalCustomer = new javax.swing.JComboBox<>();
        jLabel10 = new javax.swing.JLabel();
        cmbRentalCar = new javax.swing.JComboBox<>();
        jLabel11 = new javax.swing.JLabel();
        txtStartDate = new javax.swing.JTextField();
        jLabel12 = new javax.swing.JLabel();
        txtReturnDate = new javax.swing.JTextField();
        jLabel13 = new javax.swing.JLabel();
        lblTotalCostValue = new javax.swing.JLabel();
        btnConfirmRental = new javax.swing.JButton();
        jLabel14 = new javax.swing.JLabel();
        jScrollPane2 = new javax.swing.JScrollPane();
        tblRentals = new javax.swing.JTable();
        reportsPanel = new javax.swing.JPanel();
        lblReportsTitle = new javax.swing.JLabel();
        reportFilterPanel = new javax.swing.JPanel();
        jLabel22 = new javax.swing.JLabel();
        txtRepFromDate = new javax.swing.JTextField();
        jLabel23 = new javax.swing.JLabel();
        txtRepToDate = new javax.swing.JTextField();
        btnGenerateReport = new javax.swing.JButton();
        jPanel1 = new javax.swing.JPanel();
        lblRepMonthlyRevenue = new javax.swing.JLabel();
        jLabel25 = new javax.swing.JLabel();
        jPanel2 = new javax.swing.JPanel();
        lblRepCompletedRentals = new javax.swing.JLabel();
        jLabel26 = new javax.swing.JLabel();
        jPanel3 = new javax.swing.JPanel();
        lblRepLateFees = new javax.swing.JLabel();
        jLabel27 = new javax.swing.JLabel();
        jLabel24 = new javax.swing.JLabel();
        jScrollPane5 = new javax.swing.JScrollPane();
        tblReports = new javax.swing.JTable();
        usersPanel = new javax.swing.JPanel();
        lblUsersTitle = new javax.swing.JLabel();
        userFormPanel = new javax.swing.JLabel();
        jPanel4 = new javax.swing.JPanel();
        jLabel31 = new javax.swing.JLabel();
        jLabel28 = new javax.swing.JLabel();
        jLabel29 = new javax.swing.JLabel();
        jLabel30 = new javax.swing.JLabel();
        txtUsername = new javax.swing.JTextField();
        txtUserPassword = new javax.swing.JPasswordField();
        cmbUserRole = new javax.swing.JComboBox<>();
        cmbUserStatus = new javax.swing.JComboBox<>();
        btnAddUser = new javax.swing.JButton();
        btnUpdateUser = new javax.swing.JButton();
        btnDeleteUser = new javax.swing.JButton();
        jLabel32 = new javax.swing.JLabel();
        jScrollPane6 = new javax.swing.JScrollPane();
        tblUsers = new javax.swing.JTable();
        returnsPanel = new javax.swing.JPanel();
        lblReturnsTitle = new javax.swing.JLabel();
        returnFormPanel = new javax.swing.JPanel();
        jLabel15 = new javax.swing.JLabel();
        cmbReturnRental = new javax.swing.JComboBox<>();
        jLabel16 = new javax.swing.JLabel();
        txtReturnCustomer = new javax.swing.JTextField();
        jLabel17 = new javax.swing.JLabel();
        txtReturnCarModel = new javax.swing.JTextField();
        jLabel18 = new javax.swing.JLabel();
        txtActualReturnDate = new javax.swing.JTextField();
        jLabel19 = new javax.swing.JLabel();
        txtDelayDays = new javax.swing.JTextField();
        jLabel20 = new javax.swing.JLabel();
        txtLateFee = new javax.swing.JTextField();
        btnProcessReturn = new javax.swing.JButton();
        jLabel21 = new javax.swing.JLabel();
        jScrollPane4 = new javax.swing.JScrollPane();
        tblReturns = new javax.swing.JTable();

        setDefaultCloseOperation(javax.swing.WindowConstants.EXIT_ON_CLOSE);
        setTitle("AutoRent Desktop - Dashboard");
        setAlwaysOnTop(true);
        setBackground(new java.awt.Color(15, 31, 56));
        setPreferredSize(new java.awt.Dimension(1000, 650));

        sidebarPanel.setBackground(new java.awt.Color(10, 22, 42));
        sidebarPanel.setForeground(new java.awt.Color(255, 255, 255));
        sidebarPanel.setPreferredSize(new java.awt.Dimension(220, 600));
        sidebarPanel.setLayout(new java.awt.GridLayout(10, 1, 0, 10));

        AutoRent.setFont(new java.awt.Font("Segoe UI", 1, 22)); // NOI18N
        AutoRent.setForeground(new java.awt.Color(212, 175, 55));
        AutoRent.setText("AutoRent");
        sidebarPanel.add(AutoRent);

        Home.setBackground(new java.awt.Color(10, 22, 42));
        Home.setForeground(new java.awt.Color(255, 255, 255));
        Home.setText("Home");
        Home.addActionListener(this::HomeActionPerformed);
        sidebarPanel.add(Home);

        Cars.setBackground(new java.awt.Color(10, 22, 42));
        Cars.setForeground(new java.awt.Color(255, 255, 255));
        Cars.setText("Cars");
        Cars.addActionListener(this::CarsActionPerformed);
        sidebarPanel.add(Cars);

        Customers.setBackground(new java.awt.Color(10, 22, 42));
        Customers.setForeground(new java.awt.Color(255, 255, 255));
        Customers.setText("Customers");
        Customers.addActionListener(this::CustomersActionPerformed);
        sidebarPanel.add(Customers);

        Rentals.setBackground(new java.awt.Color(10, 22, 42));
        Rentals.setForeground(new java.awt.Color(255, 255, 255));
        Rentals.setText("Rentals");
        Rentals.addActionListener(this::RentalsActionPerformed);
        sidebarPanel.add(Rentals);

        Reports.setBackground(new java.awt.Color(10, 22, 42));
        Reports.setForeground(new java.awt.Color(255, 255, 255));
        Reports.setText("Reports");
        Reports.addActionListener(this::ReportsActionPerformed);
        sidebarPanel.add(Reports);

        Returns.setBackground(new java.awt.Color(10, 22, 42));
        Returns.setForeground(new java.awt.Color(255, 255, 255));
        Returns.setText("Returns");
        Returns.addActionListener(this::ReturnsActionPerformed);
        sidebarPanel.add(Returns);

        Users.setBackground(new java.awt.Color(10, 22, 42));
        Users.setForeground(new java.awt.Color(255, 255, 255));
        Users.setText("Users");
        Users.addActionListener(this::UsersActionPerformed);
        sidebarPanel.add(Users);

        Logout.setBackground(new java.awt.Color(10, 22, 42));
        Logout.setForeground(new java.awt.Color(255, 255, 255));
        Logout.setText("Logout");
        Logout.addActionListener(this::LogoutActionPerformed);
        sidebarPanel.add(Logout);

        getContentPane().add(sidebarPanel, java.awt.BorderLayout.WEST);

        topBarPanel.setBackground(new java.awt.Color(10, 22, 42));
        topBarPanel.setDoubleBuffered(false);
        topBarPanel.setPreferredSize(new java.awt.Dimension(800, 60));

        Dashboard.setBackground(new java.awt.Color(255, 255, 255));
        Dashboard.setFont(new java.awt.Font("Segoe UI", 1, 20)); // NOI18N
        Dashboard.setForeground(new java.awt.Color(255, 255, 255));
        Dashboard.setText("Dashboard");
        topBarPanel.add(Dashboard);

        Admin.setForeground(new java.awt.Color(212, 175, 55));
        Admin.setText("Admin");
        Admin.setPreferredSize(new java.awt.Dimension(800, 65));
        topBarPanel.add(Admin);
        Admin.getAccessibleContext().setAccessibleDescription("");

        getContentPane().add(topBarPanel, java.awt.BorderLayout.NORTH);

        mainContentPanel.setLayout(new java.awt.CardLayout());

        homeCard.setBackground(new java.awt.Color(15, 31, 56));

        jLabel1.setFont(new java.awt.Font("Segoe UI", 1, 24)); // NOI18N
        jLabel1.setForeground(new java.awt.Color(212, 175, 55));
        jLabel1.setText("Welcome, Admin!");

        jLabel2.setFont(new java.awt.Font("Segoe UI", 1, 16)); // NOI18N
        jLabel2.setForeground(new java.awt.Color(255, 255, 255));
        jLabel2.setText("Car Rental Overview");

        lblTotalCars.setBackground(new java.awt.Color(23, 45, 78));
        lblTotalCars.setBorder(javax.swing.BorderFactory.createLineBorder(new java.awt.Color(42, 74, 122)));
        lblTotalCars.setForeground(new java.awt.Color(23, 45, 78));

        lblActiveRentals.setFont(new java.awt.Font("Segoe UI", 1, 12)); // NOI18N
        lblActiveRentals.setForeground(new java.awt.Color(180, 198, 224));
        lblActiveRentals.setText("ACTIVE RENTALS");

        valActiveRentals.setFont(new java.awt.Font("Segoe UI", 1, 24)); // NOI18N
        valActiveRentals.setForeground(new java.awt.Color(212, 175, 55));
        valActiveRentals.setText("35");

        javax.swing.GroupLayout lblTotalCarsLayout = new javax.swing.GroupLayout(lblTotalCars);
        lblTotalCars.setLayout(lblTotalCarsLayout);
        lblTotalCarsLayout.setHorizontalGroup(
            lblTotalCarsLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(lblTotalCarsLayout.createSequentialGroup()
                .addContainerGap()
                .addGroup(lblTotalCarsLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(lblActiveRentals)
                    .addComponent(valActiveRentals))
                .addContainerGap(57, Short.MAX_VALUE))
        );
        lblTotalCarsLayout.setVerticalGroup(
            lblTotalCarsLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(lblTotalCarsLayout.createSequentialGroup()
                .addContainerGap()
                .addComponent(lblActiveRentals)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(valActiveRentals)
                .addContainerGap(56, Short.MAX_VALUE))
        );

        lblTotalCars1.setBackground(new java.awt.Color(23, 45, 78));
        lblTotalCars1.setBorder(javax.swing.BorderFactory.createLineBorder(new java.awt.Color(42, 74, 122)));
        lblTotalCars1.setForeground(new java.awt.Color(23, 45, 78));

        lblCustomers.setFont(new java.awt.Font("Segoe UI", 1, 12)); // NOI18N
        lblCustomers.setForeground(new java.awt.Color(180, 198, 224));
        lblCustomers.setText("CUSTOMERS");

        valCustomers.setFont(new java.awt.Font("Segoe UI", 1, 24)); // NOI18N
        valCustomers.setForeground(new java.awt.Color(212, 175, 55));
        valCustomers.setText("85");

        javax.swing.GroupLayout lblTotalCars1Layout = new javax.swing.GroupLayout(lblTotalCars1);
        lblTotalCars1.setLayout(lblTotalCars1Layout);
        lblTotalCars1Layout.setHorizontalGroup(
            lblTotalCars1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(lblTotalCars1Layout.createSequentialGroup()
                .addContainerGap()
                .addGroup(lblTotalCars1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(lblCustomers)
                    .addComponent(valCustomers))
                .addContainerGap(57, Short.MAX_VALUE))
        );
        lblTotalCars1Layout.setVerticalGroup(
            lblTotalCars1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(lblTotalCars1Layout.createSequentialGroup()
                .addContainerGap()
                .addComponent(lblCustomers)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(valCustomers)
                .addContainerGap(56, Short.MAX_VALUE))
        );

        lblTotalCars2.setBackground(new java.awt.Color(23, 45, 78));
        lblTotalCars2.setBorder(javax.swing.BorderFactory.createLineBorder(new java.awt.Color(42, 74, 122)));
        lblTotalCars2.setForeground(new java.awt.Color(23, 45, 78));

        jLabel7.setFont(new java.awt.Font("Segoe UI", 1, 12)); // NOI18N
        jLabel7.setForeground(new java.awt.Color(180, 198, 224));
        jLabel7.setText("TOTAL CARS");

        valTotalCars.setFont(new java.awt.Font("Segoe UI", 1, 24)); // NOI18N
        valTotalCars.setForeground(new java.awt.Color(212, 175, 55));
        valTotalCars.setText("120");

        javax.swing.GroupLayout lblTotalCars2Layout = new javax.swing.GroupLayout(lblTotalCars2);
        lblTotalCars2.setLayout(lblTotalCars2Layout);
        lblTotalCars2Layout.setHorizontalGroup(
            lblTotalCars2Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(lblTotalCars2Layout.createSequentialGroup()
                .addContainerGap()
                .addGroup(lblTotalCars2Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(jLabel7)
                    .addComponent(valTotalCars))
                .addContainerGap(57, Short.MAX_VALUE))
        );
        lblTotalCars2Layout.setVerticalGroup(
            lblTotalCars2Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(lblTotalCars2Layout.createSequentialGroup()
                .addContainerGap()
                .addComponent(jLabel7)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(valTotalCars)
                .addContainerGap(56, Short.MAX_VALUE))
        );

        lblTotalCars3.setBackground(new java.awt.Color(23, 45, 78));
        lblTotalCars3.setBorder(javax.swing.BorderFactory.createLineBorder(new java.awt.Color(42, 74, 122)));
        lblTotalCars3.setForeground(new java.awt.Color(23, 45, 78));

        lblTotalRevenue.setFont(new java.awt.Font("Segoe UI", 1, 12)); // NOI18N
        lblTotalRevenue.setForeground(new java.awt.Color(180, 198, 224));
        lblTotalRevenue.setText("TOTAL REVENUE");

        valTotalRevenue.setFont(new java.awt.Font("Segoe UI", 1, 24)); // NOI18N
        valTotalRevenue.setForeground(new java.awt.Color(212, 175, 55));
        valTotalRevenue.setText("250,000");

        javax.swing.GroupLayout lblTotalCars3Layout = new javax.swing.GroupLayout(lblTotalCars3);
        lblTotalCars3.setLayout(lblTotalCars3Layout);
        lblTotalCars3Layout.setHorizontalGroup(
            lblTotalCars3Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(lblTotalCars3Layout.createSequentialGroup()
                .addContainerGap()
                .addGroup(lblTotalCars3Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(lblTotalRevenue)
                    .addComponent(valTotalRevenue))
                .addContainerGap(57, Short.MAX_VALUE))
        );
        lblTotalCars3Layout.setVerticalGroup(
            lblTotalCars3Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(lblTotalCars3Layout.createSequentialGroup()
                .addContainerGap()
                .addComponent(lblTotalRevenue)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(valTotalRevenue)
                .addContainerGap(56, Short.MAX_VALUE))
        );

        jLabel3.setFont(new java.awt.Font("Segoe UI", 1, 16)); // NOI18N
        jLabel3.setForeground(new java.awt.Color(255, 255, 255));
        jLabel3.setText("Recent Rentals");

        tblRecentRentals.setModel(new javax.swing.table.DefaultTableModel(
            new Object [][] {
                {null, null, null, null, null},
                {null, null, null, null, null},
                {null, null, null, null, null}
            },
            new String [] {
                "Rental ID", "Customer", "Car", "Start Date", "Status"
            }
        ));
        jScrollPane1.setViewportView(tblRecentRentals);

        jLabel5.setFont(new java.awt.Font("Segoe UI", 1, 16)); // NOI18N
        jLabel5.setForeground(new java.awt.Color(255, 255, 255));
        jLabel5.setText("Available Vehicles");

        tblAvailableVehicles.setModel(new javax.swing.table.DefaultTableModel(
            new Object [][] {
                {null, null, null, null, null},
                {null, null, null, null, null},
                {null, null, null, null, null}
            },
            new String [] {
                "Car ID", "Model", "Plate No", "Daily Rate", "Availability"
            }
        ));
        scrollAvailableVehicles.setViewportView(tblAvailableVehicles);

        javax.swing.GroupLayout homeCardLayout = new javax.swing.GroupLayout(homeCard);
        homeCard.setLayout(homeCardLayout);
        homeCardLayout.setHorizontalGroup(
            homeCardLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(homeCardLayout.createSequentialGroup()
                .addContainerGap()
                .addGroup(homeCardLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.TRAILING)
                    .addGroup(javax.swing.GroupLayout.Alignment.LEADING, homeCardLayout.createSequentialGroup()
                        .addComponent(lblTotalCars2, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addComponent(lblTotalCars, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addComponent(lblTotalCars1, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addComponent(lblTotalCars3, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE))
                    .addGroup(javax.swing.GroupLayout.Alignment.LEADING, homeCardLayout.createSequentialGroup()
                        .addGap(6, 6, 6)
                        .addComponent(jLabel3))
                    .addGroup(homeCardLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING, false)
                        .addComponent(jLabel5)
                        .addComponent(jScrollPane1, javax.swing.GroupLayout.DEFAULT_SIZE, 599, Short.MAX_VALUE)
                        .addComponent(scrollAvailableVehicles))
                    .addGroup(homeCardLayout.createSequentialGroup()
                        .addGroup(homeCardLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                            .addComponent(jLabel1)
                            .addComponent(jLabel2))
                        .addGap(401, 401, 401)))
                .addContainerGap(307, Short.MAX_VALUE))
        );
        homeCardLayout.setVerticalGroup(
            homeCardLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(homeCardLayout.createSequentialGroup()
                .addContainerGap()
                .addComponent(jLabel1)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(jLabel2)
                .addGap(40, 40, 40)
                .addGroup(homeCardLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(lblTotalCars, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(lblTotalCars1, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(lblTotalCars3, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(lblTotalCars2, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
                .addComponent(jLabel3)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(jScrollPane1, javax.swing.GroupLayout.PREFERRED_SIZE, 91, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(18, 18, 18)
                .addComponent(jLabel5)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(scrollAvailableVehicles, javax.swing.GroupLayout.PREFERRED_SIZE, 109, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addContainerGap(340, Short.MAX_VALUE))
        );

        mainContentPanel.add(homeCard, "homeCard");

        carsPanel.setBackground(new java.awt.Color(15, 28, 46));

        lblCarsTitle.setFont(new java.awt.Font("Segoe UI", 1, 24)); // NOI18N
        lblCarsTitle.setForeground(new java.awt.Color(242, 183, 30));
        lblCarsTitle.setText("Cars Management");

        carFormPanel.setBackground(new java.awt.Color(0, 51, 102));
        carFormPanel.setForeground(new java.awt.Color(22, 41, 68));

        lblCarModel.setFont(new java.awt.Font("Segoe UI", 1, 12)); // NOI18N
        lblCarModel.setForeground(new java.awt.Color(255, 255, 255));
        lblCarModel.setText("Model");

        lblPlateNo.setFont(new java.awt.Font("Segoe UI", 1, 12)); // NOI18N
        lblPlateNo.setForeground(new java.awt.Color(255, 255, 255));
        lblPlateNo.setText("Plate No");

        txtPlateNo.addActionListener(this::txtPlateNoActionPerformed);

        lblDailyRate.setFont(new java.awt.Font("Segoe UI", 1, 12)); // NOI18N
        lblDailyRate.setForeground(new java.awt.Color(255, 255, 255));
        lblDailyRate.setText("Daily Rate");

        txtDailyRate.addActionListener(this::txtDailyRateActionPerformed);

        lblCarStatus.setFont(new java.awt.Font("Segoe UI", 1, 12)); // NOI18N
        lblCarStatus.setForeground(new java.awt.Color(255, 255, 255));
        lblCarStatus.setText("Status");

        cmbCarStatus.setModel(new javax.swing.DefaultComboBoxModel<>(new String[] { "Available", "Rented", "Maintenance" }));
        cmbCarStatus.setToolTipText("");
        cmbCarStatus.addActionListener(this::cmbCarStatusActionPerformed);

        btnAddCar.setText("Add Car");
        btnAddCar.addActionListener(this::btnAddCarActionPerformed);

        btnUpdateCar.setText("Update Car");
        btnUpdateCar.addActionListener(this::btnUpdateCarActionPerformed);

        btnDeleteCar.setText("Delete Car");
        btnDeleteCar.addActionListener(this::btnDeleteCarActionPerformed);

        btnClearCar.setText("Clear");
        btnClearCar.addActionListener(this::btnClearCarActionPerformed);

        javax.swing.GroupLayout carFormPanelLayout = new javax.swing.GroupLayout(carFormPanel);
        carFormPanel.setLayout(carFormPanelLayout);
        carFormPanelLayout.setHorizontalGroup(
            carFormPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(carFormPanelLayout.createSequentialGroup()
                .addContainerGap()
                .addGroup(carFormPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(lblPlateNo)
                    .addComponent(lblDailyRate)
                    .addComponent(lblCarModel)
                    .addComponent(lblCarStatus))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addGroup(carFormPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(cmbCarStatus, javax.swing.GroupLayout.PREFERRED_SIZE, 117, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(txtCarModel)
                    .addComponent(txtPlateNo)
                    .addComponent(txtDailyRate))
                .addGap(52, 52, 52)
                .addGroup(carFormPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(btnDeleteCar, javax.swing.GroupLayout.PREFERRED_SIZE, 98, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(btnAddCar, javax.swing.GroupLayout.PREFERRED_SIZE, 87, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addGap(18, 18, 18)
                .addGroup(carFormPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING, false)
                    .addComponent(btnClearCar, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                    .addComponent(btnUpdateCar, javax.swing.GroupLayout.DEFAULT_SIZE, 113, Short.MAX_VALUE))
                .addGap(47, 47, 47))
        );
        carFormPanelLayout.setVerticalGroup(
            carFormPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(carFormPanelLayout.createSequentialGroup()
                .addContainerGap()
                .addGroup(carFormPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING, false)
                    .addComponent(lblCarModel, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                    .addGroup(carFormPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                        .addComponent(txtCarModel, javax.swing.GroupLayout.Alignment.TRAILING, javax.swing.GroupLayout.PREFERRED_SIZE, 31, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addGroup(carFormPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                            .addComponent(btnDeleteCar)
                            .addComponent(btnClearCar))))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addGroup(carFormPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(lblPlateNo)
                    .addComponent(txtPlateNo, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                .addGroup(carFormPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(lblDailyRate)
                    .addComponent(txtDailyRate, javax.swing.GroupLayout.PREFERRED_SIZE, 31, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addGroup(carFormPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(lblCarStatus)
                    .addGroup(carFormPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                        .addComponent(cmbCarStatus, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addComponent(btnAddCar)
                        .addComponent(btnUpdateCar)))
                .addGap(21, 21, 21))
        );

        tblCars.setModel(new javax.swing.table.DefaultTableModel(
            new Object [][] {
                {null, null, null, null, null},
                {null, null, null, null, null},
                {null, null, null, null, null},
                {null, null, null, null, null}
            },
            new String [] {
                "Car ID", "Model", "Plate No", "Daily Rate", "Status"
            }
        ));
        tblCars.addMouseListener(new java.awt.event.MouseAdapter() {
            public void mouseClicked(java.awt.event.MouseEvent evt) {
                tblCarsMouseClicked(evt);
            }
        });
        jScrollPane3.setViewportView(tblCars);

        javax.swing.GroupLayout carsPanelLayout = new javax.swing.GroupLayout(carsPanel);
        carsPanel.setLayout(carsPanelLayout);
        carsPanelLayout.setHorizontalGroup(
            carsPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(carsPanelLayout.createSequentialGroup()
                .addGroup(carsPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addGroup(carsPanelLayout.createSequentialGroup()
                        .addContainerGap()
                        .addComponent(lblCarsTitle))
                    .addGroup(carsPanelLayout.createSequentialGroup()
                        .addGap(21, 21, 21)
                        .addGroup(carsPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING, false)
                            .addComponent(carFormPanel, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                            .addComponent(jScrollPane3))))
                .addContainerGap(384, Short.MAX_VALUE))
        );
        carsPanelLayout.setVerticalGroup(
            carsPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(carsPanelLayout.createSequentialGroup()
                .addGap(15, 15, 15)
                .addComponent(lblCarsTitle)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(carFormPanel, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(jScrollPane3, javax.swing.GroupLayout.PREFERRED_SIZE, 126, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addContainerGap(513, Short.MAX_VALUE))
        );

        mainContentPanel.add(carsPanel, "carsCard");

        customersPanel.setBackground(new java.awt.Color(15, 28, 46));

        lblCustomersTitle.setFont(new java.awt.Font("Segoe UI", 1, 24)); // NOI18N
        lblCustomersTitle.setForeground(new java.awt.Color(242, 183, 30));
        lblCustomersTitle.setText("Customers Management");

        customerFormPanel.setBackground(new java.awt.Color(0, 51, 102));

        jLabel4.setFont(new java.awt.Font("Segoe UI", 1, 12)); // NOI18N
        jLabel4.setForeground(new java.awt.Color(255, 255, 255));
        jLabel4.setText("Full Name");

        jLabel6.setFont(new java.awt.Font("Segoe UI", 1, 12)); // NOI18N
        jLabel6.setForeground(new java.awt.Color(255, 255, 255));
        jLabel6.setText("Phone Number");

        jLabel8.setFont(new java.awt.Font("Segoe UI", 1, 12)); // NOI18N
        jLabel8.setForeground(new java.awt.Color(255, 255, 255));
        jLabel8.setText("License No");

        btnAddCustomer.setText("Add Customer");
        btnAddCustomer.addActionListener(this::btnAddCustomerActionPerformed);

        btnUpdateCustomer.setText("Update");
        btnUpdateCustomer.addActionListener(this::btnUpdateCustomerActionPerformed);

        btnDeleteCustomer.setText("Delete");
        btnDeleteCustomer.addActionListener(this::btnDeleteCustomerActionPerformed);

        btnClearCustomer.setText("Clear");
        btnClearCustomer.addActionListener(this::btnClearCustomerActionPerformed);

        javax.swing.GroupLayout customerFormPanelLayout = new javax.swing.GroupLayout(customerFormPanel);
        customerFormPanel.setLayout(customerFormPanelLayout);
        customerFormPanelLayout.setHorizontalGroup(
            customerFormPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(customerFormPanelLayout.createSequentialGroup()
                .addGroup(customerFormPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addGroup(customerFormPanelLayout.createSequentialGroup()
                        .addContainerGap()
                        .addGroup(customerFormPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                            .addComponent(jLabel4)
                            .addComponent(jLabel6))
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addGroup(customerFormPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING, false)
                            .addComponent(txtCustomerName, javax.swing.GroupLayout.DEFAULT_SIZE, 130, Short.MAX_VALUE)
                            .addComponent(txtCustomerPhone))
                        .addGap(35, 35, 35)
                        .addComponent(jLabel8)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
                        .addComponent(txtCustomerLicense, javax.swing.GroupLayout.PREFERRED_SIZE, 130, javax.swing.GroupLayout.PREFERRED_SIZE))
                    .addGroup(customerFormPanelLayout.createSequentialGroup()
                        .addGap(48, 48, 48)
                        .addComponent(btnAddCustomer)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
                        .addComponent(btnUpdateCustomer)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
                        .addComponent(btnDeleteCustomer)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
                        .addComponent(btnClearCustomer)))
                .addContainerGap(112, Short.MAX_VALUE))
        );
        customerFormPanelLayout.setVerticalGroup(
            customerFormPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(customerFormPanelLayout.createSequentialGroup()
                .addGap(16, 16, 16)
                .addGroup(customerFormPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(jLabel4)
                    .addComponent(txtCustomerName, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(jLabel8)
                    .addComponent(txtCustomerLicense, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
                .addGroup(customerFormPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(jLabel6)
                    .addComponent(txtCustomerPhone, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                .addGroup(customerFormPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(btnAddCustomer)
                    .addComponent(btnUpdateCustomer)
                    .addComponent(btnDeleteCustomer)
                    .addComponent(btnClearCustomer))
                .addContainerGap())
        );

        tblCustomers.setModel(new javax.swing.table.DefaultTableModel(
            new Object [][] {
                {null, null, null, null},
                {null, null, null, null},
                {null, null, null, null},
                {null, null, null, null}
            },
            new String [] {
                "Customer ID", "Full Name", "Phone", "License No"
            }
        ));
        tblCustomers.addMouseListener(new java.awt.event.MouseAdapter() {
            public void mouseClicked(java.awt.event.MouseEvent evt) {
                tblCustomersMouseClicked(evt);
            }
        });
        jTable1.setViewportView(tblCustomers);

        javax.swing.GroupLayout customersPanelLayout = new javax.swing.GroupLayout(customersPanel);
        customersPanel.setLayout(customersPanelLayout);
        customersPanelLayout.setHorizontalGroup(
            customersPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(customersPanelLayout.createSequentialGroup()
                .addContainerGap()
                .addGroup(customersPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.TRAILING)
                    .addComponent(jTable1, javax.swing.GroupLayout.PREFERRED_SIZE, 533, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addGroup(customersPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                        .addComponent(lblCustomersTitle)
                        .addComponent(customerFormPanel, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)))
                .addContainerGap(337, Short.MAX_VALUE))
        );
        customersPanelLayout.setVerticalGroup(
            customersPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(customersPanelLayout.createSequentialGroup()
                .addContainerGap()
                .addComponent(lblCustomersTitle)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(customerFormPanel, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(18, 18, 18)
                .addComponent(jTable1, javax.swing.GroupLayout.PREFERRED_SIZE, 217, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addContainerGap(464, Short.MAX_VALUE))
        );

        mainContentPanel.add(customersPanel, "customersCard");

        rentalsPanel.setBackground(new java.awt.Color(15, 28, 46));

        lblRentalsTitle.setFont(new java.awt.Font("Segoe UI", 1, 24)); // NOI18N
        lblRentalsTitle.setForeground(new java.awt.Color(242, 183, 30));
        lblRentalsTitle.setText("Rentals & Bookings");

        rentalFormPanel.setBackground(new java.awt.Color(0, 51, 102));

        jLabel9.setFont(new java.awt.Font("Segoe UI", 1, 12)); // NOI18N
        jLabel9.setForeground(new java.awt.Color(255, 255, 255));
        jLabel9.setText("Customer");

        cmbRentalCustomer.setModel(new javax.swing.DefaultComboBoxModel<>(new String[] { "Item 1", "Item 2", "Item 3", "Item 4" }));

        jLabel10.setFont(new java.awt.Font("Segoe UI", 1, 12)); // NOI18N
        jLabel10.setForeground(new java.awt.Color(255, 255, 255));
        jLabel10.setText("Available Car");

        cmbRentalCar.setModel(new javax.swing.DefaultComboBoxModel<>(new String[] { "Item 1", "Item 2", "Item 3", "Item 4" }));
        cmbRentalCar.addActionListener(this::cmbRentalCarActionPerformed);

        jLabel11.setFont(new java.awt.Font("Segoe UI", 1, 12)); // NOI18N
        jLabel11.setForeground(new java.awt.Color(255, 255, 255));
        jLabel11.setText("Start Date");

        txtStartDate.setText("2026-11-27");
        txtStartDate.addActionListener(this::txtStartDateActionPerformed);
        txtStartDate.addKeyListener(new java.awt.event.KeyAdapter() {
            public void keyReleased(java.awt.event.KeyEvent evt) {
                txtStartDateKeyReleased(evt);
            }
        });

        jLabel12.setFont(new java.awt.Font("Segoe UI", 1, 12)); // NOI18N
        jLabel12.setForeground(new java.awt.Color(255, 255, 255));
        jLabel12.setText("Return Date");

        txtReturnDate.setText("2026-12-04");
        txtReturnDate.addKeyListener(new java.awt.event.KeyAdapter() {
            public void keyReleased(java.awt.event.KeyEvent evt) {
                txtReturnDateKeyReleased(evt);
            }
        });

        jLabel13.setFont(new java.awt.Font("Segoe UI", 1, 12)); // NOI18N
        jLabel13.setForeground(new java.awt.Color(255, 255, 255));
        jLabel13.setText("Total Cost");

        lblTotalCostValue.setFont(new java.awt.Font("Segoe UI", 1, 16)); // NOI18N
        lblTotalCostValue.setForeground(new java.awt.Color(242, 183, 30));
        lblTotalCostValue.setText("0 EGP");

        btnConfirmRental.setBackground(new java.awt.Color(20, 85, 105));
        btnConfirmRental.setForeground(new java.awt.Color(15, 28, 46));
        btnConfirmRental.setText("Confirm Rental");
        btnConfirmRental.addActionListener(this::btnConfirmRentalActionPerformed);

        javax.swing.GroupLayout rentalFormPanelLayout = new javax.swing.GroupLayout(rentalFormPanel);
        rentalFormPanel.setLayout(rentalFormPanelLayout);
        rentalFormPanelLayout.setHorizontalGroup(
            rentalFormPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(rentalFormPanelLayout.createSequentialGroup()
                .addContainerGap()
                .addGroup(rentalFormPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING, false)
                    .addGroup(rentalFormPanelLayout.createSequentialGroup()
                        .addComponent(jLabel12)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
                        .addComponent(txtReturnDate))
                    .addGroup(rentalFormPanelLayout.createSequentialGroup()
                        .addComponent(jLabel10)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
                        .addComponent(cmbRentalCar, 0, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE))
                    .addGroup(rentalFormPanelLayout.createSequentialGroup()
                        .addComponent(jLabel11)
                        .addGap(25, 25, 25)
                        .addComponent(txtStartDate))
                    .addGroup(rentalFormPanelLayout.createSequentialGroup()
                        .addComponent(jLabel9, javax.swing.GroupLayout.PREFERRED_SIZE, 77, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addComponent(cmbRentalCustomer, javax.swing.GroupLayout.PREFERRED_SIZE, 161, javax.swing.GroupLayout.PREFERRED_SIZE))
                    .addGroup(rentalFormPanelLayout.createSequentialGroup()
                        .addComponent(jLabel13)
                        .addGap(26, 26, 26)
                        .addComponent(lblTotalCostValue, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE))
                    .addComponent(btnConfirmRental, javax.swing.GroupLayout.PREFERRED_SIZE, 244, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addContainerGap(javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE))
        );
        rentalFormPanelLayout.setVerticalGroup(
            rentalFormPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(rentalFormPanelLayout.createSequentialGroup()
                .addContainerGap()
                .addGroup(rentalFormPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING, false)
                    .addComponent(cmbRentalCustomer, javax.swing.GroupLayout.DEFAULT_SIZE, 30, Short.MAX_VALUE)
                    .addComponent(jLabel9, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE))
                .addGap(18, 18, 18)
                .addGroup(rentalFormPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(jLabel10, javax.swing.GroupLayout.PREFERRED_SIZE, 28, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(cmbRentalCar, javax.swing.GroupLayout.PREFERRED_SIZE, 30, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addGap(16, 16, 16)
                .addGroup(rentalFormPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING, false)
                    .addComponent(txtStartDate, javax.swing.GroupLayout.DEFAULT_SIZE, 25, Short.MAX_VALUE)
                    .addComponent(jLabel11, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addGroup(rentalFormPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(jLabel12, javax.swing.GroupLayout.PREFERRED_SIZE, 27, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(txtReturnDate, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addGap(13, 13, 13)
                .addGroup(rentalFormPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(jLabel13, javax.swing.GroupLayout.PREFERRED_SIZE, 27, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(lblTotalCostValue, javax.swing.GroupLayout.PREFERRED_SIZE, 27, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
                .addComponent(btnConfirmRental, javax.swing.GroupLayout.PREFERRED_SIZE, 36, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addContainerGap(25, Short.MAX_VALUE))
        );

        jLabel14.setFont(new java.awt.Font("Segoe UI", 1, 16)); // NOI18N
        jLabel14.setForeground(new java.awt.Color(255, 255, 255));
        jLabel14.setText("Active Rentals");

        tblRentals.setModel(new javax.swing.table.DefaultTableModel(
            new Object [][] {
                {null, null, null, null, null, null, null},
                {null, null, null, null, null, null, null},
                {null, null, null, null, null, null, null},
                {null, null, null, null, null, null, null}
            },
            new String [] {
                "Rental ID", "Customer", "Car", "Start Date", "Due Date", "Total Cost", "Status"
            }
        ));
        jScrollPane2.setViewportView(tblRentals);

        javax.swing.GroupLayout rentalsPanelLayout = new javax.swing.GroupLayout(rentalsPanel);
        rentalsPanel.setLayout(rentalsPanelLayout);
        rentalsPanelLayout.setHorizontalGroup(
            rentalsPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(rentalsPanelLayout.createSequentialGroup()
                .addContainerGap()
                .addGroup(rentalsPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING, false)
                    .addComponent(jLabel14)
                    .addComponent(lblRentalsTitle)
                    .addComponent(rentalFormPanel, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                    .addComponent(jScrollPane2, javax.swing.GroupLayout.DEFAULT_SIZE, 580, Short.MAX_VALUE))
                .addContainerGap(332, Short.MAX_VALUE))
        );
        rentalsPanelLayout.setVerticalGroup(
            rentalsPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(rentalsPanelLayout.createSequentialGroup()
                .addContainerGap()
                .addComponent(lblRentalsTitle)
                .addGap(18, 18, 18)
                .addComponent(rentalFormPanel, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(jLabel14, javax.swing.GroupLayout.PREFERRED_SIZE, 35, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(jScrollPane2, javax.swing.GroupLayout.PREFERRED_SIZE, 126, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addContainerGap(348, Short.MAX_VALUE))
        );

        mainContentPanel.add(rentalsPanel, "rentalsCard");

        reportsPanel.setBackground(new java.awt.Color(15, 28, 46));

        lblReportsTitle.setFont(new java.awt.Font("Segoe UI", 1, 24)); // NOI18N
        lblReportsTitle.setForeground(new java.awt.Color(242, 183, 30));
        lblReportsTitle.setText("Financial & Fleet Reports");

        reportFilterPanel.setBackground(new java.awt.Color(0, 51, 102));

        jLabel22.setFont(new java.awt.Font("Segoe UI", 1, 12)); // NOI18N
        jLabel22.setForeground(new java.awt.Color(255, 255, 255));
        jLabel22.setText("From Date");

        txtRepFromDate.setText("2026-11-01");

        jLabel23.setFont(new java.awt.Font("Segoe UI", 1, 12)); // NOI18N
        jLabel23.setForeground(new java.awt.Color(255, 255, 255));
        jLabel23.setText("To Date");

        txtRepToDate.setText("2026-11-30");

        btnGenerateReport.setText("Generate Report");
        btnGenerateReport.addActionListener(this::btnGenerateReportActionPerformed);

        javax.swing.GroupLayout reportFilterPanelLayout = new javax.swing.GroupLayout(reportFilterPanel);
        reportFilterPanel.setLayout(reportFilterPanelLayout);
        reportFilterPanelLayout.setHorizontalGroup(
            reportFilterPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(reportFilterPanelLayout.createSequentialGroup()
                .addContainerGap()
                .addComponent(jLabel22, javax.swing.GroupLayout.PREFERRED_SIZE, 68, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(txtRepFromDate, javax.swing.GroupLayout.PREFERRED_SIZE, 85, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(18, 18, 18)
                .addComponent(jLabel23, javax.swing.GroupLayout.PREFERRED_SIZE, 73, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(txtRepToDate, javax.swing.GroupLayout.PREFERRED_SIZE, 94, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED, 37, Short.MAX_VALUE)
                .addComponent(btnGenerateReport, javax.swing.GroupLayout.PREFERRED_SIZE, 123, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(32, 32, 32))
        );
        reportFilterPanelLayout.setVerticalGroup(
            reportFilterPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(reportFilterPanelLayout.createSequentialGroup()
                .addContainerGap()
                .addGroup(reportFilterPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.TRAILING, false)
                    .addGroup(javax.swing.GroupLayout.Alignment.LEADING, reportFilterPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                        .addComponent(txtRepFromDate, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addComponent(txtRepToDate, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addComponent(btnGenerateReport))
                    .addComponent(jLabel22, javax.swing.GroupLayout.Alignment.LEADING, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                    .addComponent(jLabel23, javax.swing.GroupLayout.Alignment.LEADING, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE))
                .addContainerGap(18, Short.MAX_VALUE))
        );

        jPanel1.setBackground(new java.awt.Color(23, 45, 78));
        jPanel1.setPreferredSize(new java.awt.Dimension(175, 105));

        lblRepMonthlyRevenue.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        lblRepMonthlyRevenue.setForeground(new java.awt.Color(242, 183, 30));
        lblRepMonthlyRevenue.setText("MONTHLY REVENUE");

        jLabel25.setFont(new java.awt.Font("Segoe UI", 1, 18)); // NOI18N
        jLabel25.setForeground(new java.awt.Color(180, 198, 224));
        jLabel25.setText("MONTHLY REVENUE");

        javax.swing.GroupLayout jPanel1Layout = new javax.swing.GroupLayout(jPanel1);
        jPanel1.setLayout(jPanel1Layout);
        jPanel1Layout.setHorizontalGroup(
            jPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(javax.swing.GroupLayout.Alignment.TRAILING, jPanel1Layout.createSequentialGroup()
                .addContainerGap(17, Short.MAX_VALUE)
                .addComponent(lblRepMonthlyRevenue, javax.swing.GroupLayout.PREFERRED_SIZE, 165, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addContainerGap())
            .addComponent(jLabel25, javax.swing.GroupLayout.Alignment.TRAILING, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
        );
        jPanel1Layout.setVerticalGroup(
            jPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(javax.swing.GroupLayout.Alignment.TRAILING, jPanel1Layout.createSequentialGroup()
                .addContainerGap()
                .addComponent(jLabel25)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED, 26, Short.MAX_VALUE)
                .addComponent(lblRepMonthlyRevenue)
                .addGap(28, 28, 28))
        );

        jPanel2.setBackground(new java.awt.Color(23, 45, 78));
        jPanel2.setPreferredSize(new java.awt.Dimension(175, 105));

        lblRepCompletedRentals.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        lblRepCompletedRentals.setForeground(new java.awt.Color(242, 183, 30));
        lblRepCompletedRentals.setText("COMPLETED RENTALS");

        jLabel26.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        jLabel26.setForeground(new java.awt.Color(180, 198, 224));
        jLabel26.setText("COMPLETED RENTALS");

        javax.swing.GroupLayout jPanel2Layout = new javax.swing.GroupLayout(jPanel2);
        jPanel2.setLayout(jPanel2Layout);
        jPanel2Layout.setHorizontalGroup(
            jPanel2Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(jPanel2Layout.createSequentialGroup()
                .addContainerGap()
                .addComponent(lblRepCompletedRentals)
                .addContainerGap(24, Short.MAX_VALUE))
            .addComponent(jLabel26, javax.swing.GroupLayout.Alignment.TRAILING, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
        );
        jPanel2Layout.setVerticalGroup(
            jPanel2Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(javax.swing.GroupLayout.Alignment.TRAILING, jPanel2Layout.createSequentialGroup()
                .addContainerGap()
                .addComponent(jLabel26)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED, 29, Short.MAX_VALUE)
                .addComponent(lblRepCompletedRentals)
                .addGap(30, 30, 30))
        );

        jPanel3.setBackground(new java.awt.Color(23, 45, 78));
        jPanel3.setPreferredSize(new java.awt.Dimension(175, 105));

        lblRepLateFees.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        lblRepLateFees.setForeground(new java.awt.Color(242, 183, 30));
        lblRepLateFees.setText("LATE FEES");

        jLabel27.setFont(new java.awt.Font("Segoe UI", 1, 18)); // NOI18N
        jLabel27.setForeground(new java.awt.Color(180, 198, 224));
        jLabel27.setText("LATE FEES");

        javax.swing.GroupLayout jPanel3Layout = new javax.swing.GroupLayout(jPanel3);
        jPanel3.setLayout(jPanel3Layout);
        jPanel3Layout.setHorizontalGroup(
            jPanel3Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(jPanel3Layout.createSequentialGroup()
                .addGap(51, 51, 51)
                .addComponent(lblRepLateFees)
                .addContainerGap(59, Short.MAX_VALUE))
            .addComponent(jLabel27, javax.swing.GroupLayout.Alignment.TRAILING, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
        );
        jPanel3Layout.setVerticalGroup(
            jPanel3Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(javax.swing.GroupLayout.Alignment.TRAILING, jPanel3Layout.createSequentialGroup()
                .addContainerGap()
                .addComponent(jLabel27)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED, 25, Short.MAX_VALUE)
                .addComponent(lblRepLateFees)
                .addGap(29, 29, 29))
        );

        jLabel24.setFont(new java.awt.Font("Segoe UI", 1, 16)); // NOI18N
        jLabel24.setForeground(new java.awt.Color(255, 255, 255));
        jLabel24.setText("Revenue Summary");

        tblReports.setModel(new javax.swing.table.DefaultTableModel(
            new Object [][] {
                {null, null, null, null, null},
                {null, null, null, null, null},
                {null, null, null, null, null},
                {null, null, null, null, null}
            },
            new String [] {
                "Month", "Total Rentals", "Base Revenue", "Late Fees", "Net Total"
            }
        ));
        jScrollPane5.setViewportView(tblReports);

        javax.swing.GroupLayout reportsPanelLayout = new javax.swing.GroupLayout(reportsPanel);
        reportsPanel.setLayout(reportsPanelLayout);
        reportsPanelLayout.setHorizontalGroup(
            reportsPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(reportsPanelLayout.createSequentialGroup()
                .addContainerGap()
                .addGroup(reportsPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.TRAILING)
                    .addComponent(jScrollPane5, javax.swing.GroupLayout.PREFERRED_SIZE, 536, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addGroup(reportsPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING, false)
                        .addComponent(reportFilterPanel, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addComponent(lblReportsTitle)
                        .addGroup(reportsPanelLayout.createSequentialGroup()
                            .addGap(6, 6, 6)
                            .addGroup(reportsPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING, false)
                                .addComponent(jLabel24, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                                .addComponent(jPanel1, javax.swing.GroupLayout.DEFAULT_SIZE, 188, Short.MAX_VALUE))
                            .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                            .addComponent(jPanel2, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                            .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
                            .addComponent(jPanel3, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE))))
                .addContainerGap(350, Short.MAX_VALUE))
        );
        reportsPanelLayout.setVerticalGroup(
            reportsPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(reportsPanelLayout.createSequentialGroup()
                .addContainerGap()
                .addComponent(lblReportsTitle)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
                .addComponent(reportFilterPanel, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
                .addGroup(reportsPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(jPanel3, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(jPanel1, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(jPanel2, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addGap(44, 44, 44)
                .addComponent(jLabel24)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(jScrollPane5, javax.swing.GroupLayout.PREFERRED_SIZE, 145, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addContainerGap(419, Short.MAX_VALUE))
        );

        mainContentPanel.add(reportsPanel, "reportsCard");

        usersPanel.setBackground(new java.awt.Color(15, 28, 46));

        lblUsersTitle.setFont(new java.awt.Font("Segoe UI", 1, 24)); // NOI18N
        lblUsersTitle.setForeground(new java.awt.Color(242, 183, 3));
        lblUsersTitle.setText("System Users & Permissions");

        userFormPanel.setFont(new java.awt.Font("Segoe UI", 1, 18)); // NOI18N
        userFormPanel.setForeground(new java.awt.Color(255, 255, 255));
        userFormPanel.setText("User Details");

        jPanel4.setBackground(new java.awt.Color(0, 51, 102));

        jLabel31.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        jLabel31.setForeground(new java.awt.Color(255, 255, 255));
        jLabel31.setText("Status");

        jLabel28.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        jLabel28.setForeground(new java.awt.Color(255, 255, 255));
        jLabel28.setText("Username");

        jLabel29.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        jLabel29.setForeground(new java.awt.Color(255, 255, 255));
        jLabel29.setText("Password");

        jLabel30.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        jLabel30.setForeground(new java.awt.Color(255, 255, 255));
        jLabel30.setText("Role");

        txtUsername.addActionListener(this::txtUsernameActionPerformed);

        txtUserPassword.addActionListener(this::txtUserPasswordActionPerformed);

        cmbUserRole.setModel(new javax.swing.DefaultComboBoxModel<>(new String[] { "Administrator", "Staff", "Manager" }));

        cmbUserStatus.setModel(new javax.swing.DefaultComboBoxModel<>(new String[] { "Inactive", "Active" }));
        cmbUserStatus.addActionListener(this::cmbUserStatusActionPerformed);

        btnAddUser.setText("Add User");
        btnAddUser.addActionListener(this::btnAddUserActionPerformed);

        btnUpdateUser.setText("Update");
        btnUpdateUser.addActionListener(this::btnUpdateUserActionPerformed);

        btnDeleteUser.setText("Delete");
        btnDeleteUser.addActionListener(this::btnDeleteUserActionPerformed);

        javax.swing.GroupLayout jPanel4Layout = new javax.swing.GroupLayout(jPanel4);
        jPanel4.setLayout(jPanel4Layout);
        jPanel4Layout.setHorizontalGroup(
            jPanel4Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(jPanel4Layout.createSequentialGroup()
                .addContainerGap()
                .addGroup(jPanel4Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addGroup(jPanel4Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING, false)
                        .addGroup(jPanel4Layout.createSequentialGroup()
                            .addComponent(jLabel30, javax.swing.GroupLayout.PREFERRED_SIZE, 64, javax.swing.GroupLayout.PREFERRED_SIZE)
                            .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                            .addComponent(cmbUserRole, javax.swing.GroupLayout.PREFERRED_SIZE, 189, javax.swing.GroupLayout.PREFERRED_SIZE))
                        .addGroup(jPanel4Layout.createSequentialGroup()
                            .addComponent(jLabel31, javax.swing.GroupLayout.PREFERRED_SIZE, 64, javax.swing.GroupLayout.PREFERRED_SIZE)
                            .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                            .addComponent(cmbUserStatus, 0, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE))
                        .addGroup(jPanel4Layout.createSequentialGroup()
                            .addComponent(jLabel28)
                            .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                            .addComponent(txtUsername, javax.swing.GroupLayout.PREFERRED_SIZE, 186, javax.swing.GroupLayout.PREFERRED_SIZE))
                        .addGroup(jPanel4Layout.createSequentialGroup()
                            .addComponent(jLabel29)
                            .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                            .addComponent(txtUserPassword, javax.swing.GroupLayout.PREFERRED_SIZE, 189, javax.swing.GroupLayout.PREFERRED_SIZE)))
                    .addGroup(jPanel4Layout.createSequentialGroup()
                        .addComponent(btnAddUser)
                        .addGap(28, 28, 28)
                        .addComponent(btnUpdateUser)
                        .addGap(18, 18, 18)
                        .addComponent(btnDeleteUser)))
                .addContainerGap(90, Short.MAX_VALUE))
        );
        jPanel4Layout.setVerticalGroup(
            jPanel4Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(jPanel4Layout.createSequentialGroup()
                .addGroup(jPanel4Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(jLabel28, javax.swing.GroupLayout.PREFERRED_SIZE, 26, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(txtUsername, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addGroup(jPanel4Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(jLabel29, javax.swing.GroupLayout.PREFERRED_SIZE, 26, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(txtUserPassword, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addGroup(jPanel4Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(jLabel30)
                    .addComponent(cmbUserRole, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addGap(2, 2, 2)
                .addGroup(jPanel4Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(jLabel31, javax.swing.GroupLayout.PREFERRED_SIZE, 30, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(cmbUserStatus, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
                .addGroup(jPanel4Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(btnAddUser)
                    .addComponent(btnUpdateUser)
                    .addComponent(btnDeleteUser))
                .addContainerGap(28, Short.MAX_VALUE))
        );

        jLabel32.setFont(new java.awt.Font("Segoe UI", 1, 18)); // NOI18N
        jLabel32.setForeground(new java.awt.Color(255, 255, 255));
        jLabel32.setText("System Accounts");

        tblUsers.setModel(new javax.swing.table.DefaultTableModel(
            new Object [][] {
                {null, null, null, null, null},
                {null, null, null, null, null},
                {null, null, null, null, null},
                {null, null, null, null, null}
            },
            new String [] {
                "User ID", "Username", "Role", "Status", "Last Login"
            }
        ));
        tblUsers.addMouseListener(new java.awt.event.MouseAdapter() {
            public void mouseClicked(java.awt.event.MouseEvent evt) {
                tblUsersMouseClicked(evt);
            }
            public void mouseEntered(java.awt.event.MouseEvent evt) {
                tblUsersMouseEntered(evt);
            }
        });
        jScrollPane6.setViewportView(tblUsers);

        javax.swing.GroupLayout usersPanelLayout = new javax.swing.GroupLayout(usersPanel);
        usersPanel.setLayout(usersPanelLayout);
        usersPanelLayout.setHorizontalGroup(
            usersPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(usersPanelLayout.createSequentialGroup()
                .addGroup(usersPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addGroup(usersPanelLayout.createSequentialGroup()
                        .addContainerGap()
                        .addGroup(usersPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                            .addGroup(usersPanelLayout.createSequentialGroup()
                                .addGap(6, 6, 6)
                                .addComponent(userFormPanel, javax.swing.GroupLayout.PREFERRED_SIZE, 105, javax.swing.GroupLayout.PREFERRED_SIZE))
                            .addComponent(lblUsersTitle)))
                    .addGroup(usersPanelLayout.createSequentialGroup()
                        .addGap(15, 15, 15)
                        .addGroup(usersPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                            .addComponent(jLabel32)
                            .addComponent(jPanel4, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                            .addGroup(usersPanelLayout.createSequentialGroup()
                                .addGap(6, 6, 6)
                                .addComponent(jScrollPane6, javax.swing.GroupLayout.PREFERRED_SIZE, 475, javax.swing.GroupLayout.PREFERRED_SIZE)))))
                .addContainerGap(422, Short.MAX_VALUE))
        );
        usersPanelLayout.setVerticalGroup(
            usersPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(usersPanelLayout.createSequentialGroup()
                .addContainerGap()
                .addComponent(lblUsersTitle)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(userFormPanel, javax.swing.GroupLayout.PREFERRED_SIZE, 32, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
                .addComponent(jPanel4, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(18, 18, 18)
                .addComponent(jLabel32)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(jScrollPane6, javax.swing.GroupLayout.PREFERRED_SIZE, 147, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addContainerGap(385, Short.MAX_VALUE))
        );

        mainContentPanel.add(usersPanel, "usersCard");

        returnsPanel.setBackground(new java.awt.Color(15, 28, 46));

        lblReturnsTitle.setFont(new java.awt.Font("Segoe UI", 1, 24)); // NOI18N
        lblReturnsTitle.setForeground(new java.awt.Color(242, 183, 30));
        lblReturnsTitle.setText("Process Vehicle Return");

        returnFormPanel.setBackground(new java.awt.Color(0, 51, 102));

        jLabel15.setFont(new java.awt.Font("Segoe UI", 1, 12)); // NOI18N
        jLabel15.setForeground(new java.awt.Color(255, 255, 255));
        jLabel15.setText("Rental ID");

        cmbReturnRental.setModel(new javax.swing.DefaultComboBoxModel<>(new String[] { "Item 1", "Item 2", "Item 3", "Item 4" }));
        cmbReturnRental.addActionListener(this::cmbReturnRentalActionPerformed);

        jLabel16.setFont(new java.awt.Font("Segoe UI", 1, 12)); // NOI18N
        jLabel16.setForeground(new java.awt.Color(255, 255, 255));
        jLabel16.setText("Customer");

        txtReturnCustomer.setText("jTextField1");
        txtReturnCustomer.setEnabled(false);

        jLabel17.setFont(new java.awt.Font("Segoe UI", 1, 12)); // NOI18N
        jLabel17.setForeground(new java.awt.Color(255, 255, 255));
        jLabel17.setText("Car Model");

        txtReturnCarModel.setEditable(false);
        txtReturnCarModel.setText("jTextField1");
        txtReturnCarModel.setEnabled(false);

        jLabel18.setFont(new java.awt.Font("Segoe UI", 1, 12)); // NOI18N
        jLabel18.setForeground(new java.awt.Color(255, 255, 255));
        jLabel18.setText("Return Date");

        txtActualReturnDate.setText("2026-11-27");
        txtActualReturnDate.addKeyListener(new java.awt.event.KeyAdapter() {
            public void keyReleased(java.awt.event.KeyEvent evt) {
                txtActualReturnDateKeyReleased(evt);
            }
        });

        jLabel19.setFont(new java.awt.Font("Segoe UI", 1, 12)); // NOI18N
        jLabel19.setForeground(new java.awt.Color(255, 255, 255));
        jLabel19.setText("Delay Days");

        txtDelayDays.setText("0");
        txtDelayDays.setEnabled(false);

        jLabel20.setForeground(new java.awt.Color(255, 255, 255));
        jLabel20.setText("Late Fee");

        txtLateFee.setText("0 EGP");
        txtLateFee.setEnabled(false);

        btnProcessReturn.setForeground(new java.awt.Color(242, 183, 30));
        btnProcessReturn.setText("Process Return");
        btnProcessReturn.addActionListener(this::btnProcessReturnActionPerformed);

        javax.swing.GroupLayout returnFormPanelLayout = new javax.swing.GroupLayout(returnFormPanel);
        returnFormPanel.setLayout(returnFormPanelLayout);
        returnFormPanelLayout.setHorizontalGroup(
            returnFormPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(returnFormPanelLayout.createSequentialGroup()
                .addContainerGap()
                .addGroup(returnFormPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.TRAILING)
                    .addComponent(btnProcessReturn)
                    .addGroup(returnFormPanelLayout.createSequentialGroup()
                        .addGroup(returnFormPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                            .addGroup(returnFormPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING, false)
                                .addGroup(returnFormPanelLayout.createSequentialGroup()
                                    .addComponent(jLabel15)
                                    .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                                    .addComponent(cmbReturnRental, javax.swing.GroupLayout.PREFERRED_SIZE, 146, javax.swing.GroupLayout.PREFERRED_SIZE))
                                .addGroup(returnFormPanelLayout.createSequentialGroup()
                                    .addComponent(jLabel16)
                                    .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                                    .addComponent(txtReturnCustomer)))
                            .addGroup(returnFormPanelLayout.createSequentialGroup()
                                .addComponent(jLabel17)
                                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                                .addComponent(txtReturnCarModel, javax.swing.GroupLayout.PREFERRED_SIZE, 134, javax.swing.GroupLayout.PREFERRED_SIZE)))
                        .addGap(45, 45, 45)
                        .addGroup(returnFormPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING, false)
                            .addComponent(jLabel18, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                            .addComponent(jLabel19, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                            .addComponent(jLabel20, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE))
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addGroup(returnFormPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING, false)
                            .addComponent(txtActualReturnDate, javax.swing.GroupLayout.DEFAULT_SIZE, 147, Short.MAX_VALUE)
                            .addComponent(txtDelayDays)
                            .addComponent(txtLateFee))))
                .addContainerGap(24, Short.MAX_VALUE))
        );
        returnFormPanelLayout.setVerticalGroup(
            returnFormPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(returnFormPanelLayout.createSequentialGroup()
                .addContainerGap()
                .addGroup(returnFormPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addGroup(returnFormPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                        .addComponent(cmbReturnRental, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addComponent(jLabel18)
                        .addComponent(txtActualReturnDate, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE))
                    .addComponent(jLabel15))
                .addGap(18, 18, 18)
                .addGroup(returnFormPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(jLabel16, javax.swing.GroupLayout.PREFERRED_SIZE, 26, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(txtReturnCustomer, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(jLabel19, javax.swing.GroupLayout.PREFERRED_SIZE, 26, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(txtDelayDays, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
                .addGroup(returnFormPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(jLabel17)
                    .addGroup(returnFormPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                        .addComponent(txtReturnCarModel, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addComponent(jLabel20)
                        .addComponent(txtLateFee, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)))
                .addGap(46, 46, 46)
                .addComponent(btnProcessReturn)
                .addContainerGap(15, Short.MAX_VALUE))
        );

        jLabel21.setFont(new java.awt.Font("Segoe UI", 1, 16)); // NOI18N
        jLabel21.setForeground(new java.awt.Color(255, 255, 255));
        jLabel21.setText("Return History");

        tblReturns.setModel(new javax.swing.table.DefaultTableModel(
            new Object [][] {
                {null, null, null, null, null, null, null},
                {null, null, null, null, null, null, null},
                {null, null, null, null, null, null, null},
                {null, null, null, null, null, null, null}
            },
            new String [] {
                "Return ID", "Rental ID", "Customer", "Car", "Delay Days", "Late Fee", "Status"
            }
        ));
        jScrollPane4.setViewportView(tblReturns);

        javax.swing.GroupLayout returnsPanelLayout = new javax.swing.GroupLayout(returnsPanel);
        returnsPanel.setLayout(returnsPanelLayout);
        returnsPanelLayout.setHorizontalGroup(
            returnsPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(returnsPanelLayout.createSequentialGroup()
                .addContainerGap()
                .addGroup(returnsPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(lblReturnsTitle)
                    .addGroup(returnsPanelLayout.createSequentialGroup()
                        .addGap(6, 6, 6)
                        .addGroup(returnsPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                            .addComponent(jLabel21)
                            .addComponent(returnFormPanel, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                            .addGroup(returnsPanelLayout.createSequentialGroup()
                                .addGap(6, 6, 6)
                                .addComponent(jScrollPane4, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)))))
                .addContainerGap(405, Short.MAX_VALUE))
        );
        returnsPanelLayout.setVerticalGroup(
            returnsPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(returnsPanelLayout.createSequentialGroup()
                .addContainerGap()
                .addComponent(lblReturnsTitle)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(returnFormPanel, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
                .addComponent(jLabel21)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(jScrollPane4, javax.swing.GroupLayout.PREFERRED_SIZE, 206, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addContainerGap(370, Short.MAX_VALUE))
        );

        mainContentPanel.add(returnsPanel, "returnsCard");

        getContentPane().add(mainContentPanel, java.awt.BorderLayout.CENTER);

        pack();
    }// </editor-fold>//GEN-END:initComponents

    private void CarsActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_CarsActionPerformed
java.awt.CardLayout cl = (java.awt.CardLayout) mainContentPanel.getLayout();
cl.show(mainContentPanel, "carsCard");
loadCarsData();
// TODO add your handling code here:
    }//GEN-LAST:event_CarsActionPerformed
    private void UsersActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_UsersActionPerformed
java.awt.CardLayout cl = (java.awt.CardLayout) mainContentPanel.getLayout();
        cl.show(mainContentPanel, "usersCard");
        loadUsersData();        // TODO add your handling code here:
    }//GEN-LAST:event_UsersActionPerformed

    private void ReportsActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_ReportsActionPerformed
    java.awt.CardLayout cl = (java.awt.CardLayout) mainContentPanel.getLayout();
        cl.show(mainContentPanel, "reportsCard");
        loadReportsData();    // TODO add your handling code here:
    }//GEN-LAST:event_ReportsActionPerformed

    private void HomeActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_HomeActionPerformed
java.awt.CardLayout cl = (java.awt.CardLayout) mainContentPanel.getLayout();
cl.show(mainContentPanel, "homeCard");
loadHomeData();        // TODO add your handling code here:
    }//GEN-LAST:event_HomeActionPerformed

    private void RentalsActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_RentalsActionPerformed
java.awt.CardLayout cl = (java.awt.CardLayout) mainContentPanel.getLayout();
        cl.show(mainContentPanel, "rentalsCard");
        loadRentalCombos();
        loadRentalsData();        // TODO add your handling code here:
    }//GEN-LAST:event_RentalsActionPerformed

    private void btnAddCarActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnAddCarActionPerformed
String modelText = txtCarModel.getText().trim();
        String plateText = txtPlateNo.getText().trim();
        String rateText = txtDailyRate.getText().trim();
        String statusText = cmbCarStatus.getSelectedItem().toString();

        if (modelText.isEmpty() || plateText.isEmpty() || rateText.isEmpty()) {
            JOptionPane.showMessageDialog(this, "من فضلك أدخل الموديل ورقم اللوحة والإيجار اليومي.");
            return;
        }

        double dailyRate;
        try {
            dailyRate = Double.parseDouble(rateText);
        } catch (NumberFormatException ex) {
            JOptionPane.showMessageDialog(this, "الإيجار اليومي يجب أن يكون رقمًا صحيحًا (مثال: 750).");
            return;
        }

        String sql = "INSERT INTO Cars (Model, PlateNo, DailyRate, Status) VALUES (?, ?, ?, ?)";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement pst = con.prepareStatement(sql)) {

            pst.setString(1, modelText);
            pst.setString(2, plateText);
            pst.setDouble(3, dailyRate);
            pst.setString(4, statusText);
            pst.executeUpdate();

            JOptionPane.showMessageDialog(this, "تمت إضافة السيارة بنجاح.");
            loadCarsData();
            loadHomeData();
            txtCarModel.setText("");
            txtPlateNo.setText("");
            txtDailyRate.setText("");
            cmbCarStatus.setSelectedIndex(0);
            selectedCarId = -1;
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "خطأ أثناء إضافة السيارة:\n" + ex.getMessage());
        }    }//GEN-LAST:event_btnAddCarActionPerformed

    private void cmbCarStatusActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_cmbCarStatusActionPerformed
        // TODO add your handling code here:
    }//GEN-LAST:event_cmbCarStatusActionPerformed

    private void txtDailyRateActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_txtDailyRateActionPerformed
        // TODO add your handling code here:
    }//GEN-LAST:event_txtDailyRateActionPerformed

    private void txtPlateNoActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_txtPlateNoActionPerformed
        // TODO add your handling code here:
    }//GEN-LAST:event_txtPlateNoActionPerformed

    private void tblCarsMouseClicked(java.awt.event.MouseEvent evt) {//GEN-FIRST:event_tblCarsMouseClicked
int row = tblCars.getSelectedRow();
        if (row != -1) {
            selectedCarId = Integer.parseInt(tblCars.getValueAt(row, 0).toString());
            txtCarModel.setText(tblCars.getValueAt(row, 1).toString());
            txtPlateNo.setText(tblCars.getValueAt(row, 2).toString());
            txtDailyRate.setText(tblCars.getValueAt(row, 3).toString());
            cmbCarStatus.setSelectedItem(tblCars.getValueAt(row, 4).toString());
        }        // TODO add your handling code here:
    }//GEN-LAST:event_tblCarsMouseClicked

    private void btnClearCarActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnClearCarActionPerformed
txtCarModel.setText("");
        txtPlateNo.setText("");
        txtDailyRate.setText("");
        cmbCarStatus.setSelectedIndex(0);
        selectedCarId = -1;
        tblCars.clearSelection();        // TODO add your handling code here:
    }//GEN-LAST:event_btnClearCarActionPerformed

    private void btnUpdateCarActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnUpdateCarActionPerformed
if (selectedCarId == -1) {
            JOptionPane.showMessageDialog(this, "من فضلك اختر سيارة من الجدول أولًا لتعديلها.");
            return;
        }

        String modelText = txtCarModel.getText().trim();
        String plateText = txtPlateNo.getText().trim();
        String rateText = txtDailyRate.getText().trim();
        String statusText = cmbCarStatus.getSelectedItem().toString();

        if (modelText.isEmpty() || plateText.isEmpty() || rateText.isEmpty()) {
            JOptionPane.showMessageDialog(this, "من فضلك أدخل الموديل ورقم اللوحة والإيجار اليومي.");
            return;
        }

        double dailyRate;
        try {
            dailyRate = Double.parseDouble(rateText);
        } catch (NumberFormatException ex) {
            JOptionPane.showMessageDialog(this, "الإيجار اليومي يجب أن يكون رقمًا صحيحًا.");
            return;
        }

        String sql = "UPDATE Cars SET Model = ?, PlateNo = ?, DailyRate = ?, Status = ? WHERE CarID = ?";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement pst = con.prepareStatement(sql)) {

            pst.setString(1, modelText);
            pst.setString(2, plateText);
            pst.setDouble(3, dailyRate);
            pst.setString(4, statusText);
            pst.setInt(5, selectedCarId);
            pst.executeUpdate();

            JOptionPane.showMessageDialog(this, "تم تحديث بيانات السيارة بنجاح.");
            loadCarsData();
            loadHomeData();
            btnClearCar.doClick();
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "خطأ أثناء تعديل السيارة:\n" + ex.getMessage());
        }        // TODO add your handling code here:
    }//GEN-LAST:event_btnUpdateCarActionPerformed

    private void btnDeleteCarActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnDeleteCarActionPerformed
if (selectedCarId == -1) {
            JOptionPane.showMessageDialog(this, "من فضلك اختر سيارة من الجدول أولًا لحذفها.");
            return;
        }

        int confirm = JOptionPane.showConfirmDialog(
            this,
            "هل أنت متأكد من حذف هذه السيارة؟",
            "تأكيد الحذف",
            JOptionPane.YES_NO_OPTION
        );
        if (confirm != JOptionPane.YES_OPTION) {
            return;
        }

        String sql = "DELETE FROM Cars WHERE CarID = ?";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement pst = con.prepareStatement(sql)) {

            pst.setInt(1, selectedCarId);
            pst.executeUpdate();

            JOptionPane.showMessageDialog(this, "تم حذف السيارة بنجاح.");
            loadCarsData();
            loadHomeData();
            btnClearCar.doClick();
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "خطأ أثناء حذف السيارة:\n" + ex.getMessage());
        }        // TODO add your handling code here:
    }//GEN-LAST:event_btnDeleteCarActionPerformed

    private void CustomersActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_CustomersActionPerformed
    java.awt.CardLayout cl = (java.awt.CardLayout) mainContentPanel.getLayout();
        cl.show(mainContentPanel, "customersCard");
        loadCustomersData();    // TODO add your handling code here:
    }//GEN-LAST:event_CustomersActionPerformed

    private void btnAddCustomerActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnAddCustomerActionPerformed
String nameText = txtCustomerName.getText().trim();
        String phoneText = txtCustomerPhone.getText().trim();
        String licenseText = txtCustomerLicense.getText().trim();

        if (nameText.isEmpty() || phoneText.isEmpty() || licenseText.isEmpty()) {
            JOptionPane.showMessageDialog(this, "من فضلك أدخل اسم العميل ورقم الهاتف ورقم الرخصة.");
            return;
        }

        String sql = "INSERT INTO Customers (FullName, Phone, LicenseNo) VALUES (?, ?, ?)";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement pst = con.prepareStatement(sql)) {

            pst.setString(1, nameText);
            pst.setString(2, phoneText);
            pst.setString(3, licenseText);
            pst.executeUpdate();

            JOptionPane.showMessageDialog(this, "تمت إضافة العميل بنجاح.");
            loadCustomersData();
            loadHomeData();
            btnClearCustomer.doClick();
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "خطأ أثناء إضافة العميل:\n" + ex.getMessage());
        }        // TODO add your handling code here:
    }//GEN-LAST:event_btnAddCustomerActionPerformed

    private void tblCustomersMouseClicked(java.awt.event.MouseEvent evt) {//GEN-FIRST:event_tblCustomersMouseClicked
int row = tblCustomers.getSelectedRow();
        if (row != -1) {
            selectedCustomerId = Integer.parseInt(tblCustomers.getValueAt(row, 0).toString());
            txtCustomerName.setText(tblCustomers.getValueAt(row, 1).toString());
            txtCustomerPhone.setText(tblCustomers.getValueAt(row, 2).toString());
            txtCustomerLicense.setText(tblCustomers.getValueAt(row, 3).toString());
        }        // TODO add your handling code here:
    }//GEN-LAST:event_tblCustomersMouseClicked

    private void btnClearCustomerActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnClearCustomerActionPerformed
txtCustomerName.setText("");
        txtCustomerPhone.setText("");
        txtCustomerLicense.setText("");
        selectedCustomerId = -1;
        tblCustomers.clearSelection();        // TODO add your handling code here:
    }//GEN-LAST:event_btnClearCustomerActionPerformed

    private void btnUpdateCustomerActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnUpdateCustomerActionPerformed
if (selectedCustomerId == -1) {
            JOptionPane.showMessageDialog(this, "من فضلك اختر عميلًا من الجدول أولًا لتعديله.");
            return;
        }

        String nameText = txtCustomerName.getText().trim();
        String phoneText = txtCustomerPhone.getText().trim();
        String licenseText = txtCustomerLicense.getText().trim();

        if (nameText.isEmpty() || phoneText.isEmpty() || licenseText.isEmpty()) {
            JOptionPane.showMessageDialog(this, "من فضلك أدخل اسم العميل ورقم الهاتف ورقم الرخصة.");
            return;
        }

        String sql = "UPDATE Customers SET FullName = ?, Phone = ?, LicenseNo = ? WHERE CustomerID = ?";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement pst = con.prepareStatement(sql)) {

            pst.setString(1, nameText);
            pst.setString(2, phoneText);
            pst.setString(3, licenseText);
            pst.setInt(4, selectedCustomerId);
            pst.executeUpdate();

            JOptionPane.showMessageDialog(this, "تم تحديث بيانات العميل بنجاح.");
            loadCustomersData();
            loadHomeData();
            btnClearCustomer.doClick();
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "خطأ أثناء تعديل العميل:\n" + ex.getMessage());
        }        // TODO add your handling code here:
    }//GEN-LAST:event_btnUpdateCustomerActionPerformed

    private void btnDeleteCustomerActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnDeleteCustomerActionPerformed
if (selectedCustomerId == -1) {
            JOptionPane.showMessageDialog(this, "من فضلك اختر عميلًا من الجدول أولًا لحذفه.");
            return;
        }

        int confirm = JOptionPane.showConfirmDialog(
            this,
            "هل أنت متأكد من حذف هذا العميل؟",
            "تأكيد الحذف",
            JOptionPane.YES_NO_OPTION
        );
        if (confirm != JOptionPane.YES_OPTION) {
            return;
        }

        String sql = "DELETE FROM Customers WHERE CustomerID = ?";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement pst = con.prepareStatement(sql)) {

            pst.setInt(1, selectedCustomerId);
            pst.executeUpdate();

            JOptionPane.showMessageDialog(this, "تم حذف العميل بنجاح.");
            loadCustomersData();
            loadHomeData();
            btnClearCustomer.doClick();
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "خطأ أثناء حذف العميل:\n" + ex.getMessage());
        }        // TODO add your handling code here:
    }//GEN-LAST:event_btnDeleteCustomerActionPerformed

    private void LogoutActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_LogoutActionPerformed
int confirm = JOptionPane.showConfirmDialog(
            this,
            "هل تريد تسجيل الخروج من النظام؟",
            "تأكيد تسجيل الخروج",
            JOptionPane.YES_NO_OPTION
        );

        if (confirm == JOptionPane.YES_OPTION) {
            System.exit(0);
        }        // TODO add your handling code here:
    }//GEN-LAST:event_LogoutActionPerformed

    private void txtStartDateActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_txtStartDateActionPerformed
        // TODO add your handling code here:
    }//GEN-LAST:event_txtStartDateActionPerformed

    private void btnConfirmRentalActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnConfirmRentalActionPerformed
int custIdx = cmbRentalCustomer.getSelectedIndex();
        int carIdx = cmbRentalCar.getSelectedIndex();

        if (custIdx < 0 || carIdx < 0) {
            JOptionPane.showMessageDialog(this, "من فضلك اختر عميلًا وسيارة متاحة.");
            return;
        }

        java.time.LocalDate start;
        java.time.LocalDate end;
        try {
            start = java.time.LocalDate.parse(txtStartDate.getText().trim());
            end = java.time.LocalDate.parse(txtReturnDate.getText().trim());
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "صيغة التاريخ يجب أن تكون YYYY-MM-DD (مثال: 2026-11-27).");
            return;
        }

        long days = java.time.temporal.ChronoUnit.DAYS.between(start, end);
        if (days <= 0) {
            JOptionPane.showMessageDialog(this, "تاريخ الإرجاع يجب أن يكون بعد تاريخ البداية.");
            return;
        }

        int customerId = rentalCustomerIds.get(custIdx);
        int carId = rentalCarIds.get(carIdx);
        double totalCost = days * rentalCarRates.get(carIdx);

String insertRental = "INSERT INTO Rentals (CustomerID, CarID, StartDate, DueDate, TotalCost, Status) VALUES (?, ?, ?, ?, ?, 'Active')";        String updateCar = "UPDATE Cars SET Status = 'Rented' WHERE CarID = ?";

        try (Connection con = DBConnection.getConnection()) {
            con.setAutoCommit(false);

            try (PreparedStatement pst1 = con.prepareStatement(insertRental);
                 PreparedStatement pst2 = con.prepareStatement(updateCar)) {

                pst1.setInt(1, customerId);
                pst1.setInt(2, carId);
                pst1.setDate(3, java.sql.Date.valueOf(start));
                pst1.setDate(4, java.sql.Date.valueOf(end));
                pst1.setDouble(5, totalCost);
                pst1.executeUpdate();

                pst2.setInt(1, carId);
                pst2.executeUpdate();

                con.commit();
            } catch (Exception innerEx) {
                con.rollback();
                throw innerEx;
            } finally {
                con.setAutoCommit(true);
            }

            JOptionPane.showMessageDialog(this, "تم تأكيد الحجز بنجاح وتحديث حالة السيارة إلى Rented.");
            loadRentalCombos();
            loadRentalsData();
            loadCarsData();
            loadHomeData();
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "خطأ أثناء تأكيد الحجز:\n" + ex.getMessage());
        }        // TODO add your handling code here:
    }//GEN-LAST:event_btnConfirmRentalActionPerformed

    private void ReturnsActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_ReturnsActionPerformed
java.awt.CardLayout cl = (java.awt.CardLayout) mainContentPanel.getLayout();
        cl.show(mainContentPanel, "returnsCard");
        loadReturnCombos();
        loadReturnsData();    }//GEN-LAST:event_ReturnsActionPerformed

    private void cmbReturnRentalActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_cmbReturnRentalActionPerformed
updateReturnSelectionDetails();        // TODO add your handling code here:
    }//GEN-LAST:event_cmbReturnRentalActionPerformed

    private void txtActualReturnDateKeyReleased(java.awt.event.KeyEvent evt) {//GEN-FIRST:event_txtActualReturnDateKeyReleased
calculateDelayAndFee();        // TODO add your handling code here:
    }//GEN-LAST:event_txtActualReturnDateKeyReleased

    private void btnProcessReturnActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnProcessReturnActionPerformed
int idx = cmbReturnRental.getSelectedIndex();
        if (idx < 0 || idx >= returnRentalIds.size()) {
            JOptionPane.showMessageDialog(this, "لا يوجد حجز نشط مختار للإرجاع.");
            return;
        }

        java.time.LocalDate returnDate;
        try {
            returnDate = java.time.LocalDate.parse(txtActualReturnDate.getText().trim());
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "صيغة تاريخ الإرجاع يجب أن تكون YYYY-MM-DD.");
            return;
        }

        int rentalId = returnRentalIds.get(idx);
        int carId = returnCarIds.get(idx);
        java.time.LocalDate dueDate = returnDueDates.get(idx);

        long delayDays = java.time.temporal.ChronoUnit.DAYS.between(dueDate, returnDate);
        if (delayDays < 0) {
            delayDays = 0;
        }
        double lateFee = delayDays * (returnDailyRates.get(idx) * 0.5);

        String insertReturn = "INSERT INTO Returns (RentalID, ReturnDate, DelayDays, LateFee) VALUES (?, ?, ?, ?)";
        String updateRental = "UPDATE Rentals SET Status = 'Returned' WHERE RentalID = ?";
        String updateCar = "UPDATE Cars SET Status = 'Available' WHERE CarID = ?";

        try (Connection con = DBConnection.getConnection()) {
            con.setAutoCommit(false);

            try (PreparedStatement ps1 = con.prepareStatement(insertReturn);
                 PreparedStatement ps2 = con.prepareStatement(updateRental);
                 PreparedStatement ps3 = con.prepareStatement(updateCar)) {

                ps1.setInt(1, rentalId);
                ps1.setDate(2, java.sql.Date.valueOf(returnDate));
                ps1.setLong(3, delayDays);
                ps1.setDouble(4, lateFee);
                ps1.executeUpdate();

                ps2.setInt(1, rentalId);
                ps2.executeUpdate();

                ps3.setInt(1, carId);
                ps3.executeUpdate();

                con.commit();
            } catch (Exception innerEx) {
                con.rollback();
                throw innerEx;
            } finally {
                con.setAutoCommit(true);
            }

            JOptionPane.showMessageDialog(this, "تم إرجاع السيارة بنجاح وتحديث حالتها إلى Available.");
            loadReturnCombos();
            loadReturnsData();
            loadRentalsData();
            loadCarsData();
            loadHomeData();
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "خطأ أثناء تسجيل الإرجاع:\n" + ex.getMessage());
        }        // TODO add your handling code here:
    }//GEN-LAST:event_btnProcessReturnActionPerformed

    private void btnGenerateReportActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnGenerateReportActionPerformed
loadReportsData();        // TODO add your handling code here:
    }//GEN-LAST:event_btnGenerateReportActionPerformed

    private void cmbUserStatusActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_cmbUserStatusActionPerformed
        // TODO add your handling code here:
    }//GEN-LAST:event_cmbUserStatusActionPerformed

    private void btnUpdateUserActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnUpdateUserActionPerformed
if (selectedUserId == -1) {
            JOptionPane.showMessageDialog(this, "من فضلك اختر مستخدمًا من الجدول أولًا لتعديله.");
            return;
        }

        String username = txtUsername.getText().trim();
        String password = txtUserPassword.getText().trim();
        String role = cmbUserRole.getSelectedItem() != null ? cmbUserRole.getSelectedItem().toString() : "Staff";
        String status = cmbUserStatus.getSelectedItem() != null ? cmbUserStatus.getSelectedItem().toString() : "Active";

        if (username.isEmpty()) {
            JOptionPane.showMessageDialog(this, "من فضلك أدخل اسم المستخدم.");
            return;
        }

        String sql = password.isEmpty()
            ? "UPDATE Users SET Username = ?, Role = ?, Status = ? WHERE UserID = ?"
            : "UPDATE Users SET Username = ?, Password = ?, Role = ?, Status = ? WHERE UserID = ?";

        try (Connection con = DBConnection.getConnection();
             PreparedStatement pst = con.prepareStatement(sql)) {

            if (password.isEmpty()) {
                pst.setString(1, username);
                pst.setString(2, role);
                pst.setString(3, status);
                pst.setInt(4, selectedUserId);
            } else {
                pst.setString(1, username);
                pst.setString(2, password);
                pst.setString(3, role);
                pst.setString(4, status);
                pst.setInt(5, selectedUserId);
            }
            pst.executeUpdate();

            JOptionPane.showMessageDialog(this, "تم تحديث بيانات المستخدم بنجاح.");
            loadUsersData();
            clearUserForm();
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "خطأ أثناء تعديل المستخدم:\n" + ex.getMessage());
        }        // TODO add your handling code here:
    }//GEN-LAST:event_btnUpdateUserActionPerformed

    private void btnAddUserActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnAddUserActionPerformed
String username = txtUsername.getText().trim();
        String password = txtUserPassword.getText().trim();
        String role = cmbUserRole.getSelectedItem() != null ? cmbUserRole.getSelectedItem().toString() : "Staff";
        String status = cmbUserStatus.getSelectedItem() != null ? cmbUserStatus.getSelectedItem().toString() : "Active";

        if (username.isEmpty() || password.isEmpty()) {
            JOptionPane.showMessageDialog(this, "من فضلك أدخل اسم المستخدم وكلمة المرور.");
            return;
        }

        String sql = "INSERT INTO Users (Username, Password, Role, Status) VALUES (?, ?, ?, ?)";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement pst = con.prepareStatement(sql)) {

            pst.setString(1, username);
            pst.setString(2, password);
            pst.setString(3, role);
            pst.setString(4, status);
            pst.executeUpdate();

            JOptionPane.showMessageDialog(this, "تمت إضافة المستخدم بنجاح.");
            loadUsersData();
            clearUserForm();
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "خطأ أثناء إضافة المستخدم:\n" + ex.getMessage());
        }        // TODO add your handling code here:
    }//GEN-LAST:event_btnAddUserActionPerformed

    private void btnDeleteUserActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnDeleteUserActionPerformed
if (selectedUserId == -1) {
            JOptionPane.showMessageDialog(this, "من فضلك اختر مستخدمًا من الجدول أولًا لحذفه.");
            return;
        }

        int confirm = JOptionPane.showConfirmDialog(
            this,
            "هل أنت متأكد من حذف هذا المستخدم؟",
            "تأكيد الحذف",
            JOptionPane.YES_NO_OPTION
        );
        if (confirm != JOptionPane.YES_OPTION) {
            return;
        }

        String sql = "DELETE FROM Users WHERE UserID = ?";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement pst = con.prepareStatement(sql)) {

            pst.setInt(1, selectedUserId);
            pst.executeUpdate();

            JOptionPane.showMessageDialog(this, "تم حذف المستخدم بنجاح.");
            loadUsersData();
            clearUserForm();
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "خطأ أثناء حذف المستخدم:\n" + ex.getMessage());
        }        // TODO add your handling code here:
    }//GEN-LAST:event_btnDeleteUserActionPerformed

    private void tblUsersMouseClicked(java.awt.event.MouseEvent evt) {//GEN-FIRST:event_tblUsersMouseClicked
int row = tblUsers.getSelectedRow();
        if (row != -1) {
            selectedUserId = Integer.parseInt(tblUsers.getValueAt(row, 0).toString());
            txtUsername.setText(tblUsers.getValueAt(row, 1).toString());
            txtUserPassword.setText("");
            cmbUserRole.setSelectedItem(tblUsers.getValueAt(row, 2).toString());
            cmbUserStatus.setSelectedItem(tblUsers.getValueAt(row, 3).toString());
        }        // TODO add your handling code here:
    }//GEN-LAST:event_tblUsersMouseClicked

    private void tblUsersMouseEntered(java.awt.event.MouseEvent evt) {//GEN-FIRST:event_tblUsersMouseEntered
        // TODO add your handling code here:
    }//GEN-LAST:event_tblUsersMouseEntered

    private void txtUsernameActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_txtUsernameActionPerformed
        // TODO add your handling code here:
    }//GEN-LAST:event_txtUsernameActionPerformed

    private void txtUserPasswordActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_txtUserPasswordActionPerformed
        // TODO add your handling code here:
    }//GEN-LAST:event_txtUserPasswordActionPerformed

    private void cmbRentalCarActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_cmbRentalCarActionPerformed
 calculateRentalCost();       // TODO add your handling code here:
    }//GEN-LAST:event_cmbRentalCarActionPerformed

    private void txtStartDateKeyReleased(java.awt.event.KeyEvent evt) {//GEN-FIRST:event_txtStartDateKeyReleased
calculateRentalCost();        // TODO add your handling code here:
    }//GEN-LAST:event_txtStartDateKeyReleased

    private void txtReturnDateKeyReleased(java.awt.event.KeyEvent evt) {//GEN-FIRST:event_txtReturnDateKeyReleased
calculateRentalCost();        // TODO add your handling code here:
    }//GEN-LAST:event_txtReturnDateKeyReleased

    /**
     * @param args the command line arguments
     */
    public static void main(String args[]) {
        /* Set the Nimbus look and feel */
        //<editor-fold defaultstate="collapsed" desc=" Look and feel setting code (optional) ">
        /* If Nimbus (introduced in Java SE 6) is not available, stay with the default look and feel.
         * For details see http://download.oracle.com/javase/tutorial/uiswing/lookandfeel/plaf.html 
         */
        try {
            for (javax.swing.UIManager.LookAndFeelInfo info : javax.swing.UIManager.getInstalledLookAndFeels()) {
                if ("Nimbus".equals(info.getName())) {
                    javax.swing.UIManager.setLookAndFeel(info.getClassName());
                    break;
                }
            }
        } catch (ReflectiveOperationException | javax.swing.UnsupportedLookAndFeelException ex) {
            logger.log(java.util.logging.Level.SEVERE, null, ex);
        }
        //</editor-fold>

        /* Create and display the form */
        java.awt.EventQueue.invokeLater(() -> new CarWindows().setVisible(true));
    }

    // Variables declaration - do not modify//GEN-BEGIN:variables
    private javax.swing.JLabel Admin;
    private javax.swing.JLabel AutoRent;
    private javax.swing.JButton Cars;
    private javax.swing.JButton Customers;
    private javax.swing.JLabel Dashboard;
    private javax.swing.JButton Home;
    private javax.swing.JButton Logout;
    private javax.swing.JButton Rentals;
    private javax.swing.JButton Reports;
    private javax.swing.JButton Returns;
    private javax.swing.JButton Users;
    private javax.swing.JButton btnAddCar;
    private javax.swing.JButton btnAddCustomer;
    private javax.swing.JButton btnAddUser;
    private javax.swing.JButton btnClearCar;
    private javax.swing.JButton btnClearCustomer;
    private javax.swing.JButton btnConfirmRental;
    private javax.swing.JButton btnDeleteCar;
    private javax.swing.JButton btnDeleteCustomer;
    private javax.swing.JButton btnDeleteUser;
    private javax.swing.JButton btnGenerateReport;
    private javax.swing.JButton btnProcessReturn;
    private javax.swing.JButton btnUpdateCar;
    private javax.swing.JButton btnUpdateCustomer;
    private javax.swing.JButton btnUpdateUser;
    private javax.swing.JPanel carFormPanel;
    private javax.swing.JPanel carsPanel;
    private javax.swing.JComboBox<String> cmbCarStatus;
    private javax.swing.JComboBox<String> cmbRentalCar;
    private javax.swing.JComboBox<String> cmbRentalCustomer;
    private javax.swing.JComboBox<String> cmbReturnRental;
    private javax.swing.JComboBox<String> cmbUserRole;
    private javax.swing.JComboBox<String> cmbUserStatus;
    private javax.swing.JPanel customerFormPanel;
    private javax.swing.JPanel customersPanel;
    private javax.swing.JPanel homeCard;
    private javax.swing.JLabel jLabel1;
    private javax.swing.JLabel jLabel10;
    private javax.swing.JLabel jLabel11;
    private javax.swing.JLabel jLabel12;
    private javax.swing.JLabel jLabel13;
    private javax.swing.JLabel jLabel14;
    private javax.swing.JLabel jLabel15;
    private javax.swing.JLabel jLabel16;
    private javax.swing.JLabel jLabel17;
    private javax.swing.JLabel jLabel18;
    private javax.swing.JLabel jLabel19;
    private javax.swing.JLabel jLabel2;
    private javax.swing.JLabel jLabel20;
    private javax.swing.JLabel jLabel21;
    private javax.swing.JLabel jLabel22;
    private javax.swing.JLabel jLabel23;
    private javax.swing.JLabel jLabel24;
    private javax.swing.JLabel jLabel25;
    private javax.swing.JLabel jLabel26;
    private javax.swing.JLabel jLabel27;
    private javax.swing.JLabel jLabel28;
    private javax.swing.JLabel jLabel29;
    private javax.swing.JLabel jLabel3;
    private javax.swing.JLabel jLabel30;
    private javax.swing.JLabel jLabel31;
    private javax.swing.JLabel jLabel32;
    private javax.swing.JLabel jLabel4;
    private javax.swing.JLabel jLabel5;
    private javax.swing.JLabel jLabel6;
    private javax.swing.JLabel jLabel7;
    private javax.swing.JLabel jLabel8;
    private javax.swing.JLabel jLabel9;
    private javax.swing.JPanel jPanel1;
    private javax.swing.JPanel jPanel2;
    private javax.swing.JPanel jPanel3;
    private javax.swing.JPanel jPanel4;
    private javax.swing.JScrollPane jScrollPane1;
    private javax.swing.JScrollPane jScrollPane2;
    private javax.swing.JScrollPane jScrollPane3;
    private javax.swing.JScrollPane jScrollPane4;
    private javax.swing.JScrollPane jScrollPane5;
    private javax.swing.JScrollPane jScrollPane6;
    private javax.swing.JScrollPane jTable1;
    private javax.swing.JLabel lblActiveRentals;
    private javax.swing.JLabel lblCarModel;
    private javax.swing.JLabel lblCarStatus;
    private javax.swing.JLabel lblCarsTitle;
    private javax.swing.JLabel lblCustomers;
    private javax.swing.JLabel lblCustomersTitle;
    private javax.swing.JLabel lblDailyRate;
    private javax.swing.JLabel lblPlateNo;
    private javax.swing.JLabel lblRentalsTitle;
    private javax.swing.JLabel lblRepCompletedRentals;
    private javax.swing.JLabel lblRepLateFees;
    private javax.swing.JLabel lblRepMonthlyRevenue;
    private javax.swing.JLabel lblReportsTitle;
    private javax.swing.JLabel lblReturnsTitle;
    private javax.swing.JPanel lblTotalCars;
    private javax.swing.JPanel lblTotalCars1;
    private javax.swing.JPanel lblTotalCars2;
    private javax.swing.JPanel lblTotalCars3;
    private javax.swing.JLabel lblTotalCostValue;
    private javax.swing.JLabel lblTotalRevenue;
    private javax.swing.JLabel lblUsersTitle;
    private javax.swing.JPanel mainContentPanel;
    private javax.swing.JPanel rentalFormPanel;
    private javax.swing.JPanel rentalsPanel;
    private javax.swing.JPanel reportFilterPanel;
    private javax.swing.JPanel reportsPanel;
    private javax.swing.JPanel returnFormPanel;
    private javax.swing.JPanel returnsPanel;
    private javax.swing.JScrollPane scrollAvailableVehicles;
    private javax.swing.JPanel sidebarPanel;
    private javax.swing.JTable tblAvailableVehicles;
    private javax.swing.JTable tblCars;
    private javax.swing.JTable tblCustomers;
    private javax.swing.JTable tblRecentRentals;
    private javax.swing.JTable tblRentals;
    private javax.swing.JTable tblReports;
    private javax.swing.JTable tblReturns;
    private javax.swing.JTable tblUsers;
    private javax.swing.JPanel topBarPanel;
    private javax.swing.JTextField txtActualReturnDate;
    private javax.swing.JTextField txtCarModel;
    private javax.swing.JTextField txtCustomerLicense;
    private javax.swing.JTextField txtCustomerName;
    private javax.swing.JTextField txtCustomerPhone;
    private javax.swing.JTextField txtDailyRate;
    private javax.swing.JTextField txtDelayDays;
    private javax.swing.JTextField txtLateFee;
    private javax.swing.JTextField txtPlateNo;
    private javax.swing.JTextField txtRepFromDate;
    private javax.swing.JTextField txtRepToDate;
    private javax.swing.JTextField txtReturnCarModel;
    private javax.swing.JTextField txtReturnCustomer;
    private javax.swing.JTextField txtReturnDate;
    private javax.swing.JTextField txtStartDate;
    private javax.swing.JPasswordField txtUserPassword;
    private javax.swing.JTextField txtUsername;
    private javax.swing.JLabel userFormPanel;
    private javax.swing.JPanel usersPanel;
    private javax.swing.JLabel valActiveRentals;
    private javax.swing.JLabel valCustomers;
    private javax.swing.JLabel valTotalCars;
    private javax.swing.JLabel valTotalRevenue;
    // End of variables declaration//GEN-END:variables
}
