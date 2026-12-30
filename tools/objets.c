// Dessine en 3D les objets du widget (écouteur et boîtier, formes originales).
// gcc -O3 -march=native -ffast-math tools/objets.c -lm -o /tmp/objets && /tmp/objets 0 > bud.rgba && /tmp/objets 1 > box.rgba
#include <stdio.h>
#include <stdlib.h>
#include <math.h>
#define N 288
#define SS 3
typedef struct {float x,y,z;} V;
static V v(float x,float y,float z){V a={x,y,z};return a;}
static V add(V a,V b){return v(a.x+b.x,a.y+b.y,a.z+b.z);}
static V sub(V a,V b){return v(a.x-b.x,a.y-b.y,a.z-b.z);}
static V mul(V a,float k){return v(a.x*k,a.y*k,a.z*k);}
static float dot(V a,V b){return a.x*b.x+a.y*b.y+a.z*b.z;}
static float len(V a){return sqrtf(dot(a,a));}
static V nrm(V a){return mul(a,1/len(a));}
static float cl(float x){return x<0?0:x>1?1:x;}
static float smin(float a,float b,float k){float h=cl(.5f+.5f*(b-a)/k);return b+(a-b)*h-k*h*(1-h);}
static float ell(V p,V r){float a=len(v(p.x/r.x,p.y/r.y,p.z/r.z)),b=len(v(p.x/(r.x*r.x),p.y/(r.y*r.y),p.z/(r.z*r.z)));return a*(a-1)/b;}
static float cap(V p,V a,V b,float r0,float r1){V d=sub(b,a);float h=cl(dot(sub(p,a),d)/dot(d,d));return len(sub(p,add(a,mul(d,h))))-(r0+(r1-r0)*h);}
static float rbox(V p,V b,float r){V q=v(fabsf(p.x)-b.x+r,fabsf(p.y)-b.y+r,fabsf(p.z)-b.z+r);V m=v(fmaxf(q.x,0),fmaxf(q.y,0),fmaxf(q.z,0));return len(m)+fminf(fmaxf(q.x,fmaxf(q.y,q.z)),0)-r;}
static V rx(V p,float a){float c=cosf(a),s=sinf(a);return v(p.x,c*p.y-s*p.z,s*p.y+c*p.z);}
static V ry(V p,float a){float c=cosf(a),s=sinf(a);return v(c*p.x+s*p.z,p.y,-s*p.x+c*p.z);}
static V rz(V p,float a){float c=cosf(a),s=sinf(a);return v(c*p.x-s*p.y,s*p.x+c*p.y,p.z);}
static int kind,mat;static V loc;   // loc : point dans le repère de l'objet, pour les lumières sous le verre
// matières : 0 blanc brillant, 1 embout souple, 3 verre fumé
static float map(V p){
  if(kind==0){                                   // écouteur galet : coque blanche, hublot de verre fumé
    p=rz(ry(rx(p,.10f),-.30f),.12f);
    V q=sub(p,v(.14f,-.10f,0));
    float body=ell(q,v(.66f,.70f,.44f));
    float neck=cap(p,v(-.20f,.20f,-.10f),v(-.50f,.42f,-.14f),.36f,.22f);
    body=smin(body,neck,.16f);
    float rad=len(v(q.x,q.y*.95f,0));
    float groove=fabsf(rad-.455f)-.014f;
    if(q.z>0) body=fmaxf(body,-fmaxf(groove,-(body+.035f)));
    V t=rz(sub(p,v(-.55f,.46f,-.15f)),.64f);
    float tip=ell(t,v(.21f,.33f,.32f));
    tip=fmaxf(tip,-ell(sub(t,v(-.25f,0,0)),v(.15f,.14f,.14f)));
    loc=q;mat=tip<body?1:(q.z>0&&rad<.45f)?3:0;return fminf(tip,body);
  }
  p=rx(p,.34f);                                   // étui galet : base blanche, couvercle en verre fumé
  float b=smin(ell(p,v(.98f,.62f,.52f)),rbox(p,v(.86f,.50f,.40f),.38f),.14f);
  float seam=fabsf(p.y-.04f)-.013f;
  b=fmaxf(b,-fmaxf(seam,-(b+.05f)));
  loc=p;mat=p.y>.04f?3:0;return b;
}
static float glow(void){                          // lumière verte sous le verre
  if(kind==0){float r=len(v(loc.x,loc.y,0)),a=atan2f(loc.x,loc.y);
    float d=(a>-2.2f&&a<1.75f)?fabsf(r-.25f):fminf(len(v(loc.x-.25f*sinf(-2.2f),loc.y-.25f*cosf(-2.2f),0)),len(v(loc.x-.25f*sinf(1.75f),loc.y-.25f*cosf(1.75f),0)));
    return cl((.052f-d)/.02f)+.42f*expf(-d*d/.012f);}
  float dx=fmaxf(fabsf(loc.x)-.30f,0),dy=loc.y-.25f,d=len(v(dx,dy,0));
  return cl((.034f-d)/.02f)+.42f*expf(-d*d/.008f);
}
int main(int c,char**a){
  kind=atoi(a[1]);unsigned char*o=malloc(N*N*4);
  V L1=nrm(v(-.45f,.85f,.65f)),L2=nrm(v(.8f,.1f,.5f)),E=v(0,0,1);
  for(int j=0;j<N;j++)for(int i=0;i<N;i++){
    float R=0,G=0,B=0,A=0;
    for(int s=0;s<SS*SS;s++){
      float x=((i+(s%SS+.5f)/SS)/N*2-1)*1.12f,y=-((j+(s/SS+.5f)/SS)/N*2-1)*1.12f;
      V p=v(x,y,2);float t=0,d=1;
      for(int k=0;k<140&&t<4;k++){d=map(v(x,y,2-t));if(d<.0012f)break;t+=d*.7f;}
      if(d>=.0012f)continue;
      p.z=2-t;map(p);int m=mat;float gl=m==3?glow():0;float e=.004f;
      V n=nrm(v(map(v(p.x+e,p.y,p.z))-map(v(p.x-e,p.y,p.z)),map(v(p.x,p.y+e,p.z))-map(v(p.x,p.y-e,p.z)),map(v(p.x,p.y,p.z+e))-map(v(p.x,p.y,p.z-e))));
      float ao=0,w=1;for(int k=1;k<6;k++){float h=.05f*k;ao+=w*(h-map(add(p,mul(n,h))));w*=.72f;}ao=cl(1-1.5f*ao);
      float sh=1;for(float q=.04f;q<1.2f;){float h=map(add(p,mul(L1,q)));sh=fminf(sh,cl(.5f+5*h/q));q+=fmaxf(h,.03f);if(sh<.02f)break;}
      float k1=cl(dot(n,L1)*.75f+.25f),k2=cl(dot(n,L2)),up=.5f+.5f*n.y;
      float sp=powf(cl(dot(n,nrm(add(L1,E)))),m==1?18:70),sp2=powf(cl(dot(n,nrm(add(L2,E)))),40),fr=powf(1-cl(n.z),3);
      float r=.95f,g=.955f,b=.97f;if(m==1){r=.60f;g=.61f;b=.64f;}
      float l=(.30f+.24f*up)*ao+.62f*k1*(.35f+.65f*sh)+.10f*k2;
      r=r*l+(m==1?.10f:.35f)*sp+.10f*sp2+.12f*fr*up;g=g*l+(m==1?.10f:.35f)*sp+.10f*sp2+.12f*fr*up;b=b*l+(m==1?.10f:.35f)*sp+.10f*sp2+.13f*fr*up;
      if(m==3){                                  // verre : sombre, reflets nets, lumière intérieure
        float base=.055f+.10f*up*ao,band=cl((n.y*.8f+n.x*-.35f-.38f)/.14f)*cl((.86f-(n.y*.8f+n.x*-.35f))/.10f);
        float ref=.17f*band+.75f*sp+.25f*sp2+.45f*fr;
        r=base*.95f+ref+.27f*gl;g=base+ref+.88f*gl;b=base*1.04f+ref+.42f*gl;
      }
      R+=cl(r);G+=cl(g);B+=cl(b);A+=1;
    }
    unsigned char*q=o+4*(j*N+i);if(A>0){q[0]=255*R/A;q[1]=255*G/A;q[2]=255*B/A;}q[3]=255*A/(SS*SS);
  }
  fwrite(o,1,N*N*4,stdout);return 0;}
