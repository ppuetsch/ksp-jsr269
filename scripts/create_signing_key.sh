#!/usr/bin/env bash
# Usage: scripts/create_signing_key.sh BACKUP_DIRECTORY
#
# Creates a new release signing key and puts it where the release needs it:
#   - the private key and a random passphrase into the repository secrets SIGNING_KEY and SIGNING_PASSWORD,
#   - the public key into signing-key.asc and onto keyserver.ubuntu.com, where Maven Central looks it up,
#   - its fingerprint into README.md and SECURITY.md.
# Neither the private key nor the passphrase is ever printed. A backup of both and a revocation certificate go to
# BACKUP_DIRECTORY, which must not exist yet: move its content into a password manager, then delete it.
set -euo pipefail

readonly REPOSITORY="ppuetsch/ksp-jsr269"
readonly USER_ID="ksp-jsr269 release signing <47553592+ppuetsch@users.noreply.github.com>"
readonly VALIDITY="3y"
readonly KEYSERVER="https://keyserver.ubuntu.com"
readonly PROJECT_DIRECTORY="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
readonly PUBLIC_KEY_FILE_NAME="signing-key.asc"
readonly DOCUMENTS_WITH_FINGERPRINT=("$PROJECT_DIRECTORY/README.md" "$PROJECT_DIRECTORY/SECURITY.md")
readonly FINGERPRINT_PATTERN='[0-9A-F]{4}( [0-9A-F]{4}){9}'

main() {
    local backup_directory="${1:?usage: $0 BACKUP_DIRECTORY}"
    require_new_directory "$backup_directory"
    use_temporary_keyring
    local passphrase fingerprint
    passphrase="$(openssl rand -base64 32)"
    generate_key "$passphrase"
    fingerprint="$(key_fingerprint)"
    back_up "$backup_directory" "$passphrase" "$fingerprint"
    store_secrets "$passphrase" "$fingerprint"
    publish_public_key "$fingerprint"
    record_fingerprint "$fingerprint"
    echo "Done. Fingerprint $(readable "$fingerprint"); backup in $backup_directory"
}

require_new_directory() {
    if [ -e "$1" ]; then
        echo "$1 already exists; choose a new backup directory" >&2
        exit 1
    fi
    mkdir -p "$1"
    chmod 700 "$1"
}

# The key never enters your own keyring; the temporary one is deleted on exit.
use_temporary_keyring() {
    GNUPGHOME="$(mktemp -d)"
    export GNUPGHOME
    trap 'gpgconf --kill gpg-agent >/dev/null 2>&1 || true; rm -rf "$GNUPGHOME"' EXIT
}

generate_key() {
    printf '%s' "$1" | gpg --batch --quiet --pinentry-mode loopback --passphrase-fd 0 \
        --quick-generate-key "$USER_ID" ed25519 sign "$VALIDITY" 2>/dev/null
}

key_fingerprint() {
    gpg --with-colons --list-keys | awk -F: '/^fpr/ { print $10; exit }'
}

export_private_key() {
    printf '%s' "$1" | gpg --batch --pinentry-mode loopback --passphrase-fd 0 --armor --export-secret-keys "$2"
}

back_up() {
    local directory="$1" passphrase="$2" fingerprint="$3"
    export_private_key "$passphrase" "$fingerprint" > "$directory/ksp-jsr269-signing-private-key.asc"
    printf '%s\n' "$passphrase" > "$directory/ksp-jsr269-signing-passphrase.txt"
    cp "$GNUPGHOME/openpgp-revocs.d/$fingerprint.rev" "$directory/ksp-jsr269-signing-revocation.rev"
}

store_secrets() {
    local passphrase="$1" fingerprint="$2"
    export_private_key "$passphrase" "$fingerprint" | gh secret set SIGNING_KEY --repo "$REPOSITORY"
    printf '%s' "$passphrase" | gh secret set SIGNING_PASSWORD --repo "$REPOSITORY"
}

# curl gets a relative file name: the Windows curl of Git Bash cannot open /c/... paths inside its arguments.
publish_public_key() {
    cd "$PROJECT_DIRECTORY"
    gpg --armor --export "$1" > "$PUBLIC_KEY_FILE_NAME"
    curl --fail --silent --show-error --output /dev/null --data-urlencode "keytext@$PUBLIC_KEY_FILE_NAME" "$KEYSERVER/pks/add"
}

record_fingerprint() {
    local readable_fingerprint
    readable_fingerprint="$(readable "$1")"
    for document in "${DOCUMENTS_WITH_FINGERPRINT[@]}"; do
        sed -E -i "s/$FINGERPRINT_PATTERN/$readable_fingerprint/" "$document"
    done
}

readable() {
    echo "$1" | sed -E 's/(.{4})/\1 /g; s/ $//'
}

main "$@"
