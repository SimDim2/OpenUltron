# Bulgarian voice profile for Jarvis Mobile
Replace the custom Mobile/jarvis_bg.py after backing it up. Restart the mobile server to activate. Requires the existing local Bulgarian Dimitar Piper model and libraries, NumPy and SciPy. Model weights are not included. No external speech requests. Pitch and rate are coupled, so speech takes roughly 4% longer.


## Speaker comparison for native clients
Run python install_voice.py PATH_TO_CUSTOM_MOBILE_SERVER NEW_PRIVATE_BACKUP_PATH with the local launcher stopped, then restart. Requires the existing OpenUltron voice_id, user enrollment, local ONNX model and the customized Python server. The authenticated POST /owner-voice accepts raw mono PCM16LE at 16 kHz and returns a transcript only for a matching profile. No files are persisted by this route. Never publish enrollment data, keys or samples. This is a convenience filter, not authentication.
