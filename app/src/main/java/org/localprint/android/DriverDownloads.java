package org.localprint.android;

import android.content.Context;
import org.json.*;
import org.localprint.R;
import java.io.*;
import java.net.*;
import java.security.MessageDigest;

/** Only pinned data files from OpenPrinting; never downloads executable driver code. */
final class DriverDownloads {
    static Profile download(JSONObject entry)throws Exception{return download(null,entry);}
    static Profile download(Context context,JSONObject entry)throws Exception{
        String url=entry.getString("url"),expected=entry.getString("sha256");
        URI uri=new URI(url);
        if(!"https".equals(uri.getScheme())||!"raw.githubusercontent.com".equals(uri.getHost())
            ||!uri.getPath().matches("/OpenPrinting/splix/[0-9a-f]{40}/ppd/[a-z0-9]+\\.ppd")||!expected.matches("[0-9a-f]{64}"))
            throw new IOException(context==null?"Profile source is not supported":context.getString(R.string.err_download_unsupported_source));
        HttpURLConnection c=(HttpURLConnection)uri.toURL().openConnection();c.setConnectTimeout(10000);c.setReadTimeout(15000);c.setInstanceFollowRedirects(false);
        try{
            if(c.getResponseCode()!=200)throw new IOException(context==null?"Source responded with HTTP "+c.getResponseCode():context.getString(R.string.err_download_http_status,c.getResponseCode()));
            byte[] data;
            try(InputStream in=c.getInputStream();ByteArrayOutputStream out=new ByteArrayOutputStream()){
                byte[] b=new byte[4096];int n;while((n=in.read(b))!=-1){if(out.size()+n>256*1024)throw new IOException(context==null?"Profile is too large":context.getString(R.string.err_download_too_large));out.write(b,0,n);}data=out.toByteArray();
            }
            StringBuilder hash=new StringBuilder();for(byte b:MessageDigest.getInstance("SHA-256").digest(data))hash.append(String.format(java.util.Locale.ROOT,"%02x",b&255));
            if(!expected.equals(hash.toString()))throw new IOException(context==null?"Profile checksum mismatch":context.getString(R.string.err_download_checksum_mismatch));
            return Profile.fromPpd(context,new String(data,java.nio.charset.StandardCharsets.UTF_8),"OpenPrinting / SpliX");
        }finally{c.disconnect();}
    }
}
