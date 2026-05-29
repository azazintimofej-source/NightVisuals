public class ReflectScreens {
  public static void main(String[] args) throws Exception {
    String[] names = {
      "net.minecraft.client.gui.screen.world.SelectWorldScreen",
      "net.minecraft.client.gui.screen.multiplayer.MultiplayerScreen",
      "net.minecraft.client.gui.screen.option.OptionsScreen",
      "net.minecraft.client.gui.screen.option.LanguageOptionsScreen"
    };
    for (String n : names) {
      try {
        Class<?> c = Class.forName(n);
        System.out.println("=== " + n + " ===");
        for (var ctor : c.getDeclaredConstructors()) System.out.println(ctor.toString());
      } catch (Throwable t) {
        System.out.println("FAIL " + n + " -> " + t);
      }
    }
  }
}
