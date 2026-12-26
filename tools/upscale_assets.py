#!/usr/bin/env python3
"""Generate HD art at build time; classic sheets stay untouched.

- HD player-tank skins -> assets/texture/tanks/tank_user_hd*.png
  (tools/make_hd_tank.py)
- Full HD graphics set -> assets/texture_hd/ mirroring texture/
  (tools/make_hd_graphics.py)

The in-game "Classic / HD" setting picks the folder at load time, so the
original low-resolution sheets must remain as they are.
"""
import os
import sys


def main():
    sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
    import make_hd_graphics
    import make_hd_tank
    make_hd_tank.main()
    make_hd_graphics.main()
    print("done, HD art generated, classic textures untouched")


if __name__ == "__main__":
    sys.exit(main())
