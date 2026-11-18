
# ROM-base specific additions (Updater, build type, ...): vendor/annibale/rom/<ANNIBALE_ROM>.mk.
# Another ROM base only needs a sibling file there.
ANNIBALE_ROM ?= pixelos
include vendor/annibale/rom/$(ANNIBALE_ROM).mk
