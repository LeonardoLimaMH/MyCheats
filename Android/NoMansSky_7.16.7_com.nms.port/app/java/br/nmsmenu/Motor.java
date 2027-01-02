package br.nmsmenu;
import java.io.*;
import android.content.Context;
class Motor {
  static final String SEM_ROOT = "ERRO|Sem acesso root. Abra o KernelSU, libere o app Menu NMS em Superusuário e tente de novo.";
  static Process manter(Context c, int t) throws IOException { return Runtime.getRuntime().exec(new String[]{"su", "-c", c.getApplicationInfo().nativeLibraryDir + "/libmotor.so manter " + t}); }
  static String roda(Context c, String cmd) {
    Process p = null;
    try {
      p = Runtime.getRuntime().exec(new String[]{"su", "-c", c.getApplicationInfo().nativeLibraryDir + "/libmotor.so " + cmd});
      p.getOutputStream().close();
      BufferedReader r = new BufferedReader(new InputStreamReader(p.getInputStream(), "UTF-8"));
      StringBuilder s = new StringBuilder(); String l;
      while ((l = r.readLine()) != null) s.append(l).append('\n');
      p.waitFor();
      String t = s.toString().trim();
      return t.startsWith("OK|") || t.startsWith("ERRO|") ? t : SEM_ROOT;
    } catch (Exception e) { return SEM_ROOT; }
    finally { if (p != null) p.destroy(); }
  }
}
