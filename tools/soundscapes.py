"""Original looping soundscapes for Kaze. Run from kaze with numpy, scipy and ffmpeg."""
import subprocess
from pathlib import Path
import numpy as np
from scipy.signal import butter, sosfilt
rng = np.random.default_rng(8827)
sr = 32000
out = Path("app/src/main/res/raw")
out.mkdir(parents=True,exist_ok=True)
tau = 2*np.pi

def render(name, y):
    y -= y.mean()
    volume = min(.7/np.max(np.abs(y)), .109/np.std(y))
    y *= volume
    print(name, "peak", round(np.max(abs(y)),3), "rms", round(np.std(y),3))
    subprocess.run(["ffmpeg","-v","error","-y","-f","f32le","-ar",str(sr),"-ac","1","-i","pipe:0","-c:a","libvorbis","-q:a","4",str(out/(name+".ogg"))],input=y.astype("<f4").tobytes(),check=True)

def note(buf, start, freq, attack, decay, gain, overtones):
    t = np.arange(int(sr*min(decay*8,14)))/sr
    env = (1-np.exp(-t/attack))*np.exp(-t/decay)
    env[-500:] *= np.linspace(1,0,500)
    v = sum(w*np.sin(tau*freq*h*t+.05*np.sin(tau*3*t)) for h,w in overtones)
    indices = (int(start*sr)+np.arange(len(t)))%len(buf)
    buf[indices] += gain*env*v

for piece, melody, base in [
 ("moon_strings",[0,7,12,14,16,14,7,4, 2,7,9,14,12,7,4,2, -3,4,7,12,9,7,4,0, -5,2,7,9,14,9,7,2],196),
 ("cedar_bells",[12,9,4,2,7,4,0,-3, 0,7,9,12,16,14,9,7, 9,7,4,2,0,4,7,9, 14,12,7,4,2,4,2,-3],220)]:
    y=np.zeros(sr*48)
    for i,k in enumerate(melody):
        if i%8 in (3,7):continue
        f=base*2**(k/12)
        bell=piece=="cedar_bells"
        shape=[(1,1),(2.01,.19),(3.02,.08),(4.15,.03)] if bell else [(1,1),(2,.28),(3,.16),(4,.06)]
        start=i*1.5+(.65 if i%8==4 else 0)
        note(y,start,f,.15 if bell else .025,1.65 if bell else .93,.46,shape)
        note(y,start+.43,f*1.002,.08,1.8,.12,shape)
        if i%4==0:
            bass=base*2**([0,-5,2,0,-3,0,-5,-5][i//4]/12)/2
            for scale in [1,1.5,2.003]:
                note(y,start-.65,bass*scale,1.3,3.8,.31,[(1,1),(2,.06)])
    render(piece,y+.16*np.roll(y,int(.81*sr)))

def air(lo,hi):
    y=sosfilt(butter(3,[lo,hi],fs=sr,btype="bandpass",output="sos"),rng.normal(size=sr*26))
    y=y[-sr*25:]
    a=np.linspace(0,1,sr)
    y[:sr]=a*y[:sr]+(1-a)*y[-sr:]
    return y[:-sr]/np.std(y[:-sr])
t=np.arange(24*sr)/sr
rain=.57*air(290,2800)+.41*air(2400,8200)+.39*air(94,370)
for i in range(260):
    note(rain,rng.uniform(0,24),rng.uniform(670,2300),.001,.018,rng.uniform(.15,1.25),[(1,1),(1.43,.2)])
render("soft_rain",rain)
ebb=(1+np.cos(tau*t/8+.43*np.sin(tau*t/24)))*.5
render("sea_wash",air(76,460)*(.45+.44*ebb)+air(310,2100)*(.1+.58*ebb**2)+air(2000,5300)*(.045+.32*np.roll(ebb**3,sr)))
render("pine_wind",air(100,560)*(.5+.18*np.sin(tau*t/6)+.14*np.sin(tau*t/8))+air(550,3600)*(.17+.094*np.sin(tau*t/12)))
