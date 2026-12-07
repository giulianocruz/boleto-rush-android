#!/usr/bin/env bash
# Read-only: verify the signed AAB without opening a keystore or uploading it.
set -euo pipefail
if [[ $# != 2 ]]; then
  echo "Usage: $0 app-release.aab bundletool-all.jar" >&2
  exit 2
fi
export LC_ALL=C
aab=$1
bundletool=$2
[[ -f "$aab" && "$aab" == *.aab && -f "$bundletool" ]] || { echo "Expected local AAB and official bundletool JAR" >&2; exit 2; }
expected_cert="${BOLETO_PLAY_UPLOAD_CERT_SHA256:?Set the public upload key SHA-256 from Play Console}"
expected_cert="$(printf '%s' "$expected_cert" | tr -d ':[:space:]' | tr '[:lower:]' '[:upper:]')"
play_max="${BOLETO_PLAY_MAX_VERSION_CODE:?Set the verified highest existing Play version code}"
want_version="${BOLETO_RELEASE_EXPECTED_VERSION:-2.3.16}"
want_code="${BOLETO_RELEASE_EXPECTED_VERSION_CODE:-53}"
[[ "$expected_cert" =~ ^[A-F0-9]{64}$ && "$play_max" =~ ^[0-9]+$ && "$want_code" =~ ^[1-9][0-9]*$ ]] || { echo "Invalid certificate or version input" >&2; exit 2; }

# The upload certificate may be self-signed. Validate JAR integrity and pin
# the leaf certificate registered in Play rather than requiring a CA.
signature="$(jarsigner -J-Duser.language=en -J-Duser.country=US -verify "$aab")"
if ! grep -qx 'jar verified\.' <<< "$signature" ||
    grep -qiE 'unsigned entries|treated as unsigned|jar is unsigned' <<< "$signature"; then
  echo 'FAIL: bundle is unsigned, partly unsigned or invalid' >&2
  exit 1
fi
certs="$(keytool -J-Duser.language=en -J-Duser.country=US -printcert -jarfile "$aab")"
[[ "$(grep -Ec '^Signer #[0-9]+:' <<< "$certs")" == 1 ]] || { echo 'FAIL: expected one signer' >&2; exit 1; }
actual_cert="$(awk '/^[[:space:]]*SHA256:/ {sub(/^.*SHA256:[[:space:]]*/,""); gsub(/:/,""); print toupper($0); exit}' <<< "$certs")"
[[ "$actual_cert" == "$expected_cert" ]] || { echo 'FAIL: signer is not the registered Play upload key' >&2; exit 1; }
java -jar "$bundletool" validate --bundle="$aab"
manifest="$(java -jar "$bundletool" dump manifest --bundle="$aab" --module=base)"
config="$(java -jar "$bundletool" dump config --bundle="$aab")"
python3 - "$aab" "$want_version" "$want_code" "$play_max" "$manifest" "$config" <<'PY'
import hashlib
import re
import struct
import sys
import xml.etree.ElementTree as ET
import zipfile

aab, version, expected_code, play_max, serialized_manifest, config = sys.argv[1:]
root = ET.fromstring(serialized_manifest)
ns = "{http://schemas.android.com/apk/res/android}"
code = int(root.get(ns + "versionCode", "0"))
application = root.find("application")
sdk = root.find("uses-sdk")
if (root.get("package") != "br.com.proximaera.boletorush"
    or root.get(ns + "versionName") != version
    or code != int(expected_code)
    or not int(play_max) < code <= 2100000000
    or application is None or application.get(ns + "debuggable") == "true"
    or sdk is None or sdk.get(ns + "minSdkVersion") != "26"
    or int(sdk.get(ns + "targetSdkVersion", "0")) < 36):
    raise SystemExit("FAIL: identity, variant, app code or target does not qualify")
with zipfile.ZipFile(aab) as archive:
    resources = archive.read("base/resources.pb")
    app_ids = set(re.findall(rb"ca-app-pub-[0-9]{16}~[0-9]{10}", resources))
    unit_ids = set(re.findall(rb"ca-app-pub-[0-9]{16}/[0-9]{10}", resources))
    if (len(app_ids) != 1 or len(unit_ids) != 1
        or any(b"ca-app-pub-3940256099942544" in item for item in app_ids | unit_ids)
        or next(iter(app_ids)).split(b"~")[0] != next(iter(unit_ids)).split(b"/")[0]):
        raise SystemExit("FAIL: production AdMob IDs missing, mismatched or demonstrative")
    libs = [path for path in archive.namelist() if re.search(r"/lib/(arm64-v8a|x86_64)/.+\.so$", path)]
    if libs and "PAGE_ALIGNMENT_16K" not in config:
        raise SystemExit("FAIL: bundle with native libraries does not request 16 KB alignment")
    for lib in libs:
        data = archive.read(lib)
        if data[:5] != b"\x7fELF\x02" or data[5] not in (1, 2):
            raise SystemExit("FAIL: unexpected native library format for " + lib)
        endian = "<" if data[5] == 1 else ">"
        elf = struct.unpack_from(endian + "16sHHIQQQIHHHHHH", data)
        entries = [struct.unpack_from(endian + "IIQQQQQQ", data, elf[5] + i * elf[9])
                   for i in range(elf[10])]
        if not any(p[0] == 1 for p in entries) or any(p[0] == 1 and p[-1] < 16384 for p in entries):
            raise SystemExit("FAIL: native segment does not align to 16 KB: " + lib)

with open(aab, "rb") as bundle:
    sha = hashlib.file_digest(bundle, "sha256").hexdigest()
print(f"PASS: signed {root.get('package')} {version}, code {code}; target {sdk.get(ns + 'targetSdkVersion')}.")
print(f"SHA-256: {sha}")
print("Verified locally. No upload or ad request made.")
PY
