"""Writes GraviSuit Contra's Thaumaturge aspects: one item data map (thaumaturge:base_aspects) with an entry for every
item, each behind conditions, so the file does nothing without Thaumaturge or for items the config switched off.

Run from the repo root: python tools/make_thaum_aspects.py
The item list comes from the item model folder. Fails if an item has no aspects.
"""
import json
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
RES = ROOT / "src/main/resources"
OUT = RES / "data/thaumaturge/data_maps/item/base_aspects.json"

ASPECTS = {
    # Parts
    "superconductor_cover": {"metallum": 5, "praemunio": 3, "potentia": 2},
    "superconductor": {"potentia": 10, "metallum": 5, "machina": 5},
    "cooling_core": {"gelum": 10, "machina": 5, "aqua": 3},
    "gravitation_engine": {"volatus": 15, "machina": 10, "potentia": 10, "motus": 5},
    "magnetron": {"potentia": 10, "machina": 5, "metallum": 5, "vinculum": 3},
    "vajra_core": {"potentia": 15, "perditio": 10, "machina": 5},
    "engine_booster": {"motus": 10, "potentia": 5, "machina": 5},
    # Armour and packs
    "gravitation_chestplate": {"volatus": 20, "praemunio": 20, "potentia": 15, "machina": 10, "metallum": 10},
    "advanced_jetpack": {"volatus": 15, "motus": 10, "potentia": 10, "machina": 5},
    "advanced_carbon_chestplate": {"praemunio": 15, "volatus": 10, "potentia": 5, "machina": 5},
    "advanced_lappack": {"potentia": 15, "vacuos": 5, "machina": 5},
    "ultimate_lappack": {"potentia": 25, "vacuos": 8, "machina": 8},
    "epic_lappack": {"potentia": 35, "vacuos": 10, "machina": 10, "alienis": 3},
    # Tools
    "advanced_drill": {"instrumentum": 15, "perditio": 10, "terra": 5, "potentia": 5, "machina": 5},
    "advanced_chainsaw": {"instrumentum": 15, "perditio": 10, "herba": 5, "potentia": 5, "machina": 5},
    "vajra": {"instrumentum": 25, "perditio": 20, "potentia": 15, "machina": 10},
}


def main():
    names = sorted(p.stem for p in (RES / "assets/gravisuitcontra/items").glob("*.json"))
    missing = [n for n in names if n not in ASPECTS]
    if missing:
        sys.exit("no aspects for: " + " ".join(missing))
    values = {}
    for name in names:
        ordered = sorted(ASPECTS[name].items(), key=lambda kv: (-kv[1], kv[0]))
        values["gravisuitcontra:" + name] = {
            "neoforge:conditions": [
                {"type": "neoforge:mod_loaded", "modid": "thaumaturge"},
                {"type": "neoforge:registered", "registry": "minecraft:item", "value": "gravisuitcontra:" + name},
            ],
            "value": [{"aspect": "thaumaturge:" + k, "amount": v} for k, v in ordered],
        }
    OUT.parent.mkdir(parents=True, exist_ok=True)
    OUT.write_text(json.dumps({"replace": False, "values": values}, indent=2) + "\n", encoding="utf-8")
    print(f"{len(values)} items -> {OUT.relative_to(ROOT)}")


if __name__ == "__main__":
    main()
