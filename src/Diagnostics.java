package evercore.spectator;
import java.io.*;
import java.nio.file.*;
import java.security.*;
import java.util.*;
import java.util.zip.*;

public final class Diagnostics {
    // Read classfile metadata without loading or initializing the game engine.
    static Set<String> methods(ZipFile zip,String className)throws IOException{
        ZipEntry entry=zip.getEntry(className+".class");if(entry==null)throw new IOException("Missing class "+className);
        try(DataInputStream d=new DataInputStream(new BufferedInputStream(zip.getInputStream(entry)))){
            if(d.readInt()!=0xCAFEBABE)throw new IOException("Invalid class");
            d.readUnsignedShort();d.readUnsignedShort();String[] cp=new String[d.readUnsignedShort()];
            for(int j=1;j<cp.length;j++){
                switch(d.readUnsignedByte()){
                    case 1->cp[j]=d.readUTF();
                    case 3,4,9,10,11,12,17,18->d.skipNBytes(4);
                    case 5,6->{d.skipNBytes(8);j++;}
                    case 7,8,16,19,20->d.skipNBytes(2);
                    case 15->d.skipNBytes(3);
                    default->throw new IOException("Unknown constant tag");
                }
            }
            d.skipNBytes(6);d.skipNBytes(2L*d.readUnsignedShort());
            int fields=d.readUnsignedShort();for(int n=0;n<fields;n++){d.skipNBytes(6);attributes(d);}
            Set<String> result=new HashSet<>();
            int count=d.readUnsignedShort();for(int n=0;n<count;n++){d.readUnsignedShort();result.add(cp[d.readUnsignedShort()]+cp[d.readUnsignedShort()]);attributes(d);}
            return result;
        }
    }
    private static void attributes(DataInputStream d)throws IOException{
        for(int n=d.readUnsignedShort();n>0;n--){d.readUnsignedShort();d.skipNBytes(Integer.toUnsignedLong(d.readInt()));}
    }
    public static void main(String[] args)throws Exception{
        if(args.length!=1)throw new IllegalArgumentException("Usage: Diagnostics <projectzomboid.jar>");
        Path p=Path.of(args[0]);MessageDigest md=MessageDigest.getInstance("SHA-256");
        try(InputStream in=Files.newInputStream(p)){byte[] b=new byte[65536];int n;while((n=in.read(b))!=-1)md.update(b,0,n);}
        System.out.println("JAR_SHA256="+HexFormat.of().formatHex(md.digest()));
        String[][] required={
            {"zombie/iso/IsoCamera","SetCharacterToFollow(Lzombie/characters/IsoGameCharacter;)V"},
            {"zombie/iso/IsoCamera","setCameraCharacter(Lzombie/characters/IsoGameCharacter;)Z"},
            {"zombie/iso/PlayerCamera","update()V"},
            {"zombie/network/packets/character/CreatePlayerPacket","processServer(Lzombie/network/PacketTypes$PacketType;Lzombie/core/raknet/UdpConnection;)V"},
            {"zombie/network/GameServer","receivePlayerConnect(Lzombie/core/network/ByteBufferReader;Lzombie/network/IConnection;Ljava/lang/String;)V"},
            {"zombie/core/raknet/UdpConnection","setRelevantPos(ILzombie/iso/Vector3;)V"},
            {"zombie/characters/IsoPlayer","getSteamID()J"},
            {"zombie/characters/IsoDummyCameraCharacter","<init>(FFF)V"}
        };
        int pass=0;try(ZipFile z=new ZipFile(p.toFile())){for(String[] row:required){boolean ok=methods(z,row[0]).contains(row[1]);System.out.println((ok?"PASS ":"FAIL ")+row[0]+" "+row[1]);if(ok)pass++;}}
        System.out.println("API_SIGNATURES="+pass+"/"+required.length);
        System.out.println("ENGINE_INTEGRATION=NOT_IMPLEMENTED; BODYLESS_WORLD_STREAMING=NOT_TESTED; CAMERA_RENDER=NOT_TESTED");
        if(pass!=required.length)System.exit(1);
    }
}
