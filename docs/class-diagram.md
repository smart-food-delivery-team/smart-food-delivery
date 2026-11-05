# UML Class Diagrams

The model covers all 55 named production types in the Java project, including interfaces, enums, nested pricing strategies and the persistence restore record.

[Download the diagram PDF](class-diagram.pdf) | [Complete scalable diagram](class-diagram.svg) | [Editable PlantUML source](class-diagram.puml) | [Complete member reference](class-members.md)

## Reading the model

- Hollow triangle with a solid line: inheritance.
- Hollow triangle with a dashed line: interface implementation.
- Solid diamond: composition; hollow diamond: aggregation.
- Solid arrow: association; dashed arrow: dependency.
- `+` public, `-` private, `#` protected, `~` package access.
- Grey boxes are references to types detailed in another view or standard Java window classes.
- Constructors and overloads are abbreviated in diagrams; routine getters and all source member declarations are listed in the member reference.
- No separate restaurant or driver login class is invented. Notifications use the existing Restaurant and Driver domain types.

## Accounts, restaurants and menu

![Accounts, restaurants and menu](uml-views/01-catalog.svg)

[Editable source](uml-source/01-catalog.puml)

## Orders, payment and lifecycle

![Orders, payment and lifecycle](uml-views/02-orders.svg)

[Editable source](uml-source/02-orders.puml)

## Drivers and delivery eligibility

![Drivers and delivery eligibility](uml-views/03-drivers.svg)

[Editable source](uml-source/03-drivers.puml)

## Application services

![Application services](uml-views/04-services.svg)

[Editable source](uml-source/04-services.puml)

## Text-file persistence

![Text-file persistence](uml-views/05-persistence.svg)

[Editable source](uml-source/05-persistence.puml)

## Pricing strategies

![Pricing strategies](uml-views/06-pricing.svg)

[Editable source](uml-source/06-pricing.puml)

## Delivery fees and driver selection

![Delivery fees and driver selection](uml-views/07-delivery.svg)

[Editable source](uml-source/07-delivery.puml)

## Observers and real email delivery

![Observers and real email delivery](uml-views/08-notifications.svg)

[Editable source](uml-source/08-notifications.puml)

## Login and home navigation

![Login and home navigation](uml-views/09-navigation.svg)

[Editable source](uml-source/09-navigation.puml)

## Order and management dialogs

![Order and management dialogs](uml-views/10-dialogs.svg)

[Editable source](uml-source/10-dialogs.puml)
