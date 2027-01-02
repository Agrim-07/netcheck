# NetCheck

**Live demo:** https://ds-sim.centralindia.cloudapp.azure.com/netcheck/

A lightweight internet speed test. Open the page, press **Run test**, and it measures:

- **Ping** (median round trip) and **jitter** (how much ping moves around)
- **Download** and **upload** speed, with the peak of each
- **Packet loss**: test packets sent, lost and the loss %
- Your **IP address**, IP version, **provider (ISP)** and **location**
- What the connection is good for (video calls, gaming, 4K streaming, large uploads)

The main screen is the Split panel design. **More info** opens the Dashboard view with a card for
every result, a speed chart and your connection details. Both have light and dark themes; the page
follows the device setting until you pick one, then remembers it.

## Why there is JavaScript as well as Java

Speed has to be measured where the visitor is, so the timing runs in their browser. The Java server
gives the browser something to measure against:

| Endpoint | What it does |
| --- | --- |
| `GET /api/ping` | Empty reply, for timing round trips |
| `GET /api/download?bytes=N` | Streams N random bytes |
| `POST /api/upload` | Reads and discards the body, replies with the byte count |
| `GET /api/info` | Visitor IP, IP version, provider, location and server name |
| `GET /` | The page itself (`web/` folder) |

## Run it

With Docker:

```
docker compose up --build
```

Or with **Java 21** and **Maven 3.9**, from this folder:

```
mvn package
java -jar target/netcheck.jar
```

Then open http://localhost:8080.

Run the command from this folder so the server finds the `web` folder, or set `NETCHECK_WEB_DIR`.

**Important:** the test measures the path between the visitor and the server. Run on your own
laptop, it only measures your laptop talking to itself, so the numbers are huge and meaningless.
For real results, run the server on a machine on the internet (for example a cloud VM) and open it
from another device.

## Settings

All optional, set as environment variables:

| Variable | Default | Meaning |
| --- | --- | --- |
| `NETCHECK_PORT` | `8080` | Port to listen on |
| `NETCHECK_WEB_DIR` | `web` | Folder with the page files |
| `NETCHECK_SERVER_NAME` | `This server` | Shown as "Test server", e.g. `Mumbai, IN` |
| `NETCHECK_GEO_LOOKUP` | `true` | Look up provider and location for the visitor's IP |
| `NETCHECK_TRUST_PROXY` | `false` | Read the visitor IP from `X-Forwarded-For` |
| `NETCHECK_MAX_DOWNLOAD_BYTES` | `67108864` | Largest download one request may ask for |
| `NETCHECK_MAX_UPLOAD_BYTES` | `67108864` | Largest upload one request may send |
| `NETCHECK_CLIENT_BYTES_PER_HOUR` | `1000000000` | Most data one client may download, and most it may upload, in an hour |
| `NETCHECK_SERVER_BYTES_PER_DAY` | `2000000000` | Most download data the whole server sends in a day |

On Windows PowerShell: `$env:NETCHECK_SERVER_NAME="Mumbai, IN"; java -jar target/netcheck.jar`

**Behind nginx or a load balancer**, set `NETCHECK_TRUST_PROXY=true`, otherwise every visitor shows
the proxy's IP. Only turn it on behind a proxy you control, because anyone can send that header.

`deploy/Caddyfile.example` shows the Caddy setup for serving it under a path. CI publishes a ready
image: `ghcr.io/agrim-07/netcheck:latest`.

**Data budgets** keep the hosting bill predictable. Hosting providers charge for data sent, so an
open download endpoint could be called in a loop. Each client (an IPv4 address or an IPv6 /64
network) has an hourly budget, and the server has a daily one: 2 GB a day is about 60 GB a month.
When a budget runs out the server answers `429` with `Retry-After`, and the page says when to try
again. A cancelled download only counts what was really sent. Usage is kept in memory, so a restart
resets it.

**Provider and location** come from the free ip-api.com service, which is for non-commercial use
and allows 45 lookups a minute. The visitor's IP is sent there. Set `NETCHECK_GEO_LOOKUP=false` to
turn it off; the page then shows the IP only. Local addresses are never looked up.

## How the measuring works

- **Ping and jitter:** 20 tiny requests after one warm-up request. Ping is the median; jitter is the
  average change from one request to the next.
- **Download:** 4 connections at once. The first second is left out of the result because connections
  start slowly. The test stops as soon as the speed is steady (two seconds in a row within 5% of each
  other), and at the latest after 8 seconds or 150 MB.
- **Upload:** 4 streams at once with the same rule, up to 8 seconds or 100 MB, sending random data so
  nothing on the way can compress it. Data goes out in pieces of 64 KB to 4 MB, and a piece counts
  only when the server has confirmed it. The browser's own upload progress is not used, because it
  also counts data that is still waiting in a buffer.
- **Packet loss:** 200 small test packets, 4 at a time. A packet that has not come back within
  2 seconds counts as lost.

A full test takes about 10 to 25 seconds. Stopping when steady means a slow or normal line uses little
data, which leaves room for a cap that is high enough for fast lines:

| Line speed | Download data used | Measured after the warm-up |
| --- | --- | --- |
| 20 Mbps | about 8 MB | about 2 s |
| 100 Mbps | about 35 MB | about 2 s |
| 300 Mbps | about 95 MB | about 2 s |
| 500 Mbps | 150 MB (cap) | about 1.4 s |

### Limits to know about

- **Packet loss is measured with test requests, not raw packets.** Browsers do not let a page send
  raw network packets. Real UDP loss can only be seen through WebRTC, which needs a heavy native
  library on a Java server. The test packets catch drop-outs and heavy loss; light loss that TCP
  repairs by resending shows up as higher ping and jitter instead.
- **Lines of about 1 Gbps and up** reach the data cap soon after the warm-up, so the result can read
  low. Raise the caps in `web/js/measure/` if data use is not a concern.
- **The server's own network is a ceiling.** The page cannot show a speed higher than the machine it
  runs on can send.

## Light on resources

No framework, no web fonts (system fonts only), no images, about 45 KB of page code before compression. Nothing animates
while the test runs; the page updates a few numbers 5 times a second, and the chart is drawn once,
only when More info is opened. The server serves downloads from one random block made at start-up,
uses virtual threads, and has one small dependency (jackson-jr, for JSON).

## Code layout

```
src/main/java/com/netcheck/
  NetCheckApplication.java   composition root: reads settings, wires everything, starts the server
  config/ServerConfig        settings from environment variables, validated
  http/NetCheckServer        maps endpoints onto the JDK HTTP server; static files via SimpleFileServer
  http/MethodFilter          405 for unsupported methods
  http/JsonResponder         writes JSON responses
  http/QueryParameters       reads the query string
  measure/                   PingHandler, DownloadHandler, UploadHandler, Payload, RandomPayload
  limit/                     TransferLimiter: hourly budget per client, daily budget for the server
  info/                      ClientIpResolver (direct or forwarded), GeoLookup (ip-api, public-only
                             decorator, none), ConnectionInfo and its handler
web/
  index.html, css/app.css
  js/main.js                 wires the page together
  js/speedTest.js            runs the steps in order and reports progress as events
  js/steps.js                the list of steps; add a measurement by adding a step
  js/metrics.js              what the page shows; add a result by adding an entry
  js/quality.js              "Good for" rules
  js/measure/                latency, download, upload, packet loss, ThroughputMeter, stats
  js/ui/                     MainView, DetailsView, MetricRow, ThemeController, chart
```

How SOLID shows up:

- **Single responsibility:** each handler does one endpoint; measuring, running, formatting and
  drawing are separate modules.
- **Open/closed:** new measurements are new entries in `steps.js`; new results are new entries in
  `metrics.js`; the runner and views do not change.
- **Liskov:** every `ClientIpResolver` and `GeoLookup` can stand in for another (direct or
  forwarded IP; ip-api, public-only wrapper or none).
- **Interface segregation:** small one-method interfaces (`Payload`, `GeoLookup`, `ClientIpResolver`).
- **Dependency inversion:** handlers receive their collaborators; only `NetCheckApplication`
  chooses the concrete classes. The browser code gets its `SpeedTestApi` the same way.

## Tests

```
mvn test     # Java tests, including the real server on a free port
npm test     # tests for the browser maths and rules (needs Node 18+, only for testing)
```
