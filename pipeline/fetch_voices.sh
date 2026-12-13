#!/bin/sh
# Roadmap R9: fetch the tools and the models that read the course aloud (see speak.py). None of them is in the
# repository, and none goes into the app: only the sound they make does.
# usage: fetch_voices.sh DIR [course|all]
# With "course" what the course's sound is made with is fetched and nothing else: Kokoro 1.0 with its voices
# and kokoro-onnx, about 0.5 GB of Python packages and models. Needs curl, python3 with venv and sha256sum.
# With "all" every voice of the listening page (studies/voices) is fetched, and the recogniser of sounds that
# heard.py holds the course's sound against: eSpeak NG is built from its source, and the other tools and
# models come to about 3.2 GB. Needs git, cmake and a C and a C++ compiler as well. Where libsonic is not
# installed, eSpeak NG's own build fetches it from GitHub at the commit its cmake/deps.cmake names.
# With neither only eSpeak NG is built: two voices of the listening page, and the course's voice until
# 2026-12-12.
# speak.py also needs ffmpeg on the path, which this script does not fetch.
# Afterwards:  LATIN_VOICES=DIR DIR/venv/bin/python pipeline/speak.py course app/packs/readAloud/readaloud
#              LATIN_VOICES=DIR DIR/venv/bin/python pipeline/speak.py page studies/voices     (needs "all")
#              DIR/venv/bin/python pipeline/heard.py DIR/models/wav2vec2-espeak app/packs/readAloud/readaloud \
#                  studies/voices/heard.json                                                   (needs "all")
set -e
dir=${1:?usage: fetch_voices.sh DIR [course|all]}
mode=${2:-}
case "$mode" in
    ""|course|all) ;;
    *) echo "usage: fetch_voices.sh DIR [course|all]" >&2; exit 2 ;;
esac
mkdir -p "$dir"
dir=$(cd "$dir" && pwd)

# eSpeak NG 1.52.0 (GPL 3.0 or later), built from its tag.
if [ "$mode" != course ] && [ ! -x "$dir/espeak/bin/espeak-ng" ]; then
    if [ ! -d "$dir/espeak-src/.git" ]; then
        git clone --filter=blob:none --no-checkout https://github.com/espeak-ng/espeak-ng "$dir/espeak-src"
    fi
    git -C "$dir/espeak-src" checkout -q 4870adfa25b1a32b4361592f1be8a40337c58d6c    # the tag 1.52.0
    cmake -S "$dir/espeak-src" -B "$dir/espeak-src/build" -DCMAKE_BUILD_TYPE=Release \
        -DCMAKE_INSTALL_PREFIX="$dir/espeak" > "$dir/espeak-src/cmake.log"
    cmake --build "$dir/espeak-src/build" > "$dir/espeak-src/build.log"
    cmake --install "$dir/espeak-src/build" > "$dir/espeak-src/install.log"
fi
[ -n "$mode" ] || exit 0

# The Python packages of the neural voices, at the versions the page and the course's sound were made with.
# Only these are named: what they bring with them comes at whatever version pip chooses on the day.
if [ ! -x "$dir/venv/bin/python" ]; then
    python3 -m venv "$dir/venv"
fi
if [ "$mode" = all ]; then
    "$dir/venv/bin/python" -m pip install -q --index-url https://download.pytorch.org/whl/cpu torch==2.15.0
    "$dir/venv/bin/python" -m pip install -q transformers==5.27.0 piper-tts==1.9.0 kokoro-onnx==0.6.1 \
        onnxruntime==1.32.0 numpy==2.5.5 soundfile==0.14.0
else
    "$dir/venv/bin/python" -m pip install -q kokoro-onnx==0.6.1 onnxruntime==1.32.0 numpy==2.5.5
fi

# The models, one request at a time and a second apart, each at a fixed revision; Kokoro's come by the name
# of a release, which could be moved, so their sha256 is checked.
get() {  # url file
    if [ ! -s "$2" ]; then
        mkdir -p "$(dirname "$2")"
        curl -sSfL -A "fetch_voices.sh (curl)" -o "$2.part" "$1"
        mv "$2.part" "$2"
        sleep 1
    fi
}
if [ "$mode" = all ]; then
    # MMS, Latin (Meta; CC BY-NC 4.0)
    mms=https://huggingface.co/facebook/mms-tts-lat/resolve/a19c0ca7d0d3950bc504e9278847d43d52c52ef6
    for f in config.json model.safetensors special_tokens_map.json tokenizer_config.json vocab.json; do
        get "$mms/$f" "$dir/models/mms-tts-lat/$f"
    done
    # Piper voices of two other languages (the voices: MIT; their recordings: CC0, as their model cards say,
    # the Italian one from a base model trained on the Hi-Fi TTS recordings)
    piper=https://huggingface.co/rhasspy/piper-voices/resolve/3aa81dc90fa03bbac332095ba85e1f705d495d13
    for v in it/it_IT/paola/medium/it_IT-paola-medium fi/fi_FI/harri/medium/fi_FI-harri-medium; do
        get "$piper/$v.onnx" "$dir/models/piper/$(basename "$v").onnx"
        get "$piper/$v.onnx.json" "$dir/models/piper/$(basename "$v").onnx.json"
    done
    # A recogniser of sounds (Meta's wav2vec 2.0, facebook/wav2vec2-lv-60-espeak-cv-ft; Apache 2.0): it reads
    # no Latin aloud, heard.py gives it the course's sound to write down
    heard=https://huggingface.co/facebook/wav2vec2-lv-60-espeak-cv-ft/resolve/ae45363bf3413b374fecd9dc8bc1df0e24c3b7f4
    for f in config.json preprocessor_config.json vocab.json pytorch_model.bin; do
        get "$heard/$f" "$dir/models/wav2vec2-espeak/$f"
    done
    sha256sum -c - <<EOF
3173bde9e9ce490fa0f989e413c42f25bc1820c020adc1e6b9b87025b3cfcc5e  $dir/models/wav2vec2-espeak/pytorch_model.bin
d732ab2456c0c017930001dc9af0b41b3b93d25b2eb9740bf9d925508d7d87d0  $dir/models/wav2vec2-espeak/vocab.json
EOF
fi
# Kokoro 1.0 as an ONNX file, with its voices (Apache 2.0): the voices of the course's sound
kokoro=https://github.com/thewh1teagle/kokoro-onnx/releases/download/model-files-v1.0
get "$kokoro/kokoro-v1.0.onnx" "$dir/models/kokoro/kokoro-v1.0.onnx"
get "$kokoro/voices-v1.0.bin" "$dir/models/kokoro/voices-v1.0.bin"
sha256sum -c - <<EOF
7d5df8ecf7d4b1878015a32686053fd0eebe2bc377234608764cc0ef3636a6c5  $dir/models/kokoro/kokoro-v1.0.onnx
bca610b8308e8d99f32e6fe4197e7ec01679264efed0cac9140fe9c29f1fbf7d  $dir/models/kokoro/voices-v1.0.bin
EOF
