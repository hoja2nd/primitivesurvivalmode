"""Compatibility entry point for direct native block pixels; never samples images."""
import subprocess
import sys
from pathlib import Path
subprocess.run([sys.executable,str(Path(__file__).with_name('Generate-PixelArt.py')),'--category','block'],check=True)
