package com.fooddelivery.presentation;

import java.awt.BorderLayout;

import javax.swing.*;

import com.fooddelivery.domain.User;
import com.fooddelivery.domain.UserRole;

public class HomeFrame extends JFrame {

    private static final long serialVersionUID = 1L;

    public HomeFrame(User user, Runnable onLogout) {
        setTitle("Smart Food Delivery");
        setSize(500, 300);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);

        JPanel content = new JPanel(new BorderLayout(10, 20));
        content.setBorder(
                BorderFactory.createEmptyBorder(25, 25, 25, 25));

        JLabel welcomeLabel = new JLabel(
                "Welcome, " + user.getUsername(),
                SwingConstants.CENTER);

        content.add(welcomeLabel, BorderLayout.NORTH);

        String message;

        if (user.getRole() == UserRole.CUSTOMER) {
            message = "Customer Home - Restaurants and menus";
        } else {
            message = "Manager Home - Restaurant management";
        }

        JLabel pageLabel = new JLabel(
                message, SwingConstants.CENTER);

        content.add(pageLabel, BorderLayout.CENTER);

        JButton logoutButton = new JButton("Logout");

        logoutButton.addActionListener(event -> {
            dispose();
            onLogout.run();
        });

        JPanel buttons = new JPanel();
        buttons.add(logoutButton);

        content.add(buttons, BorderLayout.SOUTH);

        add(content);
    }
}