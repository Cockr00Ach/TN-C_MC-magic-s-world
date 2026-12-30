package com.tnc.tnc.magic.free.client;

import java.io.*;
import java.nio.file.*;
import java.util.*;

/** Local log-mel spectrograms. No transcript or raw waveform is needed for template matching. */
final class SpellEcho {
    private static final int BANDS=24, FFT=512, HOP=240;
    static final List<String> PREFIX=List.of("齐发","巨大","急速","强化","持久","震荡","连续");
    record Sample(String word,float[][] frames) {}
    private static final double[] window=new double[400], cosine=new double[256], sine=new double[256];
    private static final int[] edge=new int[BANDS+2];
    static {
        for(int i=0;i<400;i++) window[i]=.5-.5*Math.cos(2*Math.PI*i/399);
        for(int i=0;i<256;i++){ cosine[i]=Math.cos(Math.PI*i/256); sine[i]=Math.sin(Math.PI*i/256); }
        for(int i=0;i<edge.length;i++) edge[i]=(int)Math.round((800*Math.pow(10,i/(double)(BANDS+1))-700)*FFT/16000);
    }
    static float[][] extract(byte[] pcm,int rate){
        int n=(int)((pcm.length/2L)*16000/rate);
        if(n<3200||n>96000)return null;
        double[] x=new double[n];
        for(int i=0;i<n;i++){
            int a=(int)(i*(long)rate/16000),b=(int)((i+1L)*rate/16000);
            if(rate<32000){
                double frac=i*(double)rate/16000-a;
                b=Math.min(pcm.length/2-1,a+1);
                x[i]=((pcm[a*2]&255)+(pcm[a*2+1]<<8))*(1-frac)+((pcm[b*2]&255)+(pcm[b*2+1]<<8))*frac;
            }else for(int j=a;j<b;j++)x[i]+=((pcm[j*2]&255)+(pcm[j*2+1]<<8))/(double)(b-a);
        }
        int count=(n-400)/HOP+1;
        double[] rms=new double[count]; double peak=0;
        for(int i=0;i<count;i++){
            for(int j=i*HOP;j<i*HOP+400;j++) rms[i]+=x[j]*x[j];
            peak=Math.max(peak,rms[i]=Math.sqrt(rms[i]/400));
        }
        if(peak<95)return null;
        int lo=0,hi=count-1;
        double threshold=Math.max(40,peak*.065);
        while(lo<hi&&rms[lo]<threshold)lo++;
        while(hi>lo&&rms[hi]<threshold)hi--;
        if(hi-lo<10)return null;
        lo=Math.max(0,lo-3);hi=Math.min(count-1,hi+3);
        float[][] features=new float[hi-lo+1][BANDS];
        double[] re=new double[FFT],im=new double[FFT];
        for(int t=lo;t<=hi;t++){
            Arrays.fill(re,0);Arrays.fill(im,0);
            for(int j=0;j<400;j++){
                int k=t*HOP+j;
                re[Integer.reverse(j)>>>23]=window[j]*(x[k]-.96*x[Math.max(0,k-1)])/peak;
            }
            for(int half=1;half<FFT;half*=2)for(int start=0;start<FFT;start+=2*half)
                for(int a=start;a<start+half;a++){
                    int b=a+half,p=(a-start)*256/half;
                    double u=re[b]*cosine[p]-im[b]*sine[p],v=re[b]*sine[p]+im[b]*cosine[p];
                    re[b]=re[a]-u;im[b]=im[a]-v;re[a]+=u;im[a]+=v;
                }
            float[] f=features[t-lo];double mean=0;
            for(int j=0;j<BANDS;j++){
                double e=.003;
                int a=edge[j],b=edge[j+1],c=edge[j+2];
                for(int k=a+1;k<c;k++)e+=(re[k]*re[k]+im[k]*im[k])*(k<b?(k-a)/(double)(b-a):(c-k)/(double)(c-b));
                mean+=f[j]=(float)Math.log(e);
            }
            double norm=1;
            for(int j=0;j<BANDS;j++){f[j]-=mean/BANDS;norm+=f[j]*f[j];}
            for(int j=0;j<BANDS;j++) f[j]/=Math.sqrt(norm);
        }
        return features;
    }

    // Symmetric DTW, band-limited and penalising long runs of duplicated frames.
    private static double cost(float[][] x,int from,int n,float[][] y){
        int m=y.length;
        if(n*1.65<m||m*1.65<n)return 2;
        double[] prev=new double[m+1],row=new double[m+1];
        Arrays.fill(prev,1000);prev[0]=0;
        for(int i=1;i<=n;i++){
            Arrays.fill(row,1000);
            int mid=i*m/n,band=m/4+2;
            float[] a=x[from+i-1];
            for(int j=Math.max(1,mid-band);j<=Math.min(m,mid+band);j++){
                float[] b=y[j-1];double d=0;
                for(int k=0;k<BANDS;k++){double delta=a[k]-b[k];d+=delta*delta;}
                row[j]=d+Math.min(prev[j-1]+d,.045+Math.min(prev[j],row[j-1]));
            }
            double[] swap=prev;prev=row;row=swap;
        }
        return prev[m]/(m+n);
    }
    record Hit(String word,double score,double gap) {}
    static Hit best(float[][] x,int start,int n,List<Sample> options){
        Map<String,Double> scores=new HashMap<>();
        for(var s:options)scores.merge(s.word,cost(x,start,n,s.frames),Math::min);
        double first=2,second=2;String word="";
        for(var e:scores.entrySet()){
            double d=e.getValue();
            if(d<first){second=first;first=d;word=e.getKey();}else second=Math.min(second,d);
        }
        return new Hit(word,first,second-first);
    }
    static String resolve(float[][] x,List<Sample> bank,String fallback){
        if(x==null||bank.isEmpty())return fallback;
        var names=bank.stream().filter(s->!PREFIX.contains(s.word)).toList();
        var mods=bank.stream().filter(s->PREFIX.contains(s.word)).toList();
        var whole=best(x,0,x.length,names);
        String result=whole.word;
        double score=whole.score;
        boolean clear=whole.gap>.045;
        if(x.length>=26&&!mods.isEmpty()){
            for(int cut=12;cut<=x.length-12;cut+=Math.max(3,x.length/18)){
                var pre=best(x,0,cut,mods);
                if(pre.score>.37||pre.gap<.035||score<.15)continue;
                for(int skip=0;skip<=Math.min(x.length-cut-12,18);skip+=6){
                    var end=best(x,cut+skip,x.length-cut-skip,names);
                    double d=(pre.score+end.score)/2+.025;
                    if(end.score<.39&&end.gap>.04&&d<score){
                        score=d;result=pre.word+"的"+end.word;clear=true;
                    }
                }
            }
        }
        if(!fallback.isBlank() && score>.105)for(var s:names)
            if(fallback.contains(s.word()) && !result.contains(s.word()))return fallback;
        if(!clear||score>(result.equals(whole.word)?.175:.34))return fallback;
        if(!fallback.isEmpty()&&PREFIX.stream().anyMatch(fallback::contains)
                &&PREFIX.stream().noneMatch(result::contains))return fallback;
        return result;
    }

    static List<Sample> load(Path path){
        var out=new ArrayList<Sample>();
        if(!Files.exists(path))return out;
        try(var in=new DataInputStream(new BufferedInputStream(Files.newInputStream(path)))){
            if(in.readInt()!=0x544e4301)throw new IOException();
            int count=in.readInt();
            if(count<0||count>768)throw new IOException();
            for(int i=0;i<count;i++){
                String word=in.readUTF();int len=in.readInt();
                if(len<10||len>400||word.length()>128)throw new IOException();
                float[][] f=new float[len][BANDS];
                for(var row:f)for(int k=0;k<BANDS;k++)row[k]=in.readByte()/127f;
                out.add(new Sample(word,f));
            }
            return out;
        }catch(IOException e){throw new UncheckedIOException(e);}
    }
    static synchronized void change(Path path,String word,float[][] sample)throws IOException{
        var all=load(path);
        if(sample==null) all.removeIf(s->s.word.equals(word));
        else{
            var old=all.stream().filter(s->s.word.equals(word)).toList();
            if(old.size()>=3)all.remove(old.get(0));
            if(all.size()>=768)throw new IOException();
            all.add(new Sample(word,sample));
        }
        Files.createDirectories(path.getParent());
        var tmp=Files.createTempFile(path.getParent(),"echo",".tmp");
        try{
            try(var out=new DataOutputStream(new BufferedOutputStream(Files.newOutputStream(tmp)))){
                out.writeInt(0x544e4301);out.writeInt(all.size());
                for(var s:all){
                    out.writeUTF(s.word);out.writeInt(s.frames.length);
                    for(var row:s.frames)for(float v:row)out.writeByte(Math.round(v*127));
                }
            }
            Files.move(tmp,path,StandardCopyOption.ATOMIC_MOVE,StandardCopyOption.REPLACE_EXISTING);
        }finally{Files.deleteIfExists(tmp);}
    }
}
