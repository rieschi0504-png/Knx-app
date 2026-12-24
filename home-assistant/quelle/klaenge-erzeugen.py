import numpy as np, subprocess, json, os
SR=44100
rng=np.random.default_rng(3)
def T(d): return np.arange(int(SR*d))/SR
def glocke(f,d,teile,abkl,att=.002):
    t=T(d);y=np.zeros_like(t)
    for r,a,k in teile:
        for v in(-.0007,.0007): y+=.5*a*np.sin(2*np.pi*f*r*(1+v)*t+rng.uniform(0,6))*np.exp(-t*k/abkl)
    return y*np.minimum(1,t/att)
KIRCHE=[(.5,.7,.6),(1,1,1),(1.19,.7,1.3),(1.5,.45,1.6),(2,.8,1.7),(2.51,.3,2.6),(3.01,.25,3),(4.1,.18,4.5),(5.4,.1,6)]
RÖHRE=[(1,1,1),(2,.55,1.5),(2.99,.3,2.2),(4.02,.18,3.2),(5.4,.1,5)]
STAB=[(1,1,1),(2.76,.3,3.5),(5.4,.12,8)]
def mix(teile,l=None):
    n=max(int(s*SR)+len(y) for s,y in teile);n=max(n,int((l or 0)*SR));o=np.zeros(n)
    for s,y in teile:i=int(s*SR);o[i:i+len(y)]+=y
    return o
def hall(y,d=1.1,a=.22):
    n=int(SR*d);ir=rng.standard_normal(n)*np.exp(-np.arange(n)/SR*5/d);ir[:int(.012*SR)]=0
    m=len(y)+n;w=np.fft.irfft(np.fft.rfft(y,m)*np.fft.rfft(ir,m),m);w*=np.abs(y).max()/np.abs(w).max()
    return np.concatenate([y,np.zeros(n)])+a*w
def ab(y,l,aus=.5):
    y=y[:int(l*SR)].copy();k=int(aus*SR);y[-k:]*=np.linspace(1,0,k)**1.5;return y
def schreib(name,y,peak=.82):
    y=np.concatenate([np.zeros(int(.15*SR)),y]);y=np.tanh(y/np.abs(y).max()*1.15);y=y/np.abs(y).max()*peak
    p=subprocess.run(['ffmpeg','-y','-loglevel','error','-f','s16le','-ar',str(SR),'-ac','1','-i','-','-c:a','libmp3lame','-b:a','80k',f'klaenge/{name}.mp3'],input=(y*32767).astype('<i2').tobytes());assert p.returncode==0
    return round(len(y)/SR,2)
D={}
hz=lambda n:440*2**((n-69)/12)
# zählende Klänge: 1 bis 12 Schläge
def zaehl(name,schlag,ab_s,fest_teil=None,nach=2.6):
    f=fest_teil[1] if fest_teil else 0;L=[]
    for n in range(1,13):
        t=([(0,fest_teil[0])] if fest_teil else [])+[(f+i*ab_s,schlag) for i in range(n)]
        ende=f+(n-1)*ab_s+nach
        L.append(schreib(f'{name}-{n}',ab(hall(mix(t)),ende,1.2)))
    D[name]=dict(fest=round(L[0]-ab_s,2),schlag=ab_s)
zaehl('kirche',glocke(196,4,KIRCHE,1.3),2.0,nach=3.6)
# Westminster: gemeinfreie Melodie, vier Phrasen
e,d,c,g=hz(68),hz(66),hz(64),hz(59);ph=[(e,d,c,g),(c,e,d,g),(c,d,e,c),(e,c,d,g)]
w=[];t=0
for p in ph:
    for i,x in enumerate(p):w.append((t,.7*glocke(x,3,RÖHRE,1.1)));t+=.62 if i<3 else 1.15
zaehl('westminster',glocke(hz(52),4,KIRCHE,1.2),1.9,(mix(w),t+.5),nach=3.4)
def ruf(f,l):
    t=T(l);h=np.sin(np.pi*np.clip(t/l,0,1))**.6;return h*(np.sin(2*np.pi*f*t)+.22*np.sin(4*np.pi*f*t)+.06*np.sin(6*np.pi*f*t)+.03*rng.standard_normal(len(t)))
zaehl('kuckuck',mix([(0,ruf(hz(79),.24)),(.33,ruf(hz(75),.38))]),1.25,nach=1.6)
def eins(n,y,l,aus=.8,**k):D[n]=dict(fest=schreib(n,ab(hall(y,**k),l,aus)),schlag=0)
eins('aufzug',glocke(hz(81),2.6,STAB,.75),2.4)
eins('dingdong',mix([(0,glocke(hz(76),2.6,RÖHRE,.6)),(.62,glocke(hz(72),3,RÖHRE,.75))]),3.2)
eins('bahnhof',mix([(i*.42,glocke(hz(n),2.6,STAB,.7)) for i,n in enumerate((67,72,76))]),3.4)
eins('klangschale',glocke(262,7,[(1,1,.35),(2.71,.5,.7),(5.1,.2,1.4),(8.2,.07,3)],1,att=.02),6.5,2.5)
eins('harfe',mix([(i*.11,.8*glocke(hz(n),2.4,[(1,1,1),(2,.4,2),(3,.15,3)],.55)) for i,n in enumerate((60,64,67,72,76,79,84))]),3.4)
def piep(f,l):t=T(l);return np.sign(np.sin(2*np.pi*f*t))*.3*np.minimum(1,np.minimum(t,l-t)/.003)+.7*np.sin(2*np.pi*f*t)*np.minimum(1,np.minimum(t,l-t)/.003)
eins('digital',mix([(0,piep(2048,.07)),(.13,piep(2048,.07))]),.9,.2,a=.05)
def schelle():
    t=T(.35);return sum(rng.uniform(.4,1)*np.sin(2*np.pi*f*t+rng.uniform(0,6)) for f in rng.uniform(4200,9000,14))*np.exp(-t*rng.uniform(16,22))*np.minimum(1,t/.004)
s=[];t=0
for k in range(5):
    for o,a in((0,1),(.2,.6),(.3,.6)):s.append((t+o,a*schelle()))
    t+=.42
eins('schlitten',mix(s),2.9,.6,a=.12)
json.dump(D,open('klaenge.json','w'),ensure_ascii=False,indent=1);print(json.dumps(D))
