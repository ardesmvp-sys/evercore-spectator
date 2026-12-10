package evercore.spectator;
import java.nio.file.*;
import java.io.*;
import java.lang.reflect.*;
public final class LuaCompileCheck {
 public static void main(String[] args)throws Exception{
  Class<?> c=Class.forName("se.krka.kahlua.luaj.compiler.LuaCompiler");
  for(Method m:c.getMethods())if(m.getName().equals("loadis"))System.out.println(m.toGenericString());
  int count=0;
  for(String arg:args){
   Path p=Path.of(arg);
   boolean compiled=false;
   for(Method m:c.getMethods()){
    Class<?>[] t=m.getParameterTypes();
    if(!m.getName().equals("loadis")||!Modifier.isStatic(m.getModifiers())||t.length!=3||t[1]!=String.class||t[2].isPrimitive())continue;
    if(t[0]==InputStream.class){try(InputStream in=Files.newInputStream(p)){m.invoke(null,in,p.getFileName().toString(),null);compiled=true;}}
    else if(t[0]==Reader.class){try(Reader in=Files.newBufferedReader(p)){m.invoke(null,in,p.getFileName().toString(),null);compiled=true;}}
    if(compiled)break;
   }
   if(!compiled)throw new IllegalStateException("No matching compiler method");
   System.out.println("PASS "+p.getFileName());count++;
  }
  System.out.println("LUA_COMPILE_CHECKS="+count);
 }
}
