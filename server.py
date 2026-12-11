from __future__ import annotations

import argparse
import asyncio
import hmac
import secrets
import socket
import sys
from pathlib import Path
from typing import Any

import uvicorn
from fastapi import FastAPI, WebSocket, WebSocketDisconnect
from fastapi.responses import HTMLResponse, JSONResponse

BASE_DIR = Path(__file__).resolve().parent
INDEX_FILE = BASE_DIR / "index.html"
DEFAULT_PORT = 8765
PAIR_CODE = f"{secrets.randbelow(1_000_000):06d}"

try:
    import vgamepad as vg
except Exception as exc:  # The web controller can still start without the virtual driver.
    vg = None  # type: ignore[assignment]
    VG_IMPORT_ERROR = f"vgamepad yüklenemedi: {exc}"
else:
    VG_IMPORT_ERROR = ""


BUTTONS: dict[str, Any] = {}
if vg is not None:
    BUTTONS = {
        "A": vg.XUSB_BUTTON.XUSB_GAMEPAD_A,
        "B": vg.XUSB_BUTTON.XUSB_GAMEPAD_B,
        "X": vg.XUSB_BUTTON.XUSB_GAMEPAD_X,
        "Y": vg.XUSB_BUTTON.XUSB_GAMEPAD_Y,
        "LB": vg.XUSB_BUTTON.XUSB_GAMEPAD_LEFT_SHOULDER,
        "RB": vg.XUSB_BUTTON.XUSB_GAMEPAD_RIGHT_SHOULDER,
        "BACK": vg.XUSB_BUTTON.XUSB_GAMEPAD_BACK,
        "START": vg.XUSB_BUTTON.XUSB_GAMEPAD_START,
        "L3": vg.XUSB_BUTTON.XUSB_GAMEPAD_LEFT_THUMB,
        "R3": vg.XUSB_BUTTON.XUSB_GAMEPAD_RIGHT_THUMB,
        "UP": vg.XUSB_BUTTON.XUSB_GAMEPAD_DPAD_UP,
        "DOWN": vg.XUSB_BUTTON.XUSB_GAMEPAD_DPAD_DOWN,
        "LEFT": vg.XUSB_BUTTON.XUSB_GAMEPAD_DPAD_LEFT,
        "RIGHT": vg.XUSB_BUTTON.XUSB_GAMEPAD_DPAD_RIGHT,
    }


class VirtualController:
    """Small adapter around vgamepad. All calls run on the asyncio event loop."""

    def __init__(self) -> None:
        self.device = None
        self.error = VG_IMPORT_ERROR
        self.pressed: set[str] = set()
        self.left = (0.0, 0.0)
        self.right = (0.0, 0.0)
        self.lt = 0.0
        self.rt = 0.0

        if vg is None:
            if not self.error:
                self.error = "vgamepad kurulu değil. README_TR.md dosyasındaki kurulumu uygulayın."
            return

        try:
            self.device = vg.VX360Gamepad()
            self.device.reset()
            self.device.update()
        except Exception as exc:
            self.device = None
            self.error = (
                "Sanal Xbox 360 kolu oluşturulamadı. ViGEmBus sürücüsünün kurulu olduğundan "
                f"emin olun. Ayrıntı: {exc}"
            )

    @property
    def ready(self) -> bool:
        return self.device is not None

    def _send(self) -> None:
        if self.device is not None:
            self.device.update()

    @staticmethod
    def _clamp(value: Any, low: float, high: float) -> float:
        try:
            number = float(value)
        except (TypeError, ValueError):
            return 0.0
        return max(low, min(high, number))

    def button(self, name: str, pressed: bool) -> None:
        if self.device is None or name not in BUTTONS:
            return
        if pressed and name not in self.pressed:
            self.device.press_button(button=BUTTONS[name])
            self.pressed.add(name)
            self._send()
        elif not pressed and name in self.pressed:
            self.device.release_button(button=BUTTONS[name])
            self.pressed.discard(name)
            self._send()

    def stick(self, name: str, x: Any, y: Any) -> None:
        x_value = self._clamp(x, -1.0, 1.0)
        y_value = self._clamp(y, -1.0, 1.0)
        if name == "left":
            self.left = (x_value, y_value)
            if self.device is not None:
                self.device.left_joystick_float(x_value_float=x_value, y_value_float=y_value)
                self._send()
        elif name == "right":
            self.right = (x_value, y_value)
            if self.device is not None:
                self.device.right_joystick_float(x_value_float=x_value, y_value_float=y_value)
                self._send()

    def trigger(self, name: str, value: Any) -> None:
        amount = self._clamp(value, 0.0, 1.0)
        if name == "LT":
            self.lt = amount
            if self.device is not None:
                self.device.left_trigger_float(value_float=amount)
                self._send()
        elif name == "RT":
            self.rt = amount
            if self.device is not None:
                self.device.right_trigger_float(value_float=amount)
                self._send()

    def release_all(self) -> None:
        self.pressed.clear()
        self.left = (0.0, 0.0)
        self.right = (0.0, 0.0)
        self.lt = 0.0
        self.rt = 0.0
        if self.device is not None:
            try:
                self.device.reset()
                self.device.update()
            except Exception:
                pass


controller = VirtualController()
app = FastAPI(title="Pocket X360", docs_url=None, redoc_url=None)
active_client = False
auth_lock = asyncio.Lock()


def get_lan_ip() -> str:
    """Best-effort LAN IPv4 discovery without sending application data."""
    sock = socket.socket(socket.AF_INET, socket.SOCK_DGRAM)
    try:
        sock.connect(("192.0.2.1", 80))  # TEST-NET address; only asks Windows for route selection.
        return sock.getsockname()[0]
    except OSError:
        try:
            hostname = socket.gethostname()
            for item in socket.gethostbyname_ex(hostname)[2]:
                if not item.startswith("127."):
                    return item
        except OSError:
            pass
        return "127.0.0.1"
    finally:
        sock.close()


@app.get("/", response_class=HTMLResponse)
async def home() -> HTMLResponse:
    return HTMLResponse(INDEX_FILE.read_text(encoding="utf-8"))


@app.get("/api/status")
async def status() -> JSONResponse:
    return JSONResponse({"server": True, "virtual_controller": controller.ready, "driver_error": controller.error})


@app.websocket("/ws")
async def websocket_endpoint(websocket: WebSocket) -> None:
    global active_client
    await websocket.accept()

    # Serialize authentication so two phones cannot win the first-connection race.
    await auth_lock.acquire()
    try:
        if active_client:
            await websocket.send_json({"type": "auth", "ok": False, "message": "Başka bir telefon zaten bağlı."})
            await websocket.close(code=4001)
            return

        try:
            first = await asyncio.wait_for(websocket.receive_json(), timeout=20)
        except (asyncio.TimeoutError, WebSocketDisconnect, ValueError):
            await websocket.close(code=4000)
            return

        if not isinstance(first, dict) or first.get("type") != "auth":
            await websocket.send_json({"type": "auth", "ok": False, "message": "Önce eşleştirme kodunu girin."})
            await websocket.close(code=4002)
            return

        supplied = str(first.get("pin", ""))[:32]
        if not hmac.compare_digest(supplied, PAIR_CODE):
            await websocket.send_json({"type": "auth", "ok": False, "message": "Kod yanlış. PC ekranındaki kodu kontrol edin."})
            await websocket.close(code=4003)
            return

        active_client = True
    finally:
        auth_lock.release()
    try:
        await websocket.send_json({
            "type": "auth",
            "ok": True,
            "virtual_controller": controller.ready,
            "driver_error": controller.error,
            "message": "Telefon bağlandı.",
        })
        while True:
            message = await websocket.receive_json()
            if not isinstance(message, dict):
                continue
            kind = message.get("type")

            if kind == "button":
                name = str(message.get("button", ""))[:12]
                if name in BUTTONS:
                    controller.button(name, bool(message.get("pressed", False)))
            elif kind == "stick":
                stick_name = str(message.get("stick", ""))
                if stick_name in ("left", "right"):
                    controller.stick(stick_name, message.get("x", 0), message.get("y", 0))
            elif kind == "trigger":
                trigger_name = str(message.get("trigger", ""))
                if trigger_name in ("LT", "RT"):
                    controller.trigger(trigger_name, message.get("value", 0))
            elif kind == "ping":
                await websocket.send_json({"type": "pong"})
    except WebSocketDisconnect:
        pass
    except Exception as exc:
        print(f"WebSocket istemci hatası: {exc}")
    finally:
        controller.release_all()
        active_client = False


def print_startup(port: int) -> None:
    lan_ip = get_lan_ip()
    print("\n" + "=" * 58)
    print("  POCKET X360  |  Telefonu Xbox 360 koluna dönüştür")
    print("=" * 58)
    print(f"  PC adresi : http://{lan_ip}:{port}")
    print(f"  PIN kodu  : {PAIR_CODE}")
    print("  Telefon ve PC aynı Wi-Fi ağına bağlı olmalı.")
    print("  Durdurmak için CTRL+C tuşlarına basın.")
    print("-" * 58)
    if controller.ready:
        print("  Sanal Xbox 360 kontrolcüsü hazır.")
    else:
        print("  UYARI: Sanal kontrolcü hazır değil.")
        print(f"  {controller.error}")
        print("  Web arayüzü açılır; sürücü kurulduktan sonra uygulamayı yeniden başlatın.")
    print("=" * 58 + "\n")


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description="Telefonu LAN üzerinden sanal Xbox 360 kontrolcüsü yapar.")
    parser.add_argument("--host", default="0.0.0.0", help="Dinlenecek adres (varsayılan: tüm yerel ağ arayüzleri)")
    parser.add_argument("--port", type=int, default=DEFAULT_PORT, help=f"Port (varsayılan: {DEFAULT_PORT})")
    args = parser.parse_args()
    print_startup(args.port)
    try:
        uvicorn.run(app, host=args.host, port=args.port, log_level="warning")
    except KeyboardInterrupt:
        pass
    finally:
        controller.release_all()
        print("Pocket X360 kapatıldı.")
