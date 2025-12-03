
package Dashboard;

import java.awt.event.*;
import java.sql.*;
import java.util.regex.Pattern;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;

/**
 *
 * @author Acer
 */
public class Contacts extends javax.swing.JFrame {

    private static final java.util.logging.Logger logger = java.util.logging.Logger.getLogger(Contacts.class.getName());

    // Table model
    private DefaultTableModel tableModel;

    // Pet name <-> id maps (like your Medications.java)
    private final java.util.Map<String, Integer> petNameToId = new java.util.HashMap<>();
    private final java.util.Map<Integer, String> petIdToName = new java.util.HashMap<>();

    public Contacts() {
        initComponents();
        this.setLocationRelativeTo(null);

        initTable();
        loadPets();
        loadContacts();
        addTableListener();
        attachButtonListeners();
    }

    // Initialize table model and hide contact_id & pet_id columns
    private void initTable() {
        tableModel = new DefaultTableModel(
                new String[]{"contact_id", "pet_id", "pet_name", "contact_type", "name", "phone", "email", "address", "notes"}, 0
        ) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };

        tbl_contacts.setModel(tableModel);

        // hide contact_id (col 0) and pet_id (col 1)
        if (tbl_contacts.getColumnModel().getColumnCount() >= 2) {
            tbl_contacts.getColumnModel().getColumn(0).setMinWidth(0);
            tbl_contacts.getColumnModel().getColumn(0).setMaxWidth(0);
            tbl_contacts.getColumnModel().getColumn(1).setMinWidth(0);
            tbl_contacts.getColumnModel().getColumn(1).setMaxWidth(0);
        }
    }

    // Load pets into jComboBox1
    private void loadPets() {
        jComboBox1.removeAllItems();
        petNameToId.clear();
        petIdToName.clear();

        try (Connection con = myfurfamily_db.DatabaseConnection.getConnection();
             Statement stmt = con.createStatement();
             ResultSet rs = stmt.executeQuery("SELECT pet_id, pet_name FROM tbl_pets")) {

            while (rs.next()) {
                int id = rs.getInt("pet_id");
                String name = rs.getString("pet_name");
                jComboBox1.addItem(name);
                petNameToId.put(name, id);
                petIdToName.put(id, name);
            }
        } catch (SQLException e) {
            JOptionPane.showMessageDialog(this, "Error loading pets: " + e.getMessage());
        }
    }

    // Load contacts from tbl_contacts
    private void loadContacts() {
        tableModel.setRowCount(0);

        String sql = "SELECT c.contact_id, c.pet_id, p.pet_name, c.contact_type, c.name, c.phone, c.email, c.address, c.notes " +
                     "FROM tbl_contacts c " +
                     "LEFT JOIN tbl_pets p ON c.pet_id = p.pet_id";

        try (Connection con = myfurfamily_db.DatabaseConnection.getConnection();
             Statement stmt = con.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {

            while (rs.next()) {
                tableModel.addRow(new Object[]{
                        rs.getInt("contact_id"),
                        rs.getInt("pet_id"),
                        rs.getString("pet_name"),
                        rs.getString("contact_type"),
                        rs.getString("name"),
                        rs.getString("phone"),
                        rs.getString("email"),
                        rs.getString("address"),
                        rs.getString("notes")
                });
            }
        } catch (SQLException e) {
            JOptionPane.showMessageDialog(this, "Error loading contacts: " + e.getMessage());
        }
    }

    // Clear form fields
    private void clearFields() {
        contact_txtbox.setText("");
        name_txtbox.setText("");
        phone_txtbox.setText("");
        email_txtbox.setText("");
        address_txtbox.setText("");
        notes_txtbox.setText(""); // not persisted (see comment below)
        if (jComboBox1.getItemCount() > 0) jComboBox1.setSelectedIndex(0);
    }

    // Table click listener: populate form fields
    private void addTableListener() {
        tbl_contacts.addMouseListener(new java.awt.event.MouseAdapter() {
            public void mouseClicked(java.awt.event.MouseEvent evt) {
                int row = tbl_contacts.getSelectedRow();
                if (row < 0) return;

                // contact_id at model col 0, pet_id at model col 1
                // visible fields start at model col 2
                Integer petId = (Integer) tableModel.getValueAt(row, 1);
                String petName = (String) tableModel.getValueAt(row, 2);
                String contactType = (String) tableModel.getValueAt(row, 3);
                String name = (String) tableModel.getValueAt(row, 4);
                String phone = (String) tableModel.getValueAt(row, 5);
                String email = (String) tableModel.getValueAt(row, 6);
                String address = (String) tableModel.getValueAt(row, 7);
                String notes = (String) tableModel.getValueAt(row, 8);

                if (petName != null) jComboBox1.setSelectedItem(petName);
                contact_txtbox.setText(contactType);
                name_txtbox.setText(name);
                phone_txtbox.setText(phone);
                email_txtbox.setText(email);
                address_txtbox.setText(address);
                notes_txtbox.setText(notes);

               
            }
        });
    }

    // Attach action listeners to the buttons and some components
    private void attachButtonListeners() {
        add_pet.addActionListener(this::add_petActionPerformed);
        update_pet.addActionListener(this::update_petActionPerformed);
        delete_pet.addActionListener(this::delete_petActionPerformed);

        back_btn.addActionListener(evt -> {
            new Dashboard().setVisible(true); // replace Dashboard class if different
            this.dispose();
        });

        logout_btn.addActionListener(evt -> {
            int choice = JOptionPane.showConfirmDialog(this, "Are you sure you want to logout?", "Logout", JOptionPane.YES_NO_OPTION);
            if (choice == JOptionPane.YES_OPTION) {
                new Authentication.LoginForm().setVisible(true);
                this.dispose();
            }
        });

        // keep existing phone action (if any)
        phone_txtbox.addActionListener(this::phone_txtboxActionPerformed);
    }

    // Utility validation helpers
    private boolean isNumeric(String value) {
        if (value == null || value.isEmpty()) return false;
        try {
            Long.parseLong(value); // phone may be long
            return true;
        } catch (NumberFormatException e) {
            return false;
        }
    }

    private boolean isValidEmail(String email) {
        if (email == null || email.isEmpty()) return true; // allow empty email
        String emailRegex = "^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+$";
        return Pattern.matches(emailRegex, email);
    }

    // Add contact
    private void add_petActionPerformed(ActionEvent evt) {
        String selectedPetName = (String) jComboBox1.getSelectedItem();
        if (selectedPetName == null || selectedPetName.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Please select a pet.");
            return;
        }
        Integer petId = petNameToId.get(selectedPetName);
        String contactType = contact_txtbox.getText().trim();
        String name = name_txtbox.getText().trim();
        String phone = phone_txtbox.getText().trim();
        String email = email_txtbox.getText().trim();
        String address = address_txtbox.getText().trim();
        String notes = notes_txtbox.getText().trim();

        if (name.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Name cannot be empty.");
            return;
        }

        if (!phone.isEmpty() && !isNumeric(phone)) {
            JOptionPane.showMessageDialog(this, "Phone must be numeric.");
            return;
        }

        if (!isValidEmail(email)) {
            JOptionPane.showMessageDialog(this, "Invalid email format.");
            return;
        }

        String insertSql = "INSERT INTO tbl_contacts (pet_id, contact_type, name, phone, email, address, notes) VALUES (?, ?, ?, ?, ?, ?, ?)";

        try (Connection con = myfurfamily_db.DatabaseConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(insertSql)) {

            ps.setInt(1, petId);
            ps.setString(2, contactType.isEmpty() ? null : contactType);
            ps.setString(3, name);
            ps.setString(4, phone.isEmpty() ? null : phone);
            ps.setString(5, email.isEmpty() ? null : email);
            ps.setString(6, address.isEmpty() ? null : address);
            ps.setString(7, notes.isEmpty() ? null : notes);

            ps.executeUpdate();
            JOptionPane.showMessageDialog(this, "Contact added!");

            loadContacts();
            clearFields();
        } catch (SQLException e) {
            e.printStackTrace();
            JOptionPane.showMessageDialog(this, "Error adding contact: " + e.getMessage());
        }
    }

    // Update contact (uses contact_id from selected row)
    private void update_petActionPerformed(ActionEvent evt) {
        int row = tbl_contacts.getSelectedRow();
        if (row < 0) {
            JOptionPane.showMessageDialog(this, "Please select a record to update.");
            return;
        }

        Integer contactId = (Integer) tableModel.getValueAt(row, 0);
        if (contactId == null) {
            JOptionPane.showMessageDialog(this, "Selected record has no contact id.");
            return;
        }

        String selectedPetName = (String) jComboBox1.getSelectedItem();
        if (selectedPetName == null || selectedPetName.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Please select a pet.");
            return;
        }
        Integer petId = petNameToId.get(selectedPetName);
        String contactType = contact_txtbox.getText().trim();
        String name = name_txtbox.getText().trim();
        String phone = phone_txtbox.getText().trim();
        String email = email_txtbox.getText().trim();
        String address = address_txtbox.getText().trim();
        String notes = notes_txtbox.getText().trim();

        if (name.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Name cannot be empty.");
            return;
        }

        if (!phone.isEmpty() && !isNumeric(phone)) {
            JOptionPane.showMessageDialog(this, "Phone must be numeric.");
            return;
        }

        if (!isValidEmail(email)) {
            JOptionPane.showMessageDialog(this, "Invalid email format.");
            return;
        }

        String updateSql = "UPDATE tbl_contacts SET pet_id=?, contact_type=?, name=?, phone=?, email=?, address=?, notes=? WHERE contact_id=?";

        try (Connection con = myfurfamily_db.DatabaseConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(updateSql)) {

            ps.setInt(1, petId);
            ps.setString(2, contactType.isEmpty() ? null : contactType);
            ps.setString(3, name);
            ps.setString(4, phone.isEmpty() ? null : phone);
            ps.setString(5, email.isEmpty() ? null : email);
            ps.setString(6, address.isEmpty() ? null : address);
            ps.setString(7, notes.isEmpty() ? null : notes);

            ps.setInt(7, contactId);

            ps.executeUpdate();
            JOptionPane.showMessageDialog(this, "Contact updated!");

            loadContacts();
            clearFields();
        } catch (SQLException e) {
            e.printStackTrace();
            JOptionPane.showMessageDialog(this, "Error updating contact: " + e.getMessage());
        }
    }

    // Delete contact (by contact_id)
    private void delete_petActionPerformed(ActionEvent evt) {
        int row = tbl_contacts.getSelectedRow();
        if (row < 0) {
            JOptionPane.showMessageDialog(this, "Please select a record to delete.");
            return;
        }

        Integer contactId = (Integer) tableModel.getValueAt(row, 0);
        String contactName = (String) tableModel.getValueAt(row, 4);

        int confirm = JOptionPane.showConfirmDialog(this, "Are you sure you want to delete contact \"" + contactName + "\"?", "Confirm Delete", JOptionPane.YES_NO_OPTION);
        if (confirm != JOptionPane.YES_OPTION) return;

        String deleteSql = "DELETE FROM tbl_contacts WHERE contact_id = ?";

        try (Connection con = myfurfamily_db.DatabaseConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(deleteSql)) {

            ps.setInt(1, contactId);
            ps.executeUpdate();
            JOptionPane.showMessageDialog(this, "Contact deleted!");

            loadContacts();
            clearFields();
        } catch (SQLException e) {
            e.printStackTrace();
            JOptionPane.showMessageDialog(this, "Error deleting contact: " + e.getMessage());
        }
    }
    /**
     * This method is called from within the constructor to initialize the form.
     * WARNING: Do NOT modify this code. The content of this method is always
     * regenerated by the Form Editor.
     */
    // The GUI builder generated code is preserved from your original file.
    // Since you already pasted your original generated initComponents() in the project,
    // you can remove or keep this method depending on whether you want to use
    // the GUI builder's version. For safety we will call the original generated code.
    //
    // If you've already got the generated initComponents in your file (the long block
    // you included earlier), keep that and remove this method. If not, then you'll
    // need to paste the generated GUI code here. For safety, this placeholder will
    // simply call the existing generated method (which is already present in your file).
    //
    // NOTE: If you paste this whole class into a new file, ensure the GUI builder generated
    // components (variable declarations) are present (they are at the bottom of your original file).
    // optional: move focus or validate
    /**
     * This method is called from within the constructor to initialize the form.
     * WARNING: Do NOT modify this code. The content of this method is always
     * regenerated by the Form Editor.
     */
    @SuppressWarnings("unchecked")
    // <editor-fold defaultstate="collapsed" desc="Generated Code">//GEN-BEGIN:initComponents
    private void initComponents() {
        java.awt.GridBagConstraints gridBagConstraints;

        Contacts = new javax.swing.JPanel();
        jPanel2 = new javax.swing.JPanel();
        logout_btn = new javax.swing.JButton();
        back_btn = new javax.swing.JButton();
        jScrollPane1 = new javax.swing.JScrollPane();
        tbl_contacts = new javax.swing.JTable();
        ContactsForm = new javax.swing.JPanel();
        name_txt = new javax.swing.JLabel();
        name_txtbox = new javax.swing.JTextField();
        phone_txt = new javax.swing.JLabel();
        phone_txtbox = new javax.swing.JTextField();
        address_txt = new javax.swing.JLabel();
        add_pet = new javax.swing.JButton();
        update_pet = new javax.swing.JButton();
        delete_pet = new javax.swing.JButton();
        contact_txt = new javax.swing.JLabel();
        contact_txtbox = new javax.swing.JTextField();
        email_txtbox = new javax.swing.JTextField();
        email_txt = new javax.swing.JLabel();
        address_txtbox = new javax.swing.JTextField();
        notes_txtbox = new javax.swing.JTextField();
        notes_txt = new javax.swing.JLabel();
        jComboBox1 = new javax.swing.JComboBox<>();
        jLabel1 = new javax.swing.JLabel();

        setDefaultCloseOperation(javax.swing.WindowConstants.EXIT_ON_CLOSE);
        setBackground(new java.awt.Color(153, 153, 153));

        Contacts.setBackground(new java.awt.Color(153, 153, 153));
        Contacts.setLayout(new java.awt.BorderLayout());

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
        gridBagConstraints.insets = new java.awt.Insets(12, 18, 0, 0);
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
        gridBagConstraints.insets = new java.awt.Insets(25, 18, 0, 0);
        jPanel2.add(back_btn, gridBagConstraints);

        tbl_contacts.setBackground(java.awt.SystemColor.controlShadow);
        tbl_contacts.setFont(new java.awt.Font("SansSerif", 0, 14)); // NOI18N
        tbl_contacts.setModel(new javax.swing.table.DefaultTableModel(
            new Object [][] {
                {null, null, null, null, null, null, null},
                {null, null, null, null, null, null, null},
                {null, null, null, null, null, null, null},
                {null, null, null, null, null, null, null},
                {null, null, null, null, null, null, null},
                {null, null, null, null, null, null, null},
                {null, null, null, null, null, null, null},
                {null, null, null, null, null, null, null},
                {null, null, null, null, null, null, null},
                {null, null, null, null, null, null, null},
                {null, null, null, null, null, null, null},
                {null, null, null, null, null, null, null},
                {null, null, null, null, null, null, null},
                {null, null, null, null, null, null, null},
                {null, null, null, null, null, null, null},
                {null, null, null, null, null, null, null},
                {null, null, null, null, null, null, null},
                {null, null, null, null, null, null, null},
                {null, null, null, null, null, null, null},
                {null, null, null, null, null, null, null},
                {null, null, null, null, null, null, null}
            },
            new String [] {
                "pet_id", "contact_type", "name", "phone", "email", "address", "notes"
            }
        ) {
            Class[] types = new Class [] {
                java.lang.Integer.class, java.lang.String.class, java.lang.String.class, java.lang.Integer.class, java.lang.String.class, java.lang.String.class, java.lang.String.class
            };

            public Class getColumnClass(int columnIndex) {
                return types [columnIndex];
            }
        });
        jScrollPane1.setViewportView(tbl_contacts);

        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 2;
        gridBagConstraints.gridy = 0;
        gridBagConstraints.gridheight = 3;
        gridBagConstraints.fill = java.awt.GridBagConstraints.BOTH;
        gridBagConstraints.ipadx = 456;
        gridBagConstraints.ipady = 466;
        gridBagConstraints.anchor = java.awt.GridBagConstraints.NORTHWEST;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.weighty = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(25, 18, 19, 18);
        jPanel2.add(jScrollPane1, gridBagConstraints);

        name_txt.setFont(new java.awt.Font("SansSerif", 0, 14)); // NOI18N
        name_txt.setText("Name:");

        name_txtbox.setFont(new java.awt.Font("SansSerif", 0, 14)); // NOI18N

        phone_txt.setFont(new java.awt.Font("SansSerif", 0, 14)); // NOI18N
        phone_txt.setText("Phone:");

        phone_txtbox.setFont(new java.awt.Font("SansSerif", 0, 14)); // NOI18N
        phone_txtbox.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                phone_txtboxActionPerformed(evt);
            }
        });

        address_txt.setFont(new java.awt.Font("SansSerif", 0, 14)); // NOI18N
        address_txt.setText("Address:");

        add_pet.setFont(new java.awt.Font("SansSerif", 0, 14)); // NOI18N
        add_pet.setText("ADD");

        update_pet.setFont(new java.awt.Font("SansSerif", 0, 14)); // NOI18N
        update_pet.setText("UPDATE");

        delete_pet.setFont(new java.awt.Font("SansSerif", 0, 14)); // NOI18N
        delete_pet.setText("DELETE");

        contact_txt.setFont(new java.awt.Font("SansSerif", 0, 14)); // NOI18N
        contact_txt.setText("Contact Type:");

        contact_txtbox.setFont(new java.awt.Font("SansSerif", 0, 14)); // NOI18N

        email_txtbox.setFont(new java.awt.Font("SansSerif", 0, 14)); // NOI18N

        email_txt.setFont(new java.awt.Font("SansSerif", 0, 14)); // NOI18N
        email_txt.setText("Email:");

        address_txtbox.setFont(new java.awt.Font("SansSerif", 0, 14)); // NOI18N

        notes_txtbox.setFont(new java.awt.Font("SansSerif", 0, 14)); // NOI18N

        notes_txt.setFont(new java.awt.Font("SansSerif", 0, 14)); // NOI18N
        notes_txt.setText("Notes:");

        jComboBox1.setFont(new java.awt.Font("SansSerif", 0, 14)); // NOI18N
        jComboBox1.setModel(new javax.swing.DefaultComboBoxModel<>(new String[] { "Item 1", "Item 2", "Item 3", "Item 4" }));

        jLabel1.setFont(new java.awt.Font("SansSerif", 0, 14)); // NOI18N
        jLabel1.setText("Pet's Name:");

        javax.swing.GroupLayout ContactsFormLayout = new javax.swing.GroupLayout(ContactsForm);
        ContactsForm.setLayout(ContactsFormLayout);
        ContactsFormLayout.setHorizontalGroup(
            ContactsFormLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(ContactsFormLayout.createSequentialGroup()
                .addGap(22, 22, 22)
                .addGroup(ContactsFormLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.TRAILING, false)
                    .addComponent(address_txt, javax.swing.GroupLayout.Alignment.LEADING)
                    .addGroup(ContactsFormLayout.createSequentialGroup()
                        .addComponent(add_pet, javax.swing.GroupLayout.PREFERRED_SIZE, 91, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addGap(18, 18, 18)
                        .addComponent(update_pet, javax.swing.GroupLayout.PREFERRED_SIZE, 91, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addGap(12, 12, 12)
                        .addComponent(delete_pet, javax.swing.GroupLayout.PREFERRED_SIZE, 101, javax.swing.GroupLayout.PREFERRED_SIZE))
                    .addGroup(javax.swing.GroupLayout.Alignment.LEADING, ContactsFormLayout.createSequentialGroup()
                        .addGroup(ContactsFormLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING, false)
                            .addGroup(ContactsFormLayout.createSequentialGroup()
                                .addComponent(phone_txt)
                                .addGap(122, 122, 122))
                            .addGroup(ContactsFormLayout.createSequentialGroup()
                                .addComponent(phone_txtbox)
                                .addGap(21, 21, 21)))
                        .addGroup(ContactsFormLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                            .addComponent(email_txt, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                            .addComponent(email_txtbox)))
                    .addComponent(notes_txt, javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(notes_txtbox, javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(address_txtbox, javax.swing.GroupLayout.Alignment.LEADING)
                    .addGroup(ContactsFormLayout.createSequentialGroup()
                        .addGroup(ContactsFormLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                            .addComponent(name_txtbox, javax.swing.GroupLayout.PREFERRED_SIZE, 146, javax.swing.GroupLayout.PREFERRED_SIZE)
                            .addComponent(name_txt)
                            .addComponent(jLabel1))
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                        .addGroup(ContactsFormLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING, false)
                            .addComponent(jComboBox1, 0, 146, Short.MAX_VALUE)
                            .addComponent(contact_txt)
                            .addComponent(contact_txtbox))))
                .addContainerGap(22, Short.MAX_VALUE))
        );
        ContactsFormLayout.setVerticalGroup(
            ContactsFormLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(ContactsFormLayout.createSequentialGroup()
                .addGap(39, 39, 39)
                .addGroup(ContactsFormLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(jLabel1)
                    .addComponent(jComboBox1, javax.swing.GroupLayout.PREFERRED_SIZE, 28, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addGap(17, 17, 17)
                .addGroup(ContactsFormLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(contact_txt)
                    .addComponent(name_txt))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addGroup(ContactsFormLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(name_txtbox, javax.swing.GroupLayout.PREFERRED_SIZE, 30, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(contact_txtbox, javax.swing.GroupLayout.PREFERRED_SIZE, 30, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
                .addGroup(ContactsFormLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(phone_txt)
                    .addComponent(email_txt))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addGroup(ContactsFormLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(phone_txtbox, javax.swing.GroupLayout.PREFERRED_SIZE, 30, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(email_txtbox, javax.swing.GroupLayout.PREFERRED_SIZE, 30, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(address_txt)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(address_txtbox, javax.swing.GroupLayout.PREFERRED_SIZE, 30, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
                .addComponent(notes_txt)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(notes_txtbox, javax.swing.GroupLayout.PREFERRED_SIZE, 47, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(42, 42, 42)
                .addGroup(ContactsFormLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(add_pet, javax.swing.GroupLayout.PREFERRED_SIZE, 31, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(update_pet, javax.swing.GroupLayout.PREFERRED_SIZE, 31, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(delete_pet, javax.swing.GroupLayout.PREFERRED_SIZE, 31, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addContainerGap(62, Short.MAX_VALUE))
        );

        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 1;
        gridBagConstraints.gridy = 0;
        gridBagConstraints.gridheight = 3;
        gridBagConstraints.ipadx = 16;
        gridBagConstraints.ipady = 56;
        gridBagConstraints.anchor = java.awt.GridBagConstraints.NORTHWEST;
        gridBagConstraints.insets = new java.awt.Insets(25, 18, 19, 0);
        jPanel2.add(ContactsForm, gridBagConstraints);

        Contacts.add(jPanel2, java.awt.BorderLayout.CENTER);

        getContentPane().add(Contacts, java.awt.BorderLayout.CENTER);

        pack();
    }// </editor-fold>//GEN-END:initComponents

    private void phone_txtboxActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_phone_txtboxActionPerformed
        
    }//GEN-LAST:event_phone_txtboxActionPerformed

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

        this.dispose();
    }   // TODO add your handling code here:
           // TODO add your handling code here:
    }//GEN-LAST:event_logout_btnActionPerformed

    /**
     * @param args the command line arguments
     */
    public static void main(String args[]) {
        /* Set the Nimbus look and feel */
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

        java.awt.EventQueue.invokeLater(() -> new Contacts().setVisible(true));
    }

    // Variables declaration - do not modify//GEN-BEGIN:variables
    private javax.swing.JPanel Contacts;
    private javax.swing.JPanel ContactsForm;
    private javax.swing.JButton add_pet;
    private javax.swing.JLabel address_txt;
    private javax.swing.JTextField address_txtbox;
    private javax.swing.JButton back_btn;
    private javax.swing.JLabel contact_txt;
    private javax.swing.JTextField contact_txtbox;
    private javax.swing.JButton delete_pet;
    private javax.swing.JLabel email_txt;
    private javax.swing.JTextField email_txtbox;
    private javax.swing.JComboBox<String> jComboBox1;
    private javax.swing.JLabel jLabel1;
    private javax.swing.JPanel jPanel2;
    private javax.swing.JScrollPane jScrollPane1;
    private javax.swing.JButton logout_btn;
    private javax.swing.JLabel name_txt;
    private javax.swing.JTextField name_txtbox;
    private javax.swing.JLabel notes_txt;
    private javax.swing.JTextField notes_txtbox;
    private javax.swing.JLabel phone_txt;
    private javax.swing.JTextField phone_txtbox;
    private javax.swing.JTable tbl_contacts;
    private javax.swing.JButton update_pet;
    // End of variables declaration//GEN-END:variables
}
