package com.fooddelivery.presentation;

import java.awt.BorderLayout;
import java.awt.GridLayout;
import java.util.List;

import javax.swing.*;

import com.fooddelivery.domain.MenuItem;
import com.fooddelivery.domain.Restaurant;
import com.fooddelivery.domain.User;
import com.fooddelivery.domain.UserRole;
import com.fooddelivery.service.OrderService;
import com.fooddelivery.service.RestaurantService;

public class HomeFrame extends JFrame {

    private static final long serialVersionUID = 1L;

    public HomeFrame(
            User user,
            RestaurantService restaurantService,
            OrderService orderService,
            Runnable onLogout) {

        setTitle("Smart Food Delivery");
        setSize(650, 420);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);

        JPanel mainPanel = new JPanel(new BorderLayout(10, 10));
        mainPanel.setBorder(
                BorderFactory.createEmptyBorder(15, 15, 15, 15));

        JLabel welcomeLabel = new JLabel(
                "Welcome, " + user.getUsername()
                        + " (" + user.getRole() + ")",
                SwingConstants.CENTER);

        mainPanel.add(welcomeLabel, BorderLayout.NORTH);

        JPanel buttonsPanel = new JPanel();

        if (user.getRole() == UserRole.CUSTOMER) {
            List<Restaurant> restaurants =
                    restaurantService.getOpenRestaurants();

            DefaultListModel<String> restaurantModel =
                    new DefaultListModel<>();

            for (Restaurant restaurant : restaurants) {
                restaurantModel.addElement(restaurant.getName());
            }

            JList<String> restaurantList = new JList<>(restaurantModel);
            restaurantList.setSelectionMode(
                    ListSelectionModel.SINGLE_SELECTION);

            JScrollPane restaurantScroll =
                    new JScrollPane(restaurantList);

            restaurantScroll.setBorder(
                    BorderFactory.createTitledBorder("Open Restaurants"));

            DefaultListModel<String> menuModel =
                    new DefaultListModel<>();

            JList<String> menuList = new JList<>(menuModel);
            JScrollPane menuScroll = new JScrollPane(menuList);

            menuScroll.setBorder(
                    BorderFactory.createTitledBorder("Available Menu"));

            restaurantList.addListSelectionListener(event -> {
                if (event.getValueIsAdjusting()) {
                    return;
                }

                menuModel.clear();

                int index = restaurantList.getSelectedIndex();

                if (index == -1) {
                    return;
                }

                Restaurant selected = restaurants.get(index);

                for (MenuItem item :
                        restaurantService.getAvailableMenu(selected.getId())) {

                    menuModel.addElement(
                            item.getName() + " - " + item.getPrice());
                }
            });

            JPanel contentPanel = new JPanel(
                    new GridLayout(1, 2, 10, 10));

            contentPanel.add(restaurantScroll);
            contentPanel.add(menuScroll);

            mainPanel.add(contentPanel, BorderLayout.CENTER);

            JButton orderButton = new JButton("New Order");

            orderButton.addActionListener(event -> {
                int index = restaurantList.getSelectedIndex();

                if (index == -1) {
                    JOptionPane.showMessageDialog(
                            this, "Select a restaurant first.");
                    return;
                }

                OrderFrame orderFrame = new OrderFrame(
                        this,
                        user,
                        restaurants.get(index),
                        restaurantService,
                        orderService);

                orderFrame.setVisible(true);
            });

            buttonsPanel.add(orderButton);
            JButton myOrdersButton = new JButton("My Orders");

            myOrdersButton.addActionListener(event -> {
                CustomerOrdersDialog dialog = new CustomerOrdersDialog(
                        this, user, orderService);

                dialog.setVisible(true);
            });

            buttonsPanel.add(myOrdersButton);
            
        } else {
            mainPanel.add(
                    new JLabel(
                            "Manager Dashboard - Restaurant Management",
                            SwingConstants.CENTER),
                    BorderLayout.CENTER);
        }

        JButton logoutButton = new JButton("Logout");

        logoutButton.addActionListener(event -> {
            dispose();
            onLogout.run();
        });

        buttonsPanel.add(logoutButton);
        mainPanel.add(buttonsPanel, BorderLayout.SOUTH);

        add(mainPanel);
    }
}