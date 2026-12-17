# Chennai Ride App

A Core Java simulation of one working day in Chennai. Four customers and nine captains share a simulated clock that begins at 08:30. Each run starts from the same in-memory data. No database, network connection, Maven or extra libraries are required.

## Run on Windows

Extract the ZIP first. In VS Code, open the folder containing build.bat, then open Terminal → New Terminal. Use a full JDK 17 or newer. Both version commands should show 17 or later.

```powershell
java -version
javac -version
.\build.bat
.\build.bat check
.\build.bat menu
```

The first launch runs the 12 scenarios and prints the daily accounts. The second runs 59 checks and exits with a nonzero code on failure. The third opens the interactive menu. Run each command separately. If javac is missing, add your JDK bin directory to PATH and reopen VS Code.

## Run on Linux or macOS

```sh
sh build.sh
sh build.sh check
sh build.sh menu
```

Both launchers compile the two entry points and their dependencies with javac --release 17. They use relative paths from the project folder to handle spaces in the extraction path. Compiled files go into out/. Exclude that directory when submitting. Replace RollNo in the ZIP name with your own roll number.

## Try a ride

1. Select **Customer → Book**, then Chennai Central, Bike, 1 passenger and Wallet. Press Enter for no coupon. Arun starts at Egmore with ₹2,000.
2. Choose **Captain → Manual offers** and type y to accept.
3. Choose **Clock** and enter 0 to jump to pickup. Choose **Captain → Arrive**.
4. Use **Customer → Show OTP**, then enter the displayed number under **Captain → Start**.
5. Choose **Clock → 0** again, then **Captain → Finish**. Open **Operations** for the receipt, timeline and accounts.
6. Rate each side from its respective menu. Use 0 at the main menu to exit.

The selected customer determines the active ride for both menus. Manual offers still respect captain trip limits. Switching users restores the selected user's latest ride. Notifications are simulated in memory.

## Expected results

output.txt contains the full demo followed by SelfCheck. The day finishes at 23:40 with ₹1,727.32 paid. Captain earnings of ₹1,316.04, commission of ₹329.02 and GST of ₹82.26 reconcile to that total. Cash of ₹498.81 plus digital receipts of ₹1,228.51 give the same total.

The independent checks reproduce the handout's ₹238.88 day fare and ₹178.00 night fare. For the latter, ₹115.62 goes to the ride captain, ₹20 to the earlier captain, ₹33.90 to the platform and ₹8.48 to GST. Cash dues increase by ₹62.38.

## Design decisions

- RideService.bookRide opens a request. Dispatch is separate so a rider can cancel while searching. MatchingService orders eligible captains by distance and ID, and stops after three declines.
- SimulatedClock advances in whole minutes. Peak and night windows include the start and exclude the end. Congestion applies if either endpoint is in a congested zone. Nearby demand and supply count the same vehicle type within 7.5 km. A captain is free at the instant the prior trip ends.
- Location uses approximate landmark coordinates and haversine distance. Intermediate points use linear interpolation over a short city route. Each leg uses its departure time for travel speed. The booking multiplier stays fixed.
- Money rounds each charge to paise with HALF_UP. Distances, speed, percentages displayed as statistics and route fractions can use floating point. Rupee amounts use BigDecimal. A coupon is consumed only after a successful payment with a positive discount.
- A captain is released at drop even if payment fails. A retry uses the original receipt. Each old fee earns its original captain a separate share. A cash collector retains any fee share that also belongs to them. Opening dues are separate from daily earnings.
- The fictional @okbank outage lasts from 18:00 until 19:00. Separate seeded random streams generate OTPs and UPI references for repeatable assignment runs.
- A checked RideHailingException represents a business outcome a caller can handle, such as no available captain, an incorrect OTP or a pending bill. IllegalArgumentException signals invalid data such as negative money or a malformed plate. IllegalStateException signals an API misuse such as reusing a payment object. The menu catches input errors and lets the user try again.

## OOP concept map

| Concept | Source example |
|---|---|
| Encapsulation | Ride.start, cancel and complete guard private status. Customer.getRideHistory returns a snapshot. |
| Abstract classes | User.getRole, Vehicle.getType and Cab.luggageCapacity |
| Interfaces | Payable.pay and Notifier.notify |
| Hierarchical inheritance | Customer and Captain extend User. Bike, Auto and Cab extend Vehicle. |
| Multilevel inheritance | Vehicle → Cab → CabEconomy and CabPremium |
| Runtime polymorphism | Vehicle.calculateBaseFare calls the appropriate overridden rate methods. |
| Dynamic dispatch | PaymentService.collect calls payable.pay. RideService.send calls handles and notify. |
| Overloading | Captain constructors delegate with this(...). RideService.bookRide has three signatures. |
| Composition | Captain owns a final Vehicle reference provided at construction. |
| Aggregation | Ride.customer and Ride.captain reference users registered independently. |
| Immutable values | Money.plus returns a value. Location and FareReceipt are records with immutable components and copied fee lists. |
| Enums | VehicleType.canCarry, RideStatus.canBeCancelled, CaptainStatus.canReceiveOffers, PaymentMethod.isCash and CancellationReason.party |
| Static members | Ride ID counter, FareReceipt.GST_PERCENT, EarningsService.COMMISSION_PERCENT and nested DayEarnings |
| Final | Bike and Money classes, Vehicle.calculateBaseFare and Captain.vehicle |
| Equality and display | User and Ride use IDs, Vehicle uses registration, Location uses coordinates and Money uses amount. Each defines equals, hashCode and toString. |
| Checked exceptions | Ride.start throws InvalidOtpException on incorrect codes. WalletPayment.pay narrows the checked exception to InsufficientWalletBalanceException. |
| Open/closed principle | ChennaiWorld supplies WhatsAppNotifier alongside PushNotifier and SmsNotifier through the same interface. |

## Main class relationships

```mermaid
classDiagram
    User <|-- Customer
    User <|-- Captain
    Captain *-- Vehicle
    Vehicle <|-- Bike
    Vehicle <|-- Auto
    Vehicle <|-- Cab
    Cab <|-- CabEconomy
    Cab <|-- CabPremium
    Ride o-- Customer
    Ride o-- Captain
    Ride *-- FareReceipt
    RideService --> Ride
    RideService --> MatchingService
    RideService --> FareService
    RideService --> PaymentService
    PaymentService --> EarningsService
    PaymentService --> Payable
    Payable <|.. Payment
    Payment <|-- WalletPayment
    Payment <|-- CashPayment
    Payment <|-- UpiPayment
    RideService --> Notifier
    Notifier <|.. PushNotifier
    Notifier <|.. SmsNotifier
    Notifier <|.. WhatsAppNotifier
```
