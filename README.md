# Smart Food Delivery

A Software Engineering course project implemented using Java 21,
Swing, Maven, JUnit 5, Mockito, and JaCoCo.

## Team Members

- Tareq Othman Khader Abo Al-Soud
- Adel Akram Ahmed Abo Turabi

## Features

- Customer and manager login.
- Browse open restaurants and available menu items.
- Create standard, express, and scheduled orders.
- Validate delivery zones, addresses, quantities, and minimum orders.
- Calculate delivery fees, automatic discounts, and peak-hour charges.
- Assign eligible drivers using nearest-driver or fastest-arrival strategies.
- Track order status and record cash payments.
- Send real email notifications to the configured customer.
- Generate console notifications for customers, restaurants, and assigned drivers.
- Save and reload application data using text files.

## Requirements

- JDK 21.
- Maven 3.
- Eclipse with Maven support, or another Java IDE.
- Internet access for downloading Maven dependencies and sending emails.
- A graphical desktop environment for the Swing application and UI tests.

## Project Structure

Production code is located in `src/main/java/com/fooddelivery`.

| Package | Responsibility |
|---|---|
| `domain` | Users, restaurants, orders, drivers, and payments |
| `service` | Application rules and operations |
| `persistence` | In-memory repositories and text-file storage |
| `strategy` | Pricing, delivery fees, and driver selection |
| `observer` | Order notifications |
| `presentation` | Swing windows and dialogs |

Tests are located in `src/test/java/com/fooddelivery`,
organized into packages matching the code they test.

## Running in Eclipse

1. Import the project using:
   `File > Import > Maven > Existing Maven Projects`.
2. Select the directory containing `pom.xml`.
3. Make sure the project uses JDK 21.
4. Right-click the project and select:
   `Maven > Update Project`.
5. Configure the email environment variables described below.
6. Run `com.fooddelivery.presentation.LoginFrame`
   as a Java Application.

## Demo Accounts

These accounts are created when `data/users.txt` does not exist.

| Role | Username | Password |
|---|---|---|
| Customer | `customer1` | `customer123` |
| Manager | `manager1` | `manager123` |

User passwords are stored as salted PBKDF2 hashes.

## Email Configuration

The application uses Gmail SMTP with STARTTLS.

| Setting | Value |
|---|---|
| SMTP host | `smtp.gmail.com` |
| SMTP port | `587` |

In Eclipse, open:

`Run > Run Configurations > Java Application > LoginFrame > Environment`

Add the following variables:

| Variable | Description |
|---|---|
| `MAIL_USERNAME` | Sender's full Gmail address |
| `MAIL_APP_PASSWORD` | Google app password, without grouping spaces |
| `CUSTOMER_EMAIL` | Address that receives notifications for `customer1` |

Enable Google 2-Step Verification and generate an app password
for the application.

Keep the app password in local run settings.
Do not place it in Java source files or commit it to GitHub.

The sender and recipient may be the same address for demonstration.

Email notifications are currently configured for `customer1`.
Messages are generated when the order status changes or a driver
is assigned.

Email sending runs in the background. Sending failures are logged
to the Console without undoing the order operation.

## Data Persistence

Application data is stored in the `data` directory,
relative to the application's working directory:

- `users.txt`
- `restaurants.txt`
- `drivers.txt`
- `orders.txt`

The files use a text-based Java Properties format.

Demo users, restaurants, and drivers are created only when their
corresponding files do not exist.

Orders retain their saved totals, types, payment information,
statuses, and driver assignments after restarting the application.

Repository constructors without a file path use memory only.
File-based constructors enable loading and saving.

Persistence tests use temporary directories and do not modify
the application's `data` directory.

## Order Rules

- Orders require a customer account.
- The restaurant must be open.
- Items must belong to the selected restaurant and be available.
- Quantities must be positive.
- A delivery zone and detailed address are required.
- The minimum food subtotal is `15.00`, before discounts.
- New orders start with `PENDING` status.
- Only unpaid pending orders can be cancelled.
- A driver must be assigned before sending an order out for delivery.
- Cash payment must be recorded before marking an order delivered.
- Delivered and cancelled orders cannot change status.

The normal lifecycle is:

`PENDING -> CONFIRMED -> PREPARING -> READY -> OUT_FOR_DELIVERY -> DELIVERED`

An unpaid pending order may instead move to `CANCELLED`.

## Automatic Pricing

Pricing is calculated automatically:

- Discount: `5.00` when the food subtotal is at least `30.00`.
- Peak-hour surcharge: `5.00` during `12:00–14:59`
  or `18:00–21:59`.
- Express fee: `3.00` for express orders.
- Delivery fees depend on the delivery distance.

Discounts and peak-hour surcharges can apply together.

For scheduled orders, peak-hour pricing uses the order creation
time, not the scheduled delivery time.

Prices are saved when the order is created and are not recalculated
when the application reloads saved orders.

Delivery distances and driver coordinates are demonstration values,
not live GPS or map data.

## Driver Assignment

Supported driver types:

- Bicycle.
- Motorcycle.
- Car.
- Electric vehicle.

Eligibility depends on availability, maximum delivery distance,
item capacity, and remaining range for electric vehicles.

The manager can select:

- Nearest Driver.
- Fastest Arrival.

Assigned drivers become busy. Delivery completion or cancellation
releases the assigned driver.

## Design Patterns

### Strategy

Used for:

- Regular, promotional, peak-hour, and express pricing.
- Automatic pricing that combines discount and peak-hour rules.
- Distance-based delivery fees.
- Nearest-driver and fastest-arrival selection.

### Observer

`NotificationManager` notifies registered observers about
order-status changes and driver assignments.

- `ConsoleOrderObserver` generates stakeholder notifications.
- `EmailOrderObserver` requests customer email delivery.
- `SmtpEmailService` performs SMTP sending.

## Testing

Run all tests:

```bash
mvn test
```

Run the complete build and generate the coverage report:

```bash
mvn clean verify
```

In Eclipse:

1. Right-click the project.
2. Select `Run As > Maven build...`.
3. Enter `clean verify` in Goals.
4. Click Run.

The tests cover application rules, order transitions, pricing,
driver eligibility, payments, file persistence, notifications,
and Swing interactions.

Mockito is used to replace external dependencies during tests,
including email transport and notification services.

Automated email tests do not send real emails.

## Coverage Report

After a successful `mvn clean verify`, open:

```text
target/site/jacoco/index.html
```

JaCoCo reports instruction, line, and branch coverage.

The project requirement is a minimum coverage of 85%.
Inspect the generated report for the current measurements.

Production packages, including Swing presentation classes,
are included in the coverage report.

## Manual Demonstration

1. Log in as `customer1`.
2. Select an open restaurant and create an order.
3. Check the automatic pricing and final total.
4. Log out and log in as `manager1`.
5. Assign an eligible driver.
6. Advance the order through the valid preparation states.
7. Record a cash payment.
8. Complete delivery.
9. Check the customer email and console notifications.
10. Restart the application and verify that the saved order,
    payment, total, and driver information are restored.
    
## UML Class Diagram

- [UML diagram PDF](docs/class-diagram.pdf)
- [Detailed diagrams and editable sources](docs/class-diagram.md)
- [Complete class member reference](docs/class-members.md)