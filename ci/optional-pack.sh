#!/usr/bin/env bash
set -euo pipefail
cd run/gameTestServer
fetch() {
  curl --globoff --fail --silent --show-error --location --connect-timeout 15 --max-time 120 --retry 2 -o "$1" "$2"
  echo "$3  $1" | sha256sum --check -
}
fetch swb.zip 'https://edge.forgecdn.net/files/9049/693/%5BneedTacz1.1.8%2B%5Dswb2.zip' 95c05c8a58e1fd18a44fd34dbc39220e315a03c9669694661b00a6895bc7b159
fetch mods/lrtactical.jar 'https://cdn.modrinth.com/data/AiwNM9O0/versions/8PKufdk5/lrtactical-neoforge-1.21.1-0.4.4.jar' cd827c46efe61d20fc1fb2aeda1072ecc3e78ca83a2b1ac1516d89863b4dae31
fetch mods/gunsmithlib.jar 'https://edge.forgecdn.net/files/10660/710/gunsmithlib-neoforge-1.21.1-tacz1.2.0_hotfix-7.5.1.jar' 6e7abb09c4cd4159d9b6f399550568eb2406f0295705e5d49183647cb59a6cdd
touch convert.flag
