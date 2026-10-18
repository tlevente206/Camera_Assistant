import socket
import subprocess
import os
import base64
import time
import threading
from gpiozero import Button
import board
import adafruit_bmp280

# ==========================================
# 1. SZENZOROK ÉS HÁTTÉRSZÁL BEÁLLÍTÁSA
# ==========================================
sensor = Button(27, pull_up=True)
pulse_count = 0
CALIBRATION_FACTOR = 2.4

# Globális változók a legfrissebb adatok tárolására (amit a Bluetooth azonnal el tud érni)
current_wind_kmh = 0.0
current_temp_c = "--"

def pulse_detected():
    global pulse_count
    pulse_count += 1

sensor.when_pressed = pulse_detected

bmp280 = None
try:
    i2c = board.I2C()
    try:
        bmp280 = adafruit_bmp280.Adafruit_BMP280_I2C(i2c, address=0x76)
    except ValueError:
        bmp280 = adafruit_bmp280.Adafruit_BMP280_I2C(i2c, address=0x77)
    print("[+] BMP280 hőmérséklet szenzor sikeresen csatlakoztatva!")
except Exception as e:
    print(f"[!] Hiba a hőmérő csatlakoztatásakor: {e}")

def sensor_measurement_loop():
    """Ez a függvény a háttérben fut folyamatosan, másodpercenként frissítve az adatokat."""
    global pulse_count, current_wind_kmh, current_temp_c
    while True:
        time.sleep(1.0)

        # Szélsebesség számítása
        impulzusok = pulse_count
        pulse_count = 0
        current_wind_kmh = round(impulzusok * CALIBRATION_FACTOR, 1)

        # Hőmérséklet kiolvasása
        if bmp280 is not None:
            try:
                current_temp_c = f"{bmp280.temperature:.1f}"
            except Exception:
                current_temp_c = "--"
        else:
            current_temp_c = "--"

        # Ha szeretnéd látni a terminálban a folyamatos mérést, vedd ki a kommentet a következő sor elől:
        # print(f"[Szenzor] Szél: {current_wind_kmh} km/h | Hőmérséklet: {current_temp_c} °C")

# Elindítjuk a háttérszálat (daemon=True biztosítja, hogy a program leállásakor ez is leálljon)
sensor_thread = threading.Thread(target=sensor_measurement_loop, daemon=True)
sensor_thread.start()
print("[+] Szenzorfigyelő háttérszál elindítva (Valós idejű mérés aktív).")


# ==========================================
# 2. KAMERA (GPHOTO2) FÜGGVÉNYEK
# ==========================================
def kill_gvfs():
    os.system("pkill -f gvfs > /dev/null 2>&1")

def get_config_value(config_name):
    try:
        result = subprocess.run(
            ["gphoto2", "--get-config", config_name],
            capture_output=True, text=True
        )
        if result.returncode == 0:
            for line in result.stdout.split('\n'):
                if line.strip().startswith("Current:"):
                    return line.split("Current:")[1].strip()
            return "--"
        else:
            return "--"
    except Exception:
        return "--"

def get_config_choices(config_name):
    kill_gvfs()
    try:
        result = subprocess.run(
            ["gphoto2", "--get-config", config_name],
            capture_output=True, text=True
        )
        if result.returncode == 0:
            choices = []
            for line in result.stdout.split('\n'):
                if line.strip().startswith("Choice:"):
                    parts = line.strip().split(' ', 2)
                    if len(parts) >= 3:
                        choices.append(parts[2])
            return ",".join(choices)
        return "ERROR"
    except Exception:
        return "ERROR"

def set_config_value(config_name, value):
    kill_gvfs()
    print(f"[*] Beállítás módosítása: {config_name} = {value}")
    try:
        result = subprocess.run(
            ["gphoto2", "--set-config-value", f"{config_name}={value}"],
            capture_output=True, text=True
        )
        if result.returncode == 0:
            return "SUCCESS"
        else:
            print(f"[!] Hiba a beállításnál: {result.stderr.strip()}")
            return "ERROR"
    except Exception:
        return "ERROR"

def get_camera_status():
    print("[*] Expozíciós adatok lekérdezése...")
    kill_gvfs()

    mode = get_config_value("expprogram")
    shutter = get_config_value("shutterspeed")
    aperture = get_config_value("f-number")
    iso = get_config_value("iso")
    ev = get_config_value("exposurecompensation")
    wb = get_config_value("whitebalance")
    fmt = get_config_value("imagequality")
    focus = get_config_value("focusmode")
    meter = get_config_value("exposuremetermode")
    drive = get_config_value("capturemode")

    if not mode or mode == "Auto": mode = "Ismeretlen"
    if not shutter or shutter == "Auto": shutter = "--"
    if not aperture or aperture == "Auto": aperture = "--"
    if not iso or iso == "Auto": iso = "--"
    if not ev or ev == "Auto": ev = "--"
    if not wb or wb == "Auto": wb = "--"
    if not fmt or fmt == "Auto": fmt = "--"
    if not focus or focus == "Auto": focus = "--"
    if not meter or meter == "Auto": meter = "--"
    if not drive or drive == "Auto": drive = "--"

    response = f"MODE={mode};SHUTTER={shutter};APERTURE={aperture};ISO={iso};EV={ev};WB={wb};FORMAT={fmt};FOCUS={focus};METER={meter};DRIVE={drive}"
    print(f"[>] Visszaküldve: {response}")
    return response

def get_hardware_info():
    print("[*] Hardver infók lekérdezése...")
    kill_gvfs()

    battery = get_config_value("batterylevel")
    firmware = get_config_value("deviceversion")
    serial = get_config_value("serialnumber")
    lens = get_config_value("lensname")
    shots = get_config_value("availableshots")

    model = "Kamera"
    usb_port = "Ismeretlen"
    try:
        detect = subprocess.run(["gphoto2", "--auto-detect"], capture_output=True, text=True)
        lines = detect.stdout.strip().split('\n')
        if len(lines) >= 3:
            parts = lines[2].split('  ')
            model = parts[0].strip()
            usb_port = parts[-1].strip()
    except Exception:
        pass

    if not battery or battery == "Auto": battery = "--"
    else: battery = battery.replace("%", "")
    if not firmware or firmware == "Auto": firmware = "Ismeretlen"
    if not serial or serial == "Auto": serial = "Ismeretlen"
    if not lens or lens == "Auto" or lens == "None": lens = "Ismeretlen"
    if not shots or shots == "Auto": shots = "--"

    response = f"MODEL={model};BATTERY={battery};FIRMWARE={firmware};SERIAL={serial};LENS={lens};SHOTS={shots};PORT={usb_port}"
    print(f"[>] Visszaküldve: {response}")
    return response

def take_photo():
    print("Fénykép készítése folyamatban...")
    kill_gvfs()
    try:
        result = subprocess.run(
            ["gphoto2", "--capture-image-and-download", "--filename", "astro_%Y%m%d_%H%M%S.jpg"],
            capture_output=True, text=True
        )
        if result.returncode == 0:
            print("Fotó sikeresen elmentve!")
            return "SUCCESS"
        else:
            print(f"Hiba: {result.stderr}")
            return "ERROR"
    except Exception as e:
        return f"ERROR: {str(e)}"

def get_preview():
    kill_gvfs()
    try:
        result = subprocess.run(
            ["gphoto2", "--capture-preview", "--filename", "preview.jpg", "--force-overwrite"],
            capture_output=True, text=True
        )
        if result.returncode == 0 and os.path.exists("preview.jpg"):
            with open("preview.jpg", "rb") as image_file:
                encoded_string = base64.b64encode(image_file.read()).decode('utf-8')
            return f"PREVIEW:{encoded_string}"
        else:
            return "ERROR: Nem sikerült az élőkép lekérése."
    except Exception as e:
        return f"ERROR: {str(e)}"


# ==========================================
# 3. BLUETOOTH SZERVER INDÍTÁSA ÉS FŐ CIKLUS
# ==========================================
server_sock = socket.socket(socket.AF_BLUETOOTH, socket.SOCK_STREAM, socket.BTPROTO_RFCOMM)
port = 1
server_sock.bind(("88:A2:9E:79:FB:8E", port))
server_sock.listen(1)

print(f"Bluetooth szerver elindult az {port}-es porton. Várakozás az Android appra...")

try:
    while True:
        client_sock, address = server_sock.accept()
        print(f"\n[+] Csatlakozás fogadva innen: {address}")

        try:
            raw_data = client_sock.recv(1024)

            if not raw_data:
                print("[-] Csak tesztelés történt (nem jött adat).")
                continue

            data = raw_data.decode('utf-8').strip()
            print(f"[>] Parancs érkezett: {data}")

            # --- ÚJ PARANCS: SZENZOROK LEKÉRDEZÉSE ---
            if data == "GET_SENSORS":
                sensor_response = f"WIND={current_wind_kmh};TEMP={current_temp_c}"
                client_sock.send(sensor_response.encode('utf-8'))
                print(f"[>] Szenzor adatok elküldve: {sensor_response}")

            elif data == "CAPTURE":
                status = take_photo()
                client_sock.send(status.encode('utf-8'))
            elif data == "GET_STATUS":
                status = get_camera_status()
                client_sock.send(status.encode('utf-8'))
            elif data == "GET_INFO":
                kill_gvfs()
                model = "Kamera"
                try:
                    detect = subprocess.run(["gphoto2", "--auto-detect"], capture_output=True, text=True)
                    lines = detect.stdout.strip().split('\n')
                    if len(lines) >= 3:
                        model = lines[2].split('  ')[0].strip()
                except Exception:
                    pass
                if not model or model == "Auto":
                    model = "Kamera"

                battery = get_config_value("batterylevel")
                if battery == "Auto" or battery == "":
                    battery = "100"
                battery = battery.replace("%", "")

                info_response = f"NAME={model};BATTERY={battery}"
                client_sock.send(info_response.encode('utf-8'))
                print(f"[>] Visszaküldve: {info_response}")

            elif data == "GET_HARDWARE_INFO":
                status = get_hardware_info()
                client_sock.send(status.encode('utf-8'))
            elif data == "GET_PREVIEW":
                status = get_preview()
                client_sock.send(status.encode('utf-8'))
            elif data.startswith("GET_CHOICES:"):
                config_name = data.split(":")[1]
                choices = get_config_choices(config_name)
                client_sock.send(choices.encode('utf-8'))
                print(f"[>] Opciók elküldve a(z) {config_name} beállításhoz.")
            elif data.startswith("SET_CONFIG:"):
                parts = data.split(":", 2)
                if len(parts) == 3:
                    config_name = parts[1]
                    val = parts[2]
                    status = set_config_value(config_name, val)
                    client_sock.send(status.encode('utf-8'))

        except ConnectionResetError:
            print("[-] Az Android kliens bontotta a tesztkapcsolatot (Connection Reset).")
        except Exception as e:
            print(f"[!] Váratlan hiba a kommunikációban: {e}")
        finally:
            time.sleep(0.2)
            client_sock.close()
            print("[*] Várakozás a következő parancsra...")

except KeyboardInterrupt:
    print("\nSzerver leállítva a felhasználó által (Ctrl+C).")
finally:
    server_sock.close()