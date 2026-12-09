package org.junit.jupiter.api;
public class Assertions {
  public static void assertTrue(boolean c){ if(!c) throw new AssertionError("expected true"); }
  public static void assertTrue(boolean c,String m){ if(!c) throw new AssertionError(m); }
  public static void assertFalse(boolean c){ if(c) throw new AssertionError("expected false"); }
  public static void assertNull(Object o){ if(o!=null) throw new AssertionError("expected null"); }
  public static void assertNull(Object o,String m){ if(o!=null) throw new AssertionError(m); }
  public static void assertNotNull(Object o){ if(o==null) throw new AssertionError("expected not null"); }
  public static void assertNotNull(Object o,String m){ if(o==null) throw new AssertionError(m); }
  public static void assertEquals(Object a,Object b){ if(!a.equals(b)) throw new AssertionError(a+" != "+b); }
  public static void assertEquals(Object a,Object b,String m){ if(!a.equals(b)) throw new AssertionError(m+": "+a+" != "+b); }
  public static void assertEquals(int a,int b){ if(a!=b) throw new AssertionError(a+" != "+b); }
  public static void assertEquals(int a,int b,String m){ if(a!=b) throw new AssertionError(m+": "+a+" != "+b); }
  public static void assertEquals(float a,float b){ if(a!=b) throw new AssertionError(a+" != "+b); }
  public static void assertEquals(long a,long b){ if(a!=b) throw new AssertionError(a+" != "+b); }
  public static void assertEquals(double a,double b,double d){ if(Math.abs(a-b)>d) throw new AssertionError(a+" != "+b); }
  public static void assertSame(Object a,Object b){ if(a!=b) throw new AssertionError("not same: "+a+" vs "+b); }
  public static void assertSame(Object a,Object b,String m){ if(a!=b) throw new AssertionError(m); }
  public static void assertEquals(double a,double b,double d,String m){ if(Math.abs(a-b)>d) throw new AssertionError(m+": "+a+" != "+b); }
  public static void assertNotEquals(Object a,Object b){ if(a.equals(b)) throw new AssertionError("expected different: "+a); }
  public static void assertNotEquals(Object a,Object b,String m){ if(a.equals(b)) throw new AssertionError(m+": "+a); }
  public static void assertFalse(boolean c,String m){ if(c) throw new AssertionError(m); }
}
