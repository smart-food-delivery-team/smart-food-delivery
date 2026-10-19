package com.fooddelivery.presentation;

import java.awt.BorderLayout;
import java.awt.GridLayout;
import java.util.List;
import javax.swing.*;

import com.fooddelivery.domain.MenuItem;
import com.fooddelivery.domain.Restaurant;
import com.fooddelivery.domain.User;
import com.fooddelivery.domain.UserRole;
import com.fooddelivery.service.RestaurantService;

public class HomeFrame extends JFrame {

    private static final long serialVersionUID = 1L;

    public HomeFrame(User user, RestaurantService restaurantService, Runnable onLogout) {
        setTitle("Smart Food Delivery");
        setSize(600, 400);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);

        JPanel mainPanel = new JPanel(new BorderLayout(10, 10));
        mainPanel.setBorder(BorderFactory.createEmptyBorder(15, 15, 15, 15));

        JLabel welcomeLabel = new JLabel(
                "Welcome, " + user.getUsername() + " (" + user.getRole() + ")",
                SwingConstants.CENTER);
        mainPanel.add(welcomeLabel, BorderLayout.NORTH);

        if (user.getRole() == UserRole.CUSTOMER) {
            // عرض المطاعم المفتوحة للزبون (US1.2)
            DefaultListModel<String> restaurantModel = new DefaultListModel<>();
            List<Restaurant> openRestaurants = restaurantService.getOpenRestaurants();
            for (Restaurant r : openRestaurants) {
                restaurantModel.addElement(r.getName() + " (ID: " + r.getId() + ")");
            }

            JList<String> restaurantList = new JList<>(restaurantModel);
            JScrollPane restScrollPane = new JScrollPane(restaurantList);
            restScrollPane.setBorder(BorderFactory.createTitledBorder("Open Restaurants"));

            // عرض المنيو الخاص بالمطعم المحدد (US1.3)
            DefaultListModel<String> menuModel = new DefaultListModel<>();
            JList<String> menuList = new JList<>(menuModel);
            JScrollPane menuScrollPane = new JScrollPane(menuList);
            menuScrollPane.setBorder(BorderFactory.createTitledBorder("Available Menu"));

            restaurantList.addListSelectionListener(e -> {
                if (!e.getValueIsAdjusting() && restaurantList.getSelectedIndex() != -1) {
                    menuModel.clear();
                    Restaurant selected = openRestaurants.get(restaurantList.getSelectedIndex());
                    List<MenuItem> items = restaurantService.getAvailableMenu(selected.getId());
                    for (MenuItem item : items) {
                        menuModel.addElement(item.getName() + " - $" + item.getPrice());
                    }
                }
            });

            JPanel contentPanel = new JPanel(new GridLayout(1, 2, 10, 10));
            contentPanel.add(restScrollPane);
            contentPanel.add(menuScrollPane);
            mainPanel.add(contentPanel, BorderLayout.CENTER);

        } else {
            JLabel managerLabel = new JLabel("Manager Dashboard - Restaurant Management", SwingConstants.CENTER);
            mainPanel.add(managerLabel, BorderLayout.CENTER);
        }

        JButton logoutButton = new JButton("Logout");
        logoutButton.addActionListener(event -> {
            dispose();
            onLogout.run();
        });

        JPanel southPanel = new JPanel();
        southPanel.add(logoutButton);
        mainPanel.add(southPanel, BorderLayout.SOUTH);

        add(mainPanel);
    }
}