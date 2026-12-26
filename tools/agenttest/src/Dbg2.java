public class Dbg2 {
  public static void main(String[] a) {
    StringBuilder tb = new StringBuilder();
    for (int i = 0; i < 60; i++) tb.append("شرح سطر ").append(i).append(".\n");
    tb.append("\n| البند | القيمة |\n|---|---|\n| صافي | 1200 |\n");
    String text = tb.toString();
    com.mr.musaed.TableParser.Table t = com.mr.musaed.TableParser.detect(text);
    System.out.println("detect=" + (t == null ? "null" : ("rows=" + t.rows.size() + " headers=" + t.headers.size())));
    String shortText = "| البند | القيمة |\n|---|---|\n| صافي | 1200 |\n";
    com.mr.musaed.TableParser.Table t2 = com.mr.musaed.TableParser.detect(shortText);
    System.out.println("short=" + (t2 == null ? "null" : "rows=" + t2.rows.size()));
    try { byte[] b = com.mr.musaed.XlsxWriter.build(t); System.out.println("xlsx bytes=" + b.length); } catch (Throwable e) { System.out.println("xlsx err " + e); }
  }
}
