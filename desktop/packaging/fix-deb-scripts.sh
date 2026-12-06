#!/bin/sh
# Intentionally minimal: Debian/Ubuntu packages keep stock jpackage maintainer
# scripts. Do not rewrite postinst/prerm for WSL — real desktops need normal
# xdg-desktop-menu behavior via Depends: xdg-utils.
echo "No maintainer-script rewrites applied (Debian desktop packaging)."
exit 0
