import numpy as np
from scipy.ndimage import map_coordinates,gaussian_filter
from PIL import Image
for k in range(3):
 rng=np.random.default_rng(739+k)
 z,y,x=np.mgrid[-1:1:52j,-1.45:1.15:192j,-2.6:2.6:384j].astype('f')
 d=np.zeros_like(x)-2
 for i in range(23):
  a=rng.uniform(-1.48,1.48)
  r=rng.uniform(.22,.65)*(1-.4*abs(a))
  b=.42-r*rng.uniform(.55,1.35)
  d=np.maximum(d,r-np.sqrt(((x-a)*.82)**2+(y-b)**2+(z-rng.uniform(-.19,.19))**2))
 d=np.minimum(d,.52-y)
 for f in [3,6,12,24,48,96]:
  d+=map_coordinates(rng.normal(size=(48,48,48)).astype('f'),[z*f,y*f,x*f],order=1,mode='wrap')*.18*(3/f)**.78
 density=np.clip(d*7,0,1)*.23
 shadow=np.cumsum(density,axis=1)
 light=np.exp(-.58*shadow)
 tr=np.cumprod(1-density,axis=0)
 alpha=1-tr[-1]
 l=np.clip((density*tr*light).sum(axis=0)/(alpha+.001)*1.6,0,1)
 l=gaussian_filter(l,1.25)
 alpha*=np.clip((2.6-abs(x[0]))*3,0,1)*np.clip((1.15-abs(y[0]))*4,0,1)
 rgba=np.stack([182+73*l,211+44*l,240+15*l,255*gaussian_filter(alpha,1.4)],-1)
 Image.fromarray(rgba.astype('uint8')).save('assets/cloud%d.png'%k)
