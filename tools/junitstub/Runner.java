import java.lang.reflect.*;
public class Runner {
  public static void main(String[] a) throws Exception {
    int pass=0, fail=0;
    for (String cn : a) {
      Class<?> c = Class.forName(cn);
      for (Method m : c.getDeclaredMethods()) if (m.isAnnotationPresent(org.junit.jupiter.api.BeforeAll.class)) { m.setAccessible(true); m.invoke(null); }
      for (Method m : c.getDeclaredMethods()) {
        if (!m.isAnnotationPresent(org.junit.jupiter.api.Test.class)) continue;
        Constructor<?> k = c.getDeclaredConstructor(); k.setAccessible(true); m.setAccessible(true);
        try { m.invoke(k.newInstance()); pass++; System.out.println("PASS "+cn+"."+m.getName()); }
        catch (InvocationTargetException e) { fail++; System.out.println("FAIL "+cn+"."+m.getName()+" -> "+e.getCause()); }
      }
    }
    System.out.println("== "+pass+" lulus, "+fail+" gagal");
    System.exit(fail==0?0:1);
  }
}
