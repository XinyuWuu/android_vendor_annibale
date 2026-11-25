#!/system/bin/sh
# Started by init (devicecontrol_status.rc) when the power HAL changes sys.parts.bypass_state / sys.parts.cool_state:
# DeviceControl's StatusReceiver then updates the notifications, tiles and Settings summaries.
exec /system/bin/cmd activity broadcast --user 0 -n io.github.xinyuwuu.annibale.control/.StatusReceiver >/dev/null 2>&1
