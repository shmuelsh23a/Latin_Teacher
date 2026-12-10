#!/bin/sh
# Fetch the annotated datasets the pipeline reads, at the commits recorded in modules.json.
# usage: fetch_sources.sh DIR
set -e
dir=${1:?usage: fetch_sources.sh DIR}
mkdir -p "$dir"
get() {  # repo commit folder [sparse path]
    if [ ! -d "$dir/$3/.git" ]; then
        git clone --filter=blob:none --no-checkout "https://github.com/$1" "$dir/$3"
    fi
    if [ -n "$4" ]; then
        git -C "$dir/$3" sparse-checkout init --cone
        git -C "$dir/$3" sparse-checkout set "$4"
    fi
    git -C "$dir/$3" checkout -q "$2"
}
get PerseusDL/treebank_data bf4334f treebank_data v2.1/Latin
get UniversalDependencies/UD_Latin-PROIEL 56e6e8c UD_Latin-PROIEL
get CIRCSE/LASLA c2e2bb6 LASLA conllup
mkdir -p "$dir/whitaker" "$dir/ag"
get mk270/whitakers-words e958a5b whitaker/whitakers-words
get alpheios-project/grammar-allen-greenough faff261 ag/alpheios
# Stage 7: the published scansion of the verse, and a word list used only to check it.
mkdir -p "$dir/hypotactic" "$dir/macronizer"
if [ ! -f "$dir/hypotactic/data.zip" ]; then
    curl -sSL -o "$dir/hypotactic/data.zip" https://hypotactic.com/hypotactic_data_6_17_2025.zip
fi
get Alatius/latin-macronizer 81f95a1 macronizer/repo
# Roadmap R9: the vowel lengths of the course's words rest on the scansion above, on LASLA, and on the headwords
# of Lewis and Short's dictionary. The Macronizer's list is only measured against them.
mkdir -p "$dir/lewis-short"
get PerseusDL/lexica 1c34cdf lewis-short/repo CTS_XML_TEI/perseus/pdllex/lat/ls
