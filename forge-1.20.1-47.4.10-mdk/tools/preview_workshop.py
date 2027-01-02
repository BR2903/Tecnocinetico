"""Vista del Taller de Exoesqueletos completo (sus dos mitades) por cuatro lados: python tools/preview_workshop.py <salida.png>"""
import json,math,sys
import numpy as np
from PIL import Image
A='src/main/resources/assets/tecnocinetico/'
quads=[]
for n,dy in (("exo_workshop",0),("exo_workshop_top",16)):
    m=json.load(open(A+f'models/block/{n}.json')); t=np.array(Image.open(A+f'textures/block/{n}.png').convert('RGBA'))
    for e in m['elements']:
        x0,y0,z0=e['from'];x1,y1,z1=e['to'];y0+=dy;y1+=dy
        P={'north':((x1,y1,z0),(x0,y1,z0),(x1,y0,z0)),'south':((x0,y1,z1),(x1,y1,z1),(x0,y0,z1)),'west':((x0,y1,z0),(x0,y1,z1),(x0,y0,z0)),
           'east':((x1,y1,z1),(x1,y1,z0),(x1,y0,z1)),'up':((x0,y1,z0),(x1,y1,z0),(x0,y1,z1)),'down':((x0,y0,z1),(x1,y0,z1),(x0,y0,z0))}
        for f,d in e['faces'].items(): quads.append((P[f],d['uv'],t,{'north':.8,'south':.8,'east':.6,'west':.6,'up':1,'down':.5}[f]))
def view(yaw,pitch,W=520,H=860,sc=17):
    im=np.zeros((H,W,3),np.uint8)+np.array([58,60,66],np.uint8); zb=np.full((H,W),1e9)
    cy,sy,cp,sp=math.cos(yaw),math.sin(yaw),math.cos(pitch),math.sin(pitch)
    def pr(p):
        x,y,z=p[0]-8,p[1]-20,p[2]-8
        X=-(x*cy+z*sy); Z=-x*sy+z*cy           # mira desde el norte
        return np.array([W/2+X*sc, H/2-(y*cp+Z*sp)*sc, Z*cp-y*sp])
    for (o,u,v),uv,t,l in quads:
        o,u,v=pr(o),pr(u),pr(v); a,b=u-o,v-o; det=a[0]*b[1]-a[1]*b[0]
        if abs(det)<1e-6: continue
        c=[o,o+a,o+b,o+a+b]; xs=[q[0] for q in c]; ys=[q[1] for q in c]
        X,Y=np.meshgrid(np.arange(max(0,int(min(xs))),min(W,int(max(xs))+2)),np.arange(max(0,int(min(ys))),min(H,int(max(ys))+2)))
        if X.size==0: continue
        dx,dy=X+.5-o[0],Y+.5-o[1]; s=(dx*b[1]-dy*b[0])/det; r=(a[0]*dy-a[1]*dx)/det; z=o[2]+s*a[2]+r*b[2]
        ok=(s>=0)&(s<1)&(r>=0)&(r<1)&(z<zb[Y,X]); 
        tx=((uv[0]+s*(uv[2]-uv[0]))*8).astype(int).clip(0,127); ty=((uv[1]+r*(uv[3]-uv[1]))*8).astype(int).clip(0,127)
        zb[Y[ok],X[ok]]=z[ok]; im[Y[ok],X[ok]]=(t[ty[ok],tx[ok],:3]*min(1,l*1.15)).clip(0,255).astype(np.uint8)
    return Image.fromarray(im)
vs=[view(0,.0),view(.6,.35),view(-.7,.3),view(math.pi+.5,.3)]
o=Image.new('RGB',(520*4,860)); [o.paste(v,(520*i,0)) for i,v in enumerate(vs)]; o.save(sys.argv[1])
