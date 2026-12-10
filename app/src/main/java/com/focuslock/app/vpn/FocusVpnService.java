package com.focuslock.app.vpn;

import android.app.*;
import android.content.Intent;
import android.net.VpnService;
import android.os.*;
import com.focuslock.app.core.ScheduleStore;
import java.io.*;
import java.net.*;
import java.util.*;

public class FocusVpnService extends VpnService {
    public static volatile boolean isRunning=false;
    private ParcelFileDescriptor tun; private volatile boolean alive=true;
    private static final int DNS_PORT=53; private static final String UPSTREAM="1.1.1.1";
    @Override public int onStartCommand(Intent intent,int flags,int startId){
        createChannel();
        startForeground(7,new Notification.Builder(this,"focuslock").setContentTitle("FocusLock website filtering").setContentText("Filtering selected social media domains").setSmallIcon(android.R.drawable.ic_lock_lock).build());
        if(tun==null)startTunnel();return START_STICKY;
    }
    private void startTunnel(){
        try{
            tun=new Builder().setSession("FocusLock").setMtu(1500).addAddress("10.0.0.2",32).addDnsServer("10.0.0.1").addRoute("10.0.0.1",32).establish();
            if(tun==null){stopSelf();return;}isRunning=true;alive=true;
            new Thread(this::readPackets,"FocusLock-DNS").start();
            new Thread(()->{while(alive){try{Thread.sleep(15000);}catch(InterruptedException ignored){}if(!ScheduleStore.isWithinWindow(this)){stopSelf();break;}}},"FocusLock-Schedule").start();
        }catch(Exception e){stopSelf();}
    }
    private void readPackets(){
        byte[] buf=new byte[32767];
        try(FileInputStream in=new FileInputStream(tun.getFileDescriptor());FileOutputStream out=new FileOutputStream(tun.getFileDescriptor())){
            while(alive){int len=in.read(buf);if(len<=0)continue;byte[] packet=Arrays.copyOf(buf,len);
                if((packet[0]>>4)!=4)continue;int ihl=(packet[0]&15)*4;if(len<ihl+8||(packet[9]&255)!=17)continue;
                int dst=((packet[ihl+2]&255)<<8)|(packet[ihl+3]&255);if(dst!=DNS_PORT)continue;
                byte[] q=Arrays.copyOfRange(packet,ihl+8,len);String domain=parseDomain(q);if(domain==null)continue;
                byte[] answer=isBlocked(domain)?nxDomain(q):forward(q);if(answer==null)continue;
                out.write(reply(packet,ihl,answer));out.flush();
            }
        }catch(Exception ignored){}finally{isRunning=false;}
    }
    private String parseDomain(byte[] d){try{int p=12;StringBuilder s=new StringBuilder();while(p<d.length){int n=d[p++]&255;if(n==0)break;if((n&0xc0)!=0||p+n>d.length)return null;if(s.length()>0)s.append('.');s.append(new String(d,p,n,java.nio.charset.StandardCharsets.US_ASCII));p+=n;}return s.toString().toLowerCase(Locale.ROOT);}catch(Exception e){return null;}}
    private boolean isBlocked(String domain){String list=getSharedPreferences("focuslock",0).getString("domains","instagram.com,cdninstagram.com,facebook.com,fbcdn.net,messenger.com,snapchat.com,sc-cdn.net,tiktok.com,tiktokcdn.com,x.com,twitter.com,twimg.com,reddit.com,redd.it,redditstatic.com,youtube.com,googlevideo.com,ytimg.com");for(String x:list.split(",")){String d=x.trim().toLowerCase(Locale.ROOT);if(!d.isEmpty()&&(domain.equals(d)||domain.endsWith("."+d)))return true;}return false;}
    private byte[] forward(byte[] q){try(DatagramSocket s=new DatagramSocket()){protect(s);s.setSoTimeout(2500);byte[] data=new byte[4096];s.send(new DatagramPacket(q,q.length,InetAddress.getByName(UPSTREAM),DNS_PORT));DatagramPacket p=new DatagramPacket(data,data.length);s.receive(p);return Arrays.copyOf(p.getData(),p.getLength());}catch(Exception e){return null;}}
    private byte[] nxDomain(byte[] q){byte[] r=Arrays.copyOf(q,q.length);if(r.length>=12){r[2]=(byte)0x81;r[3]=(byte)0x83;r[6]=r[7]=r[8]=r[9]=r[10]=r[11]=0;}return r;}
    private byte[] reply(byte[] req,int ihl,byte[] dns){int n=ihl+8+dns.length;byte[] r=new byte[n];System.arraycopy(req,0,r,0,ihl);System.arraycopy(req,12,r,16,4);System.arraycopy(req,16,r,12,4);r[2]=(byte)(n>>8);r[3]=(byte)n;r[10]=r[11]=0;int c=checksum(r,0,ihl);r[10]=(byte)(c>>8);r[11]=(byte)c;r[ihl]=req[ihl+2];r[ihl+1]=req[ihl+3];r[ihl+2]=req[ihl];r[ihl+3]=req[ihl+1];int u=8+dns.length;r[ihl+4]=(byte)(u>>8);r[ihl+5]=(byte)u;r[ihl+6]=r[ihl+7]=0;System.arraycopy(dns,0,r,ihl+8,dns.length);return r;}
    private int checksum(byte[] b,int o,int l){long s=0;for(int i=o;i<o+l;i+=2){s+=((b[i]&255)<<8)|(i+1<o+l?(b[i+1]&255):0);while((s>>16)!=0)s=(s&65535)+(s>>16);}return(int)(~s)&65535;}
    private void createChannel(){if(Build.VERSION.SDK_INT>=26){NotificationChannel ch=new NotificationChannel("focuslock","FocusLock protection",NotificationManager.IMPORTANCE_LOW);getSystemService(NotificationManager.class).createNotificationChannel(ch);}}
    @Override public void onDestroy(){alive=false;isRunning=false;try{if(tun!=null)tun.close();}catch(Exception ignored){}super.onDestroy();}
}
