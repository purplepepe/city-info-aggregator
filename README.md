# City Info Aggregator

System mikroserwisów, który dla podanego miasta zbiera w jednej odpowiedzi:
położenie, aktualną pogodę z prognozą, ciekawe miejsca z Wikipedii w pobliżu oraz kursy waluty lokalnej.
Dane pochodzą z czterech publicznych API, a system działa dalej (odpowiedź częściowa 206), gdy część z nich nie odpowiada.

## Architektura

![Architektura](docs/architecture.png)

| Serwis | Port | Odpowiedzialność | Zewnętrzne API |
|---|---|---|---|
| gateway-service | 8080 | jedyny publiczny endpoint, składa odpowiedź z serwisów, circuit breaker i fallback | - |
| city-service | 8081 | zamiana nazwy miasta na współrzędne i kraj | Nominatim (OpenStreetMap) |
| weather-service | 8082 | aktualna pogoda i prognoza godzinowa | Open-Meteo |
| info-service | 8083 | artykuły z Wikipedii w pobliżu współrzędnych, kursy walut | Wikipedia, Frankfurter |

Źródło diagramu: [`docs/architecture.puml`](docs/architecture.puml)

## Technologie

Java 21, Spring Boot 3.5, Spring Cloud OpenFeign, Spring Cloud CircuitBreaker (Resilience4j), Resilience4j RateLimiter,
Caffeine, MapStruct, Lombok, Springdoc OpenAPI, Micrometer Tracing (Brave), Micrometer Prometheus,
JUnit 5, WireMock, Docker.

## Uruchomienie

### Docker (zalecane)

Wymagany Docker Desktop.

```bash
docker compose up --build
```

Gateway startuje dopiero, gdy city, weather i info są gotowe (healthcheck na `/actuator/health/readiness`).
Stan kontenerów:

```bash
docker compose ps
```

Zatrzymanie:

```bash
docker compose down
```

### Lokalnie (IntelliJ / Maven)

Wymagana Java 21 i Maven. Uruchom klasy `CityServiceApplication`, `WeatherServiceApplication`,
`InfoServiceApplication`, a na końcu `GatewayServiceApplication`.
Gateway domyślnie łączy się z serwisami na `localhost:8081-8083`
(w Dockerze adresy nadpisują zmienne `CITY_SERVICE_URL`, `WEATHER_SERVICE_URL`, `INFO_SERVICE_URL`).

### Testy

```bash
mvn test
```

Testy jednostkowe (JUnit 5, Mockito) i integracyjne (WireMock udaje zewnętrzne API i serwisy wewnętrzne) - łącznie 104.

## API

### `GET /api/cities/{city}`

| Parametr | Gdzie | Domyślnie | Opis |
|---|---|---|---|
| `city` | ścieżka | - | nazwa miasta (maks. 100 znaków) |
| `lang` | query | `pl` | dwuliterowy kod języka artykułów z Wikipedii |
| `units` | query | `metric` | `metric` albo `imperial` |

| Kod | Znaczenie |
|---|---|
| 200 | komplet danych |
| 206 | odpowiedź częściowa - pogoda, artykuły lub kursy niedostępne, `meta.degraded=true` |
| 400 | niepoprawne parametry |
| 404 | miasto nie zostało znalezione |
| 502 | city-service niedostępny (bez współrzędnych nie da się zbudować odpowiedzi) |

Przykładowa odpowiedź (skrócona):

```json
{
  "city": { "name": "Łódź", "country": "PL", "lat": 51.7687323, "lon": 19.4569911 },
  "weather": {
    "temp": 4.5,
    "feelsLike": 1.4,
    "condition": "Cloudy",
    "forecastHours": [ { "t": "2026-12-23T15:00:00Z", "temp": 4.5 } ]
  },
  "info": [
    {
      "title": "Aleja Gwiazd w Łodzi",
      "snippet": "Aleja Gwiazd Łódzkiej Drogi Sławy...",
      "url": "https://pl.wikipedia.org/wiki/Aleja_Gwiazd_w_%C5%81odzi",
      "imageUrl": "https://thumb.wikimedia.org/..."
    }
  ],
  "fx": { "localCurrency": "PLN", "rates": { "EUR": 0.22554, "USD": 0.2411 }, "source": "Frankfurter" },
  "meta": {
    "requestedAt": "2026-12-23T15:29:45Z",
    "sources": ["Nominatim", "Open-Meteo", "Wikipedia", "Frankfurter"],
    "degraded": false
  }
}
```

### Przykłady `curl`

Komplet danych (200):

```bash
curl "http://localhost:8080/api/cities/Lodz?lang=pl&units=metric"
```

Odpowiedź częściowa (206) - zatrzymujemy weather-service, odpowiedź nie ma pola `weather`, a `meta.degraded` to `true`:

```bash
docker compose stop weather-service
curl -i "http://localhost:8080/api/cities/Lodz"
docker compose start weather-service
```

Niepoprawne parametry (400):

```bash
curl -i "http://localhost:8080/api/cities/Lodz?units=kelvin"
# {"message":"Units must be metric or imperial"}
```

Nieznane miasto (404):

```bash
curl -i "http://localhost:8080/api/cities/xyzqwe123"
# {"message":"City not found: xyzqwe123"}
```

### Endpointy wewnętrzne (wołane tylko przez gateway)

| Serwis | Endpoint |
|---|---|
| city-service | `GET /internal/city?query=&lang=` |
| weather-service | `GET /internal/weather?lat=&lon=&units=` |
| info-service | `GET /internal/info?lat=&lon=&lang=&limit=` |
| info-service | `GET /internal/fx?country=` |

### Dokumentacja OpenAPI

- Swagger UI: `http://localhost:8080/swagger-ui.html` (analogicznie porty 8081-8083)
- Specyfikacje: [`docs/openapi/`](docs/openapi) (`gateway-service.yaml`, `city-service.yaml`, `weather-service.yaml`, `info-service.yaml`)

## Niezawodność

- **Retry z backoffem** - serwisy wewnętrzne ponawiają zapytania do zewnętrznych API przy 429 i 5xx (3 próby, rosnący odstęp).
  Błędy 4xx (poza 429) nie są ponawiane.
- **Circuit breaker + fallback** - gateway otwiera obwód (`weather`, `info`, `fx`), gdy połowa z ostatnich wywołań kończy się błędem;
  zamiast błędu zwraca odpowiedź częściową 206 bez brakującej sekcji. Po 30 s obwód przechodzi w half-open.
- **Timeouty** - zewnętrzne API 3 s na próbę, gateway 15 s, czyli więcej niż najgorszy przypadek z ponowieniami w serwisie.
- **Cache (Caffeine)** - miasta 24 h, pogoda 10 min, artykuły i kursy 1 h. Powtórne zapytanie nie trafia do zewnętrznego API.
- **Rate limit** - city-service wysyła do Nominatim maksymalnie 1 zapytanie na sekundę (zasady serwisu);
  po przekroczeniu limitu zwraca 429.

## Obserwowalność

| Co | Gdzie |
|---|---|
| Health, liveness, readiness | `/actuator/health`, `/actuator/health/liveness`, `/actuator/health/readiness` |
| Metryki (Prometheus) | `/actuator/prometheus` - HTTP, circuit breaker (`resilience4j_circuitbreaker_*`), cache (`cache_gets_*`) |
| Stan obwodów | `http://localhost:8080/actuator/circuitbreakers` |
| Tracing | każda linia logu ma `[traceId-spanId]`; ten sam `traceId` widać w logach wszystkich serwisów obsługujących jedno zapytanie (nagłówek `traceparent`, W3C) |

## Struktura projektu

```
city-info-aggregator/
├── gateway-service/     # publiczne API, circuit breaker
├── city-service/        # Nominatim
├── weather-service/     # Open-Meteo
├── info-service/        # Wikipedia, Frankfurter
├── docs/
│   ├── architecture.puml
│   ├── architecture.png
│   └── openapi/         # specyfikacje OpenAPI
├── Dockerfile           # jeden obraz dla każdego serwisu (argument MODULE)
├── docker-compose.yml
└── pom.xml              # rodzic Maven (wspólne zależności i wersje)
```