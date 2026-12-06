#!/bin/sh
# Soften jpackage DEBIAN postinst/postrm so xdg-desktop-menu failures do not
# leave the package in "not fully installed" state (common on WSL / minimal hosts).
set -eu
PKG_ROOT="${1:?usage: fix-deb-scripts.sh <extracted-deb-root>}"
for script in postinst postrm prerm; do
  SCRIPT="$PKG_ROOT/DEBIAN/$script"
  [ -f "$SCRIPT" ] || continue
  chmod 0755 "$SCRIPT" || true
  if grep -q 'QuickGitNEXT: soft-fail xdg' "$SCRIPT" 2>/dev/null; then
    continue
  fi
  sed -i \
    -e 's/\bxdg-desktop-menu\b/xdg-desktop-menu-qg/g' \
    -e 's/\bupdate-desktop-database\b/update-desktop-database-qg/g' \
    "$SCRIPT" || true
  {
    echo '#!/bin/sh'
    echo '# QuickGitNEXT: soft-fail xdg (no writable system menu dir is OK)'
    echo 'xdg-desktop-menu-qg() { command xdg-desktop-menu "$@" >/dev/null 2>&1 || true; }'
    echo 'update-desktop-database-qg() { command update-desktop-database "$@" >/dev/null 2>&1 || true; }'
    if head -1 "$SCRIPT" | grep -q '^#!'; then
      tail -n +2 "$SCRIPT"
    else
      cat "$SCRIPT"
    fi
  } > "$SCRIPT.tmp"
  mv "$SCRIPT.tmp" "$SCRIPT"
  chmod 0755 "$SCRIPT"
  if ! grep -q "QuickGitNEXT_${script}_OK" "$SCRIPT"; then
    printf '\n# QuickGitNEXT_%s_OK\nexit 0\n' "$script" >> "$SCRIPT"
  fi
done
