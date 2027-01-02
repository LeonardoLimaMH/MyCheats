# regrava o video do Android com a faixa de legendas em portugues; imagem e audio originais
import subprocess,numpy as np,sys,json
from PIL import Image,ImageDraw,ImageFont
from falas import L
v,O,N=sys.argv[1:4]
W,H=636,360; T=W*H*3//2; F=ImageFont.truetype('fontes/QuattrocentoSans-Regular.ttf',18); Y0=292
def faixa(t):
    im=Image.new('L',(W,H-Y0),0); d=ImageDraw.Draw(im)
    for k,l in enumerate(t.split('|')):
        w=d.textlength(l,font=F); assert w<W-16,(l,w); d.text(((W-w)/2,6+k*24),l,font=F,fill=255)
    return np.asarray(im).astype(np.float32)/255
n,seg=json.load(open('tempos.json'))[v]; B=[faixa(t) for t in L[v]]
q={}
for (a,b),f in zip(seg,B):
    for i in range(a,b): q[i]=(f,min(1,(i-a+1)/5,(b-i)/5))
def muda(x,i):
    x[Y0:H]=16; 
    for p in (0,1):
        c=x.reshape(-1)[W*H+p*W*H//4:W*H+(p+1)*W*H//4].reshape(H//2,W//2); c[Y0//2:]=128
    if i in q: f,k=q[i]; x[Y0:H]=(16+219*f*k).astype(np.uint8)
    return x
D=subprocess.Popen(['ffmpeg','-v','error','-threads','2','-i',f'{O}/{v}.mp4','-fps_mode','passthrough','-f','rawvideo','-pix_fmt','yuv420p','-'],stdout=subprocess.PIPE)
E=subprocess.Popen(['ffmpeg','-v','error','-y','-f','rawvideo','-s',f'{W}x{H}','-pix_fmt','yuv420p','-r','30000/1001','-i','-','-i',f'{O}/{v}.mp4','-map','0:v','-map','1:a?','-c:a','copy','-c:v','libx264','-threads','3','-preset','medium','-crf','18','-profile:v','high','-g','60','-movflags','+faststart',f'{N}/{v}.mp4'],stdin=subprocess.PIPE)
i=0
while True:
    b=D.stdout.read(T)
    if len(b)<T: break
    E.stdin.write(muda(np.frombuffer(b,np.uint8).copy().reshape(-1,W),i).tobytes()); i+=1
E.stdin.close(); E.wait(); print('video',v,'pronto' if i==n else 'INCOMPLETO',flush=True); sys.exit(i!=n or E.returncode)
