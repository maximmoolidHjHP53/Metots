from pathlib import Path
print("Metots files:", sum(1 for _ in (Path.home() / "metots").rglob("*") if _.is_file()))
