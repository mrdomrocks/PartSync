# PartSync

PartSync is a small stock monitor for a cupboard, workshop, or kitchen. It runs on a Raspberry Pi. People on the same network open it in a browser, update how many of a thing is in stock, and the ledger records what was taken out. When a count falls to its reorder line, PartSync emails someone that stock is low and needs ordering.

It sends that email once. Taking more while the item is still low does not send another. Bringing the count back above the line, then letting it fall again, sends a new one.

## Run it here

Node.js 20.9 or newer (22 is a good choice on a Pi).

```bash
npm install
npm run dev
```

Open [http://127.0.0.1:4747](http://127.0.0.1:4747). The dev server listens on every interface, so another device on the network can use this machine’s address, for example `http://192.168.1.20:4747`.

The cupboard starts empty. **Add an item** puts the first thing on the shelf. Low items are marked **Order**. **Email the order list** files a reorder note. Until a mail server is set up, the note waits under **Setup**.

## Counts, the ledger, and the reorder line

- **Add an item** with a name, the unit you count (reams, boxes, kg), the opening count, and an optional reorder line.
- SKU, supplier, and a link to the product page are optional. PartSync uses them on the order email.
- Leave the reorder line blank and PartSync will never email about that item.
- **Take out** asks for a name, so the ledger shows who took it. You can’t take more than is in stock.
- **Book in** is a delivery or a return. **Correct count** is a stocktake. Both are logged.
- The order list is the things at or below their line. Print it, or email it.

## Email

Open **Setup**. Add the address (or addresses) that should hear about low stock, and the SMTP server that will send the mail.

A typical hosted mailbox:

| Field | Example |
| --- | --- |
| Host | `smtp.example.com` |
| Port | `587` |
| Encryption | STARTTLS |
| From | the mailbox address |

Port 465 uses SSL. A relay on the Pi’s own network can use no encryption. **Send a test email** checks the path. If the server isn’t filled in yet, reorder notes stay in the outbox and **Send waiting mail** tries them later.

The same settings can live in `.env.local` (see `.env.example`). Anything set there overrides the form, which is the better place for the SMTP password. Copy the example, fill in the values, and restart.

Put the Pi’s address in **Address on the network** (`http://192.168.1.20:4747`) if you want the email to include a link to the order list and to each item.

The email names the SKU and the supplier. A product page link is included when you saved one. For RS, Screwfix, Toolstation, Farnell, CPC, Digi-Key, Mouser, Rapid, Viking, and Amazon, a SKU is enough for a search link. PartSync reads a current price from that page when the supplier includes one, and shows it on the item, the order list, and in the email. **Refresh price** checks again.

“Taken today” uses the time zone in Setup. It defaults to `Europe/London`, including when the Pi’s own clock is UTC.

## Raspberry Pi

A Pi 4 or Pi 5, with 2 GB of RAM or more, is a comfortable host. Raspberry Pi OS often ships a Node that is too old for this app. Install Node 22, then build:

```bash
sudo apt update
sudo apt install -y build-essential python3
# NodeSource, or the arm64 tarball from https://nodejs.org
curl -fsSL https://deb.nodesource.com/setup_22.x | sudo -E bash -
sudo apt install -y nodejs

# Copy this project onto the Pi, then:
cd /home/pi/partsync
npm install
npm run build
npm start
```

`npm start` listens on `0.0.0.0:4747`. From another computer, open `http://<the-pi-ip>:4747`. `hostname -I` prints the Pi’s address.

To start it on boot, edit the user and paths in `deploy/partsync.service`, then:

```bash
sudo cp deploy/partsync.service /etc/systemd/system/partsync.service
sudo systemctl daemon-reload
sudo systemctl enable --now partsync
```

The database is `data/partsync.db`. Back it up with `npm run backup`, or stop the service and copy `data/partsync.db` together with the `-wal` and `-shm` files beside it.

## Android

The phone app is a window onto the Pi. Stock stays on the Pi. The phone and the Pi have to be on the same Wi-Fi.

Copy `android/PartSync.apk` onto the phone and open it. Android asks you to allow install from that source. The first launch looks for PartSync on the Wi-Fi. Tap the one you want. If nothing is listed, type the address you already use in a browser, such as `192.168.1.20` or `http://10.175.19.87:4747`.

That address is remembered. Press Back on the board when you want a different Pi.

The phone has to be able to open that address itself. If the phone’s browser cannot load it, the app cannot either: the phone is not on a network that reaches the Pi.

Scan opens the phone camera. Allow the camera when Android asks. A shelf label opens that item.

Raspberry Pi OS can also announce the app, which is how the phone finds it on a large network:

```bash
sudo apt install -y avahi-daemon
sudo cp deploy/avahi/partsync.service /etc/avahi/services/partsync.service
```

Without that announcement, the phone still tries each address on a normal home Wi-Fi.

To build the apk yourself, open the `android` folder in Android Studio and use Build APK, or from `android/` with JDK 17 and the Android SDK:

```bash
./gradlew assembleDebug
```

On Windows, run `gradlew.bat assembleDebug` from that folder instead.

The apk is `android/app/build/outputs/apk/debug/app-debug.apk`.

## On the network

There is no login. Anyone who can open the address can change counts and the mail settings. Keep it on the workshop network. Don’t forward port 4747 to the internet.

## Checks

```bash
npm test
npm run lint
npm run build
```
