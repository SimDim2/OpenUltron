"""Verify a single 16 kHz PCM command against the local profile before transcription."""
import math
import numpy as np

def accept(blob, verifier):
    if not 32000 <= len(blob) <= 480000 or len(blob)%2:
        return False
    samples=np.frombuffer(blob,dtype="<i2").astype(np.float32)/32768
    score=verifier.score(samples)
    return score is not None and math.isfinite(score) and score >= max(0.35,verifier.THRESHOLD)

def recognize(blob, transcribe):
    from ultron import voice_id
    if not voice_id.active():
        return {"status":"unavailable"}
    if not accept(blob,voice_id):
        return {"status":"unverified"}
    samples=np.frombuffer(blob,dtype="<i2").astype(np.float32)/32768
    return {"status":"verified","text":transcribe(samples)}
