"""Draws the logo's lightning out of the logo itself: android/assets/calm.png -> android/assets/bolts.png.
Light comes out of the dark folds between the puffs and stays behind the puffs and the letters; the bolt takes the
deepest way through the folds. Needs scikit-image and Pillow. Run again only when the logo changes.
Cells of bolts.png, each half the size of the logo: columns = the three places, rows = night, day."""
import pathlib,numpy as np
from PIL import Image
from scipy import ndimage as nd
from skimage.graph import route_through_array
root=pathlib.Path(__file__).resolve().parents[1]/'android/assets'
sheet=np.asarray(Image.open(root/'calm.png').convert('RGBA')).astype(float)/255
H=sheet.shape[0]//2;night,day=sheet[:H],sheet[H:2*H]
light=night[...,:3]@[.3,.59,.11];alpha=night[...,3]
# deep = darker than what is around it, or dark at all; the letters and the lit puffs are neither
soft=nd.gaussian_filter(light,1.2);around=nd.gaussian_filter(light*alpha,26)/np.maximum(nd.gaussian_filter(alpha,26),.05)
deep=np.clip((around-soft)*3.2+.25,0,1)*np.clip((.56-soft)/.26,0,1)
inside=nd.binary_erosion(alpha>.95,iterations=9)
yy,xx=np.mgrid[:H,:sheet.shape[1]]
button=(xx-384)**2+(yy-595)**2<62**2
warm=(night[...,0]-night[...,2])>.12
deep*=nd.gaussian_filter((inside&~button).astype(float),2)*(1-.8*nd.gaussian_filter(warm.astype(float),3))
deep=nd.gaussian_filter(deep,.7)
rng=np.random.default_rng(4)
noise=nd.gaussian_filter(rng.random(deep.shape),2.2);noise=(noise-noise.min())/np.ptp(noise)
cost=.05+(1-deep)**2*2.2+noise*1.5+np.where(inside&~button,0,40)
# (where the light is, its reach, the bolt's way, its branches)
places=[((400,345),(150,115),((462,214),(392,262),(352,300),(388,372),(300,412)),((388,372),(500,392))),
        ((640,225),(150,105),((470,232),(560,236),(640,206),(688,214),(706,286)),((640,212),(604,262))),
        ((640,440),(150,120),((700,316),(640,420),(560,470),(478,510),(470,560)),((560,470),(600,560)))]
def way(points):
 out=[]
 for a,b in zip(points,points[1:]):out+=route_through_array(cost,a[::-1],b[::-1],fully_connected=True,geometric=True)[0]
 return out
def strand(points,width):
 m=np.zeros(deep.shape)
 p=way(points);n=len(p)
 for i,(y,x) in enumerate(p):m[y,x]=max(m[y,x],1-.65*i/n)
 return nd.gaussian_filter(m,width)*width*2.5
cells=[]
for base,glowing,bolt in ((night,(.45,.78,1),(.90,.97,1)),(day,(.16,.42,1),(1,1,1))):
 row=[]
 for (cx,cy),(rx,ry),main,side in places:
  near=np.exp(-(((xx-cx)/rx)**2+((yy-cy)/ry)**2))
  core=np.clip(strand(main,1.3)+.7*strand(side,1.0),0,1)
  halo=np.clip(nd.gaussian_filter(core,7)*5,0,1)
  glow=np.clip(near*1.0+halo*.9,0,1)*np.clip(deep*1.5,0,1)
  core*=np.clip(deep*3+.0,0,1)
  a=1-(1-glow*(.9 if base is night else .82))*(1-core)
  mix=(core/np.maximum(a,1e-3))[...,None].clip(0,1)
  rgb=np.array(glowing)*(1-mix)+np.array(bolt)*mix
  img=Image.fromarray((np.dstack([rgb.clip(0,1),a.clip(0,1)])*255).astype('uint8'),'RGBA')
  row.append(img.resize((img.width//2,img.height//2),Image.LANCZOS))
 cells.append(row)
w,h=cells[0][0].size;out=Image.new('RGBA',(w*3,h*2))
for r,row in enumerate(cells):
 for c,i in enumerate(row):out.paste(i,(c*w,r*h))

out.save(root/'bolts.png',optimize=True);print(out.size,(root/'bolts.png').stat().st_size)
