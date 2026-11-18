# PixelOS-specific additions (one file per ROM base; selected by ANNIBALE_ROM in annibale.mk).

# PixelOS ships the Updater only when IS_OFFICIAL=true. Ship it with our own update feed instead of
# pretending to be official; net.pixelos.build_type must be non-blank or the Updater refuses to check.
PRODUCT_PACKAGES += \
    Updater \
    UpdaterFeedOverlay

PRODUCT_COPY_FILES += \
    vendor/custom/config/permissions/privapp-permissions-custom.xml:$(TARGET_COPY_OUT_SYSTEM_EXT)/etc/permissions/privapp-permissions-custom.xml

PRODUCT_PRODUCT_PROPERTIES += \
    net.pixelos.build_type=unofficial
