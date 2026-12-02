#!/bin/sh
# Maven Wrapper startup script for Linux/macOS
set -eu

MAVEN_VERSION="3.9.6"
MAVEN_HOME_DIR="${HOME}/.m2/wrapper/dists/apache-maven-${MAVEN_VERSION}"
MAVEN_BIN="${MAVEN_HOME_DIR}/bin/mvn"

if [ ! -x "${MAVEN_BIN}" ]; then
  echo "Downloading Apache Maven ${MAVEN_VERSION}..."
  mkdir -p "${HOME}/.m2/wrapper/dists"
  TMP_ZIP="/tmp/apache-maven-${MAVEN_VERSION}-bin.zip"
  URL="https://repo.maven.apache.org/maven2/org/apache/maven/apache-maven/${MAVEN_VERSION}/apache-maven-${MAVEN_VERSION}-bin.zip"
  if command -v curl >/dev/null 2>&1; then
    curl -fsSL "${URL}" -o "${TMP_ZIP}"
  elif command -v wget >/dev/null 2>&1; then
    wget -qO "${TMP_ZIP}" "${URL}"
  else
    echo "ERROR: curl or wget is required to download Maven." >&2
    exit 1
  fi
  unzip -q -o "${TMP_ZIP}" -d "${HOME}/.m2/wrapper/dists"
  rm -f "${TMP_ZIP}"
  chmod +x "${MAVEN_BIN}"
fi

exec "${MAVEN_BIN}" "$@"
