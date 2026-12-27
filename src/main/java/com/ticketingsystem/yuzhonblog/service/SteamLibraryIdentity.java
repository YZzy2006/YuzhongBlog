package com.ticketingsystem.yuzhonblog.service;
import com.ticketingsystem.yuzhonblog.common.*;
import java.math.BigInteger;
import java.net.URI;
import java.util.Locale;

/** Steam IDs remain strings throughout HTTP/JSON/storage to avoid JavaScript integer truncation. */
public final class SteamLibraryIdentity {
    private static final BigInteger BASE=new BigInteger("76561197960265728"),MAX=BASE.add(new BigInteger("4294967295"));
    public record Identity(String id,String vanity){}
    private SteamLibraryIdentity(){}
    public static String directId(String input){var value=parse(input);if(value.id()==null)throw bad();return value.id();}
    public static Identity parse(String input){
        if(input==null||input.length()>200)throw bad();String value=input.trim();
        if(value.matches("[0-9]{17}")){var number=new BigInteger(value);if(number.compareTo(BASE)<=0||number.compareTo(MAX)>0)throw bad();return new Identity(value,null);}
        try{
            var uri=URI.create(value);
            if(!"https".equalsIgnoreCase(uri.getScheme())||!"steamcommunity.com".equals(String.valueOf(uri.getHost()).toLowerCase(Locale.ROOT))||uri.getUserInfo()!=null||uri.getPort()!=-1||uri.getRawQuery()!=null||uri.getRawFragment()!=null)throw bad();
            String path=uri.getPath();if(path.matches("/profiles/[0-9]{17}/?"))return parse(path.split("/")[2]);
            if(path.matches("/id/[a-zA-Z0-9_-]{2,64}/?"))return new Identity(null,path.split("/")[2]);
        }catch(IllegalArgumentException ignored){}
        throw bad();
    }
    private static BusinessException bad(){return new BusinessException(400,"请输入有效的Steam个人主页或17位SteamID64");}
}
