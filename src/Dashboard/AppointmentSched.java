/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/GUIForms/JFrame.java to edit this template
 */
package Dashboard;

import java.sql.*;
import java.text.SimpleDateFormat;
import java.util.HashMap;
import java.util.Map;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;

public class AppointmentSched extends javax.swing.JFrame {

    private DefaultTableModel tableModel;
    private final Map<String, Integer> petNameToId = new HashMap<>();
    private final Map<Integer, String> petIdToName = new HashMap<>();

    public AppointmentSched() {
        initComponents();
        this.setLocationRelativeTo(null);
        initTable();
        loadPets();
        loadAppointments();
        addTableListener();

        // Configure JSpinners for 12-hour format
        jSpinnerTime.setModel(new SpinnerDateModel());
        jSpinnerTime1.setModel(new SpinnerDateModel());

        JSpinner.DateEditor startEditor = new JSpinner.DateEditor(jSpinnerTime, "hh:mm a");
        jSpinnerTime.setEditor(startEditor);

        JSpinner.DateEditor endEditor = new JSpinner.DateEditor(jSpinnerTime1, "hh:mm a");
        jSpinnerTime1.setEditor(endEditor);

        // Button actions
        add_reason.addActionListener(e -> addAppointment());
        update_reason.addActionListener(e -> updateAppointment());
        delete_reason.addActionListener(e -> deleteAppointment());
    }

    private void initTable() {
        tableModel = new DefaultTableModel(
                new String[]{"appt_id", "pet_id", "pet_name", "appt_date", "appt_time", "reason"}, 0
        ) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };

        tbl_appointments.setModel(tableModel);
        tbl_appointments.getColumnModel().getColumn(0).setMinWidth(0);
        tbl_appointments.getColumnModel().getColumn(0).setMaxWidth(0);
        tbl_appointments.getColumnModel().getColumn(1).setMinWidth(0);
        tbl_appointments.getColumnModel().getColumn(1).setMaxWidth(0);
    }

    private void loadPets() {
        petComboBox.removeAllItems();
        petNameToId.clear();
        petIdToName.clear();

        try (Connection con = myfurfamily_db.DatabaseConnection.getConnection();
             Statement stmt = con.createStatement();
             ResultSet rs = stmt.executeQuery("SELECT pet_id, pet_name FROM tbl_pets")) {

            while (rs.next()) {
                int id = rs.getInt("pet_id");
                String name = rs.getString("pet_name");
                petComboBox.addItem(name);
                petNameToId.put(name, id);
                petIdToName.put(id, name);
            }

        } catch (SQLException e) {
            JOptionPane.showMessageDialog(this, "Error loading pets: " + e.getMessage());
        }
    }

    private void loadAppointments() {
        tableModel.setRowCount(0);
        SimpleDateFormat sdf = new SimpleDateFormat("hh:mm a");

        try (Connection con = myfurfamily_db.DatabaseConnection.getConnection();
             Statement stmt = con.createStatement();
             ResultSet rs = stmt.executeQuery(
                     "SELECT a.appt_id, a.pet_id, a.appt_date, a.appt_time, a.reason, p.pet_name " +
                             "FROM tbl_appointments a " +
                             "JOIN tbl_pets p ON a.pet_id = p.pet_id")) {

            while (rs.next()) {
                tableModel.addRow(new Object[]{
                        rs.getInt("appt_id"),
                        rs.getInt("pet_id"),
                        rs.getString("pet_name"),
                        rs.getString("appt_date"),
                        rs.getString("appt_time"), // stored as "start - end"
                        rs.getString("reason")
                });
            }

        } catch (SQLException e) {
            JOptionPane.showMessageDialog(this, "Error loading appointments: " + e.getMessage());
        }
    }

    private void clearFields() {
        if (petComboBox.getItemCount() > 0) petComboBox.setSelectedIndex(0);
        jDateChooser.setDate(null);
        jSpinnerTime.setValue(new java.util.Date());
        jSpinnerTime1.setValue(new java.util.Date());
        reasontxtbox.setText("");
    }

    private void addTableListener() {
        tbl_appointments.addMouseListener(new java.awt.event.MouseAdapter() {
            public void mouseClicked(java.awt.event.MouseEvent evt) {
                int row = tbl_appointments.getSelectedRow();
                if (row < 0) return;

                String petName = (String) tableModel.getValueAt(row, 2);
                petComboBox.setSelectedItem(petName);

                try {
                    java.util.Date date = new SimpleDateFormat("yyyy-MM-dd").parse((String) tableModel.getValueAt(row, 3));
                    jDateChooser.setDate(date);

                    String timeRange = (String) tableModel.getValueAt(row, 4); // "10:00 PM - 1:00 AM"
                    String[] times = timeRange.split(" - ");
                    java.util.Date startTime = new SimpleDateFormat("hh:mm a").parse(times[0]);
                    java.util.Date endTime = new SimpleDateFormat("hh:mm a").parse(times[1]);

                    jSpinnerTime.setValue(startTime);
                    jSpinnerTime1.setValue(endTime);

                    reasontxtbox.setText((String) tableModel.getValueAt(row, 5));
                } catch (Exception ex) {
                    JOptionPane.showMessageDialog(null, "Error loading appointment data: " + ex.getMessage());
                }
            }
        });
    }

    private void addAppointment() {
        String petName = (String) petComboBox.getSelectedItem();
        if (petName == null) return;

        Integer petId = petNameToId.get(petName);
        if (petId == null) return;

        java.util.Date date = jDateChooser.getDate();
        java.util.Date startTime = (java.util.Date) jSpinnerTime.getValue();
        java.util.Date endTime = (java.util.Date) jSpinnerTime1.getValue();
        String reason = reasontxtbox.getText().trim();

        if (date == null || reason.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Please fill all fields");
            return;
        }

        String apptDate = new SimpleDateFormat("yyyy-MM-dd").format(date);
        String timeRange = new SimpleDateFormat("hh:mm a").format(startTime)
                + " - " + new SimpleDateFormat("hh:mm a").format(endTime);

        try (Connection con = myfurfamily_db.DatabaseConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(
                     "INSERT INTO tbl_appointments (pet_id, appt_date, appt_time, reason) VALUES (?, ?, ?, ?)")) {

            ps.setInt(1, petId);
            ps.setString(2, apptDate);
            ps.setString(3, timeRange);
            ps.setString(4, reason);
            ps.executeUpdate();

            JOptionPane.showMessageDialog(this, "Appointment added!");
            loadAppointments();
            clearFields();

        } catch (SQLException e) {
            JOptionPane.showMessageDialog(this, "Error adding appointment: " + e.getMessage());
        }
    }

    private void updateAppointment() {
        int row = tbl_appointments.getSelectedRow();
        if (row < 0) {
            JOptionPane.showMessageDialog(this, "Please select a record to update.");
            return;
        }

        int apptId = (int) tableModel.getValueAt(row, 0);

        String petName = (String) petComboBox.getSelectedItem();
        Integer petId = petNameToId.get(petName);

        java.util.Date date = jDateChooser.getDate();
        java.util.Date startTime = (java.util.Date) jSpinnerTime.getValue();
        java.util.Date endTime = (java.util.Date) jSpinnerTime1.getValue();
        String reason = reasontxtbox.getText().trim();

        if (date == null || reason.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Please fill all fields");
            return;
        }

        String apptDate = new SimpleDateFormat("yyyy-MM-dd").format(date);
        String timeRange = new SimpleDateFormat("hh:mm a").format(startTime)
                + " - " + new SimpleDateFormat("hh:mm a").format(endTime);

        try (Connection con = myfurfamily_db.DatabaseConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(
                     "UPDATE tbl_appointments SET pet_id=?, appt_date=?, appt_time=?, reason=? WHERE appt_id=?")) {

            ps.setInt(1, petId);
            ps.setString(2, apptDate);
            ps.setString(3, timeRange);
            ps.setString(4, reason);
            ps.setInt(5, apptId);
            ps.executeUpdate();

            JOptionPane.showMessageDialog(this, "Appointment updated!");
            loadAppointments();
            clearFields();

        } catch (SQLException e) {
            JOptionPane.showMessageDialog(this, "Error updating appointment: " + e.getMessage());
        }
    }

    private void deleteAppointment() {
        int row = tbl_appointments.getSelectedRow();
        if (row < 0) {
            JOptionPane.showMessageDialog(this, "Please select a record to delete.");
            return;
        }

        int apptId = (int) tableModel.getValueAt(row, 0);

        int confirm = JOptionPane.showConfirmDialog(this,
                "Are you sure you want to delete this appointment?",
                "Confirm Delete",
                JOptionPane.YES_NO_OPTION);
        if (confirm != JOptionPane.YES_OPTION) return;

        try (Connection con = myfurfamily_db.DatabaseConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(
                     "DELETE FROM tbl_appointments WHERE appt_id=?")) {
            ps.setInt(1, apptId);
            ps.executeUpdate();
            JOptionPane.showMessageDialog(this, "Appointment deleted!");
            loadAppointments();
            clearFields();
        } catch (SQLException e) {
            JOptionPane.showMessageDialog(this, "Error deleting appointment: " + e.getMessage());
        }
    }
    // Event handlers for back and logout

   
    @SuppressWarnings("unchecked")
    // <editor-fold defaultstate="collapsed" desc="Generated Code">//GEN-BEGIN:initComponents
    private void initComponents() {
        java.awt.GridBagConstraints gridBagConstraints;

        AppointmentSched = new javax.swing.JPanel();
        jPanel2 = new javax.swing.JPanel();
        logout_btn = new javax.swing.JButton();
        back_btn = new javax.swing.JButton();
        AppointmentForm = new javax.swing.JPanel();
        new_appointment_txt = new javax.swing.JLabel();
        reasontxtbox = new javax.swing.JTextField();
        datetxt = new javax.swing.JLabel();
        timetxt = new javax.swing.JLabel();
        add_reason = new javax.swing.JButton();
        update_reason = new javax.swing.JButton();
        delete_reason = new javax.swing.JButton();
        petComboBox = new javax.swing.JComboBox<>();
        jDateChooser = new com.toedter.calendar.JDateChooser();
        jSpinnerTime = new javax.swing.JSpinner();
        jSpinnerTime1 = new javax.swing.JSpinner();
        timetxt1 = new javax.swing.JLabel();
        jScrollPane1 = new javax.swing.JScrollPane();
        tbl_appointments = new javax.swing.JTable();

        setDefaultCloseOperation(javax.swing.WindowConstants.EXIT_ON_CLOSE);

        jPanel2.setBackground(new java.awt.Color(153, 153, 153));
        jPanel2.setMaximumSize(new java.awt.Dimension(2147483647, 2147483647));
        jPanel2.setPreferredSize(new java.awt.Dimension(800, 500));
        jPanel2.setLayout(new java.awt.GridBagLayout());

        logout_btn.setFont(new java.awt.Font("SansSerif", 0, 14)); // NOI18N
        logout_btn.setText("LOGOUT");
        logout_btn.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                logout_btnActionPerformed(evt);
            }
        });
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 1;
        gridBagConstraints.anchor = java.awt.GridBagConstraints.NORTHWEST;
        gridBagConstraints.insets = new java.awt.Insets(12, 15, 0, 0);
        jPanel2.add(logout_btn, gridBagConstraints);

        back_btn.setFont(new java.awt.Font("SansSerif", 0, 14)); // NOI18N
        back_btn.setText("BACK");
        back_btn.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                back_btnActionPerformed(evt);
            }
        });
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 0;
        gridBagConstraints.ipadx = 17;
        gridBagConstraints.anchor = java.awt.GridBagConstraints.NORTHWEST;
        gridBagConstraints.insets = new java.awt.Insets(25, 15, 0, 0);
        jPanel2.add(back_btn, gridBagConstraints);

        new_appointment_txt.setFont(new java.awt.Font("SansSerif", 0, 14)); // NOI18N
        new_appointment_txt.setText("New Appointment:");

        reasontxtbox.setFont(new java.awt.Font("SansSerif", 0, 14)); // NOI18N

        datetxt.setFont(new java.awt.Font("SansSerif", 0, 14)); // NOI18N
        datetxt.setText("Date:");

        timetxt.setFont(new java.awt.Font("SansSerif", 0, 14)); // NOI18N
        timetxt.setText("Start Time:");

        add_reason.setFont(new java.awt.Font("SansSerif", 0, 14)); // NOI18N
        add_reason.setText("ADD");

        update_reason.setFont(new java.awt.Font("SansSerif", 0, 14)); // NOI18N
        update_reason.setText("UPDATE");

        delete_reason.setFont(new java.awt.Font("SansSerif", 0, 14)); // NOI18N
        delete_reason.setText("DELETE");

        petComboBox.setFont(new java.awt.Font("SansSerif", 0, 14)); // NOI18N
        petComboBox.setModel(new javax.swing.DefaultComboBoxModel<>(new String[] { "Item 1", "Item 2", "Item 3", "Item 4" }));

        timetxt1.setFont(new java.awt.Font("SansSerif", 0, 14)); // NOI18N
        timetxt1.setText("End Time:");

        javax.swing.GroupLayout AppointmentFormLayout = new javax.swing.GroupLayout(AppointmentForm);
        AppointmentForm.setLayout(AppointmentFormLayout);
        AppointmentFormLayout.setHorizontalGroup(
            AppointmentFormLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(AppointmentFormLayout.createSequentialGroup()
                .addGap(27, 27, 27)
                .addGroup(AppointmentFormLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addGroup(AppointmentFormLayout.createSequentialGroup()
                        .addGroup(AppointmentFormLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                            .addGroup(AppointmentFormLayout.createSequentialGroup()
                                .addComponent(add_reason, javax.swing.GroupLayout.PREFERRED_SIZE, 79, javax.swing.GroupLayout.PREFERRED_SIZE)
                                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
                                .addComponent(update_reason, javax.swing.GroupLayout.PREFERRED_SIZE, 91, javax.swing.GroupLayout.PREFERRED_SIZE)
                                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
                                .addComponent(delete_reason, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE))
                            .addComponent(reasontxtbox)
                            .addComponent(petComboBox, 0, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                            .addGroup(AppointmentFormLayout.createSequentialGroup()
                                .addGroup(AppointmentFormLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                                    .addComponent(new_appointment_txt)
                                    .addComponent(datetxt))
                                .addGap(0, 0, Short.MAX_VALUE))
                            .addComponent(jDateChooser, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE))
                        .addGap(27, 27, 27))
                    .addGroup(AppointmentFormLayout.createSequentialGroup()
                        .addGroup(AppointmentFormLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                            .addComponent(jSpinnerTime, javax.swing.GroupLayout.PREFERRED_SIZE, 131, javax.swing.GroupLayout.PREFERRED_SIZE)
                            .addComponent(timetxt))
                        .addGap(18, 18, 18)
                        .addGroup(AppointmentFormLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                            .addComponent(timetxt1)
                            .addComponent(jSpinnerTime1, javax.swing.GroupLayout.PREFERRED_SIZE, 131, javax.swing.GroupLayout.PREFERRED_SIZE))
                        .addContainerGap(javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE))))
        );
        AppointmentFormLayout.setVerticalGroup(
            AppointmentFormLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(AppointmentFormLayout.createSequentialGroup()
                .addGap(39, 39, 39)
                .addComponent(petComboBox, javax.swing.GroupLayout.PREFERRED_SIZE, 31, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
                .addComponent(new_appointment_txt)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(reasontxtbox, javax.swing.GroupLayout.PREFERRED_SIZE, 72, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(datetxt)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(jDateChooser, javax.swing.GroupLayout.PREFERRED_SIZE, 30, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
                .addGroup(AppointmentFormLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(timetxt)
                    .addComponent(timetxt1))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addGroup(AppointmentFormLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(jSpinnerTime, javax.swing.GroupLayout.PREFERRED_SIZE, 30, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(jSpinnerTime1, javax.swing.GroupLayout.PREFERRED_SIZE, 30, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addGap(66, 66, 66)
                .addGroup(AppointmentFormLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(add_reason, javax.swing.GroupLayout.PREFERRED_SIZE, 31, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(update_reason, javax.swing.GroupLayout.PREFERRED_SIZE, 31, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(delete_reason, javax.swing.GroupLayout.PREFERRED_SIZE, 31, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addContainerGap(59, Short.MAX_VALUE))
        );

        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 1;
        gridBagConstraints.gridy = 0;
        gridBagConstraints.gridheight = 3;
        gridBagConstraints.ipady = 53;
        gridBagConstraints.anchor = java.awt.GridBagConstraints.NORTHWEST;
        gridBagConstraints.insets = new java.awt.Insets(25, 22, 50, 0);
        jPanel2.add(AppointmentForm, gridBagConstraints);

        tbl_appointments.setBackground(java.awt.SystemColor.controlShadow);
        tbl_appointments.setFont(new java.awt.Font("SansSerif", 0, 14)); // NOI18N
        tbl_appointments.setModel(new javax.swing.table.DefaultTableModel(
            new Object [][] {
                {null, null, null, null},
                {null, null, null, null},
                {null, null, null, null},
                {null, null, null, null},
                {null, null, null, null},
                {null, null, null, null},
                {null, null, null, null},
                {null, null, null, null},
                {null, null, null, null},
                {null, null, null, null},
                {null, null, null, null},
                {null, null, null, null},
                {null, null, null, null},
                {null, null, null, null},
                {null, null, null, null},
                {null, null, null, null},
                {null, null, null, null},
                {null, null, null, null},
                {null, null, null, null},
                {null, null, null, null}
            },
            new String [] {
                "pet_id", "reason", "date", "time"
            }
        ) {
            Class[] types = new Class [] {
                java.lang.Integer.class, java.lang.String.class, java.lang.String.class, java.lang.String.class
            };

            public Class getColumnClass(int columnIndex) {
                return types [columnIndex];
            }
        });
        jScrollPane1.setViewportView(tbl_appointments);

        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 2;
        gridBagConstraints.gridy = 0;
        gridBagConstraints.gridheight = 3;
        gridBagConstraints.fill = java.awt.GridBagConstraints.BOTH;
        gridBagConstraints.ipadx = 512;
        gridBagConstraints.ipady = 407;
        gridBagConstraints.anchor = java.awt.GridBagConstraints.NORTHWEST;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.weighty = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(25, 18, 50, 23);
        jPanel2.add(jScrollPane1, gridBagConstraints);

        javax.swing.GroupLayout AppointmentSchedLayout = new javax.swing.GroupLayout(AppointmentSched);
        AppointmentSched.setLayout(AppointmentSchedLayout);
        AppointmentSchedLayout.setHorizontalGroup(
            AppointmentSchedLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGap(0, 1027, Short.MAX_VALUE)
            .addGroup(AppointmentSchedLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                .addComponent(jPanel2, javax.swing.GroupLayout.Alignment.TRAILING, javax.swing.GroupLayout.DEFAULT_SIZE, 1027, Short.MAX_VALUE))
        );
        AppointmentSchedLayout.setVerticalGroup(
            AppointmentSchedLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGap(0, 569, Short.MAX_VALUE)
            .addGroup(AppointmentSchedLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                .addComponent(jPanel2, javax.swing.GroupLayout.Alignment.TRAILING, javax.swing.GroupLayout.DEFAULT_SIZE, 569, Short.MAX_VALUE))
        );

        getContentPane().add(AppointmentSched, java.awt.BorderLayout.CENTER);

        pack();
    }// </editor-fold>//GEN-END:initComponents

    private void back_btnActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_back_btnActionPerformed
    new Dashboard().setVisible(true); // replace DashboardForm with your actual dashboard class
    this.dispose();        // TODO add your handling code here:
    }//GEN-LAST:event_back_btnActionPerformed

    private void logout_btnActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_logout_btnActionPerformed
    int choice = javax.swing.JOptionPane.showConfirmDialog(
            this,
            "Are you sure you want to logout?",
            "Logout",
            javax.swing.JOptionPane.YES_NO_OPTION
    );

    if (choice == javax.swing.JOptionPane.YES_OPTION) {
        // Open LoginForm again
        new Authentication.LoginForm().setVisible(true);

        // Close the Dashboard
        this.dispose();
    }   // TODO add your handling code here:
            // TODO add your handling code here:
    }//GEN-LAST:event_logout_btnActionPerformed

    /**
     * @param args the command line arguments
     */
    public static void main(String args[]) {
          java.awt.EventQueue.invokeLater(() -> new AppointmentSched().setVisible(true));
    }


    // Variables declaration - do not modify//GEN-BEGIN:variables
    private javax.swing.JPanel AppointmentForm;
    private javax.swing.JPanel AppointmentSched;
    private javax.swing.JButton add_reason;
    private javax.swing.JButton back_btn;
    private javax.swing.JLabel datetxt;
    private javax.swing.JButton delete_reason;
    private com.toedter.calendar.JDateChooser jDateChooser;
    private javax.swing.JPanel jPanel2;
    private javax.swing.JScrollPane jScrollPane1;
    private javax.swing.JSpinner jSpinnerTime;
    private javax.swing.JSpinner jSpinnerTime1;
    private javax.swing.JButton logout_btn;
    private javax.swing.JLabel new_appointment_txt;
    private javax.swing.JComboBox<String> petComboBox;
    private javax.swing.JTextField reasontxtbox;
    private javax.swing.JTable tbl_appointments;
    private javax.swing.JLabel timetxt;
    private javax.swing.JLabel timetxt1;
    private javax.swing.JButton update_reason;
    // End of variables declaration//GEN-END:variables
}
