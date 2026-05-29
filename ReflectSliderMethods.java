public class ReflectSliderMethods {
  public static void main(String[] args) throws Exception {
    Class<?> c = Class.forName("net.minecraft.client.gui.widget.SliderWidget");
    for (java.lang.reflect.Method m : c.getDeclaredMethods()) {
      System.out.println(m.toString());
    }
  }
}
