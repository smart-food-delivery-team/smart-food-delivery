package com.fooddelivery.presentation;

import com.fooddelivery.persistence.OrderRepository;
import com.fooddelivery.service.OrderService;
import java.awt.BorderLayout;
import java.awt.GridLayout;
import java.util.Arrays;

import javax.swing.*;

import com.fooddelivery.domain.MenuItem;
import com.fooddelivery.domain.Restaurant;
import com.fooddelivery.domain.User;
import com.fooddelivery.domain.UserRole;
import com.fooddelivery.persistence.RestaurantRepository;
import com.fooddelivery.persistence.UserRepository;
import com.fooddelivery.service.AuthService;
import com.fooddelivery.service.RestaurantService;

public class LoginFrame extends JFrame {
    private static final long serialVersionUID = 1L;
    private final AuthService authService;
    private final RestaurantService restaurantService;
    private final OrderService orderService;
    private final JTextField usernameField = new JTextField();
    private final JPasswordField passwordField = new JPasswordField();

    public LoginFrame(AuthService authService,RestaurantService restaurantService,OrderService orderService) {   
    	this.authService = authService;
        this.restaurantService = restaurantService;
        this.orderService = orderService;
        
        setTitle("Smart Food Delivery - Login");
        setSize(400, 230);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);

        JPanel form = new JPanel(new GridLayout(3, 2, 10, 15));
        form.setBorder(BorderFactory.createEmptyBorder(25, 25, 25, 25));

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

            HomeFrame homeFrame = new HomeFrame(
                    user,
                    restaurantService,
                    orderService,
                    () -> {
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
            UserRepository userRepository = new UserRepository();
            userRepository.add(new User("customer1", "customer123", UserRole.CUSTOMER));
            userRepository.add(new User("manager1", "manager123", UserRole.MANAGER));

            AuthService authService = new AuthService(userRepository);

            // إنشاء مطاعم ومنيو تجريبية للتأكد من عمل العرض
            RestaurantRepository restaurantRepository = new RestaurantRepository();

            Restaurant r1 = new Restaurant("1", "Pizza Palace", true);
            r1.addMenuItem(new MenuItem("m1", "Margherita Pizza", 10.5, true));
            r1.addMenuItem(new MenuItem("m2", "Pepperoni Pizza", 12.5, true));
            r1.addMenuItem(new MenuItem("m3", "Out of Stock Pizza", 15.0, false));

            Restaurant r2 = new Restaurant("2", "Burger Club", true);
            r2.addMenuItem(new MenuItem("m4", "Cheese Burger", 8.0, true));
            r2.addMenuItem(new MenuItem("m5", "Fries", 3.0, true));

            Restaurant r3 = new Restaurant("3", "Closed Diner", false);

            restaurantRepository.add(r1);
            restaurantRepository.add(r2);
            restaurantRepository.add(r3);

            RestaurantService restaurantService = new RestaurantService(restaurantRepository);

            OrderRepository orderRepository = new OrderRepository();

            OrderService orderService = new OrderService(
                    orderRepository, restaurantRepository);

            LoginFrame frame = new LoginFrame(
                    authService, restaurantService, orderService);    
            frame.setVisible(true);
        });
    }
}