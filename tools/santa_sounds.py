"""Rebuild Santa's original mono, positional sounds with numpy, scipy and soundfile.

No recordings. Three sung breaths use moving vowel resonances, each with a
different glottal pulse and pitch fall. The bells are clusters of detuned metal
partials, struck in pairs to follow the team's stride.
"""
from pathlib import Path


def render():
    import numpy as np
    from scipy import signal
    import soundfile as sf

    folder = Path(__file__).resolve().parents[1] / "src/main/resources/assets/jugcraft/sounds/santa"
    folder.mkdir(parents=True, exist_ok=True)
    rate = 44100
    rng = np.random.default_rng(1225)

    def clock(length):
        return np.arange(round(rate*length))/rate

    def place(track, sound, when, gain=1):
        start = round(rate*when)
        length = min(len(track)-start, len(sound))
        track[start:start+length] += gain*sound[:length]

    def save(name, sound):
        sound = signal.sosfilt(signal.butter(2, 70, 'highpass', fs=rate, output='sos'), sound)
        sound *= np.clip(clock(len(sound)/rate)[::-1]*22, 0, 1)
        sf.write(folder/(name+".ogg"), .87*sound/np.max(abs(sound)), rate, subtype="VORBIS")

    def ho(length, pitch, lift):
        t = clock(length)
        u = t/length
        def curve(points):
            return np.interp(u, *zip(*points))
        breath = curve([(0,0),(.05,.65),(.12,1),(.26,.16),(.57,.055),(.93,.12),(1,0)])
        voiced = curve([(0,0),(.084,0),(.16,.58),(.25,1),(.41,.93),(.58,.70),(.76,.42),(.93,.10),(1,0)])
        mouth = curve([(0,.33),(.16,.76),(.28,1),(.55,.64),(.87,.05),(1,0)])
        f = pitch*curve([(0,.87),(.12,.93),(.22,lift),(.30,1.06),(.45,1),(.70,.85),(1,.73)])
        f += 1.2*np.sin(31*t) + np.interp(u,np.linspace(0,1,42),rng.normal(0,.9,42))
        phase = np.cumsum(f)/rate
        # A rounded, slightly grainy chest voice. Move from an open vowel to rounded lips.
        air = rng.normal(size=len(t))
        out = np.zeros_like(t)
        for center, width, level in [(366+230*mouth,93,1), (745+144*mouth,108,.53),
                                      (2320-85*mouth,170,.19), (3120,220,.105)]:
            band = signal.iirpeak(np.mean(center), np.mean(center)/(width*1.55), fs=rate)
            out += level*signal.lfilter(*band, air)*breath*2.9
            for n in range(1,46):
                res = width/(width+1j*(n*f-center))
                pulse = np.exp(2j*np.pi*n*phase)
                out += level*voiced*(3/n)**.68*(pulse*res).real
        out += .10*voiced*np.sin(np.pi*phase)
        return np.tanh(.73*out)

    laugh = np.zeros_like(clock(2.49))
    for at, length, pitch, lift, gain in [(0,.56,151,1.17,.93),(.50,.56,136,1.15,1),(.99,.99,113,1.17,1.03)]:
        place(laugh, ho(length,pitch,lift), at, gain)
    dry = laugh.copy()
    for i in range(78):
        delay = rng.uniform(.046,.51)
        place(laugh,dry,delay,.108*np.exp(-delay*8)*rng.choice([-1,1]))
    save("greeting",laugh)

    for variant in range(2):
        bells = np.zeros_like(clock(1.46))
        t = clock(.64)
        for beat, volume in [(0,1),(.245,.35),(.487,.85),(.745,.48)]:
            for root in [1200,1580,1950,2410,2960]:
                for strike in range(3):
                    f = root*rng.uniform(.965,1.035)
                    ring = sum(g*np.sin(2*np.pi*f*r*t+rng.uniform(0,6.28))*np.exp(-t*r*10)
                               for r,g in [(1,.55),(1.024,.32),(1.57,.45),(2.23,.28),(3.08,.14)])
                    ring += .38*rng.normal(size=len(t))*np.exp(-t*120)
                    ring *= 1-np.exp(-t*2300)
                    place(bells,ring,beat+strike*.047+rng.uniform(0,.038),volume/(1+strike*.35))
        save("bells_"+str(variant+1), bells)


if __name__ == "__main__":
    render()
