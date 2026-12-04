import numpy as np, wave, sys
SR=44100; BPM=66; beat=60/BPM; bar=4*beat
rng=np.random.default_rng(11)
def hz(m): return 440*2**((m-69)/12)
# chord progression (midi notes), 2 bars each -> 16 bars
prog=[[53,60,64,69],[52,59,62,67],[50,57,60,65],[48,55,62,64],
      [53,60,64,67],[57,60,64,71],[50,57,62,65],[55,59,62,64]]
L=int(len(prog)*2*bar*SR)
buf=np.zeros((2*L+SR*8,2))
def add(sig,start,pan=0.5):
    i=int(start*SR); n=len(sig)
    buf[i:i+n,0]+=sig*np.sqrt(1-pan); buf[i:i+n,1]+=sig*np.sqrt(pan)
def tone(f,dur,att,rel,harm=(1,0.12,0.03),detune=0.0):
    n=int((dur+rel)*SR); t=np.arange(n)/SR
    s=sum(a*np.sin(2*np.pi*f*(k+1)*(1+detune)*t) for k,a in enumerate(harm))
    env=np.minimum(1,t/att)
    env*=np.where(t<dur,1,np.exp(-(t-dur)/(rel/4)))
    return s*env
def bell(f,decay=2.2):
    n=int(decay*2.5*SR); t=np.arange(n)/SR
    s=np.sin(2*np.pi*f*t)+0.25*np.sin(2*np.pi*f*2.01*t)*np.exp(-t*3)+0.08*np.sin(2*np.pi*f*3.0*t)*np.exp(-t*5)
    return s*np.exp(-t/decay)*np.minimum(1,t/0.008)
pent=[0,2,4,7,9]
for ci,ch in enumerate(prog):
    t0=ci*2*bar
    for j,m in enumerate(ch):
        for d in (-0.0015,0.0015):
            add(0.06*tone(hz(m),2*bar,1.8,3.0,detune=d), t0, 0.3+0.4*j/3)
    add(0.10*tone(hz(ch[0]-12),2*bar,0.8,2.0,harm=(1,0.2)), t0, 0.5)
    # sparse bell melody, eighth-note grid
    for k in range(16):
        if rng.random()<(0.32 if k%2==0 else 0.12):
            choices=[n for n in range(72,88) if (n-60)%12 in pent or n in [x+12 for x in ch] or n in [x+24 for x in ch]]
            m=int(rng.choice(choices))
            add(0.045*bell(hz(m)), t0+k*beat/2+rng.normal(0,0.01), rng.uniform(0.2,0.8))
# wrap tails for a seamless loop
loop=buf[:L].copy(); loop+=buf[L:2*L]; loop[:len(buf)-2*L]+=buf[2*L:]
# simple stereo reverb: feedback delays over 3 copies, keep the middle
x=np.concatenate([loop,loop,loop]); y=x.copy()
for dl,g in [(0.0297,0.75),(0.0371,0.72),(0.0411,0.7),(0.0437,0.68)]:
    d=int(dl*SR*3.1); c=x.copy()
    for ch_ in (0,1):
        dd=d+ch_*37
        z=np.zeros(len(x))
        # IIR comb via block loop
        for s in range(dd,len(x),dd):
            e=min(s+dd,len(x)); z[s:e]=x[s-dd:e-dd,ch_]+g*z[s-dd:e-dd]
        y[:,ch_]+=0.12*z
out=y[L:2*L]
out=out/np.max(np.abs(out))*0.55
pcm=(out*32767).astype('<i2')
with wave.open(sys.argv[1],'wb') as w:
    w.setnchannels(2); w.setsampwidth(2); w.setframerate(SR); w.writeframes(pcm.tobytes())
print(L/SR,'s')
