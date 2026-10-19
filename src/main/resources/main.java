public static void main(String[] args) {
    SwingUtilities.invokeLater(() -> {
        UserRepository userRepository = new UserRepository();
        userRepository.add(new User("customer1", "customer123", UserRole.CUSTOMER));
        userRepository.add(new User("manager1", "manager123", UserRole.MANAGER));

        AuthService authService = new AuthService(userRepository);

        // إنشاء بيانات تجريبية للمطاعم والمنيو
        RestaurantRepository restaurantRepository = new RestaurantRepository();
        
        Restaurant r1 = new Restaurant("1", "Pizza Palace", true);
        r1.addMenuItem(new MenuItem("m1", "Margherita Pizza", 10.5, true));
        r1.addMenuItem(new MenuItem("m2", "Pepperoni Pizza", 12.5, true));
        r1.addMenuItem(new MenuItem("m3", "Special Combo (Out of Stock)", 15.0, false)); // هذا الصنف لن يظهر

        Restaurant r2 = new Restaurant("2", "Burger Club", true);
        r2.addMenuItem(new MenuItem("m4", "Cheese Burger", 8.0, true));
        r2.addMenuItem(new MenuItem("m5", "Fries", 3.0, true));

        Restaurant r3 = new Restaurant("3", "Closed Diner", false); // هذا المطعم لن يظهر

        restaurantRepository.add(r1);
        restaurantRepository.add(r2);
        restaurantRepository.add(r3);

        RestaurantService restaurantService = new RestaurantService(restaurantRepository);

        LoginFrame frame = new LoginFrame(authService, restaurantService);
        frame.setVisible(true);
    });
}