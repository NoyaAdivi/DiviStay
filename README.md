<p align="center">
  <a href="https://divistay.onrender.com"><img src="docs/readme/banner-en.svg" width="100%" alt="DiviStay: group hotel booking with payment splitting"></a>
</p>

<p align="center"><a href="README.he.md"><img src="docs/readme/lang-he.svg" height="44" alt="לגרסה בעברית"></a></p>

<p align="center">
  <a href="https://divistay.onrender.com"><img src="https://img.shields.io/badge/Live_demo-FFD5C9?style=for-the-badge&logo=render&logoColor=A8483A" alt="Live demo"></a>
  <a href="#how-it-works"><img src="https://img.shields.io/badge/How_it_works-DAD5FF?style=for-the-badge&logo=spring&logoColor=5548C8" alt="How it works"></a>
  <a href="docs/"><img src="https://img.shields.io/badge/Design_docs-D9F3E7?style=for-the-badge&logo=readthedocs&logoColor=1F7350" alt="Design docs"></a>
</p>

<p align="center">
  <a href="LICENSE"><img src="https://img.shields.io/github/license/NoyaAdivi/DiviStay?color=DAD5FF&labelColor=5548C8" alt="License"></a>
  <a href="https://github.com/NoyaAdivi/DiviStay/actions/workflows/tests.yml"><img src="https://img.shields.io/github/actions/workflow/status/NoyaAdivi/DiviStay/tests.yml?branch=main&label=tests&labelColor=1F7350" alt="Tests"></a>
  <a href="https://github.com/NoyaAdivi/DiviStay/commits/main"><img src="https://img.shields.io/github/last-commit/NoyaAdivi/DiviStay?color=FFD5C9&labelColor=A8483A" alt="Last commit"></a>
  <a href="https://github.com/NoyaAdivi/DiviStay"><img src="https://img.shields.io/github/languages/top/NoyaAdivi/DiviStay?color=D9F3E7&labelColor=1F7350" alt="Top language"></a>
  <a href="https://github.com/NoyaAdivi/DiviStay"><img src="https://img.shields.io/github/repo-size/NoyaAdivi/DiviStay?color=FBD5E0&labelColor=A03A5C" alt="Repo size"></a>
</p>

<h3 align="center">The organizer picks the rooms, each member pays from a personal link.</h3>

<p align="center">
  The booking is confirmed only when the whole group has paid, and nobody is charged if it falls through.
</p>

<p align="center">
  <a href="https://divistay.onrender.com"><img src="docs/logo.png" width="150" alt="DiviStay logo"></a>
</p>

<p align="center">
  <a href="https://divistay.onrender.com"><img src="docs/screenshot.png" width="100%" alt="DiviStay home page"></a>
</p>

<p align="center"><sub>Demo project: payments, rooms, prices and reviews are simulated. The first load can take about 30 seconds.</sub></p>

> 📐 Started as a **software architecture and requirements** project (the SRS and UML diagrams are in [`docs/`](docs/)), designed in a team of 3. I then **implemented the full app on my own in Java 21 and Spring Boot** and deployed it as a live site.

<table align="center">
  <tr>
    <td align="center" width="25%"><a href="#engineering-details"><b>🏨 18,000+</b></a><br><sub>real hotels</sub></td>
    <td align="center" width="25%"><a href="#how-it-works"><b>⏱️ 30 min</b></a><br><sub>atomic room hold</sub></td>
    <td align="center" width="25%"><a href="#engineering-details"><b>🧪 45</b></a><br><sub>JUnit tests</sub></td>
    <td align="center" width="25%"><a href="https://divistay.onrender.com"><b>🌍 HE · EN</b></a><br><sub>fully bilingual</sub></td>
  </tr>
</table>

<a name="how-it-works"></a>
<p align="center"><a href="#design-patterns"><img src="docs/readme/how-it-works-en.svg" width="100%" alt="How it works"></a></p>


1. **Search & lock** - the organizer chooses rooms; they are held for **30 minutes** so nobody else can book them (overbooking protection).
2. **Split** - the cost is divided **equally**, **by room** (people in a suite pay more) or with **custom amounts**.
3. **Pay** - each member gets an unguessable personal payment link. Paying *authorizes* (holds) the amount on their card.
4. **Confirm** - when 100% is paid, the reservation is sent to the hotel. On success the holds are *captured* and receipts are sent; if the hotel's system is down, the request is **retried with exponential backoff**.
5. **Cancel automatically** - if time runs out (or the hotel never confirms), the rooms are released and every hold is **voided**: nobody is charged.

<p align="center">
  <a href="https://divistay.onrender.com"><img src="docs/images/divistay-en.png" width="100%" alt="DiviStay home page on the live site"></a>
</p>

<a name="design-patterns"></a>
<p align="center"><a href="#engineering-details"><img src="docs/readme/design-patterns-en.svg" width="100%" alt="Design patterns"></a></p>


| Pattern | Where | Why |
|---|---|---|
| **Strategy** | `SplitStrategy` → `EqualSplitStrategy`, `RoomBasedSplitStrategy`, `CustomSplitStrategy` | The booking logic doesn't know how the cost is split; a new split rule is one new class. |
| **Factory** | `SplitStrategyFactory`, `RoomFactory` | One place decides which strategy to use and how each room type is built (capacity, price). |
| **Adapter** | `PaymentGateway` ← `MockPayGatewayAdapter` → `MockPayClient` | The core talks to its own payment interface; switching providers means writing a new adapter. |
| **Ports & adapters** | `HotelPmsClient`, `NotificationService`, repositories | The core has **no Spring dependencies**; Spring only wires it together (`AppConfig`). |

```mermaid
classDiagram
    class BookingService
    class SplitStrategy {
        <<interface>>
        +split(SplitContext) List~Long~
    }
    class PaymentGateway {
        <<interface>>
        +authorize() PaymentResult
        +capture(ref)
        +voidAuthorization(ref)
    }
    BookingService --> SplitStrategyFactory
    SplitStrategyFactory --> SplitStrategy
    SplitStrategy <|.. EqualSplitStrategy
    SplitStrategy <|.. RoomBasedSplitStrategy
    SplitStrategy <|.. CustomSplitStrategy
    BookingService --> PaymentGateway
    PaymentGateway <|.. MockPayGatewayAdapter
    MockPayGatewayAdapter --> MockPayClient
    BookingService --> RoomInventory
    GroupLifecycleService --> HotelPmsClient
    GroupLifecycleService --> PaymentGateway
```

<a name="engineering-details"></a>
<p align="center"><a href="#run-it"><img src="docs/readme/engineering-details-en.svg" width="100%" alt="Engineering details"></a></p>


- **Real hotels:** over 18,000 real hotels in 60 destinations and 21 countries, from OpenStreetMap (ODbL): name, address, location, and stars when known. Rooms, prices and reviews are simulated (there is no access to real availability), and the photos match the kind of place: city, seaside, Greek island or resort.
- **Search by city or country,** in Hebrew or English, and a destinations page by country.
- **Search like a real booking site:** adults, children with their ages, and how many people split the bill. For every hotel the cheapest set of rooms that sleeps the whole group is found (a small knapsack), with the price per payer. Filters for stars, rating, price and facilities, sorting and pages.
- **Concurrency:** holding rooms is atomic and all-or-nothing; a test races 32 threads for one room and checks that exactly one wins. Payments and the background job lock the same group, so they can never act on it at the same moment.
- **Money:** stored as whole agorot (`long`), never floating point. Splits always add up exactly - leftover agorot are assigned deterministically.
- **Security:** payment and dashboard links are 256-bit random tokens; only their SHA-256 hashes are stored. Card details are never stored and are masked in logs.
- **Idempotency:** the same member paying with the same card twice (double click, retry) can never be charged twice.
- **State machine:** `BookingGroup` only allows valid transitions (collecting → funded → confirmed / retrying / cancelled).
- **Two languages:** English and Hebrew (right-to-left) with Spring `MessageSource`; the browser language is detected and the choice is remembered. Messages produced by the core are localized in the web layer (`Translator`), so the business logic stays language-neutral.
- **Accessibility:** an accessibility menu (text size, high contrast, highlighted links, readable font, stop animations, big cursor), keyboard navigation with a skip link, labeled form groups, WCAG AA color contrast and an accessibility statement. Respects the system "reduce motion" setting.
- **Dark mode:** follows the system setting and can be switched by hand; the choice is applied before the page paints.
- **Legal pages:** privacy policy, terms of use and accessibility statement, in both languages.
- **Tests:** JUnit 5 - split rules, inventory locking and concurrency, the full life cycle (expiry, retries, give-up and refund), the payment adapter, and an end-to-end web test with MockMvc.

<a name="run-it"></a>
<p align="center"><a href="#project-structure"><img src="docs/readme/run-it-en.svg" width="100%" alt="Run it"></a></p>


**Windows, no setup:** double-click `START-DIVISTAY.bat`. It finds Java 21+ on the computer, downloads Maven the first time, starts the site and opens the browser. `TEST-DIVISTAY.bat` runs all the tests.

Requirements: **Java 21 or newer**. Or with **IntelliJ IDEA**:

1. `File → Open` and choose this folder (the one with `pom.xml`). Wait for Maven to download the libraries.
2. Open `src/main/java/com/divistay/DiviStayApplication.java` and click ▶ **Run**.
3. Go to **http://localhost:8080**.

Or from a terminal with Maven installed: `mvn spring-boot:run`, and `mvn test` for the tests.

**Try it:** create a group with 2-3 emails → open the payment links from the *Messages sent* box on the dashboard → pay with test card `4242 4242 4242 4242` (any future date, any CVC). `4000 0000 0000 0002` is declined. To watch the automatic cancellation quickly, set `divistay.payment-window-minutes=2` in `src/main/resources/application.properties`.

<a name="project-structure"></a>
<p align="center"><a href="#deploy"><img src="docs/readme/project-structure-en.svg" width="100%" alt="Project structure"></a></p>


```
src/main/java/com/divistay/
├── domain/      BookingGroup, GroupMembership, Hotel, Room, RoomFactory, DateRange, Money…
├── split/       SplitStrategy + 3 strategies + SplitStrategyFactory
├── payment/     PaymentGateway, MockPayGatewayAdapter, MockPayClient, CardDetails
├── inventory/   RoomInventory (locking / overbooking protection)
├── hotel/       HotelPmsClient, SimulatedHotelPms
├── notify/      NotificationService, OutboxNotificationService
├── repo/        repository interfaces + in-memory implementations
├── security/    SecureTokens
├── service/     BookingService, GroupLifecycleService
└── web/         Spring MVC controllers, scheduler, configuration
docs/            SRS and Software Architecture Document (UML)
```

<a name="deploy"></a>
<p align="center"><a href="#scope-and-next-steps"><img src="docs/readme/deploy-en.svg" width="100%" alt="Deploy"></a></p>


DiviStay is a Java server, so it doesn't run on Vercel. The simplest host is [Render](https://render.com), which has a free plan:

1. Push the project to a GitHub repository.
2. On Render, sign in with GitHub, choose **New → Blueprint** and pick the repository. `render.yaml` sets everything up, and Render builds the site from the `Dockerfile`.
3. After a few minutes the site is live at an address like `https://divistay.onrender.com`.

On the free plan the server sleeps after 15 minutes without visitors, and the first visit after that takes about half a minute. Bookings are kept in memory, so they reset when the server restarts, which is fine for a demo.

<a name="scope-and-next-steps"></a>
<p align="center"><a href="#contact"><img src="docs/readme/scope-and-next-steps-en.svg" width="100%" alt="Scope and next steps"></a></p>


Payments and the hotel system are **simulated** (no real money), messages appear in an on-screen outbox instead of email, and data is kept in memory. Each of these sits behind an interface, so the next steps are adapters, not rewrites: a real payment provider, a hotel API, an email service and a database (Spring Data JPA).


<p align="center"><sub><i>Designed by Noya, Amit and Amir as part of a Software Engineering course; implemented by Noya.</i></sub></p>

<details>
<summary><b>📸 Full-page screenshots of the live site</b></summary>

<p align="center">
  <a href="docs/site-full-en.png"><img src="docs/site-en.png" width="49%" alt="DiviStay in English"></a>
  <a href="docs/site-full-he.png"><img src="docs/site-he.png" width="49%" alt="DiviStay in Hebrew"></a>
</p>
<p align="center"><sub>Click an image to open the full page. Captured with <a href="scripts/screenshots.py"><code>scripts/screenshots.py</code></a>.</sub></p>
</details>

<a name="contact"></a>
<p align="center"><a href="https://www.linkedin.com/in/noya-adivi/"><img src="docs/readme/footer-en.svg" width="100%" alt="Built by Noya Adivi"></a></p>

<p align="center">
  <a href="https://divistay.onrender.com"><img src="https://img.shields.io/badge/Open_DiviStay-FFD5C9?style=for-the-badge&logo=github&logoColor=A8483A" alt="Open DiviStay"></a>
  <a href="https://www.linkedin.com/in/noya-adivi/"><img src="https://img.shields.io/badge/LinkedIn-DAD5FF?style=for-the-badge&logo=data:image/svg%2bxml;base64,PHN2ZyB4bWxucz0iaHR0cDovL3d3dy53My5vcmcvMjAwMC9zdmciIHZpZXdCb3g9IjAgMCAyNCAyNCI+PHBhdGggZmlsbD0iIzU1NDhDOCIgZD0iTTIwLjQ1IDIwLjQ1aC0zLjU2di01LjU3YzAtMS4zMy0uMDMtMy4wNC0xLjg1LTMuMDQtMS44NiAwLTIuMTQgMS40NS0yLjE0IDIuOTR2NS42N0g5LjM1VjloMy40MXYxLjU2aC4wNWMuNDgtLjkgMS42NC0xLjg1IDMuMzctMS44NSAzLjYgMCA0LjI3IDIuMzcgNC4yNyA1LjQ2djYuMjh6TTUuMzQgNy40M2EyLjA2IDIuMDYgMCAxIDEgMC00LjEzIDIuMDYgMi4wNiAwIDAgMSAwIDQuMTN6TTcuMTIgMjAuNDVIMy41NlY5aDMuNTZ2MTEuNDV6TTIyLjIyIDBIMS43N0MuNzkgMCAwIC43NyAwIDEuNzN2MjAuNTRDMCAyMy4yMy43OSAyNCAxLjc3IDI0aDIwLjQ1Yy45OCAwIDEuNzgtLjc3IDEuNzgtMS43M1YxLjczQzI0IC43NyAyMy4yIDAgMjIuMjIgMHoiLz48L3N2Zz4=" alt="LinkedIn"></a>
  <a href="https://noyaadivi.github.io/noya-website"><img src="https://img.shields.io/badge/Portfolio-D9F3E7?style=for-the-badge&logo=githubpages&logoColor=1F7350" alt="Portfolio"></a>
  <a href="https://github.com/NoyaAdivi"><img src="https://img.shields.io/badge/More_projects-FBD5E0?style=for-the-badge&logo=github&logoColor=A03A5C" alt="More projects"></a>
</p>
