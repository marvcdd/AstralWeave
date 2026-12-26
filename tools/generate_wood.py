#!/usr/bin/env python3
"""Compatibility entry point for the Starwood generator.

The self-contained implementation lives in tools/generate_starwood.py.
Running either file performs the same generation and validation pass.
"""

from generate_starwood import main


if __name__ == "__main__":
    main()
