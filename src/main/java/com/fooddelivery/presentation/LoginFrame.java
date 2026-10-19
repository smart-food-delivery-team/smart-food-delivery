package com.fooddelivery.presentation;

import java.awt.BorderLayout;
import java.awt.GridLayout;
import java.util.Arrays;

import javax.swing.*;

import com.fooddelivery.domain.User;
import com.fooddelivery.domain.UserRole;
import com.fooddelivery.persistence.UserRepository;
import com.fooddelivery.service.AuthService;

public class LoginFrame extends JFrame {
	private static final long serialVersionUID = 1L;
    private final AuthService authService;

    private final JTextField usernameField = new JTextField();
    private final JPasswordField passwordField = new JPasswordField();

    public LoginFrame(AuthService authService) {
        this.authService = authService;

        setTitle("Smart Food Delivery - Login");
        setSize(400, 230);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);

        JPanel form = new JPanel(new GridLayout(3, 2, 10, 15));
        form.setBorder(
                BorderFactory.createEmptyBorder(25, 25, 25, 25));

        form.add(new JLabel("Username:"));
        form.add(usernameField);

        form.add(new JLabel("Password:"));
        form.add(passwordField);

        JButton loginButton = new JButton("Login");
        form.add(new JLabel());
        form.add(loginButton);

        add(form, BorderLayout.CENTER);

        loginButton.addActionListener(event -> login());
        getRootPane().setDefaultButton(loginButton);
    }

    private void login() {
        char[] password = passwordField.getPassword();

        try {
            User user = authService.login(
                    usernameField.getText(),
                    new String(password));

            HomeFrame homeFrame = new HomeFrame(user, () -> {
                usernameField.setText("");
                setVisible(true);
            });

            setVisible(false);
            homeFrame.setVisible(true);

        } catch (IllegalArgumentException error) {
            JOptionPane.showMessageDialog(
                    this,
                    error.getMessage(),
                    "Login Failed",
                    JOptionPane.ERROR_MESSAGE);
        } finally {
            Arrays.fill(password, '\0');
            passwordField.setText("");
        }
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            UserRepository repository = new UserRepository();

            repository.add(new User(
                    "customer1",
                    "customer123",
                    UserRole.CUSTOMER));

            repository.add(new User(
                    "manager1",
                    "manager123",
                    UserRole.MANAGER));

            AuthService authService = new AuthService(repository);

            LoginFrame frame = new LoginFrame(authService);
            frame.setVisible(true);
        });
    }
}