# Product additions for annibale builds: Updater feed, diagnostic builds, DeviceControl.

# ROM-base specific additions (Updater, build type, ...): vendor/annibale/rom/<ANNIBALE_ROM>.mk.
# Another ROM base only needs a sibling file there.
ANNIBALE_ROM ?= pixelos
include vendor/annibale/rom/$(ANNIBALE_ROM).mk

# DeviceControl: Quick Settings tiles (performance, bypass now) and entries in Settings > Battery (performance,
# bypass in games / now, charge limit); no UI of its own.
# Privileged system_ext app with its own SELinux domain devicecontrol_app; updatable with adb install -r.
PRODUCT_PACKAGES += DeviceControl devicecontrol_status default-permissions-devicecontrol.xml
# system_ext policy: DeviceControl lives in system_ext; devicecontrol_app is a coredomain like the device tree's
# parts_app
SYSTEM_EXT_PRIVATE_SEPOLICY_DIRS += vendor/annibale/sepolicy/private

# First-boot diagnostic builds (ANNIBALE_DIAG=true in the environment): debuggable userdebug so adbd starts at
# boot and adb root works, with the builder's adb public key preinstalled (ANNIBALE_DIAG_ADB_KEYS, kept outside
# the tree) so only that machine is authorized after a wipe.
# Without it, PRODUCT_NOT_DEBUGGABLE_IN_USERDEBUG (vendor/lineage) leaves adb off until enabled in Settings,
# which is impossible in a bootloop.
ifeq ($(ANNIBALE_DIAG),true)
# This file is included by aosp_annibale.mk after inherit-product of vendor/custom (-> vendor/lineage common.mk,
# PRODUCT_NOT_DEBUGGABLE_IN_USERDEBUG := true). Resetting the product variable here drops the inherited value,
# so diag userdebug builds stay debuggable without patching vendor/lineage. Check in a diag build:
# ro.debuggable=1 and ro.adb.secure=1 in build.prop.
PRODUCT_NOT_DEBUGGABLE_IN_USERDEBUG :=
ifeq ($(ANNIBALE_DIAG_ADB_KEYS),)
$(error ANNIBALE_DIAG=true needs ANNIBALE_DIAG_ADB_KEYS=/path/to/adbkey.pub)
endif
PRODUCT_ADB_KEYS := $(ANNIBALE_DIAG_ADB_KEYS)
# adbd is only on by default when ro.adb.secure=0 (post_process_props.py); keep key auth (secure=1 from
# vendor/lineage) and turn USB adb on from the first boot instead.
PRODUCT_SYSTEM_PROPERTIES += persist.sys.usb.config=adb
# Recovery: /adb_keys -> /product/... is not mounted there and /data is wiped, so no key can be found.
# Recovery adbd only runs after "Enable ADB" on the phone (physical access): skip auth there.
PRODUCT_SYSTEM_PROPERTIES += ro.adb.secure.recovery=0
endif
