"""Grava duas trajetórias reais por RMI e cria uma animação comparativa."""

import csv
import queue
import re
import subprocess
import threading
import time
from pathlib import Path

from PIL import Image, ImageDraw, ImageFont


ROOT = Path(__file__).resolve().parents[1]
OUT = ROOT / "video" / "saida"
PORT = "12081"
JAVA = ["java", "-Djava.rmi.server.hostname=127.0.0.1", "-Dfile.encoding=UTF-8", "-cp", "bin"]
FONT_PATH = Path("C:/Windows/Fonts/arial.ttf")


def font(size, bold=False):
    path = Path("C:/Windows/Fonts/arialbd.ttf") if bold else FONT_PATH
    return ImageFont.truetype(str(path), size) if path.exists() else ImageFont.load_default()


def start(procs, cls, *args, ready="registrado", timeout=30):
    """Inicia um servidor Java e espera ele avisar que está pronto.

    Os servidores imprimem "... registrado ..." quando o objeto já está no RMI
    Registry. Esperar essa linha (em vez de um tempo fixo) evita o erro
    "Connection refused" em máquinas onde a JVM demora mais para subir.
    """
    p = subprocess.Popen(JAVA + [cls, *args], cwd=ROOT, stdout=subprocess.PIPE,
                         stderr=subprocess.STDOUT, text=True, encoding="utf-8", errors="replace")
    procs.append(p)
    lines = queue.Queue()

    def drain():
        # Continua lendo a saída até o fim, para o processo nunca travar com o buffer cheio.
        for line in p.stdout:
            lines.put(line)
        lines.put(None)

    threading.Thread(target=drain, daemon=True).start()
    seen = []
    deadline = time.time() + timeout
    while time.time() < deadline:
        try:
            line = lines.get(timeout=0.5)
        except queue.Empty:
            continue
        if line is None:
            break
        seen.append(line.rstrip())
        if ready in line:
            return p
    raise RuntimeError(f"{cls} não ficou pronto:\n" + "\n".join(seen[-10:]))


def run(cls, *args):
    subprocess.run(JAVA + [cls, *args], cwd=ROOT, check=True, stdout=subprocess.DEVNULL)


def capture():
    OUT.mkdir(parents=True, exist_ok=True)
    if not (ROOT / "bin/robo/Robo.class").exists():
        sources = [str(p) for p in (ROOT / "src").rglob("*.java")]
        subprocess.run(["javac", "-encoding", "UTF-8", "-d", "bin", *sources], cwd=ROOT, check=True)
    procs = []
    try:
        start(procs, "memoria.ServidorMemoria", "--pasta", str(OUT / "memoria"), "--porta", PORT)
        ambiente_a = start(procs, "ambiente.ServidorAmbiente", "--mapa", "mapas/ambienteA.txt",
                           "--nome", "AmbienteA", "--porta", PORT)
        run("robo.Robo", "--nome", "AmbienteA", "--porta", PORT, "--id", "treino-video",
            "--episodios", "5", "--semente", "7", "--salvar", "treino-video",
            "--csv", str(OUT / "treino.csv"))
        ambiente_a.terminate()
        ambiente_a.wait(timeout=5)
        start(procs, "ambiente.ServidorAmbiente", "--mapa", "mapas/ambienteB.txt",
              "--nome", "AmbienteB", "--porta", PORT)
        start(procs, "monitor.Monitor", "--nome", "AmbienteB", "--porta", PORT,
              "--detalhado", "true", "--log", str(OUT / "eventos.log"))
        for label, extra in (("ingenuo", []), ("transferido", ["--carregar", "treino-video"])):
            run("robo.Robo", "--nome", "AmbienteB", "--porta", PORT, "--id", label,
                "--episodios", "1", "--semente", "7", "--condicao", label,
                "--csv", str(OUT / f"{label}.csv"), *extra)
        time.sleep(1)
    finally:
        for p in reversed(procs):
            if p.poll() is None:
                p.terminate()
                try:
                    p.wait(timeout=5)
                except subprocess.TimeoutExpired:
                    p.kill()


def trajectories():
    tracks = {"ingenuo": [], "transferido": []}
    pattern = re.compile(r"\[(ingenuo|transferido)\|B\|ep01\|p(\d+)\] (MOVIMENTO|COLISAO|PEDRA) (.+)")
    pos = {name: (5, 5) for name in tracks}
    direction = {name: "NORTE" for name in tracks}
    rocks = {name: set() for name in tracks}
    for line in (OUT / "eventos.log").read_text(encoding="utf-8").splitlines():
        match = pattern.search(line)
        if not match:
            continue
        name, step, kind, message = match.groups()
        coords = re.search(r"\((\d+),(\d+)\)", message)
        if coords:
            pos[name] = tuple(map(int, coords.groups()))
        facing = re.search(r"voltado a (NORTE|SUL|LESTE|OESTE)", message)
        if facing:
            direction[name] = facing.group(1)
        if kind == "PEDRA":
            rocks[name].add(pos[name])
        tracks[name].append({"step": int(step), "kind": kind, "pos": pos[name],
                             "direction": direction[name], "rocks": rocks[name].copy(),
                             "message": message})
    for name, track in tracks.items():
        with (OUT / f"{name}.csv").open(encoding="utf-8") as f:
            total = int(next(csv.DictReader(f))["passos"])
        if len(track) != total:
            raise RuntimeError(f"Trajetória {name}: {len(track)} eventos para {total} passos")
    return tracks


def render(tracks):
    grid = [line.split() for line in (ROOT / "mapas/ambienteB.txt").read_text(encoding="utf-8").splitlines()
            if line and not line.startswith("//")]
    W, H, CELL = 1100, 680, 60
    title = font(30, True)
    body = font(20)
    small = font(16)
    frames = []
    palette = ["#101827", "#edf2f7", "#f0b429", "#3d5067", "#52c49a", "#ff6b6b"]
    for frame_idx in range(max(map(len, tracks.values())) + 15):
        im = Image.new("RGB", (W, H), palette[0])
        d = ImageDraw.Draw(im)
        d.text((42, 24), "DOIS ROBÔS NO AMBIENTE B", font=title, fill=palette[1])
        d.text((42, 65), "Mesma semente · mapa 6 × 6 · movimentos reais capturados por RMI", font=small, fill="#a9b9ca")
        for panel, (name, label, color) in enumerate((("ingenuo", "SEM APRENDIZADO", "#ff8275"),
                                                       ("transferido", "COM APRENDIZADO", "#58d6b3"))):
            x0 = 42 + panel * 550
            y0 = 160
            track = tracks[name]
            current = track[min(frame_idx, len(track) - 1)] if frame_idx < len(track) else track[-1]
            shown = track[:min(frame_idx + 1, len(track))]
            collisions = sum(e["kind"] == "COLISAO" for e in shown)
            d.text((x0, 112), label, font=body, fill=color)
            for r in range(6):
                for c in range(6):
                    x, y = x0 + c * CELL, y0 + r * CELL
                    tile = grid[r][c]
                    fill = "#45536a" if tile == "#" else "#1c2b3a"
                    d.rounded_rectangle((x+2, y+2, x+CELL-2, y+CELL-2), radius=7, fill=fill)
                    if tile == "#":
                        d.text((x+23, y+17), "×", font=body, fill="#aebaca")
                    if tile == "P" and (r, c) not in current["rocks"]:
                        d.ellipse((x+23, y+23, x+37, y+37), fill=palette[2])
            r, c = current["pos"]
            x, y = x0 + c * CELL + CELL//2, y0 + r * CELL + CELL//2
            d.ellipse((x-19, y-19, x+19, y+19), fill=color)
            offsets = {"NORTE": (0, -12), "SUL": (0, 12), "LESTE": (12, 0), "OESTE": (-12, 0)}
            dx, dy = offsets[current["direction"]]
            d.ellipse((x+dx-4, y+dy-4, x+dx+4, y+dy+4), fill=palette[0])
            if current["kind"] == "COLISAO" and frame_idx < len(track):
                d.ellipse((x-24, y-24, x+24, y+24), outline=palette[5], width=4)
            d.text((x0, 540), f"Passos: {len(shown):3d}   Colisões: {collisions:2d}   Pedras: {len(current['rocks'])}/5",
                   font=body, fill=palette[1])
            status = "CONCLUÍDO" if frame_idx >= len(track) else ("COLISÃO" if current["kind"] == "COLISAO" else "EXPLORANDO")
            d.text((x0, 578), status, font=small, fill=color)
        d.text((42, 638), "Treino: 5 episódios no ambiente A · Comparação: primeiro episódio no B", font=small, fill="#a9b9ca")
        frames.append(im)
    gif = OUT / "comparacao_robos.gif"
    frames[0].save(gif, save_all=True, append_images=frames[1:], duration=240, loop=0, optimize=False)
    try:
        import imageio_ffmpeg
        mp4 = OUT / "comparacao_robos.mp4"
        subprocess.run([imageio_ffmpeg.get_ffmpeg_exe(), "-y", "-loglevel", "error",
                        "-i", str(gif), "-movflags", "+faststart", "-pix_fmt", "yuv420p",
                        str(mp4)], check=True)
        print(mp4)
    except ImportError:
        print(gif)


if __name__ == "__main__":
    import sys
    if "--render-only" not in sys.argv:
        capture()
    render(trajectories())
