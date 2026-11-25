#
# SPDX-FileCopyrightText: The LineageOS Project
# SPDX-License-Identifier: Apache-2.0
#
# PixelOS product for annibale.
#

# Inherit from those products. Most specific first.
$(call inherit-product, $(SRC_TARGET_DIR)/product/core_64_bit_only.mk)
$(call inherit-product, $(SRC_TARGET_DIR)/product/full_base_telephony.mk)

# Dolby UI (device.mk default: DolbyAtmos)
TARGET_DOLBY_PACKAGE := LunarisDolby

# CN K90 (2510DRK44C): no eUICC
TARGET_HAS_NO_ESIM := true

# Inherit from generic device
$(call inherit-product, device/xiaomi/annibale/device.mk)

# Boot animation
TARGET_SCREEN_HEIGHT := 2510
TARGET_SCREEN_WIDTH := 1156

# Inherit some common PixelOS stuff.
CUSTOM_BUILD := annibale
$(call inherit-product, vendor/custom/config/common_full_phone.mk)

# Stock HyperOS Camera is bundled by miui-camera.mk (device.mk); do not inherit Lineage Aperture.
PRODUCT_NO_CAMERA := true

PRODUCT_NAME := aosp_annibale
PRODUCT_DEVICE := annibale
# CN Redmi K90 identity on every partition (odm_CN.prop already says Redmi / 2510DRK44C at runtime)
PRODUCT_BRAND := Redmi
PRODUCT_MODEL := 2510DRK44C
PRODUCT_MANUFACTURER := Xiaomi

PRODUCT_GMS_CLIENTID_BASE := android-xiaomi

# No forced stock fingerprint: the build reports its real identity (Android 17, our build id and number).
# Play Integrity spoofing belongs to the root modules (PIF overrides it inside the Google processes).

# Additions (updater feed, diag mode, DeviceControl)
include vendor/annibale/annibale.mk
