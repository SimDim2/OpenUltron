import threading,sys,wave,io
from pathlib import Path
import numpy as np
folder=Path.home()/'Downloads/Jarvis-Halo/UltronData/JarvisVoice'
lock=threading.Lock()
model=None
def speak(text):
 global model
 with lock:
  if model is None:
   sys.path.insert(0,str(folder/'libs'))
   from piper_tts import PiperVoice
   model=PiperVoice.load(folder/'bg_BG-dimitar-medium.onnx')
  text=text.replace('Jarvis','Джарвис').replace('Ultron','Джарвис')
  chunks=list(model.synthesize(text[:1600]))
  if not chunks:raise ValueError('No speech')
  return np.concatenate([c.audio_float_array for c in chunks]),chunks[0].sample_rate
def cinematic(x,sr):
 from scipy.signal import butter,sosfilt,resample_poly
 # Lower pitch by 1.65 semitones, retaining a natural speaking rhythm.
 y=resample_poly(x,11,10)
 def band(f,kind):
  return sosfilt(butter(2,f,btype=kind,fs=sr,output="sos"),y)
 y=band(67,"highpass")
 body=band([90,235],"bandpass")
 clarity=band([1750,3700],"bandpass")
 y=y+0.29*body+0.16*clarity
 # Subtle parallel saturation. Clamp drive on quiet inputs.
 peak=max(float(np.max(np.abs(y))),0.08)
 y=y/peak
 y=0.81*y+0.19*np.tanh(2.6*y)
 return y*min(0.94/max(float(np.max(np.abs(y))),1e-6),peak*1.35)

def wav(text):
 x,sr=speak(text)
 x=cinematic(x,sr)
 out=io.BytesIO()
 with wave.open(out,'wb') as w:
  w.setparams((1,2,sr,0,'NONE','NONE'))
  w.writeframes((x.clip(-1,1)*32767).astype('<i2').tobytes())
 return out.getvalue()
