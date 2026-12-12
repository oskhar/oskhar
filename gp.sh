#!/usr/bin/env bash
set -e

cd -- "$(dirname -- "$0")"
git add .
git commit -m "up"
git push
