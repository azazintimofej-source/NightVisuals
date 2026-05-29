package fun.nightvisuals.render.effects.accessories;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Реестр доступных аксессуаров. Инстансы создаются один раз и переиспользуются
 * модулем {@code Accessories} и кастомным экраном {@code AccessoriesScreen}.
 */
public final class AccessoryManager {

    private static final List<Accessory> ACCESSORIES = new ArrayList<>();

    private AccessoryManager() {}

    public static void init() {
        if (!ACCESSORIES.isEmpty()) return;
        ACCESSORIES.add(new WingsAccessory());
        ACCESSORIES.add(new DragonWingsAccessory());
        ACCESSORIES.add(new HaloAccessory());
        ACCESSORIES.add(new CrownAccessory());
        ACCESSORIES.add(new HatAccessory());
        ACCESSORIES.add(new HornsAccessory());
        ACCESSORIES.add(new GlassesAccessory());
        ACCESSORIES.add(new CapeAccessory());
        ACCESSORIES.add(new MoneyAccessory());
    }

    public static List<Accessory> getAccessories() {
        return Collections.unmodifiableList(ACCESSORIES);
    }
}
