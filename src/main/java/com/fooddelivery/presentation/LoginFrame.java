package com.fooddelivery.presentation;

import java.awt.BorderLayout;
import java.awt.GridLayout;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.util.Arrays;
import java.util.Map;
import java.util.function.Function;
import java.util.logging.Level;
import java.util.logging.Logger;

import javax.swing.*;

import com.fooddelivery.domain.BicycleDriver;
import com.fooddelivery.domain.CarDriver;
import com.fooddelivery.domain.ElectricVehicleDriver;
import com.fooddelivery.domain.MenuItem;
import com.fooddelivery.domain.MotorcycleDriver;
import com.fooddelivery.domain.Restaurant;
import com.fooddelivery.domain.User;
import com.fooddelivery.domain.UserRole;
import com.fooddelivery.observer.ConsoleOrderObserver;
import com.fooddelivery.observer.EmailOrderObserver;
import com.fooddelivery.observer.NotificationManager;
import com.fooddelivery.persistence.DriverRepository;
import com.fooddelivery.persistence.OrderRepository;
import com.fooddelivery.persistence.RestaurantRepository;
import com.fooddelivery.persistence.UserRepository;
import com.fooddelivery.service.AuthService;
import com.fooddelivery.service.DriverAssignmentService;
import com.fooddelivery.service.EmailService;
import com.fooddelivery.service.OrderService;
import com.fooddelivery.service.RestaurantService;
import com.fooddelivery.service.SmtpEmailService;

public class LoginFrame extends JFrame {

    private static final long serialVersionUID = 1L;

    private static final Logger LOGGER =
            Logger.getLogger(LoginFrame.class.getName());

    private final AuthService authService;
    private final RestaurantService restaurantService;
    private final OrderService orderService;
    private final OrderRepository orderRepository;
    private final DriverAssignmentService assignmentService;

    private final JTextField usernameField = new JTextField();

    private final JPasswordField passwordField =
            new JPasswordField();

    public LoginFrame(
            AuthService authService,
            RestaurantService restaurantService,
            OrderService orderService,
            OrderRepository orderRepository,
            DriverAssignmentService assignmentService) {

        this.authService = authService;
        this.restaurantService = restaurantService;
        this.orderService = orderService;
        this.orderRepository = orderRepository;
        this.assignmentService = assignmentService;

        setTitle("Smart Food Delivery - Login");
        setSize(400, 230);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);

        JPanel form = new JPanel(
                new GridLayout(3, 2, 10, 15));

        form.setBorder(
                BorderFactory.createEmptyBorder(25, 25, 25, 25));

        form.add(new JLabel("Username:"));
        form.add(usernameField);

        form.add(new JLabel("Password:"));
        form.add(passwordField);

        JButton loginButton = new JButton("Login");

        form.add(new JLabel());
        form.add(loginButton);

        loginButton.addActionListener(event -> login());
        getRootPane().setDefaultButton(loginButton);

        add(form, BorderLayout.CENTER);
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

            if (user.getRole() == UserRole.MANAGER) {
                addManagerMenu(homeFrame);
            }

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

    private void addManagerMenu(HomeFrame homeFrame) {
        JMenuBar menuBar = new JMenuBar();
        JMenu ordersMenu = new JMenu("Orders");

        JMenuItem manageOrdersItem =
                new JMenuItem("Manage Orders");

        manageOrdersItem.addActionListener(event -> {
            ManagerOrdersDialog dialog = new ManagerOrdersDialog(
                    homeFrame,
                    orderRepository,
                    assignmentService,
                    orderService);

            dialog.setVisible(true);
        });

        ordersMenu.add(manageOrdersItem);
        menuBar.add(ordersMenu);

        homeFrame.setJMenuBar(menuBar);
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() ->
                startApplication(
                        Path.of("data").toAbsolutePath(),
                        System::getenv));
    }

    static void startApplication(
            Path dataDirectory,
            Function<String, String> environment) {

        try {
            initializeApplication(dataDirectory, environment);

        } catch (RuntimeException error) {
            LOGGER.log(
                    Level.SEVERE,
                    "Application startup failed. Error type: {0}",
                    error.getClass().getSimpleName());

            JOptionPane.showMessageDialog(
                    null,
                    "Could not start the application.\n"
                            + "Please check the application configuration "
                            + "or contact the administrator.",
                    "Startup Failed",
                    JOptionPane.ERROR_MESSAGE);
        }
    }

    private static void initializeApplication(
            Path dataDirectory,
            Function<String, String> environment) {

        NotificationManager notificationManager =
                createNotificationManager(environment);

        Path usersFile = dataDirectory.resolve("users.txt");

        Path restaurantsFile =
                dataDirectory.resolve("restaurants.txt");

        Path driversFile = dataDirectory.resolve("drivers.txt");
        Path ordersFile = dataDirectory.resolve("orders.txt");

        boolean createUsers = Files.notExists(usersFile);

        boolean createRestaurants =
                Files.notExists(restaurantsFile);

        boolean createDrivers = Files.notExists(driversFile);

        UserRepository userRepository =
                new UserRepository(usersFile);

        if (createUsers) {
            addInitialUsers(userRepository);
        }

        RestaurantRepository restaurantRepository =
                new RestaurantRepository(restaurantsFile);

        if (createRestaurants) {
            addInitialRestaurants(restaurantRepository);
        }

        DriverRepository driverRepository =
                new DriverRepository(driversFile);

        if (createDrivers) {
            addInitialDrivers(driverRepository);
        }

        OrderRepository orderRepository = new OrderRepository(
                ordersFile,
                userRepository,
                restaurantRepository,
                driverRepository);

        if (Files.notExists(ordersFile)) {
            orderRepository.save();
        }

        driverRepository.save();

        AuthService authService =
                new AuthService(userRepository);

        RestaurantService restaurantService =
                new RestaurantService(restaurantRepository);

        OrderService orderService = new OrderService(
                orderRepository,
                restaurantRepository,
                notificationManager,
                Clock.systemDefaultZone(),
                driverRepository);

        DriverAssignmentService assignmentService =
                new DriverAssignmentService(
                        driverRepository,
                        orderRepository,
                        notificationManager);

        System.out.println("Data folder: " + dataDirectory);

        System.out.println(
                "Email notifications configured for customer1.");

        LoginFrame frame = new LoginFrame(
                authService,
                restaurantService,
                orderService,
                orderRepository,
                assignmentService);

        frame.setVisible(true);
    }

    private static NotificationManager createNotificationManager(
            Function<String, String> environment) {

        String username =
                requiredEnvironment("MAIL_USERNAME", environment);

        String appPassword =
                requiredEnvironment("MAIL_APP_PASSWORD", environment)
                        .replace(" ", "");

        String customerEmail =
                requiredEnvironment("CUSTOMER_EMAIL", environment);

        EmailService emailService = new SmtpEmailService(
                "smtp.gmail.com",
                587,
                username,
                appPassword);

        NotificationManager notificationManager =
                new NotificationManager();

        notificationManager.addObserver(
                new ConsoleOrderObserver());

        notificationManager.addObserver(
                new EmailOrderObserver(
                        emailService,
                        Map.of("customer1", customerEmail)));

        return notificationManager;
    }

    private static String requiredEnvironment(
            String name,
            Function<String, String> environment) {

        String value = environment.apply(name);

        if (value == null || value.isBlank()) {
            throw new IllegalStateException(
                    "Missing environment variable: " + name
                            + ". Add it in Eclipse Run Configurations.");
        }

        return value.trim();
    }

    private static void addInitialUsers(
            UserRepository repository) {

        repository.add(new User(
                "customer1",
                "customer123",
                UserRole.CUSTOMER));

        repository.add(new User(
                "manager1",
                "manager123",
                UserRole.MANAGER));
    }

    private static void addInitialRestaurants(
            RestaurantRepository repository) {

        Restaurant pizzaRestaurant = new Restaurant(
                "1", "Pizza Palace", true, 0, 0);

        pizzaRestaurant.addMenuItem(new MenuItem(
                "m1", "Margherita Pizza", 10.5, true));

        pizzaRestaurant.addMenuItem(new MenuItem(
                "m2", "Pepperoni Pizza", 12.5, true));

        pizzaRestaurant.addMenuItem(new MenuItem(
                "m3", "Out of Stock Pizza", 15.0, false));

        Restaurant burgerRestaurant = new Restaurant(
                "2", "Burger Club", true, 6, 0);

        burgerRestaurant.addMenuItem(new MenuItem(
                "m4", "Cheese Burger", 8.0, true));

        burgerRestaurant.addMenuItem(new MenuItem(
                "m5", "Fries", 3.0, true));

        Restaurant closedRestaurant = new Restaurant(
                "3", "Closed Diner", false, 10, 10);

        repository.add(pizzaRestaurant);
        repository.add(burgerRestaurant);
        repository.add(closedRestaurant);
    }

    private static void addInitialDrivers(
            DriverRepository repository) {

        repository.add(new BicycleDriver(
                "d1",
                "Ahmad",
                2, 0,
                15,
                5,
                6));

        repository.add(new MotorcycleDriver(
                "d2",
                "Omar",
                4, 0,
                40,
                15,
                12));

        repository.add(new CarDriver(
                "d3",
                "Ali",
                8, 0,
                50,
                50,
                40));

        repository.add(new ElectricVehicleDriver(
                "d4",
                "Sami",
                1, 0,
                45,
                50,
                30,
                1));
    }
}