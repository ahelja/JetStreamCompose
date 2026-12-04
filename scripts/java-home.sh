#!/usr/bin/env bash
# Stampa il percorso di un JDK 17 utilizzabile da Gradle 8.10.2 / AGP 8.8.
# Ordine: JAVA_HOME -> java nel PATH -> percorsi noti -> java_home (macOS).
# Se non trova nulla esce con codice 1 e non stampa niente.
set -u

is_jdk17() {
  [ -x "$1/bin/java" ] || return 1
  local version major
  version=$("$1/bin/java" -version 2>&1 | awk -F'"' '/version/ {print $2; exit}') || return 1
  [ -n "$version" ] || return 1
  major=${version%%.*}
  if [ "$major" = "1" ]; then
    major=$(printf '%s' "$version" | cut -d. -f2)
  fi
  [ "$major" = "17" ]
}

# 1) JAVA_HOME, se punta gia' a un JDK 17
if [ -n "${JAVA_HOME:-}" ] && is_jdk17 "$JAVA_HOME"; then
  printf '%s\n' "$JAVA_HOME"
  exit 0
fi

# 2) java nel PATH, risolvendo eventuali symlink (SDKMAN, update-alternatives)
if command -v java >/dev/null 2>&1; then
  java_bin=$(command -v java)
  while [ -L "$java_bin" ]; do
    dir=$(cd -P "$(dirname "$java_bin")" && pwd)
    java_bin=$(readlink "$java_bin")
    case "$java_bin" in
      /*) ;;
      *) java_bin="$dir/$java_bin" ;;
    esac
  done
  home=$(cd -P "$(dirname "$java_bin")/.." && pwd)
  if is_jdk17 "$home"; then
    printf '%s\n' "$home"
    exit 0
  fi
fi

# 3) percorsi noti: Linux/Codespaces, SDKMAN, Homebrew
for home in \
  /usr/lib/jvm/java-17-openjdk-* \
  /usr/lib/jvm/msopenjdk-17-* \
  /usr/local/sdkman/candidates/java/17.* \
  "${HOME:-/root}"/.sdkman/candidates/java/17.* \
  /opt/homebrew/opt/openjdk@17 \
  /usr/local/opt/openjdk@17 \
  /opt/java/openjdk; do
  if [ -d "$home" ] && is_jdk17 "$home"; then
    printf '%s\n' "$home"
    exit 0
  fi
done

# 4) macOS: java_home
if [ "$(uname -s)" = "Darwin" ] && [ -x /usr/libexec/java_home ]; then
  if home=$(/usr/libexec/java_home -v 17 2>/dev/null); then
    if is_jdk17 "$home"; then
      printf '%s\n' "$home"
      exit 0
    fi
  fi
fi

exit 1
