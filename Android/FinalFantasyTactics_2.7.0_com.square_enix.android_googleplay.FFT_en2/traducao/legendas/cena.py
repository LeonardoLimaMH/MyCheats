# troca texto escrito sobre a cena: mede a mascara das letras, preenche com o fundo e escreve em portugues
import subprocess,numpy as np,sys
from PIL import Image,ImageDraw,ImageFont,ImageFilter
O,N=sys.argv[2:4]; W,H=636,360; T=W*H*3//2
IS='fontes/InstrumentSerif-Regular.ttf'; FO='fontes/Fondamento-Regular.ttf'; EB='fontes/EBGaramond.ttf'
S={'08':[
(25,150,55,100,(20,138,310,178),'Ramza e sua irmã não foram mais vistos.',IS,20),
(178,335,230,280,(20,122,300,190),'Orran Durai foi deixado para refletir sobre|a marca que eles deixaram na página da história.',IS,20),
(328,682,370,600,(20,182,350,270),'"Não sei o que traz alegria aos homens.|Sei menos ainda o que os leva a grandes feitos,|ou quais legados eles esperam deixar."',IS,20),
(676,892,720,860,(18,58,340,126),'"Mas uma coisa eu sei:|O verdadeiro herói desta história foi o homem esquecido."',IS,20),
(922,1222,980,1150,(345,198,595,289),'Orran iria passar|a próxima meia década anotando|tudo o que ele testemunhou.',IS,20),
(1228,1580,1300,1480,(22,203,370,286),'Com seu trabalho completo, Orran apresentou seu relato,|os Papéis de Durai, perante o Conselho Clemensiano,|reunido para escolher um novo Alto Confessor.',IS,19),
(1560,1885,1620,1820,(305,196,622,289),'A Igreja, temendo acima de tudo|a revelação da verdade, prendeu Orran|como herege e o queimou na fogueira.',IS,20),
(1866,2188,1930,2130,(16,34,345,126),'Calada a pena que os escreveu, os Papéis ficaram|escondidos por longos séculos, esquecidos até mesmo|pela própria Igreja que os havia ocultado.',IS,20),
(2178,2590,2260,2500,(16,112,390,206),'Mas eu descobri a verdade, e assim vou divulgá-la para que todos|possam ver. Que as suas obras possam orientar as gerações|futuras, e que seu nome possa receber a honra devida.',IS,19),
(2670,2850,2740,2790,(335,126,580,192),'Arazlam Durai|Autor da História do Herói do Zodíaco',IS,20)],
'09':[
(42,222,80,170,(50,160,585,200),'Com a espada em mãos, o guerreiro aperta a pedra ao peito',FO,22),
(228,424,265,370,(100,160,540,200),'Em sua espada estão gravadas suas memórias',FO,22),
(424,560,465,535,(130,160,510,200),'Na pedra, sua habilidade endurecida',FO,22),
(660,820,690,790,(80,160,560,200),'Pela espada reconhecido, pela pedra revelado',FO,22),
(820,940,845,905,(130,158,520,204),'Sua história agora será contada',FO,24),
(1100,1372,1160,1290,(50,152,600,210),'A História do Herói do Zodíaco',FO,32)],
'10':[(88,194,135,160,(100,134,540,184),'SQUARE ENIX APRESENTA',EB,24)]}
def caixa(a,r):
    a=np.pad(a,[(0,0)]*(a.ndim-2)+[(r+1,r),(r+1,r)],mode='edge').astype(np.float32); c=a.cumsum(-1).cumsum(-2); k=2*r+1
    return (c[...,k:,k:]-c[...,:-k,k:]-c[...,k:,:-k]+c[...,:-k,:-k])/(k*k)
def caixa0(a,rx,ry):
    a=np.pad(a,[(0,0)]*(a.ndim-2)+[(ry+1,ry),(rx+1,rx)]).astype(np.float64); c=a.cumsum(-1).cumsum(-2); x=2*rx+1;y=2*ry+1
    return c[...,y:,x:]-c[...,:-y,x:]-c[...,y:,:-x]+c[...,:-y,:-x]
def dil(m,r): return caixa0(m,r,r)>.5
def preenche(y,m):
    # convolucao normalizada, do raio menor ao maior
    o=y.astype(np.float32).copy(); falta=m.copy(); ok=~m
    for rx,ry in ((2,2),(3,4),(5,7),(9,12),(20,20),(60,40)):
        p=caixa0(ok,rx,ry); s=caixa0(np.where(ok,y,0),rx,ry); k=falta&(p>=3); o=np.where(k,s/np.maximum(p,1),o); falta=falta&~k
    s=caixa(o,1); return np.where(m,s,o)
def le(v,a,b):
    r=subprocess.run(['ffmpeg','-v','error','-ss',str(max(0,(a-.5))*1001/30000),'-i',f'{O}/{v}.mp4','-frames:v',str(b-a),'-fps_mode','passthrough','-f','rawvideo','-pix_fmt','yuv420p','-'],capture_output=True).stdout
    return np.frombuffer(r,np.uint8).reshape(-1,T).copy()
def texto(t,fn,tam,cx,cy,esc=1,lim=(20,616)):
    while True:
        F=ImageFont.truetype(fn,round(tam*esc)); L=t.split('|'); w=[F.getlength(l) for l in L]
        if max(w)<=lim[1]-lim[0]: break
        tam-=1
    cx=min(max(cx,lim[0]+max(w)/2),lim[1]-max(w)/2); h=F.size*1.12
    if cy+h*len(L)/2>287 and cy<290: cy=287-h*len(L)/2
    im=Image.new('L',(W,H)); d=ImageDraw.Draw(im)
    for k,l in enumerate(L): d.text((cx,cy+(k-(len(L)-1)/2)*h),l,font=F,fill=255,anchor='mm')
    so=im.filter(ImageFilter.MaxFilter(3)).filter(ImageFilter.GaussianBlur(1.6 if fn!=IS else 2.2))
    return np.asarray(im,np.float32)/255,np.clip(np.asarray(so,np.float32)/255*(1.5 if fn==IS else 1),0,1)
def troca(v,e):
    a,b,g0,g1,(x0,y0,x1,y1),t,fn,tam=e; X=le(v,a,b); n=len(X); Y=X[:,:W*H].reshape(n,H,W)
    p=12; R=Y[:,y0-p:y1+p,x0-p:x1+p] if x0>=p else Y[:,y0-p:y1+p,:x1+p]; ox=max(x0-p,0); oy=y0-p
    tz=v=='09' and a==1100; C=R.astype(np.float32)-caixa(R,11 if tz else 7); M=C[g0-a:g1-a].mean(0); z=np.zeros_like(M,bool); z[p:-p,x0-ox:x1-ox]=1
    core=(M>(max(2.5,.14*np.percentile(M[z],99)) if tz else max(8,.3*np.percentile(M[z],99))))&z
    # so linhas com bastante letra
    lin=core.sum(1)>6; core&=dil(lin[:,None].repeat(core.shape[1],1),1)
    m=dil(core,4 if tz else 3); yy,xx=np.nonzero(core); cx=(xx.min()+xx.max())/2+ox; cy=(yy.min()+yy.max())/2+oy
    al=np.array([c[core].mean() for c in C]); ref=np.median(al[g0-a:g1-a]); al=np.clip(al/ref,0,1); al=np.median(np.stack([np.roll(al,k) for k in range(-2,3)]),0)
    # fora do trecho cheio, sobe e desce sem voltar
    al[:g0-a]=np.minimum.accumulate(al[:g0-a][::-1])[::-1]; al[g1-a:]=np.minimum.accumulate(al[g1-a:]); al[g0-a:g1-a]=np.maximum(al[g0-a:g1-a],.9)
    if tz: al=np.interp(np.arange(a,b),[1108,1150,1290,1366],[0,1,1,0])
    br=np.array([np.percentile(r[core],75) for r in R]); bref=np.median(br[g0-a:g1-a])
    im,so=texto(t,fn,tam,cx,cy); im2=im[::2,::2]; out=X.copy()
    for i in range(n):
        if al[i]<.04: continue
        y=out[i,:W*H].reshape(H,W); rr=slice(oy,oy+R.shape[1]),slice(ox,ox+R.shape[2])
        k=1 if tz else min(1,al[i]*4); f=preenche(R[i],m); base=y.astype(np.float32); base[rr]=base[rr]*(1-k)+f*k
        base=base*(1-.55*so*al[i])+16*.55*so*al[i]; y[:]=np.clip(base*(1-im*al[i])+bref*im*al[i],0,255)
        for c in range(2):
            u=out[i,W*H+c*W*H//4:W*H+(c+1)*W*H//4].reshape(H//2,W//2); ur=u[oy//2:(oy+R.shape[1])//2,ox//2:(ox+R.shape[2])//2]; mm=m[oy%2::2,ox%2::2][:ur.shape[0],:ur.shape[1]]; ur=ur[:mm.shape[0],:mm.shape[1]]
            ur[:]=np.where(mm,ur*(1-k)+preenche(ur,mm)*k,ur); q=u*(1-.5*so[::2,::2]*al[i])+128*.5*so[::2,::2]*al[i]; u[:]=q*(1-im2*al[i])+128*im2*al[i]
    return a,out
def zodiaco(A,B):
    X=le('10',A,B); im0=None
    for i in range(len(X)):
        n=A+i; y=X[i,:W*H].reshape(H,W); w=353-(n-1120)*1.171; cy=156+(n-1120)*.043; x0,x1=int(317-w/2-10),int(317+w/2+10); y0,y1=int(cy-20),int(cy+20)
        r=y[y0-8:y1+8,x0-8:x1+8]; c=caixa(r,9)-r; m=c>7; m[:8]=m[-8:]=0; al=float(np.clip(np.percentile(c,98)/95,0,1)) if n<1200 else 0
        if n>=1202 or n<1108: continue
        f=preenche(r,dil(m,2)); r[:]=f
        F=ImageFont.truetype(EB,80); t='A História do Herói do Zodíaco'; 
        if im0 is None:
            l=F.getlength(t); im0=Image.new('L',(int(l)+8,110)); ImageDraw.Draw(im0).text((4,55),t,font=F,fill=255,anchor='lm')
        e=w*1.18/im0.width; g=Image.new('L',(W,H)); g.paste(im0.resize((round(im0.width*e),round(im0.height*e)),Image.LANCZOS),(round(317-im0.width*e/2),round(cy-im0.height*e/2)))
        g=np.asarray(g,np.float32)/255*al; y[:]=np.clip(y*(1-g)+18*g,0,255)
        for k in range(2):
            u=X[i,W*H+k*W*H//4:W*H+(k+1)*W*H//4].reshape(H//2,W//2); u[:]=u*(1-g[::2,::2])+128*g[::2,::2]
    return A,X
def logo(A,B):
    X=le('09',A,B); K=4
    def pal(t,w,h):
        F=ImageFont.truetype('fontes/MarcellusSC-Regular.ttf',15*K); l=F.getlength(t); im=Image.new('L',(int(l)+12,22*K)); ImageDraw.Draw(im).text((6,11*K),t,font=F,fill=255,anchor='lm',stroke_width=1); bb=im.getbbox(); return im.crop((bb[0],0,bb[2],22*K)).resize((round(w),round(h)),Image.LANCZOS)
    Q=[1418,1424,1430,1436,1442,1450]; J=lambda n,*v: float(np.interp(n,Q,v))
    for i in range(len(X)):
        n=A+i
        if n<1416: continue
        y=X[i,:W*H].reshape(H,W); top=J(n,234,231,224.7,218,210.7,207.5); l=J(n,256,256,256,257.7,259,260); e=J(n,253,252,251,244,236.7,234)/234
        for t,a,b,c0,wd in (('A Guerra',-2,121,64,84),('dos Leões',135.5,235,184,90)):
            x0,x1=round(l+a*e),round(l+b*e); y0,y1=round(top+2),round(top+15*e-.5); r=y[y0:y1,x0:x1]; lo,hi=np.percentile(r,25),np.percentile(r,96)
            if hi-lo<12: continue
            m=dil(r>lo+(hi-lo)*.28,1); base=preenche(r,m) if (~m).sum()>20 else np.full(r.shape,lo,np.float32); base=np.minimum(base,lo+(hi-lo)*.35)
            p=pal(t,wd*e,22*e); g=Image.new('L',(W,H)); g.paste(p,(round(l+c0*e-p.width/2),round(top+8.2*e-p.height/2))); g=np.asarray(g,np.float32)[y0:y1,x0:x1]/255; r[:]=np.clip(base*(1-g)+hi*g,0,255)
    return A,X
if __name__=='__main__':
    v=sys.argv[1]; n={'08':2898,'09':2047,'10':5195}[v]
    # junta as trocas; trechos que se cruzam sao combinados pela diferenca
    P=[troca(v,e) for e in S[v]]+([logo(1410,n)] if v=='09' else [zodiaco(1100,1206)] if v=='10' else [])
    D=subprocess.Popen(['ffmpeg','-v','error','-i',f'{O}/{v}.mp4','-fps_mode','passthrough','-f','rawvideo','-pix_fmt','yuv420p','-'],stdout=subprocess.PIPE)
    E=subprocess.Popen(['ffmpeg','-v','error','-y','-f','rawvideo','-s',f'{W}x{H}','-pix_fmt','yuv420p','-r','30000/1001','-i','-','-i',f'{O}/{v}.mp4','-map','0:v','-map','1:a?','-c:a','copy','-c:v','libx264','-threads','3','-preset','medium','-crf','18','-profile:v','high','-g','60','-movflags','+faststart',f'{N}/{v}.mp4'],stdin=subprocess.PIPE)
    i=0
    while True:
        b=D.stdout.read(T)
        if len(b)<T: break
        x=np.frombuffer(b,np.uint8); C=[o[i-a] for a,o in P if a<=i<a+len(o)]
        if len(C)==1: x=C[0]
        elif C:
            d=[c.astype(np.int16)-x for c in C]; q=d[0]
            for w in d[1:]: q=np.where(np.abs(w)>np.abs(q),w,q)
            x=np.clip(x+q,0,255).astype(np.uint8)
        E.stdin.write(x.tobytes()); i+=1
    E.stdin.close(); E.wait(); print('video',v,'pronto' if i==n else 'INCOMPLETO',flush=True); sys.exit(i!=n or E.returncode)
