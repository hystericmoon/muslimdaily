#!/bin/sh
# Rebuilds site3d/vendor/three.js: only the parts of three.js that site3d/scene.js and worlds.js use, minified (MIT licence kept).
# Run from the repo root. Needs npm.
set -e
V=0.187.0; W=$(mktemp -d); OUT=$PWD/site3d/vendor/three.js
names=$(grep -oh '\bT\.[A-Z][A-Za-z0-9]*' site3d/scene.js site3d/worlds.js | sort -u | cut -c3- | paste -sd, -)
cd "$W"; npm init -y >/dev/null; npm i --silent --ignore-scripts=false three@$V esbuild@0.28.1
echo "export { $names } from 'three';" > in.js
npx esbuild in.js --bundle --minify --format=esm --legal-comments=inline --banner:js="/* three.js $V, MIT licence, https://threejs.org/license (tree-shaken by tools/site3d/vendor_three.sh) */" --outfile="$OUT"
ls -la "$OUT"; gzip -c "$OUT" | wc -c
