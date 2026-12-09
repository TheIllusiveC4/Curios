package top.theillusivec4.curios.client;

import java.util.function.Supplier;
import net.minecraft.client.gui.screens.MenuScreens;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.registries.DependentDeferredRegister;
import top.theillusivec4.curios.CuriosConstants;
import top.theillusivec4.curios.client.screen.CuriosScreen;
import top.theillusivec4.curios.common.inventory.container.CuriosMenu;
import top.theillusivec4.curios.impl.CuriosRegistry;

public class CuriosClientRegistry {

  private static final DependentDeferredRegister.MenuScreen MENU_SCREENS =
      DependentDeferredRegister.createMenuScreens(CuriosConstants.MOD_ID);

  public static final Supplier<MenuScreens.ScreenConstructor<CuriosMenu, CuriosScreen>> CURIOS_SCREEN =
      MENU_SCREENS.registerScreen(CuriosRegistry.CURIO_MENU, CuriosScreen::new);

  public static void init(IEventBus eventBus) {
    MENU_SCREENS.register(eventBus);
  }
}
